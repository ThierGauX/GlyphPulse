package com.example.model

import android.graphics.Color
import androidx.annotation.DrawableRes
import com.example.R

enum class AsciiMode(val label: String) {
    PROCEDURAL("Procedural"),
    PHOTO("Photo")
}

enum class ProceduralScene(
    val displayName: String,
    val shortCode: String,
    val subtitle: String
) {
    MATRIX_RAIN("Matrix Rain", "RAIN", "Cascading phosphor streams"),
    PLASMA_WAVE("Plasma Wave", "PLSM", "Multi-harmonic wave field"),
    SPINNING_TORUS("3D Torus", "3D-T", "Rotating lit 3D donut"),
    CYBER_FIRE("Cyber Fire", "FIRE", "Rising cellular heat flames"),
    WARP_STARFIELD("Warp Stars", "WARP", "Hyperspace depth streaks"),
    TERRAIN_WAVES("Terrain", "GRID", "Undulating synth ridges")
}

enum class PhotoMotionMode(
    val displayName: String,
    val shortCode: String
) {
    SCANLINE_PULSE("Scanline", "SCAN"),
    MATRIX_SHIMMER("Shimmer", "SHMR"),
    WAVE_RIPPLE("Ripple", "WAVE"),
    GLITCH_DRIFT("Glitch", "GLCH"),
    STATIC_CRISP("Crisp", "STIL")
}

enum class AsciiCharacterSet(
    val displayName: String,
    val ramp: String,
    val previewGlyphs: String
) {
    STANDARD("Standard", " .:-=+*#%@", ".:-=+*#%@"),
    DENSE("Dense", " .'^\",:;Il!i><~+_-?][}{1)(|/tfjrxnuvczXYUJCLQ0OZmwqpdbkhao*#MW&8%B@$", ".,:;!i#MW@"),
    BLOCKS("Blocks", " ░▒▓█", "░▒▓█▓▒░"),
    BINARY("Binary", " 01", "01011010"),
    KATAKANA("Matrix", " ･ｰｱｲｳｴｵｶｷｸｹｺｻｼｽｾｿ01", "ｱｲｳｴｵ01"),
    BRAILLE("Braille", " ⠁⠃⠇⠏⠟⠿⡿⣿", "⠁⠃⠇⠏⠟⠿⣿")
}

enum class AsciiPalette(
    val displayName: String,
    val bgHex: Int,
    val lowHex: Int,
    val midHex: Int,
    val highHex: Int,
    val peakHex: Int
) {
    PHOSPHOR_GREEN(
        displayName = "Phosphor",
        bgHex = 0xFF040706.toInt(),
        lowHex = 0xFF0A3A22.toInt(),
        midHex = 0xFF00C466.toInt(),
        highHex = 0xFF00FF88.toInt(),
        peakHex = 0xFFDCFFEE.toInt()
    ),
    ELECTRIC_CYAN(
        displayName = "Cyan",
        bgHex = 0xFF04070C.toInt(),
        lowHex = 0xFF09364F.toInt(),
        midHex = 0xFF00B2DC.toInt(),
        highHex = 0xFF00E5FF.toInt(),
        peakHex = 0xFFE0FCFF.toInt()
    ),
    CRT_AMBER(
        displayName = "Amber",
        bgHex = 0xFF0A0702.toInt(),
        lowHex = 0xFF4F2B00.toInt(),
        midHex = 0xFFDE7A08.toInt(),
        highHex = 0xFFFFB020.toInt(),
        peakHex = 0xFFFFF4C7.toInt()
    ),
    SYNTHWAVE_MAGENTA(
        displayName = "Magenta",
        bgHex = 0xFF0A040C.toInt(),
        lowHex = 0xFF4D0D52.toInt(),
        midHex = 0xFFD91E85.toInt(),
        highHex = 0xFFFF3D9A.toInt(),
        peakHex = 0xFFFFD9EE.toInt()
    ),
    ICE_MONO(
        displayName = "Ice Mono",
        bgHex = 0xFF06080B.toInt(),
        lowHex = 0xFF2B3442.toInt(),
        midHex = 0xFF8A9AB0.toInt(),
        highHex = 0xFFDCE5F0.toInt(),
        peakHex = 0xFFFFFFFF.toInt()
    ),
    SOLAR_FIRE(
        displayName = "Thermal",
        bgHex = 0xFF0B0403.toInt(),
        lowHex = 0xFF6B1105.toInt(),
        midHex = 0xFFE84C12.toInt(),
        highHex = 0xFFFFA61C.toInt(),
        peakHex = 0xFFFFF8BD.toInt()
    );

    fun colorForIntensity(intensity: Float): Int {
        val clamped = intensity.coerceIn(0f, 1f)
        return when {
            clamped < 0.35f -> lerpColor(lowHex, midHex, clamped / 0.35f)
            clamped < 0.78f -> lerpColor(midHex, highHex, (clamped - 0.35f) / 0.43f)
            else -> lerpColor(highHex, peakHex, (clamped - 0.78f) / 0.22f)
        }
    }

    companion object {
        private fun lerpColor(start: Int, end: Int, t: Float): Int {
            val f = t.coerceIn(0f, 1f)
            val sr = (start ushr 16) and 0xFF
            val sg = (start ushr 8) and 0xFF
            val sb = start and 0xFF
            val er = (end ushr 16) and 0xFF
            val eg = (end ushr 8) and 0xFF
            val eb = end and 0xFF
            val r = (sr + (er - sr) * f).toInt().coerceIn(0, 255)
            val g = (sg + (eg - sg) * f).toInt().coerceIn(0, 255)
            val b = (sb + (eb - sb) * f).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}

enum class SamplePhotoSubject(
    val key: String,
    val displayName: String,
    @DrawableRes val drawableRes: Int
) {
    CYBER_SKULL("sample:CYBER_SKULL", "Cyber Skull", R.drawable.img_sample_cyber_skull_1797086956452),
    NEON_MOUNTAIN("sample:NEON_MOUNTAIN", "Neon Peak", R.drawable.img_sample_neon_mountain_1797086959331),
    SYNTH_ASTRONAUT("sample:SYNTH_ASTRONAUT", "Astro Visor", R.drawable.img_sample_synth_astronaut_1797086957686);

    companion object {
        fun fromKey(key: String?): SamplePhotoSubject? = entries.firstOrNull { it.key == key }
    }
}

data class AsciiConfig(
    val mode: AsciiMode = AsciiMode.PROCEDURAL,
    val scene: ProceduralScene = ProceduralScene.MATRIX_RAIN,
    val photoMotion: PhotoMotionMode = PhotoMotionMode.SCANLINE_PULSE,
    val photoSourceKey: String = SamplePhotoSubject.CYBER_SKULL.key,
    val usePhotoOriginalColors: Boolean = true,
    val characterSet: AsciiCharacterSet = AsciiCharacterSet.KATAKANA,
    val palette: AsciiPalette = AsciiPalette.PHOSPHOR_GREEN,
    val density: Float = 0.55f,          // 0.0 (large bold) .. 1.0 (ultra fine)
    val speed: Float = 1.0f,             // 0.25 .. 2.5
    val contrast: Float = 1.15f,         // 0.6 .. 2.0
    val invertLuminance: Boolean = false,
    val crtScanlines: Boolean = true,
    val phosphorGlow: Boolean = true,
    val touchRipple: Boolean = true
)
