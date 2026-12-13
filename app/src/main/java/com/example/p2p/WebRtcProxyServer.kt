package com.example.p2p

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class WebRtcProxyState(
    val isRunning: Boolean = false,
    val proxyUrl: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val totalBytesReceived: Long = 0L
)

/**
 * Guest-side local HTTP/1.1 proxy bound strictly to 127.0.0.1.
 * Translates ExoPlayer HTTP Range GET requests into WebRTC DataChannel RANGE_REQ messages
 * and streams incoming 16 KB binary chunks directly into the HTTP response OutputStream
 * for instant playback & seeking without downloading the full movie first.
 */
class WebRtcProxyServer(
    private val sendRangeRequest: (reqId: String, start: Long, length: Long) -> Boolean,
    private val sendRangeCancel: (reqId: String) -> Unit
) {

    companion object {
        // 2 MB streaming window per RANGE_REQ keeps seeks instantaneous while saturating throughput
        private const val RANGE_WINDOW_BYTES = 2L * 1024L * 1024L
        private const val CHUNK_TIMEOUT_MS = 12_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingStreams = ConcurrentHashMap<String, Channel<P2pProtocol.FileChunkPacket>>()
    private val bytesReceivedCounter = AtomicLong(0L)

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    private var currentMeta: P2pProtocol.FileMeta? = null

    @Volatile
    private var expectedPath: String = ""

    private val _state = MutableStateFlow(WebRtcProxyState())
    val state: StateFlow<WebRtcProxyState> = _state.asStateFlow()

    fun configureMedia(meta: P2pProtocol.FileMeta): String {
        val normalizedMime = resolveServedMimeType(meta.fileName, meta.mimeType)
        val normalizedMeta = meta.copy(mimeType = normalizedMime)
        currentMeta = normalizedMeta
        val token = UUID.randomUUID().toString().replace("-", "").take(16)
        val suffix = extensionSuffix(meta.fileName, normalizedMime)
        expectedPath = "/p2p/$token$suffix"
        bytesReceivedCounter.set(0L)
        ensureStarted()

        val port = serverSocket?.localPort ?: 0
        val url = "http://127.0.0.1:$port$expectedPath"
        _state.value = WebRtcProxyState(
            isRunning = port > 0,
            proxyUrl = url,
            fileName = normalizedMeta.fileName,
            fileSizeBytes = normalizedMeta.fileSize,
            totalBytesReceived = 0L
        )
        return url
    }

    private fun resolveServedMimeType(fileName: String, mimeType: String): String {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.endsWith(".mkv") || lower.endsWith(".mka") || lower.endsWith(".mks") ->
                "video/x-matroska"
            mimeType.equals("video/matroska", ignoreCase = true) ||
                mimeType.equals("application/x-matroska", ignoreCase = true) ->
                "video/x-matroska"
            lower.endsWith(".webm") -> "video/webm"
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".flac") -> "audio/flac"
            mimeType.isBlank() || mimeType.equals("application/octet-stream", ignoreCase = true) ->
                "video/mp4"
            else -> mimeType
        }
    }

    private fun extensionSuffix(fileName: String, mimeType: String): String {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.endsWith(".mkv") || mimeType.equals("video/x-matroska", ignoreCase = true) -> ".mkv"
            lower.endsWith(".mp4") -> ".mp4"
            lower.endsWith(".webm") -> ".webm"
            lower.endsWith(".mp3") -> ".mp3"
            lower.endsWith(".flac") -> ".flac"
            else -> ""
        }
    }

    fun onBinaryChunkReceived(packet: P2pProtocol.FileChunkPacket) {
        val channel = pendingStreams[packet.reqId] ?: return
        if (packet.packetType == P2pProtocol.FILE_PACKET_DATA) {
            bytesReceivedCounter.addAndGet(packet.payload.size.toLong())
            _state.value = _state.value.copy(totalBytesReceived = bytesReceivedCounter.get())
        }
        channel.trySend(packet)
    }

    private fun ensureStarted() {
        val existing = serverSocket
        if (existing != null && !existing.isClosed && acceptJob?.isActive == true) {
            return
        }

        // Bind strictly to loopback 127.0.0.1 for local ExoPlayer access only
        val loopback = InetAddress.getByName("127.0.0.1")
        val socket = ServerSocket(0, 32, loopback).apply {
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
                    handleHttpClient(client)
                }
            }
        }
    }

    private suspend fun handleHttpClient(socket: Socket) {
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
                val path = parts[1].substringBefore("?")

                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) break
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        headers[line.substring(0, colon).trim().lowercase(Locale.US)] =
                            line.substring(colon + 1).trim()
                    }
                }

                if (method != "GET" && method != "HEAD") {
                    writeSimpleResponse(output, "405 Method Not Allowed")
                    return
                }

                val meta = currentMeta
                if (meta == null || expectedPath.isBlank() || path != expectedPath || meta.fileSize <= 0L) {
                    writeSimpleResponse(output, "404 Not Found")
                    return
                }

                val fileLength = meta.fileSize
                val rangeHeader = headers["range"]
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

                        if (start < 0 || start > end || start >= fileLength) {
                            val resp = buildString {
                                append("HTTP/1.1 416 Range Not Satisfiable\r\n")
                                append("Content-Range: bytes */$fileLength\r\n")
                                append("Connection: close\r\n\r\n")
                            }
                            output.write(resp.toByteArray(Charsets.US_ASCII))
                            output.flush()
                            return
                        }
                        isPartial = true
                    }
                }

                val totalToStream = end - start + 1L
                val statusLine = if (isPartial) "HTTP/1.1 206 Partial Content" else "HTTP/1.1 200 OK"
                val headerBlock = buildString {
                    append("$statusLine\r\n")
                    append("Content-Type: ${meta.mimeType}\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    append("Content-Length: $totalToStream\r\n")
                    if (isPartial) {
                        append("Content-Range: bytes $start-$end/$fileLength\r\n")
                    }
                    append("Cache-Control: no-cache\r\n")
                    append("Connection: close\r\n\r\n")
                }
                output.write(headerBlock.toByteArray(Charsets.US_ASCII))
                output.flush()

                if (method == "HEAD") return

                streamRangesFromDataChannel(
                    startOffset = start,
                    totalBytes = totalToStream,
                    output = output
                )
            } catch (_: Exception) {
                // Normal when ExoPlayer closes socket during seek or pause
            }
        }
    }

    private suspend fun streamRangesFromDataChannel(
        startOffset: Long,
        totalBytes: Long,
        output: OutputStream
    ) {
        var cursor = startOffset
        var remaining = totalBytes

        while (remaining > 0L) {
            val windowSize = minOf(RANGE_WINDOW_BYTES, remaining)
            val reqId = UUID.randomUUID().toString().replace("-", "").take(12)
            val channel = Channel<P2pProtocol.FileChunkPacket>(capacity = 256)
            pendingStreams[reqId] = channel

            try {
                val sent = sendRangeRequest(reqId, cursor, windowSize)
                if (!sent) return

                var windowRemaining = windowSize
                while (windowRemaining > 0L) {
                    val packet = withTimeoutOrNull(CHUNK_TIMEOUT_MS) {
                        channel.receive()
                    } ?: return

                    when (packet.packetType) {
                        P2pProtocol.FILE_PACKET_DATA -> {
                            if (packet.payload.isNotEmpty()) {
                                val bytesToWrite = minOf(packet.payload.size.toLong(), windowRemaining).toInt()
                                output.write(packet.payload, 0, bytesToWrite)
                                output.flush()
                                cursor += bytesToWrite
                                remaining -= bytesToWrite
                                windowRemaining -= bytesToWrite
                            }
                        }

                        P2pProtocol.FILE_PACKET_EOF -> {
                            // Host finished this window (or reached EOF of file)
                            if (windowRemaining > 0L) return
                            break
                        }

                        P2pProtocol.FILE_PACKET_ERROR -> return
                    }
                }
            } catch (_: Exception) {
                // Client socket closed (ExoPlayer seeked); cancel stale P2P transfer on host
                sendRangeCancel(reqId)
                return
            } finally {
                pendingStreams.remove(reqId)?.close()
            }
        }
    }

    private fun writeSimpleResponse(output: OutputStream, status: String) {
        val resp = "HTTP/1.1 $status\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        output.write(resp.toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        pendingStreams.keys.forEach { reqId ->
            sendRangeCancel(reqId)
            pendingStreams.remove(reqId)?.close()
        }
        runCatching { serverSocket?.close() }
        serverSocket = null
        currentMeta = null
        _state.value = WebRtcProxyState()
    }
}
