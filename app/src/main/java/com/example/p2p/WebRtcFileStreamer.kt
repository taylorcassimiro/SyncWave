package com.example.p2p

import android.content.Context
import android.net.Uri
import android.system.Os
import android.system.OsConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.webrtc.DataChannel
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class FileStreamerTelemetry(
    val isServingUri: Boolean = false,
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val activeTransfers: Int = 0,
    val totalBytesSent: Long = 0L,
    val backpressurePauses: Int = 0
)

/**
 * Host-side on-demand P2P file streamer over an ordered WebRTC DataChannel.
 * Uses contentResolver.openFileDescriptor(uri, "r") + Os.lseek(fd, start, SEEK_SET)
 * to read exact requested byte ranges in 16 KB chunks without loading the file into RAM,
 * with strict backpressure throttling (>2 MB pause until <512 KB).
 */
class WebRtcFileStreamer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeRequestJobs = ConcurrentHashMap<String, Job>()
    private val bytesSentCounter = AtomicLong(0L)
    private val backpressurePauseCounter = AtomicLong(0L)

    @Volatile
    private var activeUri: Uri? = null

    @Volatile
    private var activeMeta: P2pProtocol.FileMeta? = null

    private val _telemetry = MutableStateFlow(FileStreamerTelemetry())
    val telemetry: StateFlow<FileStreamerTelemetry> = _telemetry.asStateFlow()

    fun setLocalFile(uri: Uri, fileName: String, mimeType: String, fileSize: Long, addedByName: String) {
        cancelAllTransfers()
        activeUri = uri
        val lowerName = fileName.lowercase(java.util.Locale.US)
        val normalizedMime = when {
            lowerName.endsWith(".mkv") || lowerName.endsWith(".mka") || lowerName.endsWith(".mks") ->
                "video/x-matroska"
            mimeType.equals("video/matroska", ignoreCase = true) ||
                mimeType.equals("application/x-matroska", ignoreCase = true) ->
                "video/x-matroska"
            mimeType.isBlank() -> "video/mp4"
            else -> mimeType
        }
        val resolvedSize = if (fileSize > 0L) {
            fileSize
        } else {
            runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
            }.getOrDefault(-1L)
        }
        activeMeta = P2pProtocol.FileMeta(
            fileName = fileName,
            mimeType = normalizedMime,
            fileSize = resolvedSize,
            addedByName = addedByName
        )
        bytesSentCounter.set(0L)
        backpressurePauseCounter.set(0L)
        _telemetry.value = FileStreamerTelemetry(
            isServingUri = true,
            fileName = fileName,
            fileSizeBytes = resolvedSize
        )
    }

    fun clearLocalFile() {
        cancelAllTransfers()
        activeUri = null
        activeMeta = null
        _telemetry.value = FileStreamerTelemetry()
    }

    fun getCurrentFileMeta(): P2pProtocol.FileMeta? = activeMeta

    fun sendFileMeta(dataChannel: DataChannel) {
        val meta = activeMeta ?: return
        if (dataChannel.state() != DataChannel.State.OPEN) return
        val json = P2pProtocol.encodeFileMeta(meta)
        val buffer = DataChannel.Buffer(ByteBuffer.wrap(json.toByteArray(Charsets.UTF_8)), false)
        dataChannel.send(buffer)
    }

    fun handleIncomingTextMessage(peerId: String, jsonText: String, dataChannel: DataChannel) {
        P2pProtocol.decodeRangeCancel(jsonText)?.let { cancelReqId ->
            val jobKey = "$peerId:$cancelReqId"
            activeRequestJobs.remove(jobKey)?.cancel()
            updateTelemetry()
            return
        }

        val rangeReq = P2pProtocol.decodeRangeRequest(jsonText) ?: return
        startRangeTransfer(peerId, rangeReq, dataChannel)
    }

    private fun startRangeTransfer(
        peerId: String,
        request: P2pProtocol.RangeRequest,
        dataChannel: DataChannel
    ) {
        val uri = activeUri
        if (uri == null) {
            sendErrorPacket(dataChannel, request.reqId, request.start)
            return
        }

        val jobKey = "$peerId:${request.reqId}"
        activeRequestJobs.remove(jobKey)?.cancel()

        val job = scope.launch {
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    val fd = pfd.fileDescriptor
                    val fileSize = pfd.statSize.takeIf { it > 0L }
                        ?: activeMeta?.fileSize?.takeIf { it > 0L }
                        ?: Long.MAX_VALUE

                    if (request.start >= fileSize) {
                        sendEofPacket(dataChannel, request.reqId, request.start)
                        return@launch
                    }

                    // Seek directly to exact byte offset in kernel without buffering file in RAM
                    Os.lseek(fd, request.start, OsConstants.SEEK_SET)

                    val chunkBuf = ByteArray(P2pProtocol.CHUNK_SIZE_BYTES)
                    var currentOffset = request.start
                    var remaining = minOf(request.length, fileSize - request.start)

                    while (isActive && remaining > 0L && dataChannel.state() == DataChannel.State.OPEN) {
                        // Backpressure: if bufferedAmount > 2 MB, suspend until it drops below 512 KB
                        if (dataChannel.bufferedAmount() > P2pProtocol.BACKPRESSURE_HIGH_WATER_BYTES) {
                            backpressurePauseCounter.incrementAndGet()
                            while (isActive &&
                                dataChannel.state() == DataChannel.State.OPEN &&
                                dataChannel.bufferedAmount() > P2pProtocol.BACKPRESSURE_LOW_WATER_BYTES
                            ) {
                                delay(P2pProtocol.BACKPRESSURE_DELAY_MS)
                            }
                            if (!isActive || dataChannel.state() != DataChannel.State.OPEN) break
                        }

                        val toRead = minOf(chunkBuf.size.toLong(), remaining).toInt()
                        val bytesRead = Os.read(fd, chunkBuf, 0, toRead)
                        if (bytesRead <= 0) break

                        val encoded = P2pProtocol.encodeFileChunk(
                            packetType = P2pProtocol.FILE_PACKET_DATA,
                            reqId = request.reqId,
                            offset = currentOffset,
                            payload = chunkBuf,
                            payloadLength = bytesRead
                        )

                        val sent = dataChannel.send(DataChannel.Buffer(encoded, true))
                        if (!sent) {
                            // Channel closed or buffer full; yield briefly and recheck
                            delay(P2pProtocol.BACKPRESSURE_DELAY_MS)
                            if (dataChannel.state() != DataChannel.State.OPEN) break
                        }

                        currentOffset += bytesRead
                        remaining -= bytesRead
                        bytesSentCounter.addAndGet(bytesRead.toLong())
                        updateTelemetry()
                    }

                    if (isActive && dataChannel.state() == DataChannel.State.OPEN) {
                        sendEofPacket(dataChannel, request.reqId, currentOffset)
                    }
                } ?: run {
                    sendErrorPacket(dataChannel, request.reqId, request.start)
                }
            } catch (_: Exception) {
                if (dataChannel.state() == DataChannel.State.OPEN) {
                    sendErrorPacket(dataChannel, request.reqId, request.start)
                }
            } finally {
                activeRequestJobs.remove(jobKey)
                updateTelemetry()
            }
        }

        activeRequestJobs[jobKey] = job
        updateTelemetry()
    }

    private fun sendEofPacket(dataChannel: DataChannel, reqId: String, finalOffset: Long) {
        val eof = P2pProtocol.encodeFileChunk(
            packetType = P2pProtocol.FILE_PACKET_EOF,
            reqId = reqId,
            offset = finalOffset,
            payload = ByteArray(0),
            payloadLength = 0
        )
        runCatching { dataChannel.send(DataChannel.Buffer(eof, true)) }
    }

    private fun sendErrorPacket(dataChannel: DataChannel, reqId: String, offset: Long) {
        val err = P2pProtocol.encodeFileChunk(
            packetType = P2pProtocol.FILE_PACKET_ERROR,
            reqId = reqId,
            offset = offset,
            payload = ByteArray(0),
            payloadLength = 0
        )
        runCatching { dataChannel.send(DataChannel.Buffer(err, true)) }
    }

    fun cancelTransfersForPeer(peerId: String) {
        val prefix = "$peerId:"
        activeRequestJobs.keys.filter { it.startsWith(prefix) }.forEach { key ->
            activeRequestJobs.remove(key)?.cancel()
        }
        updateTelemetry()
    }

    fun cancelAllTransfers() {
        activeRequestJobs.values.forEach { it.cancel() }
        activeRequestJobs.clear()
        updateTelemetry()
    }

    private fun updateTelemetry() {
        val meta = activeMeta
        _telemetry.value = FileStreamerTelemetry(
            isServingUri = activeUri != null,
            fileName = meta?.fileName.orEmpty(),
            fileSizeBytes = meta?.fileSize ?: 0L,
            activeTransfers = activeRequestJobs.size,
            totalBytesSent = bytesSentCounter.get(),
            backpressurePauses = backpressurePauseCounter.get().toInt()
        )
    }
}
