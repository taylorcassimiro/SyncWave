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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaSyncCyan
import com.example.ui.theme.CinemaSyncCyanContainer
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.CinemaVioletContainer
import com.example.ui.theme.CinemaVioletSoft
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
        // Host private browsing protection pill in Supporting Violet
        if (isHost) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CinemaVioletContainer.copy(alpha = 0.85f))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "Navegação privada",
                    tint = CinemaViolet,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Sua navegação é privada • Só o vídeo que você enviar vai para a sala",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaVioletSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // URL & Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CinemaPlumSurface)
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
                    contentDescription = "Voltar página",
                    tint = CinemaTextPrimary
                )
            }
            IconButton(
                onClick = { webViewRef?.takeIf { it.canGoForward() }?.goForward() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Avançar página",
                    tint = CinemaTextPrimary
                )
            }

            OutlinedTextField(
                value = addressBarText,
                onValueChange = { addressBarText = it },
                singleLine = true,
                placeholder = { Text("Endereço do site ou mídia...") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(onGo = { navigateToInput() }),
                colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                shape = RoundedCornerShape(14.dp),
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
                    tint = CinemaCoral
                )
            }

            IconButton(
                onClick = { webViewRef?.reload() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Recarregar página",
                    tint = CinemaTextSecondary
                )
            }
        }

        if (pageProgress in 1..99) {
            LinearProgressIndicator(
                progress = { pageProgress / 100f },
                color = CinemaSyncCyan,
                trackColor = CinemaPlumSurface,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            HorizontalDivider(color = CinemaBorderMuted)
        }

        // Detected Media Streams Banner (Cyan strictly for syncable media ready to sync)
        AnimatedVisibility(visible = detectedStreams.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CinemaPlumSurfaceRaised)
                    .border(0.75.dp, CinemaSyncCyan.copy(alpha = 0.42f))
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
                            contentDescription = "Vídeos prontos para sincronizar",
                            tint = CinemaSyncCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (detectedStreams.size == 1) {
                                "1 vídeo pronto para sincronizar"
                            } else {
                                "${detectedStreams.size} vídeos prontos para sincronizar"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CinemaSyncCyan
                        )
                    }
                    TextButton(onClick = onClearDetectedStreams) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Limpar lista",
                            tint = CinemaTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Limpar", color = CinemaTextSecondary)
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(detectedStreams, key = { it.url }) { stream ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(CinemaPlumSurface)
                                .border(
                                    1.dp,
                                    CinemaSyncCyan.copy(alpha = 0.42f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CinemaSyncCyanContainer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stream.extension,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaSyncCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(modifier = Modifier.width(142.dp)) {
                                Text(
                                    text = stream.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CinemaTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stream.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            CinemaPrimaryGradientButton(
                                text = "Enviar",
                                onClick = { onSendStreamToRoom(stream) },
                                enabled = canControlMedia,
                                height = 40.dp,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(88.dp)
                                    .testTag("send_detected_stream_button")
                            )
                        }
                    }
                }
            }
        }

        // Embedded WebView with Media Stream Sniffer & Header/Cookie Capture (100% preserved)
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
