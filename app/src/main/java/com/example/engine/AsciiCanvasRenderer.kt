package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.AsciiConfig

/**
 * High-performance Android Canvas renderer for AsciiSimulationEngine buffers.
 * Used identically across Compose preview, Android WallpaperService, and GIF export.
 */
class AsciiCanvasRenderer(context: Context) {

    private val monoTypeface: Typeface = try {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    } catch (_: Exception) {
        Typeface.MONOSPACE
    }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = monoTypeface
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = monoTypeface
        textAlign = Paint.Align.CENTER
        isSubpixelText = false
    }

    private val scanlinePaint = Paint().apply {
        color = Color.argb(48, 0, 0, 0)
        strokeWidth = 1.5f
    }

    private val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var cachedVignetteW = 0f
    private var cachedVignetteH = 0f

    private val singleCharBuffer = CharArray(1)

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        engine: AsciiSimulationEngine,
        config: AsciiConfig,
        timeSeconds: Float,
        photoSource: PhotoAsciiSource?
    ): GridDimensions {
        val grid = engine.computeGrid(width, height, config.density)
        engine.renderFrame(grid, timeSeconds, config, photoSource)

        // 1. Fill obsidian/palette backdrop
        bgPaint.color = config.palette.bgHex
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // 2. Configure glyph metrics
        val textSize = (grid.cellHeight * 0.92f).coerceAtLeast(7f)
        glyphPaint.textSize = textSize
        val fm = glyphPaint.fontMetrics
        val baselineOffset = (grid.cellHeight - (fm.descent - fm.ascent)) * 0.5f - fm.ascent

        val drawGlow = config.phosphorGlow
        if (drawGlow) {
            glowPaint.textSize = textSize * 1.14f
        }

        val cols = engine.cols
        val rows = engine.rows
        val chars = engine.chars
        val intensities = engine.intensities
        val colors = engine.colors
        val cellW = grid.cellWidth
        val cellH = grid.cellHeight

        // 3. Optional subtle phosphor bloom pass for high-intensity glyphs
        if (drawGlow) {
            for (y in 0 until rows) {
                val baseY = y * cellH + baselineOffset
                val rowOffset = y * cols
                for (x in 0 until cols) {
                    val idx = rowOffset + x
                    val ch = chars[idx]
                    val intensity = intensities[idx]
                    if (ch != ' ' && intensity > 0.62f) {
                        singleCharBuffer[0] = ch
                        val c = colors[idx]
                        glowPaint.color = Color.argb(
                            ((intensity - 0.55f) * 140f).toInt().coerceIn(22, 80),
                            Color.red(c),
                            Color.green(c),
                            Color.blue(c)
                        )
                        canvas.drawText(singleCharBuffer, 0, 1, x * cellW + cellW * 0.5f, baseY, glowPaint)
                    }
                }
            }
        }

        // 4. Crisp primary ASCII glyph pass
        for (y in 0 until rows) {
            val baseY = y * cellH + baselineOffset
            val rowOffset = y * cols
            for (x in 0 until cols) {
                val idx = rowOffset + x
                val ch = chars[idx]
                if (ch != ' ') {
                    singleCharBuffer[0] = ch
                    glyphPaint.color = colors[idx]
                    canvas.drawText(singleCharBuffer, 0, 1, x * cellW + cellW * 0.5f, baseY, glyphPaint)
                }
            }
        }

        // 5. Optional CRT scanlines + subtle vignette framing
        if (config.crtScanlines) {
            val step = (cellH * 0.34f).coerceAtLeast(3.5f)
            var sy = 0f
            while (sy < height) {
                canvas.drawLine(0f, sy, width, sy, scanlinePaint)
                sy += step
            }
            ensureVignette(width, height)
            canvas.drawRect(0f, 0f, width, height, vignettePaint)
        }

        return grid
    }

    private fun ensureVignette(width: Float, height: Float) {
        if (cachedVignetteW == width && cachedVignetteH == height) return
        cachedVignetteW = width
        cachedVignetteH = height
        val radius = maxOf(width, height) * 0.78f
        vignettePaint.shader = RadialGradient(
            width * 0.5f,
            height * 0.5f,
            radius.coerceAtLeast(1f),
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(120, 0, 0, 0)),
            floatArrayOf(0f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
    }
}
