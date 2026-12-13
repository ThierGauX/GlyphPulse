package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.example.engine.AsciiCanvasRenderer
import com.example.engine.AsciiSimulationEngine
import com.example.engine.GridDimensions
import com.example.engine.PhotoAsciiSource
import com.example.engine.PhotoSourceLoader
import com.example.model.AsciiConfig
import com.example.model.AsciiMode

@Composable
fun AsciiLiveCanvas(
    config: AsciiConfig,
    photoSource: PhotoAsciiSource?,
    modifier: Modifier = Modifier,
    interactiveTouch: Boolean = true,
    onGridMeasured: ((GridDimensions) -> Unit)? = null
) {
    val context = LocalContext.current
    val engine = remember { AsciiSimulationEngine() }
    val renderer = remember(context) { AsciiCanvasRenderer(context) }

    var timeSeconds by remember { mutableFloatStateOf(0f) }
    val latestConfig by rememberUpdatedState(config)
    val latestPhoto by rememberUpdatedState(photoSource)
    val latestOnGrid by rememberUpdatedState(onGridMeasured)

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                timeSeconds = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    val touchModifier = if (interactiveTouch) {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (latestConfig.touchRipple && size.width > 0 && size.height > 0) {
                        val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        engine.addTouchRipple(nx, ny, timeSeconds)
                    }
                }
            }
            .pointerInput(Unit) {
                var lastRippleTime = 0f
                detectDragGestures { change, _ ->
                    if (latestConfig.touchRipple && size.width > 0 && size.height > 0) {
                        if (timeSeconds - lastRippleTime >= 0.09f) {
                            lastRippleTime = timeSeconds
                            val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val ny = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            engine.addTouchRipple(nx, ny, timeSeconds)
                        }
                    }
                }
            }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.then(touchModifier)) {
        val currentT = timeSeconds
        drawIntoCanvas { canvas ->
            val measured = renderer.draw(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                engine = engine,
                config = latestConfig,
                timeSeconds = currentT,
                photoSource = latestPhoto
            )
            latestOnGrid?.invoke(measured)
        }
    }
}

/**
 * Lightweight single-frame static ASCII thumbnail used inside Presets Vault cards
 * so every saved preset displays an authentic preview with zero continuous CPU load.
 */
@Composable
fun AsciiStaticPreview(
    config: AsciiConfig,
    modifier: Modifier = Modifier,
    sampleTimeSec: Float = 2.4f
) {
    val context = LocalContext.current
    val engine = remember { AsciiSimulationEngine() }
    val renderer = remember(context) { AsciiCanvasRenderer(context) }

    var photoSource by remember(config.mode, config.photoSourceKey) {
        androidx.compose.runtime.mutableStateOf<PhotoAsciiSource?>(null)
    }

    LaunchedEffect(config.mode, config.photoSourceKey) {
        if (config.mode == AsciiMode.PHOTO) {
            photoSource = PhotoSourceLoader.loadByKey(context, config.photoSourceKey)
        } else {
            photoSource = null
        }
    }

    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            renderer.draw(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                engine = engine,
                config = config.copy(density = (config.density * 0.72f).coerceIn(0.28f, 0.58f)),
                timeSeconds = sampleTimeSec,
                photoSource = photoSource
            )
        }
    }
}
