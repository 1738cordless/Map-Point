package com.cordless.mappoint

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.CuratedGameCatalog
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.data.repository.MapPreferencesRepository
import com.cordless.mappoint.data.updater.AppUpdater
import com.cordless.mappoint.data.updater.UpdateUiState
import com.cordless.mappoint.platform.LocalPlatformBackHandler
import com.cordless.mappoint.ui.cheats.CheatsScreen
import com.cordless.mappoint.ui.home.HomeHubScreen
import com.cordless.mappoint.ui.map.InteractiveMapScreen
import com.cordless.mappoint.ui.settings.SettingsScreen
import com.cordless.mappoint.ui.updater.UpdaterDialog
import kotlinx.coroutines.launch

private val ConsoleEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun MapPointApp(
    preferencesRepository: MapPreferencesRepository,
    appUpdater: AppUpdater,
    appSettings: AppSettings = AppSettings(),
    isControllerActive: Boolean,
    onControllerUsed: () -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val games = CuratedGameCatalog.games
    val gameIds = remember { games.map { it.id } }

    // Remember the Flow instance so recompositions never recreate or reset it
    val allFiltersFlow = remember(preferencesRepository, gameIds) {
        preferencesRepository.observeAllFilterStates(gameIds)
    }
    val allFilters by allFiltersFlow.collectAsState(initial = emptyMap())
    val favoriteIds by preferencesRepository.favoriteGameIds.collectAsState(initial = emptySet())
    val lastOpenedGameId by preferencesRepository.lastOpenedGameId.collectAsState(initial = null)
    val updateState by appUpdater.state.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "hub"

    var showUpdaterDialog by remember { mutableStateOf(false) }
    var canInstallPackages by remember { mutableStateOf(appUpdater.canInstallPackages()) }
    var pendingInstallAfterPermission by remember { mutableStateOf(false) }

    // Re-check install permission on ON_RESUME without re-registering on every download tick
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = appUpdater.canInstallPackages()
                canInstallPackages = allowed
                if (allowed && pendingInstallAfterPermission) {
                    pendingInstallAfterPermission = false
                    val ready = appUpdater.state.value as? UpdateUiState.ReadyToInstall
                    if (ready != null) {
                        appUpdater.launchApkInstaller(ready.apkFile)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (appSettings.autoCheckUpdates) {
            appUpdater.checkForUpdates(silent = true)
        }
    }

    fun openUpdater() {
        canInstallPackages = appUpdater.canInstallPackages()
        showUpdaterDialog = true
        val current = appUpdater.state.value
        if (current !is UpdateUiState.Downloading &&
            current !is UpdateUiState.ReadyToInstall &&
            current !is UpdateUiState.UpdateAvailable
        ) {
            scope.launch { appUpdater.checkForUpdates(silent = false) }
        }
    }

    CompositionLocalProvider(
        LocalPlatformBackHandler provides { enabled, onBack ->
            BackHandler(enabled = enabled, onBack = onBack)
        }
    ) {
    NavHost(
        navController = navController,
        startDestination = "hub",
        enterTransition = {
            slideInHorizontally(initialOffsetX = { it / 8 }, animationSpec = tween(240, easing = ConsoleEase)) +
                fadeIn(tween(200, easing = ConsoleEase))
        },
        exitTransition = {
            slideOutHorizontally(targetOffsetX = { -it / 12 }, animationSpec = tween(200, easing = ConsoleEase)) +
                fadeOut(tween(160))
        },
        popEnterTransition = {
            slideInHorizontally(initialOffsetX = { -it / 10 }, animationSpec = tween(220, easing = ConsoleEase)) +
                fadeIn(tween(180, easing = ConsoleEase))
        },
        popExitTransition = {
            slideOutHorizontally(targetOffsetX = { it / 8 }, animationSpec = tween(200, easing = ConsoleEase)) +
                fadeOut(tween(160))
        }
    ) {
        composable("hub") {
            val hubInputActive = !showUpdaterDialog && currentRoute == "hub"
            HomeHubScreen(
                games = games,
                filterStates = allFilters,
                favoriteIds = favoriteIds,
                lastOpenedGameId = lastOpenedGameId,
                currentVersion = appUpdater.currentVersion,
                updateState = updateState,
                appSettings = appSettings,
                isControllerActive = isControllerActive,
                isInputActive = hubInputActive,
                onOpenGame = { game, openFilters ->
                    scope.launch { preferencesRepository.recordGameOpened(game.id) }
                    navController.navigate("map/${game.id}?openFilters=$openFilters") {
                        launchSingleTop = true
                    }
                },
                onToggleFavorite = { gameId ->
                    scope.launch { preferencesRepository.toggleFavorite(gameId) }
                },
                onOpenUpdater = { openUpdater() },
                onOpenSettings = {
                    navController.navigate("settings") { launchSingleTop = true }
                },
                onOpenCheats = {
                    navController.navigate("cheats") { launchSingleTop = true }
                },
                onControllerUsed = onControllerUsed
            )
        }

        composable(
            route = "map/{gameId}?openFilters={openFilters}",
            arguments = listOf(
                navArgument("gameId") { type = NavType.StringType },
                navArgument("openFilters") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { entry ->
            val gameId = entry.arguments?.getString("gameId") ?: return@composable
            val openFilters = entry.arguments?.getBoolean("openFilters") ?: false
            val game = CuratedGameCatalog.findById(gameId) ?: return@composable
            val filterState = allFilters[game.id] ?: SavedGameFilterState(gameId = game.id)
            val mapInputActive = !showUpdaterDialog && currentRoute.startsWith("map/")

            InteractiveMapScreen(
                game = game,
                filterState = filterState,
                appSettings = appSettings,
                isControllerActive = isControllerActive,
                isInputActive = mapInputActive,
                openFiltersInitially = openFilters,
                onBack = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    }
                },
                onUpdateFilter = { transform ->
                    scope.launch {
                        preferencesRepository.updateFilterState(game.id, transform)
                    }
                },
                onClearFilters = {
                    scope.launch {
                        preferencesRepository.clearFilters(game.id)
                    }
                },
                onOpenCheats = {
                    navController.navigate("cheats") { launchSingleTop = true }
                },
                onOpenSettings = {
                    navController.navigate("settings") { launchSingleTop = true }
                },
                onControllerUsed = onControllerUsed
            )
        }

        composable("cheats") {
            val cheatsInputActive = !showUpdaterDialog && currentRoute == "cheats"
            CheatsScreen(
                isControllerActive = isControllerActive,
                isInputActive = cheatsInputActive,
                showControllerHints = appSettings.showControllerHints,
                onBack = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable("settings") {
            val settingsInputActive = !showUpdaterDialog && currentRoute == "settings"
            SettingsScreen(
                settings = appSettings,
                currentVersion = appUpdater.currentVersion,
                isControllerActive = isControllerActive,
                isInputActive = settingsInputActive,
                onUpdateSettings = { transform ->
                    scope.launch { preferencesRepository.updateAppSettings(transform) }
                },
                onOpenUpdater = { openUpdater() },
                onBack = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    }
                }
            )
        }
    }
    }

    if (showUpdaterDialog) {
        UpdaterDialog(
            state = updateState,
            currentVersion = appUpdater.currentVersion,
            canInstallPackages = canInstallPackages,
            onDismiss = {
                if (appUpdater.state.value is UpdateUiState.Downloading) {
                    appUpdater.cancelDownload()
                }
                showUpdaterDialog = false
                pendingInstallAfterPermission = false
                appUpdater.resetIfFinished()
            },
            onCheckAgain = {
                canInstallPackages = appUpdater.canInstallPackages()
                scope.launch { appUpdater.checkForUpdates(silent = false) }
            },
            onDownload = { release ->
                scope.launch { appUpdater.downloadUpdate(release) }
            },
            onCancelDownload = { appUpdater.cancelDownload() },
            onInstallApk = { file ->
                canInstallPackages = appUpdater.canInstallPackages()
                appUpdater.launchApkInstaller(file)
            },
            onOpenInstallPermission = {
                pendingInstallAfterPermission = true
                appUpdater.openInstallPermissionSettings()
            },
            onOpenReleasePage = { url -> appUpdater.openReleasePage(url) }
        )
    }
}
