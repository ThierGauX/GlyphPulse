package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.export.GifExportResult
import com.example.model.AsciiMode
import com.example.ui.components.AsciiLiveCanvas
import com.example.ui.components.GifExportBottomSheet
import com.example.ui.components.SavePresetDialog
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.PresetsVaultScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.GlyphPulseTheme
import com.example.viewmodel.StudioViewModel

private const val ROUTE_STUDIO = "studio"
private const val ROUTE_PHOTO = "photo"
private const val ROUTE_PRESETS = "presets"

private enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO(ROUTE_STUDIO, R.string.nav_studio, Icons.Filled.Terminal, Icons.Outlined.Terminal),
    PHOTO(ROUTE_PHOTO, R.string.nav_photo, Icons.Filled.Image, Icons.Outlined.Image),
    PRESETS(ROUTE_PRESETS, R.string.nav_presets, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            GlyphPulseTheme {
                GlyphPulseApp()
            }
        }
    }
}

@Composable
fun GlyphPulseApp(
    viewModel: StudioViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_STUDIO

    val activeConfig by viewModel.activeConfig.collectAsStateWithLifecycle()
    val activePresetName by viewModel.activePresetName.collectAsStateWithLifecycle()
    val photoSource by viewModel.photoSource.collectAsStateWithLifecycle()
    val isImportingPhoto by viewModel.isImportingPhoto.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val presetFilter by viewModel.presetFilter.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showGifExportSheet by remember { mutableStateOf(false) }
    var isFullscreenPreview by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateToDestination: (String) -> Unit = { route ->
        if (route == ROUTE_STUDIO) {
            viewModel.ensureProceduralModeActive()
        } else if (route == ROUTE_PHOTO) {
            viewModel.ensurePhotoModeActive()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val shareExportedGif: (GifExportResult) -> Unit = { result ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/gif"
            putExtra(Intent.EXTRA_STREAM, result.shareUri)
            putExtra(Intent.EXTRA_SUBJECT, "GlyphPulse Animated ASCII")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Animated ASCII GIF"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            actionColor = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToDestination(dest.route) },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.size(16.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToDestination(dest.route) },
                                    modifier = Modifier.testTag("rail_${dest.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_STUDIO,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        composable(ROUTE_STUDIO) {
                            StudioScreen(
                                config = activeConfig,
                                activePresetName = activePresetName,
                                photoSource = photoSource,
                                onSelectScene = viewModel::selectProceduralScene,
                                onUpdateConfig = viewModel::updateConfig,
                                onRandomize = viewModel::randomizeLook,
                                onOpenSaveDialog = { showSaveDialog = true },
                                onOpenFullscreen = { isFullscreenPreview = true },
                                onApplyWallpaper = viewModel::applyActiveLiveWallpaper,
                                onOpenGifExport = {
                                    viewModel.resetExportState()
                                    showGifExportSheet = true
                                }
                            )
                        }

                        composable(ROUTE_PHOTO) {
                            PhotoStudioScreen(
                                config = activeConfig,
                                photoSource = photoSource,
                                isImportingPhoto = isImportingPhoto,
                                onEnsurePhotoMode = viewModel::ensurePhotoModeActive,
                                onSelectSamplePhoto = viewModel::selectSamplePhoto,
                                onImportUserPhoto = viewModel::importUserPhoto,
                                onUpdateConfig = viewModel::updateConfig,
                                onOpenSaveDialog = { showSaveDialog = true },
                                onOpenFullscreen = { isFullscreenPreview = true },
                                onApplyWallpaper = viewModel::applyActiveLiveWallpaper,
                                onOpenGifExport = {
                                    viewModel.resetExportState()
                                    showGifExportSheet = true
                                }
                            )
                        }

                        composable(ROUTE_PRESETS) {
                            PresetsVaultScreen(
                                presets = presets,
                                activeFilter = presetFilter,
                                onSelectFilter = viewModel::setPresetFilter,
                                onLoadPreset = { preset ->
                                    viewModel.loadPreset(preset)
                                    val targetRoute = if (preset.mode == AsciiMode.PHOTO.name) {
                                        ROUTE_PHOTO
                                    } else {
                                        ROUTE_STUDIO
                                    }
                                    navController.navigate(targetRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onApplyPreset = viewModel::applyPresetAsWallpaper,
                                onDeletePreset = viewModel::deletePreset
                            )
                        }
                    }
                }
            }
        }

        // Edge-to-Edge Fullscreen Live Wallpaper Preview Overlay
        AnimatedVisibility(
            visible = isFullscreenPreview,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            BackHandler(enabled = isFullscreenPreview) {
                isFullscreenPreview = false
            }
            Box(modifier = Modifier.fillMaxSize()) {
                AsciiLiveCanvas(
                    config = activeConfig,
                    photoSource = photoSource,
                    interactiveTouch = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("fullscreen_live_canvas")
                )

                Surface(
                    onClick = { isFullscreenPreview = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .testTag("exit_fullscreen_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloseFullscreen,
                            contentDescription = stringResource(R.string.action_exit_fullscreen),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "EXIT",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = viewModel::applyActiveLiveWallpaper,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                        .testTag("fullscreen_set_wallpaper_button"),
                    shape = RoundedCornerShape(16.dp),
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
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        SavePresetDialog(
            initialName = activePresetName,
            onDismiss = { showSaveDialog = false },
            onConfirmSave = { name ->
                viewModel.saveCurrentPreset(name)
                showSaveDialog = false
            }
        )
    }

    if (showGifExportSheet) {
        GifExportBottomSheet(
            exportState = exportState,
            onStartExport = viewModel::startGifExport,
            onCancelExport = viewModel::cancelGifExport,
            onShareGif = shareExportedGif,
            onDismiss = {
                viewModel.resetExportState()
                showGifExportSheet = false
            }
        )
    }
}
