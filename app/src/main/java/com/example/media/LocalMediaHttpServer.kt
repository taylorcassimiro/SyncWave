package com.example.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

data class LocalMediaServerState(
    val isRunning: Boolean = false,
    val port: Int = 0,
    val loopbackUrl: String = "",
    val lanUrl: String = "",
    val fileName: String = "",
    val mimeType: String = "video/mp4",
    val fileSizeBytes: Long = 0L,
    val activeConnections: Int = 0
)

/**
 * Lightweight background HTTP/1.1 media server built with java.net.ServerSocket on Dispatchers.IO.
 * Supports full HTTP Range requests (206 Partial Content) for instant seeking in local videos and audio.
 */
class LocalMediaHttpServer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    private var servedUri: Uri? = null

    @Volatile
    private var servedMimeType: String = "video/mp4"

    @Volatile
    private var servedFileSize: Long = -1L

    @Volatile
    private var servedPath: String = ""

    private val activeClients = AtomicInteger(0)

    private val _state = MutableStateFlow(LocalMediaServerState())
    val state: StateFlow<LocalMediaServerState> = _state.asStateFlow()

    fun serveFile(uri: Uri): LocalMediaServerState {
        val metadata = queryMetadata(uri)
        servedUri = uri
        servedMimeType = metadata.mimeType
        servedFileSize = metadata.sizeBytes
        val token = generateToken()
        val extSuffix = safeExtensionSuffix(metadata.displayName, metadata.mimeType)
        servedPath = "/stream/$token$extSuffix"

        ensureServerStarted()

        val port = serverSocket?.localPort ?: 0
        val loopbackUrl = "http://127.0.0.1:$port$servedPath"
        val lanIp = findLocalIpv4Address() ?: "127.0.0.1"
        val lanUrl = "http://$lanIp:$port$servedPath"

        val updated = LocalMediaServerState(
            isRunning = port > 0,
            port = port,
            loopbackUrl = loopbackUrl,
            lanUrl = lanUrl,
            fileName = metadata.displayName,
            mimeType = metadata.mimeType,
            fileSizeBytes = metadata.sizeBytes,
            activeConnections = activeClients.get()
        )
        _state.value = updated
        return updated
    }

    private fun ensureServerStarted() {
        val current = serverSocket
        if (current != null && !current.isClosed && acceptJob?.isActive == true) {
            return
        }

        val socket = ServerSocket(0).apply {
            reuseAddress = true
        }
        serverSocket = socket

        acceptJob = scope.launch {
            while (isActive && !socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                launch {
                    handleClient(client)
                }
            }
        }
    }

    private fun handleClient(socket: Socket) {
        activeClients.incrementAndGet()
        updateActiveCount()
        socket.use { client ->
            try {
                client.soTimeout = 15_000
                val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                val output = client.getOutputStream()

                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) {
                    writeSimpleResponse(output, "400 Bad Request")
                    return
                }

                val method = parts[0].uppercase(Locale.US)
                val rawPath = parts[1].substringBefore("?")

                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) break
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        val key = line.substring(0, colon).trim().lowercase(Locale.US)
                        val value = line.substring(colon + 1).trim()
                        headers[key] = value
                    }
                }

                if (method != "GET" && method != "HEAD") {
                    writeSimpleResponse(output, "405 Method Not Allowed")
                    return
                }

                val expectedPath = servedPath
                val uri = servedUri
                if (uri == null || expectedPath.isBlank() || rawPath != expectedPath) {
                    writeSimpleResponse(output, "404 Not Found")
                    return
                }

                streamUriToClient(
                    uri = uri,
                    mimeType = servedMimeType,
                    method = method,
                    rangeHeader = headers["range"],
                    output = output
                )
            } catch (_: Exception) {
                // Client disconnected or aborted seek; normal for ExoPlayer Range streaming
            } finally {
                activeClients.decrementAndGet()
                updateActiveCount()
            }
        }
    }

    private fun streamUriToClient(
        uri: Uri,
        mimeType: String,
        method: String,
        rangeHeader: String?,
        output: OutputStream
    ) {
        val afd = context.contentResolver.openAssetFileDescriptor(uri, "r")
        if (afd == null) {
            writeSimpleResponse(output, "404 Not Found")
            return
        }

        afd.use { descriptor ->
            val fileLength = when {
                descriptor.declaredLength > 0L -> descriptor.declaredLength
                descriptor.length > 0L -> descriptor.length
                descriptor.parcelFileDescriptor.statSize > 0L -> descriptor.parcelFileDescriptor.statSize
                servedFileSize > 0L -> servedFileSize
                else -> -1L
            }

            if (fileLength <= 0L) {
                // Fallback streaming without known length
                val header = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: $mimeType\r\n")
                    append("Accept-Ranges: none\r\n")
                    append("Connection: close\r\n\r\n")
                }
                output.write(header.toByteArray(Charsets.US_ASCII))
                if (method == "GET") {
                    descriptor.createInputStream().use { input ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
                output.flush()
                return
            }

            var start = 0L
            var end = fileLength - 1L
            var isPartial = false

            if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                val rangeSpec = rangeHeader.substringAfter("=").substringBefore(",").trim()
                val dashIdx = rangeSpec.indexOf('-')
                if (dashIdx >= 0) {
                    val startPart = rangeSpec.substring(0, dashIdx).trim()
                    val endPart = rangeSpec.substring(dashIdx + 1).trim()

                    if (startPart.isEmpty()) {
                        val suffix = endPart.toLongOrNull() ?: 0L
                        start = maxOf(0L, fileLength - suffix)
                        end = fileLength - 1L
                    } else {
                        start = startPart.toLongOrNull() ?: 0L
                        end = if (endPart.isNotEmpty()) {
                            minOf(fileLength - 1L, endPart.toLongOrNull() ?: (fileLength - 1L))
                        } else {
                            fileLength - 1L
                        }
                    }

                    if (start > end || start < 0 || start >= fileLength) {
                        val header = buildString {
                            append("HTTP/1.1 416 Range Not Satisfiable\r\n")
                            append("Content-Range: bytes */$fileLength\r\n")
                            append("Connection: close\r\n\r\n")
                        }
                        output.write(header.toByteArray(Charsets.US_ASCII))
                        output.flush()
                        return
                    }
                    isPartial = true
                }
            }

            val contentLength = end - start + 1L
            val statusLine = if (isPartial) "HTTP/1.1 206 Partial Content" else "HTTP/1.1 200 OK"
            val responseHeaders = buildString {
                append("$statusLine\r\n")
                append("Content-Type: $mimeType\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Content-Length: $contentLength\r\n")
                if (isPartial) {
                    append("Content-Range: bytes $start-$end/$fileLength\r\n")
                }
                append("Cache-Control: no-cache\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(responseHeaders.toByteArray(Charsets.US_ASCII))
            output.flush()

            if (method == "HEAD") return

            FileInputStream(descriptor.fileDescriptor).use { fis ->
                val baseOffset = descriptor.startOffset.coerceAtLeast(0L)
                val targetPos = baseOffset + start
                try {
                    fis.channel.position(targetPos)
                } catch (_: Exception) {
                    var remainingSkip = targetPos
                    while (remainingSkip > 0) {
                        val skipped = fis.skip(remainingSkip)
                        if (skipped <= 0) break
                        remainingSkip -= skipped
                    }
                }

                val buffer = ByteArray(64 * 1024)
                var bytesRemaining = contentLength
                while (bytesRemaining > 0) {
                    val toRead = minOf(buffer.size.toLong(), bytesRemaining).toInt()
                    val read = fis.read(buffer, 0, toRead)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    bytesRemaining -= read
                }
                output.flush()
            }
        }
    }

    private fun writeSimpleResponse(output: OutputStream, status: String) {
        val response = "HTTP/1.1 $status\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        output.write(response.toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    private fun updateActiveCount() {
        _state.value = _state.value.copy(activeConnections = activeClients.get().coerceAtLeast(0))
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        servedUri = null
        _state.value = LocalMediaServerState()
    }

    private data class FileMetadata(
        val displayName: String,
        val mimeType: String,
        val sizeBytes: Long
    )

    private fun queryMetadata(uri: Uri): FileMetadata {
        var name = "Mídia Local"
        var size = -1L
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    name = cursor.getString(nameIdx)
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx)
                }
            }
        }

        if (size <= 0L) {
            size = runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
            }.getOrDefault(-1L)
        }

        val lowerName = name.lowercase(Locale.US)
        val resolverMime = context.contentResolver.getType(uri)?.trim()
        val mime = when {
            lowerName.endsWith(".mkv") || lowerName.endsWith(".mka") || lowerName.endsWith(".mks") ->
                "video/x-matroska"
            resolverMime.isNullOrBlank() ||
                resolverMime.equals("application/octet-stream", ignoreCase = true) ||
                resolverMime.equals("application/x-matroska", ignoreCase = true) ||
                resolverMime.equals("video/matroska", ignoreCase = true) ->
                inferMimeFromName(name)
            else -> resolverMime
        }
        return FileMetadata(name, mime, size)
    }

    private fun safeExtensionSuffix(fileName: String, mimeType: String): String {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.endsWith(".mkv") || mimeType.equals("video/x-matroska", ignoreCase = true) -> ".mkv"
            lower.endsWith(".mp4") -> ".mp4"
            lower.endsWith(".m4v") -> ".m4v"
            lower.endsWith(".webm") -> ".webm"
            lower.endsWith(".mp3") -> ".mp3"
            lower.endsWith(".m4a") -> ".m4a"
            lower.endsWith(".flac") -> ".flac"
            lower.endsWith(".ogg") -> ".ogg"
            else -> ""
        }
    }

    private fun inferMimeFromName(name: String): String {
        val lower = name.lowercase(Locale.US)
        return when {
            lower.endsWith(".mp4") || lower.endsWith(".m4v") -> "video/mp4"
            lower.endsWith(".mkv") || lower.endsWith(".mka") || lower.endsWith(".mks") -> "video/x-matroska"
            lower.endsWith(".webm") -> "video/webm"
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".m4a") || lower.endsWith(".aac") -> "audio/mp4"
            lower.endsWith(".flac") -> "audio/flac"
            lower.endsWith(".wav") -> "audio/wav"
            lower.endsWith(".ogg") -> "audio/ogg"
            else -> "application/octet-stream"
        }
    }

    private fun generateToken(): String {
        val bytes = ByteArray(8)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun findLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }
}
