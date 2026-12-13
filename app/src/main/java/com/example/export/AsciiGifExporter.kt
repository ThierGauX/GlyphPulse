package com.example.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.engine.AsciiCanvasRenderer
import com.example.engine.AsciiSimulationEngine
import com.example.engine.PhotoAsciiSource
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class GifExportPreset(
    val displayName: String,
    val subtitle: String,
    val width: Int,
    val height: Int,
    val frameCount: Int,
    val fps: Int
) {
    PORTRAIT_FAST("Portrait Fast", "360×640 · 28f", 360, 640, 28, 14),
    PORTRAIT_HD("Portrait Crisp", "480×854 · 36f", 480, 854, 36, 15),
    SQUARE_SHARE("Square Loop", "480×480 · 32f", 480, 480, 32, 15)
}

data class GifExportResult(
    val fileName: String,
    val shareUri: Uri,
    val savedToGallery: Boolean
)

class AsciiGifExporter(private val context: Context) {

    suspend fun exportGif(
        config: AsciiConfig,
        photoSource: PhotoAsciiSource?,
        preset: GifExportPreset,
        onProgress: (currentFrame: Int, totalFrames: Int) -> Unit
    ): GifExportResult = withContext(Dispatchers.Default) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val tag = if (config.mode == AsciiMode.PHOTO) "photo" else config.scene.shortCode.lowercase()
        val fileName = "glyphpulse_${tag}_$timestamp.gif"

        val gifDir = File(context.cacheDir, "gifs").apply { mkdirs() }
        val cacheFile = File(gifDir, fileName)

        val useRgbCube = config.mode == AsciiMode.PHOTO && config.usePhotoOriginalColors
        val palette = if (useRgbCube) {
            Gif89aEncoder.buildFullColorCubePalette()
        } else {
            Gif89aEncoder.buildPaletteForAscii(config.palette)
        }

        val encoder = Gif89aEncoder(
            width = preset.width,
            height = preset.height,
            paletteColors = palette,
            isRgbCubePalette = useRgbCube
        )

        val engine = AsciiSimulationEngine()
        val renderer = AsciiCanvasRenderer(context)
        val bitmap = Bitmap.createBitmap(preset.width, preset.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pixelsBuffer = IntArray(preset.width * preset.height)
        val indexedBuffer = ByteArray(preset.width * preset.height)
        val delayCs = (100 / preset.fps).coerceAtLeast(4)
        val dt = 1f / preset.fps.toFloat()

        try {
            BufferedOutputStream(FileOutputStream(cacheFile), 32 * 1024).use { out ->
                encoder.writeHeader(out)
                for (frame in 0 until preset.frameCount) {
                    ensureActive()
                    val t = frame * dt
                    renderer.draw(
                        canvas = canvas,
                        width = preset.width.toFloat(),
                        height = preset.height.toFloat(),
                        engine = engine,
                        config = config,
                        timeSeconds = t,
                        photoSource = photoSource
                    )
                    encoder.writeFrame(
                        out = out,
                        bitmap = bitmap,
                        pixelsBuffer = pixelsBuffer,
                        indexedBuffer = indexedBuffer,
                        delayCs = delayCs
                    )
                    onProgress(frame + 1, preset.frameCount)
                }
                encoder.writeTrailer(out)
                out.flush()
            }
        } finally {
            bitmap.recycle()
        }

        val savedToGallery = saveFileToMediaStore(cacheFile, fileName)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        GifExportResult(
            fileName = fileName,
            shareUri = shareUri,
            savedToGallery = savedToGallery
        )
    }

    private fun saveFileToMediaStore(sourceFile: File, fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return false
        }
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/GlyphPulse"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }
}
