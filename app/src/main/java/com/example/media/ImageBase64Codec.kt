package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Memory-safe JPEG Base64 image compression and LRU-cached decoding for user profile avatars
 * (256x256 square) and 1-on-1 private chat images (max 800px edge).
 */
object ImageBase64Codec {

    private val decodedCache = object : LruCache<Int, ImageBitmap>(40) {}

    suspend fun encodeProfilePhotoToBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val decoded = decodeSampledOrientedBitmap(context, uri, targetMaxEdge = 512)
                    ?: return@withContext null
                val square = centerCropToSquare(decoded)
                if (square !== decoded) decoded.recycle()

                val scaled = if (square.width != 256 || square.height != 256) {
                    Bitmap.createScaledBitmap(square, 256, 256, true).also {
                        if (it !== square) square.recycle()
                    }
                } else {
                    square
                }

                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                scaled.recycle()
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }.getOrNull()
        }

    suspend fun encodeChatImageToBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val decoded = decodeSampledOrientedBitmap(context, uri, targetMaxEdge = 800)
                    ?: return@withContext null

                val maxDim = max(decoded.width, decoded.height)
                val scaled = if (maxDim > 800) {
                    val scale = 800f / maxDim.toFloat()
                    val newW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                    val newH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, newW, newH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                scaled.recycle()
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }.getOrNull()
        }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        val key = base64.hashCode()
        decodedCache.get(key)?.let { return it }

        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val imageBitmap = bitmap.asImageBitmap()
            decodedCache.put(key, imageBitmap)
            imageBitmap
        }.getOrNull()
    }

    private fun decodeSampledOrientedBitmap(
        context: Context,
        uri: Uri,
        targetMaxEdge: Int
    ): Bitmap? {
        val resolver = context.contentResolver

        // Pass 1: Read bounds only
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var inSampleSize = 1
        while (max(rawW / inSampleSize, rawH / inSampleSize) > targetMaxEdge * 2) {
            inSampleSize *= 2
        }

        // Read EXIF orientation safely
        val rotationDegrees = resolver.openInputStream(uri)?.use { exifStream ->
            runCatching {
                when (ExifInterface(exifStream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
        } ?: 0f

        // Pass 2: Decode downsampled bitmap
        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        if (rotationDegrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private fun centerCropToSquare(src: Bitmap): Bitmap {
        val edge = min(src.width, src.height)
        val x = (src.width - edge) / 2
        val y = (src.height - edge) / 2
        return Bitmap.createBitmap(src, x, y, edge, edge)
    }
}
