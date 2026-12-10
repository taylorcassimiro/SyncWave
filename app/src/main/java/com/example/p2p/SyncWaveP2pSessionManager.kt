package com.example.p2p

import android.content.Context
import android.net.Uri
import com.example.audio.PttAudioTrackPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

data class P2pSessionSnapshot(
    val isActive: Boolean = false,
    val isHost: Boolean = false,
    val roomCode: String = "",
    val signalingState: SignalingConnectionState = SignalingConnectionState.DISCONNECTED,
    val connectedPeersCount: Int = 0,
    val isFileChannelOpen: Boolean = false,
    val isVoiceChannelOpen: Boolean = false,
    val fileStreamerTelemetry: FileStreamerTelemetry = FileStreamerTelemetry(),
    val proxyState: WebRtcProxyState = WebRtcProxyState()
)

sealed class P2pInboundEvent {
    data class RemoteCommand(val fromPeerId: String, val command: P2pProtocol.SyncCommand) : P2pInboundEvent()
    data class RemoteLocalFileReady(val meta: P2pProtocol.FileMeta, val localProxyUrl: String) : P2pInboundEvent()
    data class PeerConnected(val peerId: String, val peerName: String) : P2pInboundEvent()
    data class PeerDisconnected(val peerId: String) : P2pInboundEvent()
    data class RemoteVoiceActivity(val senderId: String, val senderName: String) : P2pInboundEvent()
}

/**
 * Coordinates WebRTC PeerConnections, dual DataChannels, SignalingTransport,
 * WebRtcFileStreamer (Host), WebRtcProxyServer (Guest), and PttAudioTrackPlayer (USAGE_MEDIA).
 *
 * Dual DataChannel architecture:
 *  - "syncwave-file": ordered = true -> On-demand 16 KB binary file chunks & RANGE_REQ
 *  - "syncwave-voice-sync": ordered = false, maxRetransmits = 0 -> Low-latency PTT PCM/Opus & room sync JSON
 */
class SyncWaveP2pSessionManager(private val context: Context) {

    companion object {
        private val webrtcInitialized = AtomicBoolean(false)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fileStreamer = WebRtcFileStreamer(context)
    private val voiceAudioPlayer = PttAudioTrackPlayer()

    private val proxyServer = WebRtcProxyServer(
        sendRangeRequest = { reqId, start, length ->
            sendFileTextToHost(P2pProtocol.encodeRangeRequest(reqId, start, length))
        },
        sendRangeCancel = { reqId ->
            sendFileTextToHost(P2pProtocol.encodeRangeCancel(reqId))
        }
    )

    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var signalingTransport: SignalingTransport? = null
    private var signalingCollectJob: Job? = null
    private var signalingStateJob: Job? = null

    private val peers = ConcurrentHashMap<String, PeerLink>()

    @Volatile
    private var activeRoomCode: String = ""

    @Volatile
    private var localPeerId: String = ""

    @Volatile
    private var localPeerName: String = ""

    @Volatile
    private var isLocalHost: Boolean = false

    private val _snapshot = MutableStateFlow(P2pSessionSnapshot())
    val snapshot: StateFlow<P2pSessionSnapshot> = _snapshot.asStateFlow()

    private val _events = MutableSharedFlow<P2pInboundEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<P2pInboundEvent> = _events.asSharedFlow()

    private class PeerLink(
        val peerId: String,
        val peerName: String,
        val connection: PeerConnection,
        @Volatile var fileChannel: DataChannel? = null,
        @Volatile var voiceSyncChannel: DataChannel? = null
    )

    init {
        scope.launch {
            fileStreamer.telemetry.collect { ft ->
                _snapshot.value = _snapshot.value.copy(fileStreamerTelemetry = ft)
            }
        }
        scope.launch {
            proxyServer.state.collect { ps ->
                _snapshot.value = _snapshot.value.copy(proxyState = ps)
            }
        }
    }

    fun startSession(
        roomCode: String,
        userId: String,
        userName: String,
        isHost: Boolean,
        transport: SignalingTransport
    ) {
        stopSession()

        ensureWebRtcInitialized()
        voiceAudioPlayer.start()

        activeRoomCode = roomCode
        localPeerId = userId
        localPeerName = userName
        isLocalHost = isHost
        signalingTransport = transport

        signalingStateJob = scope.launch {
            transport.connectionState.collect { state ->
                _snapshot.value = _snapshot.value.copy(signalingState = state)
            }
        }

        signalingCollectJob = scope.launch {
            transport.incomingMessages.collect { message ->
                handleSignalingMessage(message)
            }
        }

        transport.connect(roomCode = roomCode, localPeerId = userId)

        // Announce presence so Host initiates WebRTC offers to newly joined Guests
        transport.send(
            SignalingMessage(
                type = "JOIN",
                roomCode = roomCode,
                fromPeerId = userId,
                fromPeerName = userName
            )
        )

        refreshSnapshot()
    }

    fun stopSession() {
        if (activeRoomCode.isNotBlank() && localPeerId.isNotBlank()) {
            signalingTransport?.send(
                SignalingMessage(
                    type = "LEAVE",
                    roomCode = activeRoomCode,
                    fromPeerId = localPeerId,
                    fromPeerName = localPeerName
                )
            )
        }

        signalingCollectJob?.cancel()
        signalingCollectJob = null
        signalingStateJob?.cancel()
        signalingStateJob = null

        signalingTransport?.disconnect()
        signalingTransport = null

        peers.keys.toList().forEach { peerId -> closePeer(peerId) }
        peers.clear()

        fileStreamer.clearLocalFile()
        proxyServer.stop()
        voiceAudioPlayer.stop()

        activeRoomCode = ""
        localPeerId = ""
        isLocalHost = false
        _snapshot.value = P2pSessionSnapshot()
    }

    fun publishLocalFileForP2p(
        uri: Uri,
        fileName: String,
        mimeType: String,
        fileSize: Long,
        addedByName: String
    ) {
        fileStreamer.setLocalFile(
            uri = uri,
            fileName = fileName,
            mimeType = mimeType,
            fileSize = fileSize,
            addedByName = addedByName
        )

        // Push FILE_META on ordered file DataChannel to every connected peer
        peers.values.forEach { link ->
            link.fileChannel?.let { dc -> fileStreamer.sendFileMeta(dc) }
        }

        // Notify room via sync channel
        broadcastSyncCommand(
            P2pProtocol.SyncCommand.ChangeMedia(
                url = "",
                title = fileName,
                mimeType = mimeType,
                fileSize = fileSize,
                isP2pLocal = true,
                addedByName = addedByName,
                senderId = localPeerId
            )
        )
    }

    fun broadcastSyncCommand(command: P2pProtocol.SyncCommand) {
        val json = P2pProtocol.encodeSyncCommand(command)
        val bytes = json.toByteArray(Charsets.UTF_8)
        peers.values.forEach { link ->
            val dc = link.voiceSyncChannel ?: return@forEach
            if (dc.state() == DataChannel.State.OPEN) {
                runCatching {
                    dc.send(DataChannel.Buffer(ByteBuffer.wrap(bytes), false))
                }
            }
        }
    }

    fun broadcastPttVoicePacket(pcmBytes: ByteArray) {
        if (pcmBytes.isEmpty() || peers.isEmpty()) return
        val encoded = P2pProtocol.encodeVoiceFrame(
            senderId = localPeerId,
            senderName = localPeerName,
            pcmBytes = pcmBytes
        )
        peers.values.forEach { link ->
            val dc = link.voiceSyncChannel ?: return@forEach
            if (dc.state() == DataChannel.State.OPEN) {
                runCatching {
                    dc.send(DataChannel.Buffer(encoded.duplicate(), true))
                }
            }
        }
    }

    fun disconnectPeer(peerId: String) {
        closePeer(peerId)
        refreshSnapshot()
    }

    private fun handleSignalingMessage(message: SignalingMessage) {
        when (message.type) {
            "JOIN" -> {
                // Host initiates offers to every guest that joins the room
                if (isLocalHost) {
                    initiateOfferToGuest(
                        guestPeerId = message.fromPeerId,
                        guestName = message.fromPeerName
                    )
                }
            }

            "OFFER" -> {
                val sdp = message.sdp ?: return
                handleIncomingOffer(
                    hostPeerId = message.fromPeerId,
                    hostName = message.fromPeerName,
                    sdpText = sdp
                )
            }

            "ANSWER" -> {
                val sdp = message.sdp ?: return
                val link = peers[message.fromPeerId] ?: return
                link.connection.setRemoteDescription(
                    SimpleSdpObserver(),
                    SessionDescription(SessionDescription.Type.ANSWER, sdp)
                )
            }

            "ICE" -> {
                val candidate = message.iceCandidate ?: return
                val sdpMid = message.iceSdpMid ?: return
                val sdpMLineIndex = message.iceSdpMLineIndex ?: return
                val link = peers[message.fromPeerId] ?: return
                link.connection.addIceCandidate(IceCandidate(sdpMid, sdpMLineIndex, candidate))
            }

            "LEAVE" -> {
                closePeer(message.fromPeerId)
                _events.tryEmit(P2pInboundEvent.PeerDisconnected(message.fromPeerId))
                refreshSnapshot()
            }
        }
    }

    private fun initiateOfferToGuest(guestPeerId: String, guestName: String) {
        val factory = peerConnectionFactory ?: return
        closePeer(guestPeerId)

        val pc = createPeerConnection(factory, guestPeerId, guestName) ?: return
        val link = PeerLink(peerId = guestPeerId, peerName = guestName, connection = pc)
        peers[guestPeerId] = link

        // 1) Ordered DataChannel for on-demand 16 KB binary file chunks
        val fileInit = DataChannel.Init().apply {
            ordered = true
        }
        val fileDc = pc.createDataChannel(P2pProtocol.FILE_CHANNEL_LABEL, fileInit)
        link.fileChannel = fileDc
        attachFileChannelObserver(link, fileDc)

        // 2) Unordered DataChannel (maxRetransmits = 0) for low-latency PTT audio & sync JSON
        val voiceInit = DataChannel.Init().apply {
            ordered = false
            maxRetransmits = 0
        }
        val voiceDc = pc.createDataChannel(P2pProtocol.VOICE_SYNC_CHANNEL_LABEL, voiceInit)
        link.voiceSyncChannel = voiceDc
        attachVoiceSyncChannelObserver(link, voiceDc)

        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) return
                pc.setLocalDescription(SimpleSdpObserver(), desc)
                signalingTransport?.send(
                    SignalingMessage(
                        type = "OFFER",
                        roomCode = activeRoomCode,
                        fromPeerId = localPeerId,
                        fromPeerName = localPeerName,
                        toPeerId = guestPeerId,
                        sdp = desc.description
                    )
                )
            }
        }, MediaConstraints())

        refreshSnapshot()
    }

    private fun handleIncomingOffer(hostPeerId: String, hostName: String, sdpText: String) {
        val factory = peerConnectionFactory ?: return
        closePeer(hostPeerId)

        val pc = createPeerConnection(factory, hostPeerId, hostName) ?: return
        val link = PeerLink(peerId = hostPeerId, peerName = hostName, connection = pc)
        peers[hostPeerId] = link

        pc.setRemoteDescription(
            object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    pc.createAnswer(object : SimpleSdpObserver() {
                        override fun onCreateSuccess(answerDesc: SessionDescription?) {
                            if (answerDesc == null) return
                            pc.setLocalDescription(SimpleSdpObserver(), answerDesc)
                            signalingTransport?.send(
                                SignalingMessage(
                                    type = "ANSWER",
                                    roomCode = activeRoomCode,
                                    fromPeerId = localPeerId,
                                    fromPeerName = localPeerName,
                                    toPeerId = hostPeerId,
                                    sdp = answerDesc.description
                                )
                            )
                        }
                    }, MediaConstraints())
                }
            },
            SessionDescription(SessionDescription.Type.OFFER, sdpText)
        )

        refreshSnapshot()
    }

    private fun createPeerConnection(
        factory: PeerConnectionFactory,
        remotePeerId: String,
        remotePeerName: String
    ): PeerConnection? {
        val rtcConfig = PeerConnection.RTCConfiguration(AppNetworkConfig.buildIceServers()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        return factory.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(newState: PeerConnection.SignalingState?) = Unit

            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                when (newState) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> {
                        _events.tryEmit(P2pInboundEvent.PeerConnected(remotePeerId, remotePeerName))
                    }

                    PeerConnection.IceConnectionState.DISCONNECTED,
                    PeerConnection.IceConnectionState.FAILED,
                    PeerConnection.IceConnectionState.CLOSED -> {
                        fileStreamer.cancelTransfersForPeer(remotePeerId)
                        _events.tryEmit(P2pInboundEvent.PeerDisconnected(remotePeerId))
                    }

                    else -> Unit
                }
                refreshSnapshot()
            }

            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) = Unit

            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null) return
                signalingTransport?.send(
                    SignalingMessage(
                        type = "ICE",
                        roomCode = activeRoomCode,
                        fromPeerId = localPeerId,
                        fromPeerName = localPeerName,
                        toPeerId = remotePeerId,
                        iceCandidate = candidate.sdp,
                        iceSdpMid = candidate.sdpMid,
                        iceSdpMLineIndex = candidate.sdpMLineIndex
                    )
                )
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: MediaStream?) = Unit
            override fun onRemoveStream(stream: MediaStream?) = Unit
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) = Unit

            override fun onDataChannel(dataChannel: DataChannel?) {
                if (dataChannel == null) return
                val link = peers[remotePeerId] ?: return
                when (dataChannel.label()) {
                    P2pProtocol.FILE_CHANNEL_LABEL -> {
                        link.fileChannel = dataChannel
                        attachFileChannelObserver(link, dataChannel)
                    }

                    P2pProtocol.VOICE_SYNC_CHANNEL_LABEL -> {
                        link.voiceSyncChannel = dataChannel
                        attachVoiceSyncChannelObserver(link, dataChannel)
                    }
                }
                refreshSnapshot()
            }
        })
    }

    private fun attachFileChannelObserver(link: PeerLink, channel: DataChannel) {
        channel.registerObserver(object : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) = Unit

            override fun onStateChange() {
                if (channel.state() == DataChannel.State.OPEN && isLocalHost) {
                    // Immediately share current local file metadata to the connected guest
                    fileStreamer.sendFileMeta(channel)
                }
                refreshSnapshot()
            }

            override fun onMessage(buffer: DataChannel.Buffer) {
                if (buffer.binary) {
                    // Guest receives 16 KB binary file chunks and pipes directly to local HTTP proxy
                    val packet = P2pProtocol.decodeFileChunk(buffer.data) ?: return
                    proxyServer.onBinaryChunkReceived(packet)
                } else {
                    val bytes = ByteArray(buffer.data.remaining())
                    buffer.data.get(bytes)
                    val text = String(bytes, Charsets.UTF_8)

                    if (isLocalHost) {
                        // Host handles RANGE_REQ & RANGE_CANCEL with Os.lseek + 16 KB chunks
                        fileStreamer.handleIncomingTextMessage(link.peerId, text, channel)
                    } else {
                        // Guest handles FILE_META and spins up 127.0.0.1 HTTP 206 proxy immediately
                        P2pProtocol.decodeFileMeta(text)?.let { meta ->
                            val proxyUrl = proxyServer.configureMedia(meta)
                            _events.tryEmit(P2pInboundEvent.RemoteLocalFileReady(meta, proxyUrl))
                        }
                    }
                }
            }
        })
    }

    private fun attachVoiceSyncChannelObserver(link: PeerLink, channel: DataChannel) {
        channel.registerObserver(object : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) = Unit

            override fun onStateChange() {
                if (channel.state() == DataChannel.State.OPEN) {
                    val hello = P2pProtocol.encodeSyncCommand(
                        P2pProtocol.SyncCommand.PeerHello(
                            userId = localPeerId,
                            userName = localPeerName,
                            isHost = isLocalHost
                        )
                    )
                    runCatching {
                        channel.send(
                            DataChannel.Buffer(ByteBuffer.wrap(hello.toByteArray(Charsets.UTF_8)), false)
                        )
                    }
                }
                refreshSnapshot()
            }

            override fun onMessage(buffer: DataChannel.Buffer) {
                if (buffer.binary) {
                    // Play incoming PTT voice packet via AudioTrack (USAGE_MEDIA) without breaking A2DP
                    val frame = P2pProtocol.decodeVoiceFrame(buffer.data) ?: return
                    voiceAudioPlayer.enqueuePcmAudio(frame.pcmBytes)
                    _events.tryEmit(P2pInboundEvent.RemoteVoiceActivity(frame.senderId, frame.senderName))

                    // Host relays PTT audio to all other connected guests in multi-guest rooms
                    if (isLocalHost && peers.size > 1) {
                        val relayBuf = P2pProtocol.encodeVoiceFrame(
                            frame.senderId,
                            frame.senderName,
                            frame.pcmBytes
                        )
                        peers.values.forEach { other ->
                            if (other.peerId != link.peerId) {
                                other.voiceSyncChannel?.takeIf { it.state() == DataChannel.State.OPEN }
                                    ?.send(DataChannel.Buffer(relayBuf.duplicate(), true))
                            }
                        }
                    }
                } else {
                    val bytes = ByteArray(buffer.data.remaining())
                    buffer.data.get(bytes)
                    val text = String(bytes, Charsets.UTF_8)
                    val command = P2pProtocol.decodeSyncCommand(text) ?: return
                    _events.tryEmit(P2pInboundEvent.RemoteCommand(link.peerId, command))
                }
            }
        })
    }

    private fun sendFileTextToHost(jsonText: String): Boolean {
        val openChannel = peers.values
            .mapNotNull { it.fileChannel }
            .firstOrNull { it.state() == DataChannel.State.OPEN }
            ?: return false
        val buffer = DataChannel.Buffer(ByteBuffer.wrap(jsonText.toByteArray(Charsets.UTF_8)), false)
        return runCatching { openChannel.send(buffer) }.getOrDefault(false)
    }

    private fun closePeer(peerId: String) {
        fileStreamer.cancelTransfersForPeer(peerId)
        val link = peers.remove(peerId) ?: return
        runCatching { link.fileChannel?.close() }
        runCatching { link.voiceSyncChannel?.close() }
        runCatching { link.connection.close() }
        runCatching { link.connection.dispose() }
    }

    private fun ensureWebRtcInitialized() {
        if (webrtcInitialized.compareAndSet(false, true)) {
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )
        }
        if (peerConnectionFactory == null) {
            peerConnectionFactory = PeerConnectionFactory.builder()
                .setOptions(PeerConnectionFactory.Options())
                .createPeerConnectionFactory()
        }
    }

    private fun refreshSnapshot() {
        val connectedPeers = peers.values.count { link ->
            val state = link.connection.iceConnectionState()
            state == PeerConnection.IceConnectionState.CONNECTED ||
                state == PeerConnection.IceConnectionState.COMPLETED
        }
        val fileOpen = peers.values.any { it.fileChannel?.state() == DataChannel.State.OPEN }
        val voiceOpen = peers.values.any { it.voiceSyncChannel?.state() == DataChannel.State.OPEN }

        _snapshot.value = _snapshot.value.copy(
            isActive = activeRoomCode.isNotBlank(),
            isHost = isLocalHost,
            roomCode = activeRoomCode,
            connectedPeersCount = connectedPeers,
            isFileChannelOpen = fileOpen,
            isVoiceChannelOpen = voiceOpen
        )
    }

    fun release() {
        stopSession()
        runCatching { peerConnectionFactory?.dispose() }
        peerConnectionFactory = null
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String?) = Unit
        override fun onSetFailure(error: String?) = Unit
    }
}
