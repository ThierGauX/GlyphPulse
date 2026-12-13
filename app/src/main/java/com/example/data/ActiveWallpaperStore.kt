package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AsciiCharacterSet
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import com.example.model.AsciiPalette
import com.example.model.PhotoMotionMode
import com.example.model.ProceduralScene
import com.example.model.SamplePhotoSubject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wallpaperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "glyphpulse_active_wallpaper"
)

class ActiveWallpaperStore(private val context: Context) {

    val activeConfigFlow: Flow<AsciiConfig> = context.wallpaperDataStore.data.map { prefs ->
        AsciiConfig(
            mode = enumOrDefault(prefs[KEY_MODE], AsciiMode.PROCEDURAL),
            scene = enumOrDefault(prefs[KEY_SCENE], ProceduralScene.MATRIX_RAIN),
            photoMotion = enumOrDefault(prefs[KEY_PHOTO_MOTION], PhotoMotionMode.SCANLINE_PULSE),
            photoSourceKey = prefs[KEY_PHOTO_SOURCE] ?: SamplePhotoSubject.CYBER_SKULL.key,
            usePhotoOriginalColors = prefs[KEY_PHOTO_COLORS] ?: true,
            characterSet = enumOrDefault(prefs[KEY_CHAR_SET], AsciiCharacterSet.KATAKANA),
            palette = enumOrDefault(prefs[KEY_PALETTE], AsciiPalette.PHOSPHOR_GREEN),
            density = (prefs[KEY_DENSITY] ?: 0.56f).coerceIn(0f, 1f),
            speed = (prefs[KEY_SPEED] ?: 1.0f).coerceIn(0.25f, 2.5f),
            contrast = (prefs[KEY_CONTRAST] ?: 1.18f).coerceIn(0.6f, 2.0f),
            invertLuminance = prefs[KEY_INVERT] ?: false,
            crtScanlines = prefs[KEY_SCANLINES] ?: true,
            phosphorGlow = prefs[KEY_GLOW] ?: true,
            touchRipple = prefs[KEY_RIPPLE] ?: true
        )
    }

    suspend fun saveActiveConfig(config: AsciiConfig) {
        context.wallpaperDataStore.edit { prefs ->
            prefs[KEY_MODE] = config.mode.name
            prefs[KEY_SCENE] = config.scene.name
            prefs[KEY_PHOTO_MOTION] = config.photoMotion.name
            prefs[KEY_PHOTO_SOURCE] = config.photoSourceKey
            prefs[KEY_PHOTO_COLORS] = config.usePhotoOriginalColors
            prefs[KEY_CHAR_SET] = config.characterSet.name
            prefs[KEY_PALETTE] = config.palette.name
            prefs[KEY_DENSITY] = config.density
            prefs[KEY_SPEED] = config.speed
            prefs[KEY_CONTRAST] = config.contrast
            prefs[KEY_INVERT] = config.invertLuminance
            prefs[KEY_SCANLINES] = config.crtScanlines
            prefs[KEY_GLOW] = config.phosphorGlow
            prefs[KEY_RIPPLE] = config.touchRipple
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, fallback: T): T {
        if (value.isNullOrBlank()) return fallback
        return try {
            enumValueOf<T>(value)
        } catch (_: Exception) {
            fallback
        }
    }

    companion object {
        private val KEY_MODE = stringPreferencesKey("mode")
        private val KEY_SCENE = stringPreferencesKey("scene")
        private val KEY_PHOTO_MOTION = stringPreferencesKey("photo_motion")
        private val KEY_PHOTO_SOURCE = stringPreferencesKey("photo_source")
        private val KEY_PHOTO_COLORS = booleanPreferencesKey("photo_colors")
        private val KEY_CHAR_SET = stringPreferencesKey("char_set")
        private val KEY_PALETTE = stringPreferencesKey("palette")
        private val KEY_DENSITY = floatPreferencesKey("density")
        private val KEY_SPEED = floatPreferencesKey("speed")
        private val KEY_CONTRAST = floatPreferencesKey("contrast")
        private val KEY_INVERT = booleanPreferencesKey("invert")
        private val KEY_SCANLINES = booleanPreferencesKey("scanlines")
        private val KEY_GLOW = booleanPreferencesKey("glow")
        private val KEY_RIPPLE = booleanPreferencesKey("ripple")
    }
}
