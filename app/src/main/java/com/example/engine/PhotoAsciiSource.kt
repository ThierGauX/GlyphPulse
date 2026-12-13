package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import com.example.model.SamplePhotoSubject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight pre-sampled pixel grid used by the real-time Photo-to-ASCII renderer
 * so every frame renders at 30–60fps without decoding Bitmaps on the render thread.
 */
class PhotoAsciiSource(
    val sourceKey: String,
    val width: Int,
    val height: Int,
    val luminance: FloatArray,
    val colors: IntArray
) {
    fun sampleLuminance(u: Float, v: Float): Float {
        val x = (u * (width - 1)).toInt().coerceIn(0, width - 1)
        val y = (v * (height - 1)).toInt().coerceIn(0, height - 1)
        return luminance[y * width + x]
    }

    fun sampleColor(u: Float, v: Float): Int {
        val x = (u * (width - 1)).toInt().coerceIn(0, width - 1)
        val y = (v * (height - 1)).toInt().coerceIn(0, height - 1)
        return colors[y * width + x]
    }
}

object PhotoSourceLoader {
    private const val MAX_SAMPLE_DIM = 140
    private const val CACHE_DIR_NAME = "photo_cache"

    suspend fun loadByKey(context: Context, sourceKey: String): PhotoAsciiSource? =
        withContext(Dispatchers.IO) {
            val sample = SamplePhotoSubject.fromKey(sourceKey)
            val bitmap = if (sample != null) {
                decodeSampledResource(context, sample.drawableRes, MAX_SAMPLE_DIM)
            } else {
                val file = File(sourceKey)
                if (file.exists()) {
                    decodeSampledFile(file, MAX_SAMPLE_DIM)
                } else {
                    decodeSampledResource(
                        context,
                        SamplePhotoSubject.CYBER_SKULL.drawableRes,
                        MAX_SAMPLE_DIM
                    )
                }
            }
            bitmap?.let { bmp ->
                val result = extractSource(sourceKey, bmp)
                bmp.recycle()
                result
            }
        }

    /**
     * Imports a user-selected Photo Picker URI into app-private storage as a compact PNG
     * so the Android Live Wallpaper service can render it reliably after reboots without
     * retaining external URI permissions.
     */
    suspend fun importUserPhoto(context: Context, uri: Uri): PhotoAsciiSource? =
        withContext(Dispatchers.IO) {
            val rawBitmap = decodeSampledUri(context, uri, 360) ?: return@withContext null
            val cacheDir = File(context.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
            val outFile = File(cacheDir, "photo_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                rawBitmap.compress(Bitmap.CompressFormat.PNG, 92, stream)
            }
            val downscaled = scaleToMaxDim(rawBitmap, MAX_SAMPLE_DIM)
            if (downscaled !== rawBitmap) {
                rawBitmap.recycle()
            }
            val source = extractSource(outFile.absolutePath, downscaled)
            downscaled.recycle()
            source
        }

    fun loadByKeyBlocking(context: Context, sourceKey: String): PhotoAsciiSource? {
        val sample = SamplePhotoSubject.fromKey(sourceKey)
        val bitmap = if (sample != null) {
            decodeSampledResource(context, sample.drawableRes, MAX_SAMPLE_DIM)
        } else {
            val file = File(sourceKey)
            if (file.exists()) {
                decodeSampledFile(file, MAX_SAMPLE_DIM)
            } else {
                decodeSampledResource(
                    context,
                    SamplePhotoSubject.CYBER_SKULL.drawableRes,
                    MAX_SAMPLE_DIM
                )
            }
        }
        return bitmap?.let { bmp ->
            val source = extractSource(sourceKey, bmp)
            bmp.recycle()
            source
        }
    }

    private fun extractSource(key: String, bitmap: Bitmap): PhotoAsciiSource {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val luminance = FloatArray(w * h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = Color.red(px) / 255f
            val g = Color.green(px) / 255f
            val b = Color.blue(px) / 255f
            // Rec. 709 perceived luminance
            luminance[i] = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
        }
        return PhotoAsciiSource(
            sourceKey = key,
            width = w,
            height = h,
            luminance = luminance,
            colors = pixels
        )
    }

    private fun decodeSampledResource(context: Context, resId: Int, targetMax: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetMax)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
        val scaled = scaleToMaxDim(decoded, targetMax)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun decodeSampledFile(file: File, targetMax: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetMax)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val scaled = scaleToMaxDim(decoded, targetMax)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun decodeSampledUri(context: Context, uri: Uri, targetMax: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetMax)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null
        val scaled = scaleToMaxDim(decoded, targetMax)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun computeInSampleSize(width: Int, height: Int, targetMax: Int): Int {
        var inSampleSize = 1
        val maxSide = max(width, height)
        while (maxSide / (inSampleSize * 2) >= targetMax) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleToMaxDim(bitmap: Bitmap, targetMax: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= targetMax) return bitmap
        val ratio = targetMax.toFloat() / maxSide.toFloat()
        val dstW = max(1, (bitmap.width * ratio).toInt())
        val dstH = max(1, (bitmap.height * ratio).toInt())
        return Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
    }
}
