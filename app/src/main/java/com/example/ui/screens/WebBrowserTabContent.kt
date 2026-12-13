package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.DetectedWebStream
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald
import java.util.Locale

private val DIRECT_MEDIA_EXTENSIONS = listOf(
    ".m3u8", ".mpd", ".mp4", ".m4v", ".mkv", ".webm", ".mp3", ".m4a", ".aac", ".ogg", ".flac"
)

private val IGNORED_WEB_ASSET_EXTENSIONS = listOf(
    ".html", ".htm", ".xhtml", ".php", ".asp", ".aspx", ".jsp",
    ".js", ".mjs", ".css", ".map", ".json", ".xml",
    ".png", ".jpg", ".jpeg", ".gif", ".webp", ".svg", ".ico", ".bmp",
    ".woff", ".woff2", ".ttf", ".otf", ".eot",
    ".ts", ".m4s", ".cmfv", ".cmfa", ".vtt", ".srt"
)

private val STREAM_URL_HINTS = listOf(
    "m3u8", "mpd", "master", "playlist", "manifest", "chunklist",
    "/hls/", "/dash/", "videoplayback", "/stream/", "mime=video", "mime=audio"
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebBrowserTabContent(
    initialUrl: String,
    detectedStreams: List<DetectedWebStream>,
    canControlMedia: Boolean,
    isHost: Boolean,
    onUrlChanged: (String) -> Unit,
    onStreamDetected: (url: String, headers: Map<String, String>) -> Unit,
    onSendStreamToRoom: (DetectedWebStream) -> Unit,
    onClearDetectedStreams: () -> Unit,
    modifier: Modifier = Modifier
) {
    var addressBarText by remember { mutableStateOf(initialUrl) }
    var pageProgress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val latestPageUrl = remember { java.util.concurrent.atomic.AtomicReference(initialUrl) }
    val cachedUserAgent = remember { java.util.concurrent.atomic.AtomicReference("") }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val currentOnStreamDetected by rememberUpdatedState(onStreamDetected)
    val currentOnUrlChanged by rememberUpdatedState(onUrlChanged)

    fun navigateToInput() {
        val raw = addressBarText.trim()
        if (raw.isBlank()) return
        val normalized = if (raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true)
        ) {
            raw
        } else {
            "https://$raw"
        }
        addressBarText = normalized
        webViewRef?.loadUrl(normalized)
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Host private browsing protection pill
        if (isHost) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SignalEmerald.copy(alpha = 0.12f))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "Navegação privada",
                    tint = SignalEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Navegador da sala • Apenas o vídeo enviado aparece para todos",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // URL & Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { webViewRef?.takeIf { it.canGoBack() }?.goBack() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar página"
                )
            }
            IconButton(
                onClick = { webViewRef?.takeIf { it.canGoForward() }?.goForward() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Avançar página"
                )
            }

            OutlinedTextField(
                value = addressBarText,
                onValueChange = { addressBarText = it },
                singleLine = true,
                placeholder = { Text("URL do site ou mídia...") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(onGo = { navigateToInput() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AcousticCyan,
                    unfocusedBorderColor = ObsidianOutline
                ),
                shape = RoundedCornerShape(12.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .testTag("browser_url_input")
            )

            IconButton(
                onClick = { navigateToInput() },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("browser_go_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Ir para URL",
                    tint = AcousticCyan
                )
            }

            IconButton(
                onClick = { webViewRef?.reload() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Recarregar página"
                )
            }
        }

        if (pageProgress in 1..99) {
            LinearProgressIndicator(
                progress = { pageProgress / 100f },
                color = AcousticCyan,
                trackColor = ObsidianSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Detected Media Streams Banner (Auto-sniffed via shouldInterceptRequest)
        AnimatedVisibility(visible = detectedStreams.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurfaceVariant)
                    .border(0.5.dp, AcousticCyan.copy(alpha = 0.45f))
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cast,
                            contentDescription = "Streams detectados",
                            tint = AcousticCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${detectedStreams.size} stream(s) de mídia detectado(s)",
                            style = MaterialTheme.typography.labelLarge,
                            color = AcousticCyan
                        )
                    }
                    TextButton(onClick = onClearDetectedStreams) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Limpar lista",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Limpar")
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(detectedStreams, key = { it.url }) { stream ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.border(
                                1.dp,
                                SignalEmerald.copy(alpha = 0.4f),
                                RoundedCornerShape(14.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AcousticCyan.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stream.extension,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AcousticCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Column(modifier = Modifier.width(145.dp)) {
                                    Text(
                                        text = stream.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stream.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = { onSendStreamToRoom(stream) },
                                    enabled = canControlMedia,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SignalEmerald,
                                        contentColor = ObsidianBackground
                                    ),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("send_detected_stream_button")
                                ) {
                                    Text("Enviar", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Embedded WebView with Media Stream Sniffer & Header/Cookie Capture
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = true
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        loadWithOverviewMode = true
                        useWideViewPort = true
                    }
                    cachedUserAgent.set(settings.userAgentString.orEmpty())

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            pageProgress = newProgress
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            if (request != null) {
                                val reqUrl = request.url?.toString()
                                val reqHeaders = request.requestHeaders ?: emptyMap()
                                if (reqUrl != null && isMediaCandidateRequest(
                                        url = reqUrl,
                                        isForMainFrame = request.isForMainFrame,
                                        requestHeaders = reqHeaders
                                    )
                                ) {
                                    val capturedHeaders = buildCapturedHeaders(
                                        targetUrl = reqUrl,
                                        requestHeaders = reqHeaders,
                                        fallbackReferer = latestPageUrl.get(),
                                        fallbackUserAgent = cachedUserAgent.get()
                                    )
                                    mainHandler.post {
                                        currentOnStreamDetected(reqUrl, capturedHeaders)
                                    }
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onLoadResource(view: WebView?, url: String?) {
                            super.onLoadResource(view, url)
                            if (url != null && isMediaCandidateRequest(
                                    url = url,
                                    isForMainFrame = false,
                                    requestHeaders = emptyMap()
                                )
                            ) {
                                val capturedHeaders = buildCapturedHeaders(
                                    targetUrl = url,
                                    requestHeaders = emptyMap(),
                                    fallbackReferer = latestPageUrl.get(),
                                    fallbackUserAgent = cachedUserAgent.get()
                                )
                                mainHandler.post {
                                    currentOnStreamDetected(url, capturedHeaders)
                                }
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (!url.isNullOrBlank()) {
                                latestPageUrl.set(url)
                                addressBarText = url
                                currentOnUrlChanged(url)
                            }
                        }
                    }
                    loadUrl(initialUrl)
                    webViewRef = this
                }
            },
            onRelease = { view ->
                view.stopLoading()
                view.destroy()
                if (webViewRef === view) {
                    webViewRef = null
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

private fun isMediaCandidateRequest(
    url: String,
    isForMainFrame: Boolean,
    requestHeaders: Map<String, String>
): Boolean {
    if (!url.startsWith("http://", ignoreCase = true) &&
        !url.startsWith("https://", ignoreCase = true)
    ) {
        return false
    }

    val lower = url.lowercase(Locale.US)
    val pathOnly = lower.substringBefore('?').substringBefore('#')

    // Never pass HTML embed pages, iframes, scripts, stylesheets, images, or individual HLS segments
    if (IGNORED_WEB_ASSET_EXTENSIONS.any { pathOnly.endsWith(it) }) {
        return false
    }

    val acceptHeader = requestHeaders.entries
        .firstOrNull { it.key.equals("Accept", ignoreCase = true) }
        ?.value
        ?.lowercase(Locale.US)
        .orEmpty()

    val hasDirectMediaExtension = DIRECT_MEDIA_EXTENSIONS.any { pathOnly.endsWith(it) }

    // Ignore HTML document/iframe navigations unless pointing directly at a media file
    if ((isForMainFrame || acceptHeader.contains("text/html") || acceptHeader.contains("application/xhtml")) &&
        !hasDirectMediaExtension
    ) {
        return false
    }

    if (hasDirectMediaExtension) return true

    if (acceptHeader.contains("video/") ||
        acceptHeader.contains("audio/") ||
        acceptHeader.contains("mpegurl") ||
        acceptHeader.contains("dash+xml")
    ) {
        return true
    }

    return STREAM_URL_HINTS.any { lower.contains(it) }
}

private fun buildCapturedHeaders(
    targetUrl: String,
    requestHeaders: Map<String, String>,
    fallbackReferer: String?,
    fallbackUserAgent: String
): Map<String, String> {
    val result = linkedMapOf<String, String>()

    val ua = requestHeaders.entries
        .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
        ?.value
        ?.takeIf { it.isNotBlank() }
        ?: fallbackUserAgent.takeIf { it.isNotBlank() }
    if (ua != null) {
        result["User-Agent"] = ua
    }

    val referer = requestHeaders.entries
        .firstOrNull { it.key.equals("Referer", ignoreCase = true) }
        ?.value
        ?.takeIf { it.isNotBlank() }
        ?: fallbackReferer?.takeIf {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        }
    if (referer != null) {
        result["Referer"] = referer
    }

    val origin = requestHeaders.entries
        .firstOrNull { it.key.equals("Origin", ignoreCase = true) }
        ?.value
        ?.takeIf { it.isNotBlank() }
        ?: referer?.let { extractOrigin(it) }
    if (origin != null) {
        result["Origin"] = origin
    }

    val cookie = runCatching {
        CookieManager.getInstance().getCookie(targetUrl)
    }.getOrNull()?.takeIf { it.isNotBlank() }
    if (cookie != null) {
        result["Cookie"] = cookie
    }

    return result
}

private fun extractOrigin(url: String): String? {
    return runCatching {
        val parsed = Uri.parse(url)
        val scheme = parsed.scheme ?: return null
        val host = parsed.host ?: return null
        val port = parsed.port
        if (port > 0) "$scheme://$host:$port" else "$scheme://$host"
    }.getOrNull()
}
