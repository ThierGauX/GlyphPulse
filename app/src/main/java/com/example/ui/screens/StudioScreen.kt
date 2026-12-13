package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.GridDimensions
import com.example.engine.PhotoAsciiSource
import com.example.model.AsciiConfig
import com.example.model.ProceduralScene
import com.example.ui.components.AsciiLiveCanvas
import com.example.ui.components.CharacterSetRow
import com.example.ui.components.FxControlsPanel
import com.example.ui.components.MotionControlsPanel
import com.example.ui.components.PaletteSelectorRow
import com.example.ui.components.SceneSelectorRow
import com.example.ui.components.StudioControlDock
import com.example.ui.components.StudioControlTab

@Composable
fun StudioScreen(
    config: AsciiConfig,
    activePresetName: String,
    photoSource: PhotoAsciiSource?,
    onSelectScene: (ProceduralScene) -> Unit,
    onUpdateConfig: ((AsciiConfig) -> AsciiConfig) -> Unit,
    onRandomize: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onApplyWallpaper: () -> Unit,
    onOpenGifExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(StudioControlTab.SCENE) }
    var gridInfo by remember { mutableStateOf<GridDimensions?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioTopHeader(
                        title = activePresetName,
                        gridInfo = gridInfo,
                        paletteLabel = config.palette.displayName,
                        onRandomize = onRandomize,
                        onSave = onOpenSaveDialog,
                        onFullscreen = onOpenFullscreen
                    )
                    StudioLiveViewportCard(
                        config = config,
                        photoSource = photoSource,
                        onGridMeasured = { gridInfo = it },
                        onApplyWallpaper = onApplyWallpaper,
                        onOpenGifExport = onOpenGifExport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        InspectorSectionLabel("PROCEDURAL SCENE")
                        SceneSelectorRow(
                            activeScene = config.scene,
                            onSelectScene = onSelectScene
                        )
                        InspectorSectionLabel("GLYPH RAMP")
                        CharacterSetRow(
                            activeSet = config.characterSet,
                            onSelectSet = { set -> onUpdateConfig { it.copy(characterSet = set) } }
                        )
                        InspectorSectionLabel("PHOSPHOR PALETTE")
                        PaletteSelectorRow(
                            activePalette = config.palette,
                            onSelectPalette = { pal -> onUpdateConfig { it.copy(palette = pal) } }
                        )
                        InspectorSectionLabel("MOTION & GRID")
                        MotionControlsPanel(config = config, onUpdateConfig = onUpdateConfig)
                        InspectorSectionLabel("CRT & FX")
                        FxControlsPanel(config = config, onUpdateConfig = onUpdateConfig)
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                StudioTopHeader(
                    title = activePresetName,
                    gridInfo = gridInfo,
                    paletteLabel = config.palette.displayName,
                    onRandomize = onRandomize,
                    onSave = onOpenSaveDialog,
                    onFullscreen = onOpenFullscreen,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )

                StudioLiveViewportCard(
                    config = config,
                    photoSource = photoSource,
                    onGridMeasured = { gridInfo = it },
                    onApplyWallpaper = onApplyWallpaper,
                    onOpenGifExport = onOpenGifExport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp)
                )

                StudioControlDock(
                    config = config,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    onSelectScene = onSelectScene,
                    onUpdateConfig = onUpdateConfig
                )
            }
        }
    }
}

@Composable
private fun InspectorSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
fun StudioTopHeader(
    title: String,
    gridInfo: GridDimensions?,
    paletteLabel: String,
    onRandomize: () -> Unit,
    onSave: () -> Unit,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val gridTag = gridInfo?.let { "${it.cols}×${it.rows} GRID" } ?: stringResource(R.string.studio_header_subtitle)
            Text(
                text = "$gridTag  ·  ${paletteLabel.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalIconButton(
                onClick = onRandomize,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("randomize_look_button"),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.tertiary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Casino,
                    contentDescription = "Randomize ASCII style",
                    modifier = Modifier.size(20.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onSave,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("save_preset_button"),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = stringResource(R.string.action_save_preset),
                    modifier = Modifier.size(20.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onFullscreen,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("fullscreen_preview_button"),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Fullscreen,
                    contentDescription = stringResource(R.string.action_fullscreen_preview),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun StudioLiveViewportCard(
    config: AsciiConfig,
    photoSource: PhotoAsciiSource?,
    onGridMeasured: (GridDimensions) -> Unit,
    onApplyWallpaper: () -> Unit,
    onOpenGifExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = Color(config.palette.highHex)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color(config.palette.bgHex),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsciiLiveCanvas(
                config = config,
                photoSource = photoSource,
                interactiveTouch = true,
                onGridMeasured = onGridMeasured,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("studio_live_canvas")
            )

            // Subtle top-left live terminal telemetry chip
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Text(
                    text = if (config.touchRipple) "LIVE · TAP TO RIPPLE" else "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Bottom gradient scrim + primary actions
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onApplyWallpaper,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("set_wallpaper_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wallpaper,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_set_wallpaper),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenGifExport,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("export_gif_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                            contentColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GifBox,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_export_gif),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
