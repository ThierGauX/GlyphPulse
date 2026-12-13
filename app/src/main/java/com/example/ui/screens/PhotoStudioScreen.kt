package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.GridDimensions
import com.example.engine.PhotoAsciiSource
import com.example.model.AsciiCharacterSet
import com.example.model.AsciiConfig
import com.example.model.AsciiPalette
import com.example.model.PhotoMotionMode
import com.example.model.SamplePhotoSubject
import com.example.ui.components.CompactFxToggle
import com.example.ui.components.LabeledTerminalSlider
import kotlin.math.roundToInt

@Composable
fun PhotoStudioScreen(
    config: AsciiConfig,
    photoSource: PhotoAsciiSource?,
    isImportingPhoto: Boolean,
    onEnsurePhotoMode: () -> Unit,
    onSelectSamplePhoto: (SamplePhotoSubject) -> Unit,
    onImportUserPhoto: (Uri) -> Unit,
    onUpdateConfig: ((AsciiConfig) -> AsciiConfig) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onApplyWallpaper: () -> Unit,
    onOpenGifExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        onEnsurePhotoMode()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onImportUserPhoto(uri)
            }
        }
    )

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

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
                        .weight(1.05f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PhotoStudioHeader(
                        gridInfo = gridInfo,
                        onSave = onOpenSaveDialog,
                        onFullscreen = onOpenFullscreen
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        StudioLiveViewportCard(
                            config = config,
                            photoSource = photoSource,
                            onGridMeasured = { gridInfo = it },
                            onApplyWallpaper = onApplyWallpaper,
                            onOpenGifExport = onOpenGifExport,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isImportingPhoto) {
                            ImportingOverlay()
                        }
                    }
                }

                PhotoControlsSurface(
                    config = config,
                    onPickPhoto = launchPhotoPicker,
                    onSelectSample = onSelectSamplePhoto,
                    onUpdateConfig = onUpdateConfig,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                PhotoStudioHeader(
                    gridInfo = gridInfo,
                    onSave = onOpenSaveDialog,
                    onFullscreen = onOpenFullscreen,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                ) {
                    StudioLiveViewportCard(
                        config = config,
                        photoSource = photoSource,
                        onGridMeasured = { gridInfo = it },
                        onApplyWallpaper = onApplyWallpaper,
                        onOpenGifExport = onOpenGifExport,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isImportingPhoto) {
                        ImportingOverlay()
                    }
                }

                PhotoControlsSurface(
                    config = config,
                    onPickPhoto = launchPhotoPicker,
                    onSelectSample = onSelectSamplePhoto,
                    onUpdateConfig = onUpdateConfig,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 285.dp)
                )
            }
        }
    }
}

@Composable
private fun PhotoStudioHeader(
    gridInfo: GridDimensions?,
    onSave: () -> Unit,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.photo_studio_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            val subtitle = gridInfo?.let { "${it.cols}×${it.rows} ASCII MATRIX" }
                ?: stringResource(R.string.photo_studio_subtitle)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalIconButton(
                onClick = onSave,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_save_preset_button"),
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
                    .testTag("photo_fullscreen_button"),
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
private fun PhotoControlsSurface(
    config: AsciiConfig,
    onPickPhoto: () -> Unit,
    onSelectSample: (SamplePhotoSubject) -> Unit,
    onUpdateConfig: ((AsciiConfig) -> AsciiConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Source Picker & Sample Subjects Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    val isCustomSelected = SamplePhotoSubject.fromKey(config.photoSourceKey) == null
                    Surface(
                        modifier = Modifier
                            .width(96.dp)
                            .height(72.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onPickPhoto)
                            .testTag("pick_photo_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCustomSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (isCustomSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.action_pick_photo),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.action_pick_photo),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                items(SamplePhotoSubject.entries) { sample ->
                    val selected = config.photoSourceKey == sample.key
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(72.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectSample(sample) }
                            .testTag("sample_photo_${sample.name.lowercase()}")
                    ) {
                        Image(
                            painter = painterResource(id = sample.drawableRes),
                            contentDescription = sample.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = sample.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Photo Animation Motion Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PhotoMotionMode.entries) { motion ->
                    val selected = config.photoMotion == motion
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateConfig { it.copy(photoMotion = motion) } },
                        label = {
                            Text(
                                text = motion.displayName,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("photo_motion_${motion.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // 3. Color Mode & Tint Swatches
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactFxToggle(
                    label = "Photo Colors",
                    checked = config.usePhotoOriginalColors,
                    testTag = "toggle_photo_original_colors",
                    onCheckedChange = { onUpdateConfig { c -> c.copy(usePhotoOriginalColors = it) } },
                    modifier = Modifier.weight(1f)
                )
                CompactFxToggle(
                    label = "Invert",
                    checked = config.invertLuminance,
                    testTag = "toggle_photo_invert",
                    onCheckedChange = { onUpdateConfig { c -> c.copy(invertLuminance = it) } },
                    modifier = Modifier.weight(0.85f)
                )
            }

            if (!config.usePhotoOriginalColors) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TINT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AsciiPalette.entries.forEach { pal ->
                        val isSel = config.palette == pal
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(pal.highHex))
                                .border(
                                    width = if (isSel) 2.5.dp else 1.dp,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { onUpdateConfig { it.copy(palette = pal) } }
                                .testTag("photo_tint_${pal.name.lowercase()}")
                        )
                    }
                }
            }

            // 4. Glyph Ramp Quick Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AsciiCharacterSet.entries) { set ->
                    val selected = config.characterSet == set
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateConfig { it.copy(characterSet = set) } },
                        label = {
                            Text(
                                text = set.displayName,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("photo_glyph_${set.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }
            }

            // 5. Density & Contrast Sliders
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LabeledTerminalSlider(
                    label = "ASCII DETAIL",
                    valueLabel = "${(config.density * 100).roundToInt()}%",
                    value = config.density,
                    valueRange = 0.20f..1.0f,
                    testTag = "photo_slider_density",
                    onValueChange = { v -> onUpdateConfig { it.copy(density = v) } }
                )
                LabeledTerminalSlider(
                    label = "CONTRAST",
                    valueLabel = "${(config.contrast * 100).roundToInt()}%",
                    value = config.contrast,
                    valueRange = 0.65f..2.0f,
                    testTag = "photo_slider_contrast",
                    onValueChange = { v -> onUpdateConfig { it.copy(contrast = v) } }
                )
            }
        }
    }
}

@Composable
private fun ImportingOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(
                text = "SAMPLING PHOTO MATRIX...",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
