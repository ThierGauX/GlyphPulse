package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AsciiCharacterSet
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import com.example.model.AsciiPalette
import com.example.model.PhotoMotionMode
import com.example.model.ProceduralScene
import com.example.model.SamplePhotoSubject

@Entity(tableName = "wallpaper_presets")
data class WallpaperPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val mode: String,
    val scene: String,
    val photoMotion: String,
    val photoSourceKey: String,
    val usePhotoOriginalColors: Boolean,
    val characterSet: String,
    val palette: String,
    val density: Float,
    val speed: Float,
    val contrast: Float,
    val invertLuminance: Boolean,
    val crtScanlines: Boolean,
    val phosphorGlow: Boolean,
    val touchRipple: Boolean
) {
    fun toAsciiConfig(): AsciiConfig {
        return AsciiConfig(
            mode = enumValueOrDefault(mode, AsciiMode.PROCEDURAL),
            scene = enumValueOrDefault(scene, ProceduralScene.MATRIX_RAIN),
            photoMotion = enumValueOrDefault(photoMotion, PhotoMotionMode.SCANLINE_PULSE),
            photoSourceKey = photoSourceKey.ifBlank { SamplePhotoSubject.CYBER_SKULL.key },
            usePhotoOriginalColors = usePhotoOriginalColors,
            characterSet = enumValueOrDefault(characterSet, AsciiCharacterSet.KATAKANA),
            palette = enumValueOrDefault(palette, AsciiPalette.PHOSPHOR_GREEN),
            density = density.coerceIn(0f, 1f),
            speed = speed.coerceIn(0.25f, 2.5f),
            contrast = contrast.coerceIn(0.6f, 2.0f),
            invertLuminance = invertLuminance,
            crtScanlines = crtScanlines,
            phosphorGlow = phosphorGlow,
            touchRipple = touchRipple
        )
    }

    companion object {
        fun fromConfig(
            name: String,
            config: AsciiConfig,
            isBuiltIn: Boolean = false
        ): WallpaperPresetEntity {
            return WallpaperPresetEntity(
                name = name.trim(),
                isBuiltIn = isBuiltIn,
                createdAt = System.currentTimeMillis(),
                mode = config.mode.name,
                scene = config.scene.name,
                photoMotion = config.photoMotion.name,
                photoSourceKey = config.photoSourceKey,
                usePhotoOriginalColors = config.usePhotoOriginalColors,
                characterSet = config.characterSet.name,
                palette = config.palette.name,
                density = config.density,
                speed = config.speed,
                contrast = config.contrast,
                invertLuminance = config.invertLuminance,
                crtScanlines = config.crtScanlines,
                phosphorGlow = config.phosphorGlow,
                touchRipple = config.touchRipple
            )
        }

        private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, fallback: T): T {
            return try {
                enumValueOf<T>(name)
            } catch (_: Exception) {
                fallback
            }
        }
    }
}
