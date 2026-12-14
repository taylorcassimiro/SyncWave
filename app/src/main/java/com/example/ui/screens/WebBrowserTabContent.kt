package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.audio.PttTelemetryState
import com.example.data.DetectedWebStream
import com.example.media.YouTubeUrlHelper
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.FullWidthHoldToTalkBar
import com.example.ui.theme.SyncWaveColors
import java.util.Locale

private enum class AppsSourceTab(
    val label: String,
    val homeUrl: String
) {
    YOUTUBE("YouTube", "https://m.youtube.com"),
    WEB("Web", "https://www.google.com")
}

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
    "/hls/", "/dash/", "/stream/", "mime=video", "mime=audio"
)

/**
 * Aba "Apps" (antiga Web):
 * Seletor superior extensível entre:
 * - YouTube: navega em m.youtube.com, captura videoId e toca sincronizado no palco via IFrame API
 * - Web: navegador genérico para players HTML5/MP4/M3U8 compatíveis com Media3 ExoPlayer
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebBrowserTabContent(
    initialUrl: String,
    detectedStreams: List<DetectedWebStream>,
    canControlMedia: Boolean,
    isHost: Boolean,
    participantCount: Int = 1,
    pttTelemetry: PttTelemetryState = PttTelemetryState(),
    canSpeak: Boolean = true,
    onUrlChanged: (String) -> Unit,
    onStreamDetected: (url: String, headers: Map<String, String>) -> Unit,
    onSendStreamToRoom: (DetectedWebStream) -> Unit,
    onSendYouTubeUrlToRoom: (url: String, title: String?) -> Unit = { _, _ -> },
    onClearDetectedStreams: () -> Unit,
    onPttStart: () -> Unit = {},
    onPttEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialSource = remember(initialUrl) {
        if (initialUrl.contains("youtube.com", ignoreCase = true) ||
            initialUrl.contains("youtu.be", ignoreCase = true) ||
            initialUrl == "https://www.google.com"
        ) {
            AppsSourceTab.YOUTUBE
        } else {
            AppsSourceTab.WEB
        }
    }
    var selectedSource by rememberSaveable { mutableStateOf(initialSource) }
    val startUrl = remember(initialUrl, initialSource) {
        if (initialSource == AppsSourceTab.YOUTUBE &&
            !initialUrl.contains("youtube.com", ignoreCase = true) &&
            !initialUrl.contains("youtu.be", ignoreCase = true)
        ) {
            AppsSourceTab.YOUTUBE.homeUrl
        } else {
            initialUrl
        }
    }

    var addressBarText by remember { mutableStateOf(startUrl) }
    var currentPageTitle by remember { mutableStateOf<String?>(null) }
    var pageProgress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val latestPageUrl = remember { java.util.concurrent.atomic.AtomicReference(startUrl) }
    val cachedUserAgent = remember { java.util.concurrent.atomic.AtomicReference("") }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val currentOnStreamDetected by rememberUpdatedState(onStreamDetected)
    val currentOnUrlChanged by rememberUpdatedState(onUrlChanged)

    val activeUrlForPlay = addressBarText.trim().ifBlank { latestPageUrl.get().orEmpty() }
    val isCurrentPageYouTubeVideo = YouTubeUrlHelper.isYouTubeUrl(activeUrlForPlay)
    val latestStream = detectedStreams.firstOrNull()

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    fun navigateToInput(overrideUrl: String? = null) {
        val raw = (overrideUrl ?: addressBarText).trim()
        if (raw.isBlank()) return
        val normalized = if (raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true)
        ) {
            raw
        } else {
            "https://$raw"
        }
        addressBarText = normalized
        latestPageUrl.set(normalized)
        webViewRef?.loadUrl(normalized)
    }

    fun selectSourceTab(tab: AppsSourceTab) {
        selectedSource = tab
        val cur = webViewRef?.url.orEmpty()
        when (tab) {
            AppsSourceTab.YOUTUBE -> {
                if (!cur.contains("youtube.com", ignoreCase = true) && !cur.contains("youtu.be", ignoreCase = true)) {
                    navigateToInput(AppsSourceTab.YOUTUBE.homeUrl)
                }
            }
            AppsSourceTab.WEB -> {
                if (cur.isBlank() || cur.contains("youtube.com", ignoreCase = true) || cur.contains("youtu.be", ignoreCase = true)) {
                    navigateToInput(AppsSourceTab.WEB.homeUrl)
                }
            }
        }
    }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.12f, coolGlowAlpha = 0.14f, modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Seletor superior limpo e extensível de fontes: YouTube | Web
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(SyncWaveColors.Plum950.copy(alpha = 0.65f))
                        .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AppsSourcePill(
                        label = AppsSourceTab.YOUTUBE.label,
                        icon = Icons.Filled.PlayCircle,
                        selected = selectedSource == AppsSourceTab.YOUTUBE,
                        onClick = { selectSourceTab(AppsSourceTab.YOUTUBE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apps_source_youtube_tab")
                    )
                    AppsSourcePill(
                        label = AppsSourceTab.WEB.label,
                        icon = Icons.Filled.Language,
                        selected = selectedSource == AppsSourceTab.WEB,
                        onClick = { selectSourceTab(AppsSourceTab.WEB) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apps_source_web_tab")
                    )
                }

                // Pill URL Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(SyncWaveColors.Plum800)
                        .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { webViewRef?.takeIf { it.canGoBack() }?.goBack() },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar página",
                            tint = SyncWaveColors.Ink2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { webViewRef?.takeIf { it.canGoForward() }?.goForward() },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Avançar página",
                            tint = SyncWaveColors.Ink2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Icon(
                        imageVector = if (selectedSource == AppsSourceTab.YOUTUBE) Icons.Filled.PlayCircle else Icons.Filled.Language,
                        contentDescription = null,
                        tint = if (isCurrentPageYouTubeVideo || detectedStreams.isNotEmpty()) {
                            SyncWaveColors.Green
                        } else {
                            SyncWaveColors.VioletSoft
                        },
                        modifier = Modifier.size(19.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (addressBarText.isEmpty()) {
                            Text(
                                text = if (selectedSource == AppsSourceTab.YOUTUBE) {
                                    "Pesquise ou abra um vídeo no YouTube…"
                                } else {
                                    "Digite ou cole um endereço…"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SyncWaveColors.Ink3,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = addressBarText,
                            onValueChange = { addressBarText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SyncWaveColors.Ink2
                            ),
                            cursorBrush = SolidColor(SyncWaveColors.Coral),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(onGo = { navigateToInput() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("browser_url_input")
                        )
                    }
                    IconButton(
                        onClick = { webViewRef?.reload() ?: navigateToInput() },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("browser_go_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Recarregar página",
                            tint = SyncWaveColors.Ink3,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Banner explícito dentro da própria tela Apps quando um vídeo do YouTube está pronto
                AnimatedVisibility(visible = isCurrentPageYouTubeVideo && canControlMedia) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(SyncWaveColors.Plum800)
                            .border(1.5.dp, SyncWaveColors.Green.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .clickable {
                                onSendYouTubeUrlToRoom(activeUrlForPlay, currentPageTitle)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cast,
                            contentDescription = null,
                            tint = SyncWaveColors.Green,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Vídeo do YouTube pronto — toque em Tocar na sala",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = SyncWaveColors.Green,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Banner claro dentro da tela Apps para streams Web detectados (sem badge confuso na barra inferior)
                AnimatedVisibility(visible = detectedStreams.isNotEmpty() && !isCurrentPageYouTubeVideo) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(SyncWaveColors.Plum800)
                            .border(1.5.dp, SyncWaveColors.Cyan.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                            .padding(vertical = 7.dp)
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
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cast,
                                    contentDescription = "Vídeos detectados",
                                    tint = SyncWaveColors.Cyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (detectedStreams.size == 1) {
                                        "1 vídeo Web detectado e pronto"
                                    } else {
                                        "${detectedStreams.size} vídeos Web detectados"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = SyncWaveColors.Cyan
                                )
                            }
                            TextButton(
                                onClick = onClearDetectedStreams,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Limpar",
                                    tint = SyncWaveColors.Ink3,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Limpar", color = SyncWaveColors.Ink3, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(detectedStreams, key = { it.url }) { stream ->
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SyncWaveColors.Plum700)
                                        .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                                        .clickable(enabled = canControlMedia) { onSendStreamToRoom(stream) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${stream.title} (${stream.extension.uppercase()})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SyncWaveColors.Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (canControlMedia) {
                                        Text(
                                            text = "Tocar",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = SyncWaveColors.Coral
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Rounded WebView Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SyncWaveColors.Plum850)
                        .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(24.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.setSupportMultipleWindows(false)
                                cachedUserAgent.set(settings.userAgentString.orEmpty())

                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        pageProgress = newProgress
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        if (!title.isNullOrBlank()) {
                                            currentPageTitle = title
                                        }
                                        val liveUrl = view?.url
                                        if (!liveUrl.isNullOrBlank() && liveUrl != latestPageUrl.get()) {
                                            latestPageUrl.set(liveUrl)
                                            addressBarText = liveUrl
                                            currentOnUrlChanged(liveUrl)
                                        }
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun doUpdateVisitedHistory(
                                        view: WebView?,
                                        url: String?,
                                        isReload: Boolean
                                    ) {
                                        super.doUpdateVisitedHistory(view, url, isReload)
                                        if (!url.isNullOrBlank()) {
                                            latestPageUrl.set(url)
                                            addressBarText = url
                                            currentPageTitle = view?.title
                                            currentOnUrlChanged(url)
                                            if (url.contains("youtube.com", ignoreCase = true) ||
                                                url.contains("youtu.be", ignoreCase = true)
                                            ) {
                                                selectedSource = AppsSourceTab.YOUTUBE
                                            }
                                        }
                                    }

                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val targetUrl = request?.url?.toString()
                                        if (targetUrl != null && isMediaCandidateRequest(
                                                url = targetUrl,
                                                isForMainFrame = request.isForMainFrame,
                                                requestHeaders = request.requestHeaders ?: emptyMap()
                                            )
                                        ) {
                                            val capturedHeaders = buildCapturedHeaders(
                                                targetUrl = targetUrl,
                                                requestHeaders = request.requestHeaders ?: emptyMap(),
                                                fallbackReferer = latestPageUrl.get(),
                                                fallbackUserAgent = cachedUserAgent.get()
                                            )
                                            mainHandler.post {
                                                currentOnStreamDetected(targetUrl, capturedHeaders)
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
                                            currentPageTitle = view?.title
                                            currentOnUrlChanged(url)
                                        }
                                    }
                                }
                                loadUrl(startUrl)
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
                        modifier = Modifier.fillMaxSize()
                    )

                    if (pageProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { pageProgress / 100f },
                            color = SyncWaveColors.Cyan,
                            trackColor = SyncWaveColors.Plum800,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }
                }
            }

            // ---- DOCK INFERIOR DEDICADO (sem sobreposição com Segurar para falar) ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SyncWaveColors.Plum900)
            ) {
                HorizontalDivider(color = SyncWaveColors.Line, thickness = 1.5.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        CinemaSecondaryButton(
                            text = "Colar link",
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                if (!clipText.isNullOrBlank()) {
                                    if (YouTubeUrlHelper.isYouTubeUrl(clipText)) {
                                        selectedSource = AppsSourceTab.YOUTUBE
                                    } else {
                                        selectedSource = AppsSourceTab.WEB
                                    }
                                    navigateToInput(clipText)
                                }
                            },
                            leadingIcon = Icons.Filled.Link,
                            height = 46.dp,
                            modifier = Modifier.weight(1f)
                        )

                        CinemaPrimaryGradientButton(
                            text = "Tocar na sala",
                            onClick = {
                                val liveUrl = webViewRef?.url?.takeIf { it.isNotBlank() } ?: activeUrlForPlay
                                val liveTitle = webViewRef?.title?.takeIf { it.isNotBlank() } ?: currentPageTitle
                                when {
                                    YouTubeUrlHelper.isYouTubeUrl(liveUrl) -> {
                                        onSendYouTubeUrlToRoom(liveUrl, liveTitle)
                                    }
                                    latestStream != null -> {
                                        onSendStreamToRoom(latestStream)
                                    }
                                    else -> {
                                        onSendYouTubeUrlToRoom(liveUrl, liveTitle)
                                    }
                                }
                            },
                            enabled = canControlMedia,
                            leadingIcon = Icons.Filled.PlayArrow,
                            height = 46.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("web_play_in_room_button")
                        )
                    }

                    if (!isImeVisible) {
                        FullWidthHoldToTalkBar(
                            telemetry = pttTelemetry,
                            enabled = canSpeak,
                            onPressStart = onPttStart,
                            onPressEnd = onPttEnd
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppsSourcePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.38f),
                        spotColor = SyncWaveColors.Coral.copy(alpha = 0.38f)
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(
                if (selected) SyncWaveColors.GradCta
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else SyncWaveColors.Ink2,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
            color = if (selected) Color.White else SyncWaveColors.Ink2,
            maxLines = 1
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

    if (IGNORED_WEB_ASSET_EXTENSIONS.any { pathOnly.endsWith(it) }) {
        return false
    }

    if (lower.contains("googlevideo.com") || lower.contains("youtube.com")) {
        return false
    }

    val acceptHeader = requestHeaders.entries
        .firstOrNull { it.key.equals("Accept", ignoreCase = true) }
        ?.value
        ?.lowercase(Locale.US)
        .orEmpty()

    val hasDirectMediaExtension = DIRECT_MEDIA_EXTENSIONS.any { pathOnly.endsWith(it) }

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
