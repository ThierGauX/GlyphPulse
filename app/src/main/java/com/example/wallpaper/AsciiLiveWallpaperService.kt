package com.example.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.GlyphPulseApplication
import com.example.engine.AsciiCanvasRenderer
import com.example.engine.AsciiSimulationEngine
import com.example.engine.PhotoAsciiSource
import com.example.engine.PhotoSourceLoader
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AsciiLiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = AsciiWallpaperEngine()

    inner class AsciiWallpaperEngine : Engine() {

        private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private val simulationEngine = AsciiSimulationEngine()
        private lateinit var renderer: AsciiCanvasRenderer

        @Volatile
        private var currentConfig: AsciiConfig = AsciiConfig()

        @Volatile
        private var currentPhotoSource: PhotoAsciiSource? = null

        @Volatile
        private var isVisibleSurface: Boolean = false

        private var surfaceWidth: Int = 0
        private var surfaceHeight: Int = 0
        private var startNanos: Long = System.nanoTime()
        private var lastTouchRippleMs: Long = 0L

        private var renderJob: Job? = null
        private var configJob: Job? = null

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            renderer = AsciiCanvasRenderer(applicationContext)
            startNanos = System.nanoTime()

            val store = (applicationContext as GlyphPulseApplication).activeWallpaperStore
            configJob = engineScope.launch {
                store.activeConfigFlow.collect { config ->
                    val needsPhotoReload = config.mode == AsciiMode.PHOTO &&
                        (currentPhotoSource == null || currentPhotoSource?.sourceKey != config.photoSourceKey)
                    currentConfig = config
                    if (needsPhotoReload) {
                        currentPhotoSource = PhotoSourceLoader.loadByKey(
                            applicationContext,
                            config.photoSourceKey
                        )
                    }
                }
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder?,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            if (isVisibleSurface) {
                startRenderLoop()
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisibleSurface = visible
            if (visible) {
                startRenderLoop()
            } else {
                stopRenderLoop()
            }
        }

        override fun onTouchEvent(event: MotionEvent?) {
            super.onTouchEvent(event)
            val motion = event ?: return
            if (!currentConfig.touchRipple || surfaceWidth <= 0 || surfaceHeight <= 0) return

            val nowMs = System.currentTimeMillis()
            val shouldTrigger = when (motion.actionMasked) {
                MotionEvent.ACTION_DOWN -> true
                MotionEvent.ACTION_MOVE -> nowMs - lastTouchRippleMs >= 110L
                else -> false
            }

            if (shouldTrigger) {
                lastTouchRippleMs = nowMs
                val nx = (motion.x / surfaceWidth.toFloat()).coerceIn(0f, 1f)
                val ny = (motion.y / surfaceHeight.toFloat()).coerceIn(0f, 1f)
                val timeSec = (System.nanoTime() - startNanos) / 1_000_000_000f
                simulationEngine.addTouchRipple(nx, ny, timeSec)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            isVisibleSurface = false
            stopRenderLoop()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            stopRenderLoop()
            configJob?.cancel()
            engineScope.cancel()
            super.onDestroy()
        }

        private fun startRenderLoop() {
            if (renderJob?.isActive == true) return
            renderJob = engineScope.launch {
                val targetFrameMs = 33L // Smooth ~30fps balanced for battery efficiency
                while (isActive && isVisibleSurface) {
                    val frameStart = System.nanoTime()
                    drawSingleFrame()
                    val elapsedMs = (System.nanoTime() - frameStart) / 1_000_000L
                    val sleepMs = (targetFrameMs - elapsedMs).coerceAtLeast(4L)
                    delay(sleepMs)
                }
            }
        }

        private fun stopRenderLoop() {
            renderJob?.cancel()
            renderJob = null
        }

        private fun drawSingleFrame() {
            val holder = surfaceHolder ?: return
            if (!holder.surface.isValid || surfaceWidth <= 0 || surfaceHeight <= 0) return

            var canvas: Canvas? = null
            try {
                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    holder.lockHardwareCanvas()
                } else {
                    holder.lockCanvas()
                }
                if (canvas != null) {
                    val timeSec = (System.nanoTime() - startNanos) / 1_000_000_000f
                    renderer.draw(
                        canvas = canvas,
                        width = canvas.width.toFloat(),
                        height = canvas.height.toFloat(),
                        engine = simulationEngine,
                        config = currentConfig,
                        timeSeconds = timeSec,
                        photoSource = currentPhotoSource
                    )
                }
            } catch (_: Exception) {
                // Surface may tear down asynchronously while switching screens
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                        // Ignore surface release race
                    }
                }
            }
        }
    }

    companion object {
        fun launchLiveWallpaperPicker(context: Context): Boolean {
            val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(context, AsciiLiveWallpaperService::class.java)
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(directIntent)
                true
            } catch (_: Exception) {
                try {
                    val fallback = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }
    }
}
