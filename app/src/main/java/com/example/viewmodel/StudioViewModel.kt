package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GlyphPulseApplication
import com.example.data.WallpaperPresetEntity
import com.example.engine.PhotoAsciiSource
import com.example.engine.PhotoSourceLoader
import com.example.export.AsciiGifExporter
import com.example.export.GifExportPreset
import com.example.export.GifExportResult
import com.example.model.AsciiCharacterSet
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import com.example.model.AsciiPalette
import com.example.model.PhotoMotionMode
import com.example.model.ProceduralScene
import com.example.model.SamplePhotoSubject
import com.example.wallpaper.AsciiLiveWallpaperService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PresetFilter(val label: String) {
    ALL("All"),
    PROCEDURAL("Procedural"),
    PHOTO("Photo")
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val currentFrame: Int, val totalFrames: Int) : ExportUiState
    data class Success(val result: GifExportResult) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GlyphPulseApplication
    private val presetRepository = app.presetRepository
    private val activeWallpaperStore = app.activeWallpaperStore
    private val gifExporter = AsciiGifExporter(application.applicationContext)

    private val _activeConfig = MutableStateFlow(AsciiConfig())
    val activeConfig: StateFlow<AsciiConfig> = _activeConfig.asStateFlow()

    private val _activePresetName = MutableStateFlow("Obsidian Rain")
    val activePresetName: StateFlow<String> = _activePresetName.asStateFlow()

    private val _photoSource = MutableStateFlow<PhotoAsciiSource?>(null)
    val photoSource: StateFlow<PhotoAsciiSource?> = _photoSource.asStateFlow()

    private val _isImportingPhoto = MutableStateFlow(false)
    val isImportingPhoto: StateFlow<Boolean> = _isImportingPhoto.asStateFlow()

    private val _presetFilter = MutableStateFlow(PresetFilter.ALL)
    val presetFilter: StateFlow<PresetFilter> = _presetFilter.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val presets: StateFlow<List<WallpaperPresetEntity>> = combine(
        presetRepository.allPresets,
        _presetFilter
    ) { all, filter ->
        when (filter) {
            PresetFilter.ALL -> all
            PresetFilter.PROCEDURAL -> all.filter { it.mode == AsciiMode.PROCEDURAL.name }
            PresetFilter.PHOTO -> all.filter { it.mode == AsciiMode.PHOTO.name }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private var exportJob: Job? = null

    init {
        viewModelScope.launch {
            presetRepository.ensureSeeded()
        }
        viewModelScope.launch {
            val saved = activeWallpaperStore.activeConfigFlow.first()
            _activeConfig.value = saved
            _activePresetName.value = deriveDefaultLabel(saved)
            loadPhotoForSourceKey(saved.photoSourceKey)
        }
    }

    fun updateConfig(transform: (AsciiConfig) -> AsciiConfig) {
        val updated = transform(_activeConfig.value)
        _activeConfig.value = updated
    }

    fun selectProceduralScene(scene: ProceduralScene) {
        _activeConfig.value = _activeConfig.value.copy(
            mode = AsciiMode.PROCEDURAL,
            scene = scene
        )
        _activePresetName.value = scene.displayName
    }

    fun ensurePhotoModeActive() {
        val current = _activeConfig.value
        if (current.mode != AsciiMode.PHOTO) {
            _activeConfig.value = current.copy(mode = AsciiMode.PHOTO)
            _activePresetName.value = deriveDefaultLabel(_activeConfig.value)
        }
        if (_photoSource.value == null) {
            loadPhotoForSourceKey(_activeConfig.value.photoSourceKey)
        }
    }

    fun ensureProceduralModeActive() {
        val current = _activeConfig.value
        if (current.mode != AsciiMode.PROCEDURAL) {
            _activeConfig.value = current.copy(mode = AsciiMode.PROCEDURAL)
            _activePresetName.value = current.scene.displayName
        }
    }

    fun selectSamplePhoto(subject: SamplePhotoSubject) {
        _activeConfig.value = _activeConfig.value.copy(
            mode = AsciiMode.PHOTO,
            photoSourceKey = subject.key
        )
        _activePresetName.value = "${subject.displayName} ASCII"
        loadPhotoForSourceKey(subject.key)
    }

    fun importUserPhoto(uri: Uri) {
        viewModelScope.launch {
            _isImportingPhoto.value = true
            val imported = PhotoSourceLoader.importUserPhoto(app.applicationContext, uri)
            _isImportingPhoto.value = false
            if (imported != null) {
                _photoSource.value = imported
                _activeConfig.value = _activeConfig.value.copy(
                    mode = AsciiMode.PHOTO,
                    photoSourceKey = imported.sourceKey
                )
                _activePresetName.value = "Custom Photo ASCII"
                _snackbarEvents.tryEmit("Photo converted to animated ASCII")
            } else {
                _snackbarEvents.tryEmit("Could not decode the selected photo")
            }
        }
    }

    fun randomizeLook() {
        val current = _activeConfig.value
        if (current.mode == AsciiMode.PHOTO) {
            val nextMotion = PhotoMotionMode.entries.random()
            val nextRamp = AsciiCharacterSet.entries.random()
            val nextPalette = AsciiPalette.entries.random()
            _activeConfig.value = current.copy(
                photoMotion = nextMotion,
                characterSet = nextRamp,
                palette = nextPalette,
                density = (0.45f + Math.random().toFloat() * 0.4f).coerceIn(0.35f, 0.88f)
            )
        } else {
            val nextScene = ProceduralScene.entries.random()
            val nextRamp = AsciiCharacterSet.entries.random()
            val nextPalette = AsciiPalette.entries.random()
            _activeConfig.value = current.copy(
                mode = AsciiMode.PROCEDURAL,
                scene = nextScene,
                characterSet = nextRamp,
                palette = nextPalette,
                density = (0.42f + Math.random().toFloat() * 0.36f).coerceIn(0.32f, 0.82f),
                speed = (0.75f + Math.random().toFloat() * 0.7f).coerceIn(0.6f, 1.6f)
            )
            _activePresetName.value = "${nextPalette.displayName} ${nextScene.displayName}"
        }
    }

    fun setPresetFilter(filter: PresetFilter) {
        _presetFilter.value = filter
    }

    fun saveCurrentPreset(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val configSnapshot = _activeConfig.value
        viewModelScope.launch {
            presetRepository.savePreset(cleanName, configSnapshot)
            _activePresetName.value = cleanName
            _snackbarEvents.tryEmit("Saved preset \"$cleanName\"")
        }
    }

    fun loadPreset(preset: WallpaperPresetEntity) {
        val config = preset.toAsciiConfig()
        _activeConfig.value = config
        _activePresetName.value = preset.name
        if (config.mode == AsciiMode.PHOTO) {
            loadPhotoForSourceKey(config.photoSourceKey)
        }
        _snackbarEvents.tryEmit("Loaded \"${preset.name}\"")
    }

    fun deletePreset(preset: WallpaperPresetEntity) {
        viewModelScope.launch {
            presetRepository.deletePreset(preset.id)
            _snackbarEvents.tryEmit("Deleted \"${preset.name}\"")
        }
    }

    fun applyActiveLiveWallpaper() {
        val configSnapshot = _activeConfig.value
        viewModelScope.launch {
            activeWallpaperStore.saveActiveConfig(configSnapshot)
            val launched = AsciiLiveWallpaperService.launchLiveWallpaperPicker(app.applicationContext)
            if (launched) {
                _snackbarEvents.tryEmit("Wallpaper config synced — confirm in Android preview")
            } else {
                _snackbarEvents.tryEmit("Live wallpaper picker is unavailable on this device")
            }
        }
    }

    fun applyPresetAsWallpaper(preset: WallpaperPresetEntity) {
        val config = preset.toAsciiConfig()
        _activeConfig.value = config
        _activePresetName.value = preset.name
        if (config.mode == AsciiMode.PHOTO) {
            loadPhotoForSourceKey(config.photoSourceKey)
        }
        viewModelScope.launch {
            activeWallpaperStore.saveActiveConfig(config)
            val launched = AsciiLiveWallpaperService.launchLiveWallpaperPicker(app.applicationContext)
            if (launched) {
                _snackbarEvents.tryEmit("Applied \"${preset.name}\" — confirm in Android preview")
            } else {
                _snackbarEvents.tryEmit("Live wallpaper picker is unavailable on this device")
            }
        }
    }

    fun startGifExport(exportPreset: GifExportPreset) {
        exportJob?.cancel()
        val configSnapshot = _activeConfig.value
        val photoSnapshot = _photoSource.value

        exportJob = viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0, exportPreset.frameCount)
            try {
                val resolvedPhoto = if (configSnapshot.mode == AsciiMode.PHOTO) {
                    photoSnapshot ?: PhotoSourceLoader.loadByKey(
                        app.applicationContext,
                        configSnapshot.photoSourceKey
                    )
                } else {
                    null
                }
                val result = gifExporter.exportGif(
                    config = configSnapshot,
                    photoSource = resolvedPhoto,
                    preset = exportPreset,
                    onProgress = { current, total ->
                        _exportState.value = ExportUiState.Exporting(current, total)
                    }
                )
                _exportState.value = ExportUiState.Success(result)
            } catch (e: CancellationException) {
                _exportState.value = ExportUiState.Idle
                throw e
            } catch (e: Exception) {
                _exportState.value = ExportUiState.Error(
                    e.message ?: "Failed to encode animated GIF"
                )
            }
        }
    }

    fun cancelGifExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportUiState.Idle
    }

    fun resetExportState() {
        if (_exportState.value !is ExportUiState.Exporting) {
            _exportState.value = ExportUiState.Idle
        }
    }

    private fun loadPhotoForSourceKey(sourceKey: String) {
        viewModelScope.launch {
            val loaded = PhotoSourceLoader.loadByKey(app.applicationContext, sourceKey)
            if (loaded != null) {
                _photoSource.value = loaded
            }
        }
    }

    private fun deriveDefaultLabel(config: AsciiConfig): String {
        return if (config.mode == AsciiMode.PHOTO) {
            val sample = SamplePhotoSubject.fromKey(config.photoSourceKey)
            if (sample != null) "${sample.displayName} ASCII" else "Custom Photo ASCII"
        } else {
            config.scene.displayName
        }
    }
}
