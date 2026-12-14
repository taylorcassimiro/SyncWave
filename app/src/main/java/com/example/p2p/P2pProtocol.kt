package com.example.p2p

import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Binary and JSON wire protocol shared across both WebRTC DataChannels:
 * 1) Ordered channel ("syncwave-file"): RANGE_REQ, RANGE_CANCEL, FILE_META, and 16KB binary FILE_CHUNK frames.
 * 2) Unordered channel ("syncwave-voice-sync", maxRetransmits=0): Binary PTT PCM/Opus frames and room sync JSON commands.
 */
object P2pProtocol {

    const val FILE_CHANNEL_LABEL = "syncwave-file"
    const val VOICE_SYNC_CHANNEL_LABEL = "syncwave-voice-sync"

    const val CHUNK_SIZE_BYTES = 16_384 // 16 KB exact chunk size
    const val BACKPRESSURE_HIGH_WATER_BYTES = 2L * 1024L * 1024L // 2 MB
    const val BACKPRESSURE_LOW_WATER_BYTES = 512L * 1024L // 512 KB
    const val BACKPRESSURE_DELAY_MS = 15L

    private const val FILE_MAGIC: Byte = 0x53 // 'S'
    const val FILE_PACKET_DATA: Byte = 0x01
    const val FILE_PACKET_EOF: Byte = 0x02
    const val FILE_PACKET_ERROR: Byte = 0x03

    private const val VOICE_MAGIC: Byte = 0x56 // 'V'

    data class RangeRequest(
        val reqId: String,
        val start: Long,
        val length: Long
    )

    data class FileMeta(
        val fileName: String,
        val mimeType: String,
        val fileSize: Long,
        val addedByName: String
    )

    data class FileChunkPacket(
        val packetType: Byte,
        val reqId: String,
        val offset: Long,
        val payload: ByteArray
    )

    data class VoiceFramePacket(
        val senderId: String,
        val senderName: String,
        val pcmBytes: ByteArray
    )

    sealed class SyncCommand {
        data class Play(val positionMs: Long, val timestampMs: Long, val senderId: String) : SyncCommand()
        data class Pause(val positionMs: Long, val timestampMs: Long, val senderId: String) : SyncCommand()
        data class Seek(val positionMs: Long, val timestampMs: Long, val senderId: String) : SyncCommand()
        data class ChangeMedia(
            val url: String,
            val title: String,
            val mimeType: String,
            val fileSize: Long,
            val isP2pLocal: Boolean,
            val addedByName: String,
            val senderId: String,
            val headers: Map<String, String> = emptyMap()
        ) : SyncCommand()

        data class BanUser(val targetUserId: String, val targetName: String, val senderId: String) : SyncCommand()
        data class GuestControlPolicy(val allowed: Boolean, val senderId: String) : SyncCommand()
        data class PttState(
            val senderId: String,
            val senderName: String,
            val isSpeaking: Boolean,
            val voiceLevel: Float
        ) : SyncCommand()

        data class PeerHello(
            val userId: String,
            val userName: String,
            val isHost: Boolean
        ) : SyncCommand()
    }

    // ---- File Channel JSON Messages ----

    fun encodeRangeRequest(reqId: String, start: Long, length: Long): String {
        return JSONObject()
            .put("type", "RANGE_REQ")
            .put("reqId", reqId)
            .put("start", start)
            .put("length", length)
            .toString()
    }

    fun encodeRangeCancel(reqId: String): String {
        return JSONObject()
            .put("type", "RANGE_CANCEL")
            .put("reqId", reqId)
            .toString()
    }

    fun encodeFileMeta(meta: FileMeta): String {
        return JSONObject()
            .put("type", "FILE_META")
            .put("fileName", meta.fileName)
            .put("mimeType", meta.mimeType)
            .put("fileSize", meta.fileSize)
            .put("addedByName", meta.addedByName)
            .toString()
    }

    fun decodeRangeRequest(jsonText: String): RangeRequest? {
        return runCatching {
            val obj = JSONObject(jsonText)
            if (obj.optString("type") != "RANGE_REQ") return null
            val reqId = obj.getString("reqId")
            val start = obj.getLong("start").coerceAtLeast(0L)
            val length = obj.getLong("length").coerceAtLeast(1L)
            RangeRequest(reqId = reqId, start = start, length = length)
        }.getOrNull()
    }

    fun decodeRangeCancel(jsonText: String): String? {
        return runCatching {
            val obj = JSONObject(jsonText)
            if (obj.optString("type") != "RANGE_CANCEL") return null
            obj.getString("reqId")
        }.getOrNull()
    }

    fun decodeFileMeta(jsonText: String): FileMeta? {
        return runCatching {
            val obj = JSONObject(jsonText)
            if (obj.optString("type") != "FILE_META") return null
            FileMeta(
                fileName = obj.optString("fileName", "Mídia P2P"),
                mimeType = obj.optString("mimeType", "video/mp4"),
                fileSize = obj.optLong("fileSize", -1L),
                addedByName = obj.optString("addedByName", "Anfitrião")
            )
        }.getOrNull()
    }

    // ---- File Channel Binary Chunk Framing ----
    // Layout: [1B magic 'S'][1B packetType][2B reqIdLen][N B reqId][8B offset][4B payloadLen][payload]

    fun encodeFileChunk(
        packetType: Byte,
        reqId: String,
        offset: Long,
        payload: ByteArray,
        payloadLength: Int = payload.size
    ): ByteBuffer {
        val reqIdBytes = reqId.toByteArray(Charsets.UTF_8)
        val totalLen = 1 + 1 + 2 + reqIdBytes.size + 8 + 4 + payloadLength
        val buffer = ByteBuffer.allocate(totalLen).order(ByteOrder.BIG_ENDIAN)
        buffer.put(FILE_MAGIC)
        buffer.put(packetType)
        buffer.putShort(reqIdBytes.size.toShort())
        buffer.put(reqIdBytes)
        buffer.putLong(offset)
        buffer.putInt(payloadLength)
        if (payloadLength > 0) {
            buffer.put(payload, 0, payloadLength)
        }
        buffer.flip()
        return buffer
    }

    fun decodeFileChunk(buffer: ByteBuffer): FileChunkPacket? {
        return runCatching {
            val dup = buffer.duplicate().order(ByteOrder.BIG_ENDIAN)
            if (dup.remaining() < 16) return null
            val magic = dup.get()
            if (magic != FILE_MAGIC) return null
            val packetType = dup.get()
            val reqIdLen = dup.short.toInt() and 0xFFFF
            if (dup.remaining() < reqIdLen + 12) return null
            val reqIdBytes = ByteArray(reqIdLen)
            dup.get(reqIdBytes)
            val offset = dup.long
            val payloadLen = dup.int
            if (payloadLen < 0 || dup.remaining() < payloadLen) return null
            val payload = ByteArray(payloadLen)
            if (payloadLen > 0) {
                dup.get(payload)
            }
            FileChunkPacket(
                packetType = packetType,
                reqId = String(reqIdBytes, Charsets.UTF_8),
                offset = offset,
                payload = payload
            )
        }.getOrNull()
    }

    // ---- Voice + Sync Channel Binary PTT Framing ----
    // Layout: [1B magic 'V'][1B senderIdLen][senderId][1B senderNameLen][senderName][pcmBytes]

    fun encodeVoiceFrame(senderId: String, senderName: String, pcmBytes: ByteArray): ByteBuffer {
        val idBytes = senderId.toByteArray(Charsets.UTF_8).take(120).toByteArray()
        val nameBytes = senderName.toByteArray(Charsets.UTF_8).take(120).toByteArray()
        val totalLen = 1 + 1 + idBytes.size + 1 + nameBytes.size + pcmBytes.size
        val buffer = ByteBuffer.allocate(totalLen)
        buffer.put(VOICE_MAGIC)
        buffer.put(idBytes.size.toByte())
        buffer.put(idBytes)
        buffer.put(nameBytes.size.toByte())
        buffer.put(nameBytes)
        buffer.put(pcmBytes)
        buffer.flip()
        return buffer
    }

    fun decodeVoiceFrame(buffer: ByteBuffer): VoiceFramePacket? {
        return runCatching {
            val dup = buffer.duplicate()
            if (dup.remaining() < 4) return null
            if (dup.get() != VOICE_MAGIC) return null
            val idLen = dup.get().toInt() and 0xFF
            if (dup.remaining() < idLen + 1) return null
            val idBytes = ByteArray(idLen)
            dup.get(idBytes)
            val nameLen = dup.get().toInt() and 0xFF
            if (dup.remaining() < nameLen) return null
            val nameBytes = ByteArray(nameLen)
            dup.get(nameBytes)
            val pcm = ByteArray(dup.remaining())
            dup.get(pcm)
            VoiceFramePacket(
                senderId = String(idBytes, Charsets.UTF_8),
                senderName = String(nameBytes, Charsets.UTF_8),
                pcmBytes = pcm
            )
        }.getOrNull()
    }

    // ---- Voice + Sync Channel Room Commands JSON ----

    fun encodeSyncCommand(command: SyncCommand): String {
        val obj = JSONObject()
        when (command) {
            is SyncCommand.Play -> obj
                .put("type", "PLAY")
                .put("positionMs", command.positionMs)
                .put("timestamp", command.timestampMs)
                .put("senderId", command.senderId)

            is SyncCommand.Pause -> obj
                .put("type", "PAUSE")
                .put("positionMs", command.positionMs)
                .put("timestamp", command.timestampMs)
                .put("senderId", command.senderId)

            is SyncCommand.Seek -> obj
                .put("type", "SEEK")
                .put("positionMs", command.positionMs)
                .put("timestamp", command.timestampMs)
                .put("senderId", command.senderId)

            is SyncCommand.ChangeMedia -> {
                obj
                    .put("type", "CHANGE_MEDIA")
                    .put("url", command.url)
                    .put("title", command.title)
                    .put("mimeType", command.mimeType)
                    .put("fileSize", command.fileSize)
                    .put("isP2pLocal", command.isP2pLocal)
                    .put("addedByName", command.addedByName)
                    .put("senderId", command.senderId)
                if (command.headers.isNotEmpty()) {
                    val headersObj = JSONObject()
                    command.headers.forEach { (k, v) -> headersObj.put(k, v) }
                    obj.put("headers", headersObj)
                }
            }

            is SyncCommand.BanUser -> obj
                .put("type", "BAN_USER")
                .put("targetUserId", command.targetUserId)
                .put("targetName", command.targetName)
                .put("senderId", command.senderId)

            is SyncCommand.GuestControlPolicy -> obj
                .put("type", "GUEST_CONTROL_POLICY")
                .put("allowed", command.allowed)
                .put("senderId", command.senderId)

            is SyncCommand.PttState -> obj
                .put("type", "PTT_STATE")
                .put("senderId", command.senderId)
                .put("senderName", command.senderName)
                .put("isSpeaking", command.isSpeaking)
                .put("voiceLevel", command.voiceLevel.toDouble())

            is SyncCommand.PeerHello -> obj
                .put("type", "PEER_HELLO")
                .put("userId", command.userId)
                .put("userName", command.userName)
                .put("isHost", command.isHost)
        }
        return obj.toString()
    }

    fun decodeSyncCommand(jsonText: String): SyncCommand? {
        return runCatching {
            val obj = JSONObject(jsonText)
            when (obj.optString("type")) {
                "PLAY" -> SyncCommand.Play(
                    positionMs = obj.optLong("positionMs", 0L),
                    timestampMs = obj.optLong("timestamp", System.currentTimeMillis()),
                    senderId = obj.optString("senderId")
                )

                "PAUSE" -> SyncCommand.Pause(
                    positionMs = obj.optLong("positionMs", 0L),
                    timestampMs = obj.optLong("timestamp", System.currentTimeMillis()),
                    senderId = obj.optString("senderId")
                )

                "SEEK" -> SyncCommand.Seek(
                    positionMs = obj.optLong("positionMs", 0L),
                    timestampMs = obj.optLong("timestamp", System.currentTimeMillis()),
                    senderId = obj.optString("senderId")
                )

                "CHANGE_MEDIA" -> {
                    val headersMap = mutableMapOf<String, String>()
                    val headersObj = obj.optJSONObject("headers")
                    if (headersObj != null) {
                        val keys = headersObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = headersObj.optString(k)
                            if (v.isNotBlank()) headersMap[k] = v
                        }
                    }
                    SyncCommand.ChangeMedia(
                        url = obj.optString("url"),
                        title = obj.optString("title", "Mídia Sincronizada"),
                        mimeType = obj.optString("mimeType", "video/mp4"),
                        fileSize = obj.optLong("fileSize", -1L),
                        isP2pLocal = obj.optBoolean("isP2pLocal", false),
                        addedByName = obj.optString("addedByName", "Participante"),
                        senderId = obj.optString("senderId"),
                        headers = headersMap
                    )
                }

                "BAN_USER" -> SyncCommand.BanUser(
                    targetUserId = obj.getString("targetUserId"),
                    targetName = obj.optString("targetName", "Convidado"),
                    senderId = obj.optString("senderId")
                )

                "GUEST_CONTROL_POLICY" -> SyncCommand.GuestControlPolicy(
                    allowed = obj.optBoolean("allowed", false),
                    senderId = obj.optString("senderId")
                )

                "PTT_STATE" -> SyncCommand.PttState(
                    senderId = obj.getString("senderId"),
                    senderName = obj.optString("senderName", "Participante"),
                    isSpeaking = obj.optBoolean("isSpeaking", false),
                    voiceLevel = obj.optDouble("voiceLevel", 0.0).toFloat()
                )

                "PEER_HELLO" -> SyncCommand.PeerHello(
                    userId = obj.getString("userId"),
                    userName = obj.optString("userName", "Participante"),
                    isHost = obj.optBoolean("isHost", false)
                )

                else -> null
            }
        }.getOrNull()
    }
}
