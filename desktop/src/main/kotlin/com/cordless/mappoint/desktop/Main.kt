package com.cordless.mappoint.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.AspectRatioMode
import com.cordless.mappoint.data.model.CuratedGameCatalog
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.data.updater.UpdateUiState
import com.cordless.mappoint.platform.DesktopWindowChrome
import com.cordless.mappoint.platform.LocalDesktopWindowChrome
import com.cordless.mappoint.ui.cheats.CheatsScreen
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.home.HomeHubScreen
import com.cordless.mappoint.ui.map.InteractiveMapScreen
import com.cordless.mappoint.ui.settings.AspectRatioViewport
import com.cordless.mappoint.ui.settings.SettingsScreen
import com.cordless.mappoint.ui.theme.MapPointTheme
import com.cordless.mappoint.ui.updater.UpdaterDialog
import kotlinx.coroutines.launch
import java.awt.Color
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.geom.Area
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage

private val ConsoleEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private sealed interface DesktopScreen {
    data object Hub : DesktopScreen
    data class MapView(val gameId: String, val openFilters: Boolean) : DesktopScreen
    data class Cheats(val returnTo: DesktopScreen) : DesktopScreen
    data class Settings(val returnTo: DesktopScreen) : DesktopScreen
}

private fun computeWindowSizeForAspect(mode: AspectRatioMode): DpSize {
    val bounds = runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    }.getOrNull()
    val maxW = ((bounds?.width ?: 1600) * 0.92f).toInt().coerceAtLeast(640)
    val maxH = ((bounds?.height ?: 960) * 0.92f).toInt().coerceAtLeast(480)
    val ratio = mode.ratio
    return if (ratio == null) {
        DpSize(
            mode.desktopWidthDp.coerceAtMost(maxW).dp,
            mode.desktopHeightDp.coerceAtMost(maxH).dp
        )
    } else {
        var w = mode.desktopWidthDp.toFloat()
        var h = mode.desktopHeightDp.toFloat()
        if (w > maxW) {
            w = maxW.toFloat()
            h = w / ratio
        }
        if (h > maxH) {
            h = maxH.toFloat()
            w = h * ratio
        }
        DpSize(w.toInt().dp, h.toInt().dp)
    }
}

/**
 * Sleek monochrome white teardrop map-pin taskbar icon on matte obsidian (#0A0B0E).
 */
private fun createAppWindowIcon(): BitmapPainter {
    val size = 64
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

    // Matte obsidian rounded square base
    g.color = Color(0x0A, 0x0B, 0x0E)
    g.fillRoundRect(2, 2, size - 4, size - 4, 18, 18)

    // Smooth monochrome white teardrop map-pin with circular center cutout
    val cx = size * 0.5
    val cy = size * 0.40
    val topR = size * 0.25
    val pin = Path2D.Double().apply {
        moveTo(cx, size * 0.80)
        curveTo(cx - size * 0.10, size * 0.65, cx - topR, cy + topR * 0.55, cx - topR, cy)
        curveTo(cx - topR, cy - topR * 1.02, cx + topR, cy - topR * 1.02, cx + topR, cy)
        curveTo(cx + topR, cy + topR * 0.55, cx + size * 0.10, size * 0.65, cx, size * 0.80)
        closePath()
    }
    val holeR = topR * 0.40
    val shape = Area(pin)
    shape.subtract(Area(Ellipse2D.Double(cx - holeR, cy - holeR, holeR * 2, holeR * 2)))

    g.color = Color.WHITE
    g.fill(shape)
    g.dispose()
    return BitmapPainter(img.toComposeImageBitmap())
}

fun main() = application {
    val prefs = remember { DesktopPreferencesRepository() }
    val updater = remember { DesktopAppUpdater(currentVersion = "2.2.0") }
    val appSettings by prefs.appSettings.collectAsState(initial = prefs.currentSettings)
    val appIcon = remember { createAppWindowIcon() }
    val initialSize = remember { computeWindowSizeForAspect(appSettings.aspectRatio) }
    val windowState = rememberWindowState(
        size = initialSize,
        position = WindowPosition.Aligned(Alignment.Center)
    )

    LaunchedEffect(appSettings.stickDeadzone) {
        GamepadInputBus.stickDeadzone = appSettings.stickDeadzone
    }

    var lastAppliedRatio by remember { mutableStateOf(appSettings.aspectRatio) }
    LaunchedEffect(appSettings.aspectRatio) {
        if (appSettings.aspectRatio != lastAppliedRatio) {
            lastAppliedRatio = appSettings.aspectRatio
            if (windowState.placement == WindowPlacement.Floating) {
                windowState.size = computeWindowSizeForAspect(appSettings.aspectRatio)
            }
        }
    }

    DisposableEffect(Unit) {
        XInputControllerPoller.start()
        onDispose { XInputControllerPoller.stop() }
    }

    val heldKeys = remember { HashSet<Key>() }
    fun syncKeyboardDpad() {
        val dx = (if (Key.DirectionRight in heldKeys) 1f else 0f) - (if (Key.DirectionLeft in heldKeys) 1f else 0f)
        val dy = (if (Key.DirectionDown in heldKeys) 1f else 0f) - (if (Key.DirectionUp in heldKeys) 1f else 0f)
        GamepadInputBus.updateDpadVector(Offset(dx, dy))
    }

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Map Point",
        icon = appIcon,
        undecorated = true,
        onPreviewKeyEvent = { ev ->
            val k = ev.key
            if (k == Key.F11 && ev.type == KeyEventType.KeyDown) {
                windowState.placement = if (windowState.placement == WindowPlacement.Fullscreen) {
                    WindowPlacement.Floating
                } else {
                    WindowPlacement.Fullscreen
                }
                return@Window true
            }
            if (ev.type == KeyEventType.KeyUp) {
                if (k == Key.DirectionUp || k == Key.DirectionDown || k == Key.DirectionLeft || k == Key.DirectionRight) {
                    heldKeys.remove(k)
                    syncKeyboardDpad()
                }
                return@Window false
            }
            if (ev.type != KeyEventType.KeyDown) return@Window false

            when (k) {
                Key.DirectionUp -> {
                    heldKeys.add(k)
                    syncKeyboardDpad()
                    GamepadInputBus.emitDirectionalDedup(GamepadButton.UP, 150L)
                    false
                }
                Key.DirectionDown -> {
                    heldKeys.add(k)
                    syncKeyboardDpad()
                    GamepadInputBus.emitDirectionalDedup(GamepadButton.DOWN, 150L)
                    false
                }
                Key.DirectionLeft -> {
                    heldKeys.add(k)
                    syncKeyboardDpad()
                    GamepadInputBus.emitDirectionalDedup(GamepadButton.LEFT, 150L)
                    false
                }
                Key.DirectionRight -> {
                    heldKeys.add(k)
                    syncKeyboardDpad()
                    GamepadInputBus.emitDirectionalDedup(GamepadButton.RIGHT, 150L)
                    false
                }
                Key.Escape -> {
                    GamepadInputBus.emitButton(GamepadButton.B)
                    true
                }
                Key.Tab -> {
                    GamepadInputBus.emitButton(GamepadButton.X)
                    true
                }
                Key.Equals, Key.NumPadAdd -> {
                    GamepadInputBus.emitButton(GamepadButton.RB)
                    false
                }
                Key.Minus, Key.NumPadSubtract -> {
                    GamepadInputBus.emitButton(GamepadButton.LB)
                    false
                }
                else -> false
            }
        }
    ) {
        val chrome = DesktopWindowChrome(
            isFullscreen = windowState.placement == WindowPlacement.Fullscreen,
            onMinimize = { windowState.isMinimized = true },
            onToggleFullscreen = {
                windowState.placement = if (windowState.placement == WindowPlacement.Fullscreen) {
                    WindowPlacement.Floating
                } else {
                    WindowPlacement.Fullscreen
                }
            },
            onClose = ::exitApplication,
            dragArea = { mod, content ->
                WindowDraggableArea(modifier = mod) {
                    Box { content() }
                }
            }
        )

        CompositionLocalProvider(LocalDesktopWindowChrome provides chrome) {
            MapPointTheme {
                AspectRatioViewport(settings = appSettings) {
                    DesktopMapPointApp(
                        preferencesRepository = prefs,
                        appUpdater = updater,
                        appSettings = appSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopMapPointApp(
    preferencesRepository: DesktopPreferencesRepository,
    appUpdater: DesktopAppUpdater,
    appSettings: AppSettings
) {
    val scope = rememberCoroutineScope()
    val games = CuratedGameCatalog.games
    val gameIds = remember { games.map { it.id } }

    val allFiltersFlow = remember(preferencesRepository, gameIds) {
        preferencesRepository.observeAllFilterStates(gameIds)
    }
    val allFilters by allFiltersFlow.collectAsState(initial = emptyMap())
    val favoriteIds by preferencesRepository.favoriteGameIds.collectAsState(initial = emptySet())
    val lastOpenedGameId by preferencesRepository.lastOpenedGameId.collectAsState(initial = null)
    val updateState by appUpdater.state.collectAsState()
    val isControllerActive by GamepadInputBus.isControllerActive.collectAsState()

    var currentScreen by remember { mutableStateOf<DesktopScreen>(DesktopScreen.Hub) }
    var showUpdaterDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (appSettings.autoCheckUpdates) {
            appUpdater.checkForUpdates(silent = true)
        }
    }

    fun openUpdater() {
        showUpdaterDialog = true
        val current = appUpdater.state.value
        if (current !is UpdateUiState.Downloading &&
            current !is UpdateUiState.ReadyToInstall &&
            current !is UpdateUiState.UpdateAvailable
        ) {
            scope.launch { appUpdater.checkForUpdates(silent = false) }
        }
    }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            if (targetState is DesktopScreen.MapView) {
                (slideInHorizontally(initialOffsetX = { it / 10 }, animationSpec = tween(220, easing = ConsoleEase)) +
                    fadeIn(tween(180, easing = ConsoleEase))) togetherWith
                    (slideOutHorizontally(targetOffsetX = { -it / 12 }, animationSpec = tween(180)) + fadeOut(tween(140)))
            } else {
                (slideInHorizontally(initialOffsetX = { -it / 10 }, animationSpec = tween(200, easing = ConsoleEase)) +
                    fadeIn(tween(170, easing = ConsoleEase))) togetherWith
                    (slideOutHorizontally(targetOffsetX = { it / 10 }, animationSpec = tween(180)) + fadeOut(tween(140)))
            }
        },
        label = "desktop_screen_transition"
    ) { screen ->
        when (screen) {
            is DesktopScreen.Hub -> {
                HomeHubScreen(
                    games = games,
                    filterStates = allFilters,
                    favoriteIds = favoriteIds,
                    lastOpenedGameId = lastOpenedGameId,
                    currentVersion = appUpdater.currentVersion,
                    updateState = updateState,
                    appSettings = appSettings,
                    isControllerActive = isControllerActive,
                    isInputActive = !showUpdaterDialog,
                    onOpenGame = { game, openFilters ->
                        scope.launch { preferencesRepository.recordGameOpened(game.id) }
                        currentScreen = DesktopScreen.MapView(game.id, openFilters)
                    },
                    onToggleFavorite = { gameId ->
                        scope.launch { preferencesRepository.toggleFavorite(gameId) }
                    },
                    onOpenUpdater = { openUpdater() },
                    onOpenSettings = {
                        currentScreen = DesktopScreen.Settings(returnTo = DesktopScreen.Hub)
                    },
                    onOpenCheats = {
                        currentScreen = DesktopScreen.Cheats(returnTo = DesktopScreen.Hub)
                    },
                    onControllerUsed = {}
                )
            }
            is DesktopScreen.MapView -> {
                val game = CuratedGameCatalog.findById(screen.gameId) ?: games.first()
                val filterState = allFilters[game.id] ?: SavedGameFilterState(gameId = game.id)
                InteractiveMapScreen(
                    game = game,
                    filterState = filterState,
                    appSettings = appSettings,
                    isControllerActive = isControllerActive,
                    isInputActive = !showUpdaterDialog,
                    openFiltersInitially = screen.openFilters,
                    onBack = { currentScreen = DesktopScreen.Hub },
                    onUpdateFilter = { transform ->
                        scope.launch { preferencesRepository.updateFilterState(game.id, transform) }
                    },
                    onClearFilters = {
                        scope.launch { preferencesRepository.clearFilters(game.id) }
                    },
                    onOpenCheats = {
                        currentScreen = DesktopScreen.Cheats(returnTo = screen)
                    },
                    onOpenSettings = {
                        currentScreen = DesktopScreen.Settings(returnTo = screen)
                    },
                    onControllerUsed = {}
                )
            }
            is DesktopScreen.Cheats -> {
                CheatsScreen(
                    isControllerActive = isControllerActive,
                    isInputActive = !showUpdaterDialog,
                    showControllerHints = appSettings.showControllerHints,
                    onBack = { currentScreen = screen.returnTo }
                )
            }
            is DesktopScreen.Settings -> {
                SettingsScreen(
                    settings = appSettings,
                    currentVersion = appUpdater.currentVersion,
                    isControllerActive = isControllerActive,
                    isInputActive = !showUpdaterDialog,
                    onUpdateSettings = { transform ->
                        scope.launch { preferencesRepository.updateAppSettings(transform) }
                    },
                    onOpenUpdater = { openUpdater() },
                    onBack = { currentScreen = screen.returnTo }
                )
            }
        }
    }

    if (showUpdaterDialog) {
        UpdaterDialog(
            state = updateState,
            currentVersion = appUpdater.currentVersion,
            canInstallPackages = true,
            onDismiss = {
                if (appUpdater.state.value is UpdateUiState.Downloading) {
                    appUpdater.cancelDownload()
                }
                showUpdaterDialog = false
                appUpdater.resetIfFinished()
            },
            onCheckAgain = {
                scope.launch { appUpdater.checkForUpdates(silent = false) }
            },
            onDownload = { release ->
                scope.launch { appUpdater.downloadUpdate(release) }
            },
            onCancelDownload = { appUpdater.cancelDownload() },
            onInstallApk = { file -> appUpdater.openDownloadedUpdate(file) },
            onOpenInstallPermission = {},
            onOpenReleasePage = { url -> appUpdater.openReleasePage(url) }
        )
    }
}
