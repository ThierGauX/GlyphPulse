package com.example

import android.app.Application
import com.example.data.ActiveWallpaperStore
import com.example.data.AppDatabase
import com.example.data.PresetRepository

class GlyphPulseApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val presetRepository: PresetRepository by lazy { PresetRepository(database.wallpaperPresetDao()) }
    val activeWallpaperStore: ActiveWallpaperStore by lazy { ActiveWallpaperStore(this) }
}
