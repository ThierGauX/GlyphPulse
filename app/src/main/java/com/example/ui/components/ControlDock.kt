package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AsciiCharacterSet
import com.example.model.AsciiConfig
import com.example.model.AsciiPalette
import com.example.model.ProceduralScene
import kotlin.math.roundToInt

enum class StudioControlTab(val label: String, val icon: ImageVector) {
    SCENE("Scene", Icons.Outlined.AutoAwesome),
    GLYPHS("Glyphs", Icons.Outlined.Code),
    PALETTE("Palette", Icons.Outlined.Palette),
    MOTION("Motion", Icons.Outlined.Speed),
    FX("FX", Icons.Outlined.Tune)
}

@Composable
fun StudioControlDock(
    config: AsciiConfig,
    selectedTab: StudioControlTab,
    onSelectTab: (StudioControlTab) -> Unit,
    onSelectScene: (ProceduralScene) -> Unit,
    onUpdateConfig: ((AsciiConfig) -> AsciiConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 12.dp)
        ) {
            // Compact Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioControlTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    }
                    val contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val borderColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(containerColor)
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag("studio_tab_${tab.name.lowercase()}")
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Active Tab Controls
            when (selectedTab) {
                StudioControlTab.SCENE -> SceneSelectorRow(
                    activeScene = config.scene,
                    onSelectScene = onSelectScene
                )

                StudioControlTab.GLYPHS -> CharacterSetRow(
                    activeSet = config.characterSet,
                    onSelectSet = { set -> onUpdateConfig { it.copy(characterSet = set) } }
                )

                StudioControlTab.PALETTE -> PaletteSelectorRow(
                    activePalette = config.palette,
                    onSelectPalette = { pal -> onUpdateConfig { it.copy(palette = pal) } }
                )

                StudioControlTab.MOTION -> MotionControlsPanel(
                    config = config,
                    onUpdateConfig = onUpdateConfig
                )

                StudioControlTab.FX -> FxControlsPanel(
                    config = config,
                    onUpdateConfig = onUpdateConfig
                )
            }
        }
    }
}

@Composable
fun SceneSelectorRow(
    activeScene: ProceduralScene,
    onSelectScene: (ProceduralScene) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(ProceduralScene.entries) { scene ->
            val selected = scene == activeScene
            Surface(
                modifier = Modifier
                    .width(126.dp)
                    .heightIn(min = 76.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectScene(scene) }
                    .testTag("scene_card_${scene.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                        )
                        Text(
                            text = scene.shortCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                    }
                    Text(
                        text = scene.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = scene.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CharacterSetRow(
    activeSet: AsciiCharacterSet,
    onSelectSet: (AsciiCharacterSet) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(AsciiCharacterSet.entries) { set ->
            val selected = set == activeSet
            Surface(
                modifier = Modifier
                    .width(128.dp)
                    .heightIn(min = 72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectSet(set) }
                    .testTag("glyph_set_${set.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = set.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = set.previewGlyphs,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
fun PaletteSelectorRow(
    activePalette: AsciiPalette,
    onSelectPalette: (AsciiPalette) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(AsciiPalette.entries) { palette ->
            val selected = palette == activePalette
            val highColor = Color(palette.highHex)
            Surface(
                modifier = Modifier
                    .width(114.dp)
                    .heightIn(min = 72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectPalette(palette) }
                    .testTag("palette_${palette.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) highColor else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(palette.bgHex),
                                        Color(palette.lowHex),
                                        Color(palette.midHex),
                                        highColor,
                                        Color(palette.peakHex)
                                    )
                                )
                            )
                    )
                    Text(
                        text = palette.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) highColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun MotionControlsPanel(
    config: AsciiConfig,
    onUpdateConfig: ((AsciiConfig) -> AsciiConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LabeledTerminalSlider(
            label = "GRID DENSITY",
            valueLabel = "${(config.density * 100).roundToInt()}%",
            value = config.density,
            valueRange = 0.05f..1.0f,
            testTag = "slider_density",
            onValueChange = { v -> onUpdateConfig { it.copy(density = v) } }
        )
        LabeledTerminalSlider(
            label = "ANIMATION SPEED",
            valueLabel = String.format("%.2fx", config.speed),
            value = config.speed,
            valueRange = 0.25f..2.5f,
            testTag = "slider_speed",
            onValueChange = { v -> onUpdateConfig { it.copy(speed = v) } }
        )
    }
}

@Composable
fun FxControlsPanel(
    config: AsciiConfig,
    onUpdateConfig: ((AsciiConfig) -> AsciiConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 175.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LabeledTerminalSlider(
            label = "CONTRAST",
            valueLabel = "${(config.contrast * 100).roundToInt()}%",
            value = config.contrast,
            valueRange = 0.65f..2.0f,
            testTag = "slider_contrast",
            onValueChange = { v -> onUpdateConfig { it.copy(contrast = v) } }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactFxToggle(
                label = "CRT Scanlines",
                checked = config.crtScanlines,
                testTag = "toggle_scanlines",
                onCheckedChange = { onUpdateConfig { c -> c.copy(crtScanlines = it) } },
                modifier = Modifier.weight(1f)
            )
            CompactFxToggle(
                label = "Phosphor Glow",
                checked = config.phosphorGlow,
                testTag = "toggle_glow",
                onCheckedChange = { onUpdateConfig { c -> c.copy(phosphorGlow = it) } },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactFxToggle(
                label = "Touch Ripples",
                checked = config.touchRipple,
                testTag = "toggle_ripple",
                onCheckedChange = { onUpdateConfig { c -> c.copy(touchRipple = it) } },
                modifier = Modifier.weight(1f)
            )
            CompactFxToggle(
                label = "Invert Lum",
                checked = config.invertLuminance,
                testTag = "toggle_invert",
                onCheckedChange = { onUpdateConfig { c -> c.copy(invertLuminance = it) } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun LabeledTerminalSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
fun CompactFxToggle(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.background
                )
            )
        }
    }
}
