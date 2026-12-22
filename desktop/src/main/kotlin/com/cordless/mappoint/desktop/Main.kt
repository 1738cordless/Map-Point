package com.cordless.mappoint.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.cordless.mappoint.data.model.CuratedGameCatalog
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.data.updater.UpdateUiState
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.home.HomeHubScreen
import com.cordless.mappoint.ui.map.InteractiveMapScreen
import com.cordless.mappoint.ui.theme.MapPointColors
import com.cordless.mappoint.ui.theme.MapPointTheme
import com.cordless.mappoint.ui.updater.UpdaterDialog
import kotlinx.coroutines.launch
import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage

private val ConsoleEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private sealed interface DesktopScreen {
    data object Hub : DesktopScreen
    data class MapView(val gameId: String, val openFilters: Boolean) : DesktopScreen
}

private fun createAppWindowIcon(): BitmapPainter {
    val size = 64
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.color = Color(0x12, 0x14, 0x19)
    g.fillRoundRect(2, 2, size - 4, size - 4, 16, 16)
    g.color = Color(0xE2, 0xB4, 0x4D)
    g.stroke = BasicStroke(3f)
    g.drawRoundRect(3, 3, size - 6, size - 6, 15, 15)
    g.drawOval(14, 14, size - 28, size - 28)
    val xs = intArrayOf(32, 38, 32, 26)
    val ys = intArrayOf(14, 32, 50, 32)
    g.fillPolygon(xs, ys, 4)
    g.color = Color(0x12, 0x14, 0x19)
    g.fillOval(29, 29, 6, 6)
    g.dispose()
    return BitmapPainter(img.toComposeImageBitmap())
}

fun main() = application {
    val prefs = remember { DesktopPreferencesRepository() }
    val updater = remember { DesktopAppUpdater(currentVersion = "1.3.0") }
    val appIcon = remember { createAppWindowIcon() }
    val windowState = rememberWindowState(
        size = DpSize(1320.dp, 840.dp),
        position = WindowPosition.Aligned(Alignment.Center)
    )

    // Start native Windows XInput controller polling (Xbox / ROG Ally / Legion Go / 8BitDo)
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
                    WindowPlacement.Maximized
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
        MapPointTheme {
            val isControllerActive by GamepadInputBus.isControllerActive.collectAsState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MapPointColors.Obsidian)
            ) {
                IntegratedWindowTitleBar(
                    windowState = windowState,
                    versionName = updater.currentVersion,
                    isControllerActive = isControllerActive,
                    onMinimize = { windowState.isMinimized = true },
                    onToggleFullscreenBorderless = {
                        windowState.placement = when (windowState.placement) {
                            WindowPlacement.Floating -> WindowPlacement.Fullscreen
                            WindowPlacement.Fullscreen -> WindowPlacement.Maximized // True Borderless Windowed
                            WindowPlacement.Maximized -> WindowPlacement.Floating
                        }
                    },
                    onClose = ::exitApplication
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    DesktopMapPointApp(
                        preferencesRepository = prefs,
                        appUpdater = updater
                    )
                }
            }
        }
    }
}

/**
 * Sleek integrated dark frameless title bar replacing Windows' default grey chrome.
 * - Left: draggable area + brand mark + XInput status indicator
 * - Right: Minimize, Fullscreen/Borderless toggle (turns into "Borderless" when Fullscreened), and Close (X)
 */
@Composable
private fun WindowScope.IntegratedWindowTitleBar(
    windowState: WindowState,
    versionName: String,
    isControllerActive: Boolean,
    onMinimize: () -> Unit,
    onToggleFullscreenBorderless: () -> Unit,
    onClose: () -> Unit
) {
    val isFullscreen = windowState.placement == WindowPlacement.Fullscreen
    val isBorderless = windowState.placement == WindowPlacement.Maximized

    Column(modifier = Modifier.fillMaxWidth().background(MapPointColors.Obsidian)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Draggable left & center region
            WindowDraggableArea(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = MapPointColors.AmberAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "MAP POINT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp,
                        color = MapPointColors.InkPrimary
                    )
                    Text(
                        text = "v$versionName",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MapPointColors.InkMuted
                    )
                    if (isControllerActive) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MapPointColors.SuccessGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MapPointColors.SuccessGreen.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(MapPointColors.SuccessGreen)
                                )
                                Text(
                                    text = "Controller",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MapPointColors.SuccessGreen
                                )
                            }
                        }
                    }
                }
            }

            // Integrated Right Window Controls: Minimize | Fullscreen <-> Borderless | Close (X)
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WindowChromeButton(
                    icon = Icons.Rounded.Minimize,
                    contentDescription = "Minimize",
                    onClick = onMinimize
                )

                WindowChromeButton(
                    icon = when {
                        isFullscreen -> Icons.Rounded.CropFree
                        isBorderless -> Icons.Rounded.FilterNone
                        else -> Icons.Rounded.Fullscreen
                    },
                    label = when {
                        isFullscreen -> "Borderless"
                        isBorderless -> "Windowed"
                        else -> null
                    },
                    contentDescription = when {
                        isFullscreen -> "Switch to Borderless"
                        isBorderless -> "Restore Windowed"
                        else -> "Fullscreen"
                    },
                    accentTint = isFullscreen,
                    onClick = onToggleFullscreenBorderless
                )

                WindowChromeButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    isClose = true,
                    onClick = onClose
                )
            }
        }
        HorizontalDivider(color = MapPointColors.BorderSubtle.copy(alpha = 0.7f))
    }
}

@Composable
private fun WindowChromeButton(
    icon: ImageVector,
    contentDescription: String,
    label: String? = null,
    isClose: Boolean = false,
    accentTint: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bgColor = when {
        isClose && isHovered -> MapPointColors.ErrorRed
        isHovered -> MapPointColors.SurfaceInteractive
        else -> ComposeColor.Transparent
    }
    val fgColor = when {
        isClose && isHovered -> ComposeColor.White
        accentTint -> MapPointColors.AmberAccent
        isHovered -> MapPointColors.InkPrimary
        else -> MapPointColors.InkSecondary
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .background(bgColor)
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = if (label != null) 12.dp else 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            if (label != null) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor
                )
            }
        }
    }
}

@Composable
private fun DesktopMapPointApp(
    preferencesRepository: DesktopPreferencesRepository,
    appUpdater: DesktopAppUpdater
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
        appUpdater.checkForUpdates(silent = true)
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
                    isControllerActive = isControllerActive,
                    isInputActive = !showUpdaterDialog,
                    onOpenGame = { game, openFilters ->
                        scope.launch { preferencesRepository.recordGameOpened(game.id) }
                        currentScreen = DesktopScreen.MapView(game.id, openFilters)
                    },
                    onToggleFavorite = { gameId ->
                        scope.launch { preferencesRepository.toggleFavorite(gameId) }
                    },
                    onOpenUpdater = {
                        showUpdaterDialog = true
                        val current = appUpdater.state.value
                        if (current !is UpdateUiState.Downloading &&
                            current !is UpdateUiState.ReadyToInstall &&
                            current !is UpdateUiState.UpdateAvailable
                        ) {
                            scope.launch { appUpdater.checkForUpdates(silent = false) }
                        }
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
                    onControllerUsed = {}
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
