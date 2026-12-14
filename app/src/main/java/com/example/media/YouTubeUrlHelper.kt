package com.example.media

import android.net.Uri
import java.util.Locale

/**
 * Helper para detectar URLs do YouTube (watch, youtu.be, shorts, live, embed)
 * e construir a URL canônica de sincronização para reprodução embarcada no palco.
 */
object YouTubeUrlHelper {

    const val MIME_TYPE_YOUTUBE = "video/youtube"

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

    fun extractVideoId(rawUrl: String?): String? {
        val url = rawUrl?.trim().orEmpty()
        if (url.isBlank()) return null

        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.US)?.removePrefix("www.")?.removePrefix("m.") ?: return null

        val candidate = when {
            host == "youtu.be" -> uri.pathSegments.firstOrNull()
            host == "youtube.com" || host == "music.youtube.com" || host == "youtube-nocookie.com" -> {
                val segments = uri.pathSegments
                when {
                    segments.isEmpty() -> null
                    segments[0] == "watch" -> uri.getQueryParameter("v")
                    segments[0] in setOf("embed", "shorts", "live", "v") -> segments.getOrNull(1)
                    else -> uri.getQueryParameter("v")
                }
            }
            else -> null
        }

        return candidate?.trim()?.takeIf { VIDEO_ID_REGEX.matches(it) }
    }

    fun isYouTubeUrl(rawUrl: String?): Boolean = extractVideoId(rawUrl) != null

    fun canonicalWatchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"
}
