package com.example.media

import androidx.media3.common.MimeTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ProbedMediaStream(
    val resolvedUrl: String,
    val mimeType: String,
    val badgeLabel: String,
    val headers: Map<String, String>
)

/**
 * Inspects candidate web stream URLs with OkHttp using captured WebView headers
 * (User-Agent, Referer, Origin, Cookie). Rejects HTML pages/iframes and classifies
 * HLS (M3U8), DASH (MPD), Matroska (MKV), MP4, WebM, and audio streams even when
 * the URL lacks a standard file extension.
 */
class WebStreamProbe {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun probe(
        url: String,
        headers: Map<String, String>,
        allowFallbackOnNetworkError: Boolean = false
    ): ProbedMediaStream? = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext null
        }

        val normalizedHeaders = normalizeHeaders(headers)

        // 1) Try lightweight HEAD first
        val headAttempt = runCatching {
            val req = buildRequest(cleanUrl, normalizedHeaders, useHead = true)
            client.newCall(req).execute().use { resp ->
                val contentType = resp.header("Content-Type").orEmpty()
                val finalUrl = resp.request.url.toString()
                HeadResult(
                    isSuccessful = resp.isSuccessful,
                    code = resp.code,
                    contentType = contentType,
                    finalUrl = finalUrl
                )
            }
        }.getOrNull()

        if (headAttempt != null && headAttempt.isSuccessful) {
            val ct = cleanContentType(headAttempt.contentType)
            if (isRejectedNonMediaContentType(ct)) {
                return@withContext null
            }
            val directMatch = classifyFromContentTypeAndUrl(ct, headAttempt.finalUrl, peekText = null, peekBytes = null)
            if (directMatch != null) {
                return@withContext ProbedMediaStream(
                    resolvedUrl = cleanUrl,
                    mimeType = directMatch.first,
                    badgeLabel = directMatch.second,
                    headers = normalizedHeaders
                )
            }
        }

        // 2) Fallback to tiny ranged GET (bytes=0-1023) to inspect Content-Type + magic header/manifest
        val getAttempt = runCatching {
            val req = buildRequest(cleanUrl, normalizedHeaders, useHead = false)
            client.newCall(req).execute().use { resp ->
                val contentType = resp.header("Content-Type").orEmpty()
                val finalUrl = resp.request.url.toString()
                val rawBytes = if (resp.isSuccessful) {
                    val buf = ByteArray(1024)
                    val stream = resp.body?.byteStream()
                    val count = stream?.read(buf) ?: 0
                    if (count > 0) buf.copyOf(count) else ByteArray(0)
                } else {
                    ByteArray(0)
                }
                GetResult(
                    isSuccessful = resp.isSuccessful,
                    contentType = contentType,
                    finalUrl = finalUrl,
                    peekBytes = rawBytes
                )
            }
        }.getOrNull()

        if (getAttempt != null && getAttempt.isSuccessful) {
            val ct = cleanContentType(getAttempt.contentType)
            val peekText = runCatching {
                String(getAttempt.peekBytes, Charsets.UTF_8).trimStart()
            }.getOrDefault("")

            if (isRejectedNonMediaContentType(ct) || looksLikeHtmlPayload(peekText)) {
                return@withContext null
            }

            val classified = classifyFromContentTypeAndUrl(
                contentType = ct,
                url = getAttempt.finalUrl,
                peekText = peekText,
                peekBytes = getAttempt.peekBytes
            )
            if (classified != null) {
                return@withContext ProbedMediaStream(
                    resolvedUrl = cleanUrl,
                    mimeType = classified.first,
                    badgeLabel = classified.second,
                    headers = normalizedHeaders
                )
            }
            return@withContext null
        }

        // 3) If probe failed due to strict server rejecting HEAD/Range, allow URL-extension fallback only when explicitly enabled
        if (allowFallbackOnNetworkError) {
            val extFallback = classifyFromUrlExtensionOnly(cleanUrl)
            if (extFallback != null) {
                return@withContext ProbedMediaStream(
                    resolvedUrl = cleanUrl,
                    mimeType = extFallback.first,
                    badgeLabel = extFallback.second,
                    headers = normalizedHeaders
                )
            }
        }

        null
    }

    private data class HeadResult(
        val isSuccessful: Boolean,
        val code: Int,
        val contentType: String,
        val finalUrl: String
    )

    private data class GetResult(
        val isSuccessful: Boolean,
        val contentType: String,
        val finalUrl: String,
        val peekBytes: ByteArray
    )

    private fun buildRequest(
        url: String,
        headers: Map<String, String>,
        useHead: Boolean
    ): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                builder.header(k, v)
            }
        }
        if (useHead) {
            builder.head()
        } else {
            builder.get()
            builder.header("Range", "bytes=0-1023")
        }
        return builder.build()
    }

    private fun normalizeHeaders(raw: Map<String, String>): Map<String, String> {
        val out = linkedMapOf<String, String>()
        raw.forEach { (key, value) ->
            val trimmedValue = value.trim()
            if (trimmedValue.isBlank()) return@forEach
            when {
                key.equals("User-Agent", ignoreCase = true) -> out["User-Agent"] = trimmedValue
                key.equals("Referer", ignoreCase = true) -> out["Referer"] = trimmedValue
                key.equals("Origin", ignoreCase = true) -> out["Origin"] = trimmedValue
                key.equals("Cookie", ignoreCase = true) -> out["Cookie"] = trimmedValue
            }
        }
        return out
    }

    private fun cleanContentType(raw: String): String {
        return raw.substringBefore(';').trim().lowercase(Locale.US)
    }

    private fun isRejectedNonMediaContentType(ct: String): Boolean {
        if (ct.isBlank()) return false
        return ct.startsWith("text/html") ||
            ct.startsWith("application/xhtml") ||
            ct.startsWith("text/css") ||
            ct.startsWith("text/javascript") ||
            ct.startsWith("application/javascript") ||
            ct.startsWith("application/x-javascript") ||
            ct.startsWith("application/json") ||
            ct.startsWith("image/") ||
            ct.startsWith("font/")
    }

    private fun looksLikeHtmlPayload(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.take(256).lowercase(Locale.US)
        return lower.startsWith("<!doctype html") ||
            lower.startsWith("<html") ||
            lower.startsWith("<head") ||
            lower.startsWith("<body") ||
            lower.startsWith("<script") ||
            lower.startsWith("<!--") && lower.contains("<html")
    }

    private fun classifyFromContentTypeAndUrl(
        contentType: String,
        url: String,
        peekText: String?,
        peekBytes: ByteArray?
    ): Pair<String, String>? {
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)

        // 1) HLS manifest detection (Content-Type, #EXTM3U header, or .m3u8 path)
        if (contentType == "application/vnd.apple.mpegurl" ||
            contentType == "application/x-mpegurl" ||
            contentType == "audio/mpegurl" ||
            contentType == "audio/x-mpegurl" ||
            peekText?.startsWith("#EXTM3U") == true ||
            path.endsWith(".m3u8")
        ) {
            return MimeTypes.APPLICATION_M3U8 to "HLS"
        }

        // 2) DASH manifest detection (Content-Type, <MPD header, or .mpd path)
        if (contentType == "application/dash+xml" ||
            (peekText != null && peekText.contains("<MPD", ignoreCase = true)) ||
            path.endsWith(".mpd")
        ) {
            return MimeTypes.APPLICATION_MPD to "DASH"
        }

        // 3) Matroska / MKV detection
        if (contentType == "video/x-matroska" ||
            contentType == "video/matroska" ||
            contentType == "audio/x-matroska" ||
            path.endsWith(".mkv")
        ) {
            return MimeTypes.VIDEO_MATROSKA to "MKV"
        }

        // 4) Direct video/* or audio/* Content-Type (ignore individual MPEG-TS / fMP4 HLS segments)
        if (contentType == "video/mp2t" && path.endsWith(".ts")) {
            return null
        }
        if (contentType.startsWith("video/")) {
            val badge = when {
                contentType.contains("mp4") -> "MP4"
                contentType.contains("webm") -> "WEBM"
                contentType.contains("quicktime") -> "MOV"
                else -> "VIDEO"
            }
            return contentType to badge
        }
        if (contentType.startsWith("audio/")) {
            val badge = when {
                contentType.contains("mpeg") -> "MP3"
                contentType.contains("flac") -> "FLAC"
                contentType.contains("ogg") -> "OGG"
                contentType.contains("mp4") || contentType.contains("aac") -> "AAC"
                else -> "AUDIO"
            }
            return contentType to badge
        }

        // 5) Binary/octet-stream with known container magic bytes or file extension
        if (contentType.isBlank() || contentType == "application/octet-stream" || contentType == "binary/octet-stream") {
            if (peekBytes != null && peekBytes.size >= 8) {
                // EBML header (0x1A 0x45 0xDF 0xA3) -> MKV / WebM
                if (peekBytes[0] == 0x1A.toByte() &&
                    peekBytes[1] == 0x45.toByte() &&
                    peekBytes[2] == 0xDF.toByte() &&
                    peekBytes[3] == 0xA3.toByte()
                ) {
                    return if (path.endsWith(".webm")) {
                        MimeTypes.VIDEO_WEBM to "WEBM"
                    } else {
                        MimeTypes.VIDEO_MATROSKA to "MKV"
                    }
                }
                // ISO BMFF / MP4 ('ftyp' at bytes 4..7)
                if (peekBytes[4] == 'f'.code.toByte() &&
                    peekBytes[5] == 't'.code.toByte() &&
                    peekBytes[6] == 'y'.code.toByte() &&
                    peekBytes[7] == 'p'.code.toByte()
                ) {
                    return MimeTypes.VIDEO_MP4 to "MP4"
                }
            }
            return classifyFromUrlExtensionOnly(url)
        }

        return null
    }

    private fun classifyFromUrlExtensionOnly(url: String): Pair<String, String>? {
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        val lower = url.lowercase(Locale.US)
        return when {
            path.endsWith(".m3u8") || lower.contains(".m3u8") -> MimeTypes.APPLICATION_M3U8 to "HLS"
            path.endsWith(".mpd") || lower.contains(".mpd") -> MimeTypes.APPLICATION_MPD to "DASH"
            path.endsWith(".mkv") -> MimeTypes.VIDEO_MATROSKA to "MKV"
            path.endsWith(".mp4") || path.endsWith(".m4v") -> MimeTypes.VIDEO_MP4 to "MP4"
            path.endsWith(".webm") -> MimeTypes.VIDEO_WEBM to "WEBM"
            path.endsWith(".mp3") -> MimeTypes.AUDIO_MPEG to "MP3"
            path.endsWith(".m4a") || path.endsWith(".aac") -> MimeTypes.AUDIO_AAC to "AAC"
            path.endsWith(".flac") -> MimeTypes.AUDIO_FLAC to "FLAC"
            path.endsWith(".ogg") -> MimeTypes.AUDIO_OGG to "OGG"
            else -> null
        }
    }

    companion object {
        /**
         * Strips sensitive Cookie headers before sharing web stream metadata across RTDB/P2P,
         * while retaining Referer, Origin, and User-Agent so remote peers can fetch CDN streams.
         */
        fun shareableHeaders(headers: Map<String, String>): Map<String, String> {
            return headers.filterKeys { key ->
                key.equals("Referer", ignoreCase = true) ||
                    key.equals("Origin", ignoreCase = true) ||
                    key.equals("User-Agent", ignoreCase = true)
            }
        }
    }
}
