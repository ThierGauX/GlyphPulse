package com.example.engine

import android.graphics.Color
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import com.example.model.PhotoMotionMode
import com.example.model.ProceduralScene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GridDimensions(
    val cols: Int,
    val rows: Int,
    val cellWidth: Float,
    val cellHeight: Float
)

private data class TouchRipple(
    val nx: Float,
    val ny: Float,
    val startTimeSec: Float
)

/**
 * Pure-Kotlin real-time ASCII frame generator shared across Compose preview,
 * Android Live Wallpaper service, and offscreen animated GIF export.
 */
class AsciiSimulationEngine {

    var cols: Int = 0
        private set
    var rows: Int = 0
        private set

    var chars: CharArray = CharArray(0)
        private set
    var intensities: FloatArray = FloatArray(0)
        private set
    var colors: IntArray = IntArray(0)
        private set

    private var zBuffer: FloatArray = FloatArray(0)
    private val ripples = ArrayList<TouchRipple>(8)

    private val starX = FloatArray(STAR_COUNT)
    private val starY = FloatArray(STAR_COUNT)
    private val starZ = FloatArray(STAR_COUNT)

    init {
        for (i in 0 until STAR_COUNT) {
            val h1 = hashFloat(i * 17 + 3) * 2f - 1f
            val h2 = hashFloat(i * 31 + 11) * 2f - 1f
            // Avoid dead center singularity
            starX[i] = if (abs(h1) < 0.06f) (if (h1 >= 0f) 0.14f else -0.14f) else h1
            starY[i] = if (abs(h2) < 0.06f) (if (h2 >= 0f) 0.14f else -0.14f) else h2
            starZ[i] = hashFloat(i * 53 + 7).coerceIn(0.02f, 0.99f)
        }
    }

    fun addTouchRipple(nx: Float, ny: Float, currentTimeSec: Float) {
        synchronized(ripples) {
            if (ripples.size >= MAX_RIPPLES) {
                ripples.removeAt(0)
            }
            ripples.add(TouchRipple(nx.coerceIn(0f, 1f), ny.coerceIn(0f, 1f), currentTimeSec))
        }
    }

    fun computeGrid(canvasWidth: Float, canvasHeight: Float, density: Float): GridDimensions {
        val safeW = canvasWidth.coerceAtLeast(64f)
        val safeH = canvasHeight.coerceAtLeast(64f)
        // Target column count scales smoothly with density (24..64 cols on portrait phone)
        val aspect = safeW / safeH
        val baseCols = (24f + density.coerceIn(0f, 1f) * 38f)
        val targetCols = if (aspect > 1f) {
            (baseCols * min(aspect, 1.8f)).toInt()
        } else {
            baseCols.toInt()
        }.coerceIn(18, 96)

        val cellW = safeW / targetCols.toFloat()
        // Monospace glyphs are naturally ~1.62x taller than wide
        val cellH = (cellW * 1.62f).coerceAtLeast(8f)
        val targetRows = (safeH / cellH).toInt().coerceIn(12, 120)
        val exactCellH = safeH / targetRows.toFloat()

        return GridDimensions(
            cols = targetCols,
            rows = targetRows,
            cellWidth = cellW,
            cellHeight = exactCellH
        )
    }

    fun renderFrame(
        grid: GridDimensions,
        timeSeconds: Float,
        config: AsciiConfig,
        photoSource: PhotoAsciiSource?
    ) {
        ensureBuffers(grid.cols, grid.rows)
        val total = cols * rows
        chars.fill(' ')
        intensities.fill(0f)
        colors.fill(config.palette.bgHex)

        val t = timeSeconds * config.speed.coerceIn(0.15f, 3.0f)

        when (config.mode) {
            AsciiMode.PROCEDURAL -> when (config.scene) {
                ProceduralScene.MATRIX_RAIN -> computeMatrixRain(t, config)
                ProceduralScene.PLASMA_WAVE -> computePlasmaWave(t, config)
                ProceduralScene.SPINNING_TORUS -> computeSpinningTorus(t, config, grid)
                ProceduralScene.CYBER_FIRE -> computeCyberFire(t, config)
                ProceduralScene.WARP_STARFIELD -> computeWarpStarfield(t, config)
                ProceduralScene.TERRAIN_WAVES -> computeTerrainWaves(t, config)
            }

            AsciiMode.PHOTO -> computePhotoAscii(t, config, photoSource, grid)
        }

        if (config.touchRipple) {
            applyTouchRipples(timeSeconds, config)
        }

        // Clamp and ensure valid colors for any empty slots
        val bg = config.palette.bgHex
        for (i in 0 until total) {
            if (chars[i] == ' ' || intensities[i] <= 0.01f) {
                chars[i] = ' '
                colors[i] = bg
            }
        }
    }

    private fun ensureBuffers(c: Int, r: Int) {
        if (cols != c || rows != r || chars.size != c * r) {
            cols = c
            rows = r
            val size = c * r
            chars = CharArray(size)
            intensities = FloatArray(size)
            colors = IntArray(size)
            zBuffer = FloatArray(size)
        }
    }

    private fun computeMatrixRain(t: Float, config: AsciiConfig) {
        val ramp = config.characterSet.ramp
        val usableLen = max(1, ramp.length - 1)
        val palette = config.palette
        val contrast = config.contrast

        for (x in 0 until cols) {
            val colSpeed1 = 5.5f + hashFloat(x * 19 + 7) * 9.5f
            val phase1 = hashFloat(x * 37 + 13) * (rows + 22f)
            val trail1 = 7f + hashFloat(x * 53 + 29) * (rows * 0.55f)
            val period1 = rows + trail1 + 6f
            val head1 = ((t * colSpeed1 + phase1) % period1) - 2f

            val colSpeed2 = 4.0f + hashFloat(x * 71 + 41) * 7.5f
            val phase2 = hashFloat(x * 89 + 5) * (rows + 28f)
            val trail2 = 5f + hashFloat(x * 101 + 17) * (rows * 0.42f)
            val period2 = rows + trail2 + 12f
            val head2 = ((t * colSpeed2 + phase2) % period2) - 4f

            for (y in 0 until rows) {
                var intensity = 0f
                var isHead = false

                val d1 = head1 - y
                if (d1 >= 0f && d1 < trail1) {
                    val v = (1f - d1 / trail1).pow(1.45f)
                    if (d1 < 1.15f) isHead = true
                    intensity = max(intensity, v)
                }

                val d2 = head2 - y
                if (d2 >= 0f && d2 < trail2) {
                    val v = (1f - d2 / trail2).pow(1.65f) * 0.85f
                    if (d2 < 1.05f && v >= intensity) isHead = true
                    intensity = max(intensity, v)
                }

                if (intensity > 0.04f) {
                    val boosted = if (isHead) 1.0f else (intensity * contrast).coerceIn(0f, 0.94f)
                    // Characters mutate gently over time, faster near the glowing head
                    val tickRate = if (isHead) 14f else 2.6f
                    val tick = floor(t * tickRate + hashFloat(x * 131 + y * 17) * 9f).toInt()
                    val charIdx = 1 + (abs(hashInt(x * 73 + y * 41 + tick * 29)) % usableLen)
                    val idx = y * cols + x
                    chars[idx] = ramp[charIdx]
                    intensities[idx] = boosted
                    colors[idx] = palette.colorForIntensity(boosted)
                }
            }
        }
    }

    private fun computePlasmaWave(t: Float, config: AsciiConfig) {
        val ramp = config.characterSet.ramp
        val palette = config.palette
        val contrast = config.contrast
        val invCols = 1f / max(1, cols).toFloat()
        val invRows = 1f / max(1, rows).toFloat()

        val cx = 0.5f + 0.32f * sin(t * 0.75f)
        val cy = 0.5f + 0.32f * cos(t * 0.62f)

        for (y in 0 until rows) {
            val ny = y * invRows
            val rowOffset = y * cols
            for (x in 0 until cols) {
                val nx = x * invCols
                val v1 = sin(nx * 9.5f + t * 1.4f)
                val v2 = sin((nx * 6.5f + ny * 7.5f) - t * 1.1f)
                val v3 = sin(hypot(nx - cx, ny - cy) * 14.0f - t * 2.1f)
                val v4 = cos((ny * 10.0f - nx * 4.0f) + sin(t * 0.9f) * 2.5f)

                var value = ((v1 + v2 + v3 + v4) * 0.25f + 1f) * 0.5f
                value = applyContrast(value, contrast, config.invertLuminance)

                val idx = rowOffset + x
                val ch = glyphForIntensity(ramp, value)
                chars[idx] = ch
                intensities[idx] = value
                colors[idx] = palette.colorForIntensity(value)
            }
        }
    }

    private fun computeSpinningTorus(t: Float, config: AsciiConfig, grid: GridDimensions) {
        val ramp = config.characterSet.ramp
        val palette = config.palette
        val contrast = config.contrast
        zBuffer.fill(0f)

        // Subtle star dust backdrop so the obsidian void feels alive
        for (i in 0 until 26) {
            val sx = (hashFloat(i * 43 + 5) * cols).toInt().coerceIn(0, cols - 1)
            val sy = (hashFloat(i * 67 + 19) * rows).toInt().coerceIn(0, rows - 1)
            val pulse = 0.16f + 0.14f * sin(t * 2.1f + i * 1.7f)
            val idx = sy * cols + sx
            chars[idx] = '.'
            intensities[idx] = pulse
            colors[idx] = palette.colorForIntensity(pulse)
        }

        val a = t * 1.05f
        val b = t * 0.58f
        val sinA = sin(a)
        val cosA = cos(a)
        val sinB = sin(b)
        val cosB = cos(b)

        val r1 = 1.05f
        val r2 = 2.15f
        val k2 = 5.2f

        val charAspect = grid.cellHeight / grid.cellWidth
        val minSpan = min(cols.toFloat(), rows.toFloat() * charAspect)
        val k1X = minSpan * k2 * 0.36f / (r1 + r2)
        val k1Y = k1X / charAspect

        val halfW = cols * 0.5f
        val halfH = rows * 0.5f

        val thetaStep = 0.075f
        val phiStep = 0.032f
        val twoPi = (2.0 * PI).toFloat()

        var theta = 0f
        while (theta < twoPi) {
            val cosTheta = cos(theta)
            val sinTheta = sin(theta)
            val circleX = r2 + r1 * cosTheta
            val circleY = r1 * sinTheta

            var phi = 0f
            while (phi < twoPi) {
                val cosPhi = cos(phi)
                val sinPhi = sin(phi)

                val x3d = circleX * (cosB * cosPhi + sinA * sinB * sinPhi) - circleY * cosA * sinB
                val y3d = circleX * (sinB * cosPhi - sinA * cosB * sinPhi) + circleY * cosA * cosB
                val z3d = k2 + cosA * circleX * sinPhi + circleY * sinA
                val ooz = 1f / z3d

                val xp = (halfW + k1X * ooz * x3d).toInt()
                val yp = (halfH - k1Y * ooz * y3d).toInt()

                if (xp in 0 until cols && yp in 0 until rows) {
                    val luminance =
                        cosPhi * cosTheta * sinB -
                            cosA * cosTheta * sinPhi -
                            sinA * sinTheta +
                            cosB * (cosA * sinTheta - cosTheta * sinA * sinPhi)

                    val idx = yp * cols + xp
                    if (ooz > zBuffer[idx]) {
                        zBuffer[idx] = ooz
                        val raw = ((luminance + 0.38f) / 1.85f).coerceIn(0.08f, 1f)
                        val shaded = applyContrast(raw, contrast, config.invertLuminance)
                            .coerceIn(0.10f, 1f)
                        chars[idx] = glyphForIntensity(ramp, shaded)
                        intensities[idx] = shaded
                        colors[idx] = palette.colorForIntensity(shaded)
                    }
                }
                phi += phiStep
            }
            theta += thetaStep
        }
    }

    private fun computeCyberFire(t: Float, config: AsciiConfig) {
        val ramp = config.characterSet.ramp
        val palette = config.palette
        val contrast = config.contrast
        val invCols = 1f / max(1, cols).toFloat()
        val invRows = 1f / max(1, rows).toFloat()

        for (y in 0 until rows) {
            // heightFactor = 1.0 at bottom, 0.0 at top
            val heightFromBottom = 1f - (y * invRows)
            val rowOffset = y * cols
            for (x in 0 until cols) {
                val nx = x * invCols
                // Rising turbulent multi-frequency flames
                val warp = sin(nx * 11f + t * 2.4f) * 0.08f +
                    cos(nx * 23f - t * 3.8f) * 0.04f
                val riseY = heightFromBottom * 6.5f - t * 4.8f
                val n1 = sin(nx * 14f + sin(riseY) * 1.4f + t * 1.2f)
                val n2 = cos(nx * 26f - riseY * 1.6f + cos(t * 2.5f))
                val n3 = sin((nx * 9f + riseY * 2.1f) + warp * 12f)
                val turbulence = ((n1 * 0.45f + n2 * 0.35f + n3 * 0.20f) + 1f) * 0.5f

                // Center flames slightly taller than sides
                val centerBias = 1f - abs(nx - 0.5f) * 0.48f
                var heat = (heightFromBottom.pow(1.22f) * 1.18f * centerBias) +
                    (turbulence - 0.45f) * (0.58f * heightFromBottom + 0.12f)

                // Rising drifting ember sparks
                val sparkPhase = ((y + t * (10f + hashFloat(x * 29) * 8f)) % max(8, rows))
                if (sparkPhase < 1.1f && hashFloat(x * 73 + floor(t * 3f).toInt()) > 0.84f) {
                    heat = max(heat, 0.72f * (0.4f + heightFromBottom * 0.6f))
                }

                heat = applyContrast(heat, contrast, config.invertLuminance)
                if (heat > 0.07f) {
                    val idx = rowOffset + x
                    chars[idx] = glyphForIntensity(ramp, heat)
                    intensities[idx] = heat
                    colors[idx] = palette.colorForIntensity(heat)
                }
            }
        }
    }

    private fun computeWarpStarfield(t: Float, config: AsciiConfig) {
        val ramp = config.characterSet.ramp
        val palette = config.palette
        val halfW = cols * 0.5f
        val halfH = rows * 0.5f
        val scale = max(cols, rows) * 0.55f

        for (i in 0 until STAR_COUNT) {
            val z = ((starZ[i] - t * 0.62f) % 1f + 1f) % 1f
            val safeZ = z.coerceAtLeast(0.03f)
            val prevZ = (safeZ + 0.09f).coerceAtMost(1f)

            val sx = starX[i]
            val sy = starY[i]

            // Draw 4-sample velocity streak from tail to head
            for (step in 0..3) {
                val frac = step / 3f
                val sampleZ = prevZ + (safeZ - prevZ) * frac
                val px = (halfW + (sx / sampleZ) * scale * 0.65f).toInt()
                val py = (halfH + (sy / sampleZ) * scale * 0.48f).toInt()

                if (px in 0 until cols && py in 0 until rows) {
                    val proximity = (1f - sampleZ).pow(1.35f)
                    val intensity = (proximity * (0.35f + 0.65f * frac) * config.contrast)
                        .coerceIn(0.08f, 1f)
                    val idx = py * cols + px
                    if (intensity > intensities[idx]) {
                        intensities[idx] = intensity
                        chars[idx] = glyphForIntensity(ramp, intensity)
                        colors[idx] = palette.colorForIntensity(intensity)
                    }
                }
            }
        }
    }

    private fun computeTerrainWaves(t: Float, config: AsciiConfig) {
        val ramp = config.characterSet.ramp
        val palette = config.palette
        val slices = 20

        // Horizon stars
        val horizonRow = (rows * 0.24f).toInt().coerceIn(2, rows / 2)
        for (i in 0 until 24) {
            val sx = (hashFloat(i * 61 + 11) * cols).toInt().coerceIn(0, cols - 1)
            val sy = (hashFloat(i * 83 + 23) * horizonRow).toInt().coerceIn(0, horizonRow - 1)
            val twinkle = 0.22f + 0.28f * sin(t * 2.4f + i * 1.9f)
            val idx = sy * cols + sx
            chars[idx] = if (twinkle > 0.42f) '+' else '.'
            intensities[idx] = twinkle
            colors[idx] = palette.colorForIntensity(twinkle)
        }

        // Draw terrain ridges from far horizon to foreground
        for (s in 0 until slices) {
            val depth = (s + 1).toFloat() / slices.toFloat() // 0 = far, 1 = near
            val perspective = depth.pow(1.55f)
            val baseRow = horizonRow + perspective * (rows - horizonRow - 1)
            val ridgeIntensity = (0.28f + depth * 0.72f).coerceIn(0f, 1f)

            for (x in 0 until cols) {
                val nx = (x.toFloat() / max(1, cols) - 0.5f) * (1.8f + (1f - depth) * 2.6f)
                val zCoord = depth * 7.0f - t * 1.9f
                val wave =
                    sin(nx * 4.5f + zCoord) * 0.55f +
                        cos(nx * 8.0f - zCoord * 0.7f) * 0.30f +
                        sin((nx * nx) * 2.2f + zCoord * 1.2f) * 0.25f

                // Canyon valley dip in center, higher peaks on flanks
                val ridgeHeight = (wave + abs(nx) * 0.38f) * (rows * 0.085f) * (0.45f + depth * 0.75f)
                val crestRow = (baseRow - ridgeHeight).toInt()

                // Clear occluded area below crest
                val fillEnd = min(rows - 1, (baseRow + 3).toInt())
                for (r in max(0, crestRow + 1)..fillEnd) {
                    val idx = r * cols + x
                    val shade = (ridgeIntensity * 0.22f).coerceIn(0.05f, 0.35f)
                    chars[idx] = if ((x + s) % 4 == 0) ':' else ' '
                    intensities[idx] = if ((x + s) % 4 == 0) shade else 0f
                    colors[idx] = palette.colorForIntensity(shade)
                }

                if (crestRow in 0 until rows) {
                    val idx = crestRow * cols + x
                    val boosted = (ridgeIntensity * config.contrast).coerceIn(0.15f, 1f)
                    chars[idx] = glyphForIntensity(ramp, boosted)
                    intensities[idx] = boosted
                    colors[idx] = palette.colorForIntensity(boosted)
                }
            }
        }
    }

    private fun computePhotoAscii(
        t: Float,
        config: AsciiConfig,
        photo: PhotoAsciiSource?,
        grid: GridDimensions
    ) {
        if (photo == null) {
            computePlasmaWave(t, config)
            return
        }

        val ramp = config.characterSet.ramp
        val usableLen = max(1, ramp.length - 1)
        val palette = config.palette
        val contrast = config.contrast

        // Aspect-fill UV mapping so portraits never stretch regardless of canvas ratio
        val canvasAspect = (cols * grid.cellWidth) / max(1f, rows * grid.cellHeight)
        val photoAspect = photo.width.toFloat() / max(1, photo.height).toFloat()
        var scaleU = 1f
        var scaleV = 1f
        if (canvasAspect > photoAspect) {
            scaleV = photoAspect / canvasAspect
        } else {
            scaleU = canvasAspect / photoAspect
        }
        val offsetU = (1f - scaleU) * 0.5f
        val offsetV = (1f - scaleV) * 0.5f

        val scanY = ((t * 0.38f) % 1.35f) - 0.175f
        val glitchBurst = sin(t * 7.5f) * sin(t * 19.3f) > 0.72f
        val glitchBandY = hashFloat(floor(t * 6f).toInt() * 37)

        for (y in 0 until rows) {
            val ny = y.toFloat() / max(1, rows - 1).toFloat()
            val rowOffset = y * cols

            val glitchShiftX = if (
                config.photoMotion == PhotoMotionMode.GLITCH_DRIFT &&
                glitchBurst &&
                abs(ny - glitchBandY) < 0.085f
            ) {
                (hashFloat(y * 19 + floor(t * 12f).toInt()) - 0.5f) * 0.14f
            } else {
                0f
            }

            for (x in 0 until cols) {
                val nx = x.toFloat() / max(1, cols - 1).toFloat()

                var sampleNx = nx + glitchShiftX
                var sampleNy = ny

                if (config.photoMotion == PhotoMotionMode.WAVE_RIPPLE) {
                    sampleNx += sin(ny * 10f - t * 3.1f) * 0.022f
                    sampleNy += cos(nx * 8f + t * 2.4f) * 0.015f
                }

                val u = (offsetU + sampleNx * scaleU).coerceIn(0f, 1f)
                val v = (offsetV + sampleNy * scaleV).coerceIn(0f, 1f)

                var lum = photo.sampleLuminance(u, v)
                lum = applyContrast(lum, contrast, config.invertLuminance)

                var glyphJitter = 0
                var glowBoost = 0f

                when (config.photoMotion) {
                    PhotoMotionMode.SCANLINE_PULSE -> {
                        val dist = abs(ny - scanY)
                        if (dist < 0.12f) {
                            glowBoost = ((1f - dist / 0.12f).pow(1.8f)) * 0.45f
                            lum = (lum + glowBoost * (0.35f + lum * 0.65f)).coerceIn(0f, 1f)
                        }
                    }

                    PhotoMotionMode.MATRIX_SHIMMER -> {
                        val wave = sin(nx * 8f + ny * 12f - t * 3.2f) * 0.12f
                        lum = (lum + wave * lum).coerceIn(0f, 1f)
                        if (lum > 0.15f) {
                            val tick = floor(t * 6f + hashFloat(x * 59 + y * 23) * 10f).toInt()
                            glyphJitter = (hashInt(x * 17 + y * 31 + tick) % 3)
                        }
                    }

                    PhotoMotionMode.WAVE_RIPPLE -> {
                        val highlight = sin(ny * 14f - t * 4.0f) * 0.08f
                        lum = (lum + highlight * lum).coerceIn(0f, 1f)
                    }

                    PhotoMotionMode.GLITCH_DRIFT -> {
                        if (abs(glitchShiftX) > 0.001f) {
                            glowBoost = 0.25f
                            lum = (lum + 0.22f).coerceIn(0f, 1f)
                            glyphJitter = 2
                        }
                    }

                    PhotoMotionMode.STATIC_CRISP -> {
                        val microFlicker = sin(t * 5.0f + y * 0.5f) * 0.02f
                        lum = (lum + microFlicker * lum).coerceIn(0f, 1f)
                    }
                }

                if (lum > 0.045f) {
                    val baseIndex = (lum * usableLen).toInt().coerceIn(1, usableLen)
                    val charIndex = (baseIndex + glyphJitter).coerceIn(1, usableLen)
                    val idx = rowOffset + x
                    chars[idx] = ramp[charIndex]
                    intensities[idx] = lum

                    colors[idx] = if (config.usePhotoOriginalColors) {
                        boostPhotoColor(photo.sampleColor(u, v), lum, glowBoost)
                    } else {
                        palette.colorForIntensity(lum)
                    }
                }
            }
        }
    }

    private fun applyTouchRipples(currentTimeSec: Float, config: AsciiConfig) {
        val activeRipples: List<TouchRipple>
        synchronized(ripples) {
            ripples.removeAll { currentTimeSec - it.startTimeSec > RIPPLE_DURATION_SEC }
            if (ripples.isEmpty()) return
            activeRipples = ArrayList(ripples)
        }

        val ramp = config.characterSet.ramp
        val palette = config.palette
        val invCols = 1f / max(1, cols - 1).toFloat()
        val invRows = 1f / max(1, rows - 1).toFloat()

        for (ripple in activeRipples) {
            val age = currentTimeSec - ripple.startTimeSec
            val progress = (age / RIPPLE_DURATION_SEC).coerceIn(0f, 1f)
            val radius = progress * 0.55f
            val fade = (1f - progress).pow(1.4f)

            for (y in 0 until rows) {
                val ny = y * invRows
                val dy = ny - ripple.ny
                if (abs(dy) > radius + 0.12f) continue
                val rowOffset = y * cols
                for (x in 0 until cols) {
                    val nx = x * invCols
                    val dx = nx - ripple.nx
                    val dist = sqrt(dx * dx + dy * dy)
                    val ringDelta = abs(dist - radius)
                    if (ringDelta < 0.085f) {
                        val wave = exp(-(ringDelta * ringDelta) / 0.0018f) * fade
                        if (wave > 0.06f) {
                            val idx = rowOffset + x
                            val boosted = (intensities[idx] + wave * 0.85f).coerceIn(0f, 1f)
                            intensities[idx] = boosted
                            chars[idx] = glyphForIntensity(ramp, boosted)
                            colors[idx] = palette.colorForIntensity(boosted)
                        }
                    }
                }
            }
        }
    }

    private fun applyContrast(value: Float, contrast: Float, invert: Boolean): Float {
        val base = if (invert) 1f - value else value
        return ((base - 0.5f) * contrast + 0.5f).coerceIn(0f, 1f)
    }

    private fun glyphForIntensity(ramp: String, intensity: Float): Char {
        if (intensity <= 0.03f || ramp.isEmpty()) return ' '
        val index = (intensity * (ramp.length - 1)).toInt().coerceIn(0, ramp.length - 1)
        return ramp[index]
    }

    private fun boostPhotoColor(pixel: Int, lum: Float, glowBoost: Float): Int {
        val factor = (0.72f + lum * 0.55f + glowBoost).coerceIn(0.4f, 1.65f)
        val r = (((pixel ushr 16) and 0xFF) * factor + glowBoost * 95f).toInt().coerceIn(0, 255)
        val g = (((pixel ushr 8) and 0xFF) * factor + glowBoost * 120f).toInt().coerceIn(0, 255)
        val b = ((pixel and 0xFF) * factor + glowBoost * 110f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun hashFloat(seed: Int): Float {
        val n = hashInt(seed)
        return (n and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()
    }

    private fun hashInt(seed: Int): Int {
        var x = seed
        x = (x xor (x ushr 16)) * 0x45d9f3b
        x = (x xor (x ushr 16)) * 0x45d9f3b
        x = x xor (x ushr 16)
        return x
    }

    companion object {
        private const val STAR_COUNT = 140
        private const val MAX_RIPPLES = 6
        private const val RIPPLE_DURATION_SEC = 0.95f
    }
}
