package com.example.data

import com.example.model.AsciiCharacterSet
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import com.example.model.AsciiPalette
import com.example.model.PhotoMotionMode
import com.example.model.ProceduralScene
import com.example.model.SamplePhotoSubject
import kotlinx.coroutines.flow.Flow

class PresetRepository(private val dao: WallpaperPresetDao) {

    val allPresets: Flow<List<WallpaperPresetEntity>> = dao.observeAllPresets()

    suspend fun ensureSeeded() {
        if (dao.getCount() == 0) {
            dao.insertAll(defaultStarterPresets())
        }
    }

    suspend fun savePreset(name: String, config: AsciiConfig): Long {
        return dao.insert(WallpaperPresetEntity.fromConfig(name = name, config = config, isBuiltIn = false))
    }

    suspend fun deletePreset(id: Long) {
        dao.deleteById(id)
    }

    private fun defaultStarterPresets(): List<WallpaperPresetEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            WallpaperPresetEntity.fromConfig(
                name = "Obsidian Rain",
                config = AsciiConfig(
                    mode = AsciiMode.PROCEDURAL,
                    scene = ProceduralScene.MATRIX_RAIN,
                    characterSet = AsciiCharacterSet.KATAKANA,
                    palette = AsciiPalette.PHOSPHOR_GREEN,
                    density = 0.56f,
                    speed = 1.05f,
                    contrast = 1.18f,
                    crtScanlines = true,
                    phosphorGlow = true
                ),
                isBuiltIn = true
            ).copy(createdAt = now - 6_000),
            WallpaperPresetEntity.fromConfig(
                name = "Neon Torus",
                config = AsciiConfig(
                    mode = AsciiMode.PROCEDURAL,
                    scene = ProceduralScene.SPINNING_TORUS,
                    characterSet = AsciiCharacterSet.STANDARD,
                    palette = AsciiPalette.ELECTRIC_CYAN,
                    density = 0.68f,
                    speed = 1.0f,
                    contrast = 1.25f,
                    crtScanlines = true,
                    phosphorGlow = true
                ),
                isBuiltIn = true
            ).copy(createdAt = now - 5_000),
            WallpaperPresetEntity.fromConfig(
                name = "Plasma Rift",
                config = AsciiConfig(
                    mode = AsciiMode.PROCEDURAL,
                    scene = ProceduralScene.PLASMA_WAVE,
                    characterSet = AsciiCharacterSet.BLOCKS,
                    palette = AsciiPalette.SYNTHWAVE_MAGENTA,
                    density = 0.52f,
                    speed = 0.9f,
                    contrast = 1.2f,
                    crtScanlines = true,
                    phosphorGlow = true
                ),
                isBuiltIn = true
            ).copy(createdAt = now - 4_000),
            WallpaperPresetEntity.fromConfig(
                name = "Inferno Core",
                config = AsciiConfig(
                    mode = AsciiMode.PROCEDURAL,
                    scene = ProceduralScene.CYBER_FIRE,
                    characterSet = AsciiCharacterSet.DENSE,
                    palette = AsciiPalette.SOLAR_FIRE,
                    density = 0.62f,
                    speed = 1.15f,
                    contrast = 1.28f,
                    crtScanlines = true,
                    phosphorGlow = true
                ),
                isBuiltIn = true
            ).copy(createdAt = now - 3_000),
            WallpaperPresetEntity.fromConfig(
                name = "Hyperdrive",
                config = AsciiConfig(
                    mode = AsciiMode.PROCEDURAL,
                    scene = ProceduralScene.WARP_STARFIELD,
                    characterSet = AsciiCharacterSet.BRAILLE,
                    palette = AsciiPalette.ICE_MONO,
                    density = 0.60f,
                    speed = 1.25f,
                    contrast = 1.22f,
                    crtScanlines = false,
                    phosphorGlow = true
                ),
                isBuiltIn = true
            ).copy(createdAt = now - 2_000),
            WallpaperPresetEntity.fromConfig(
                name = "Cyber Skull Scan",
                config = AsciiConfig(
                    mode = AsciiMode.PHOTO,
                    photoMotion = PhotoMotionMode.SCANLINE_PULSE,
                    photoSourceKey = SamplePhotoSubject.CYBER_SKULL.key,
                    usePhotoOriginalColors = true,
                    characterSet = AsciiCharacterSet.DENSE,
                    palette = AsciiPalette.ELECTRIC_CYAN,
                    density = 0.72f,
                    speed = 1.0f,
                    contrast = 1.24f,
                    crtScanlines = true,
                    phosphorGlow = true
                ),
                isBuiltIn = true
            ).copy(createdAt = now - 1_000)
        )
    }
}
