package com.cordless.mappoint

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cordless.mappoint.data.model.CuratedGameCatalog
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.data.repository.MapPreferencesRepository
import com.cordless.mappoint.data.updater.AppUpdater
import com.cordless.mappoint.ui.home.HomeHubScreen
import com.cordless.mappoint.ui.map.InteractiveMapScreen
import com.cordless.mappoint.ui.updater.UpdaterDialog
import kotlinx.coroutines.launch

@Composable
fun MapPointApp(
    preferencesRepository: MapPreferencesRepository,
    appUpdater: AppUpdater,
    isControllerActive: Boolean,
    onControllerUsed: () -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    val games = CuratedGameCatalog.games
    val gameIds = remember { games.map { it.id } }

    val allFilters by preferencesRepository
        .observeAllFilterStates(gameIds)
        .collectAsState(initial = emptyMap())
    val favoriteIds by preferencesRepository
        .favoriteGameIds
        .collectAsState(initial = emptySet())
    val lastOpenedGameId by preferencesRepository
        .lastOpenedGameId
        .collectAsState(initial = null)
    val updateState by appUpdater.state.collectAsState()

    var showUpdaterDialog by remember { mutableStateOf(false) }

    // Silent background update check on launch
    LaunchedEffect(Unit) {
        appUpdater.checkForUpdates(silent = true)
    }

    NavHost(
        navController = navController,
        startDestination = "hub",
        enterTransition = {
            fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.96f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        },
        exitTransition = {
            fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 1.02f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        },
        popEnterTransition = {
            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.97f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        },
        popExitTransition = {
            fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 0.95f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        }
    ) {
        composable("hub") {
            HomeHubScreen(
                games = games,
                filterStates = allFilters,
                favoriteIds = favoriteIds,
                lastOpenedGameId = lastOpenedGameId,
                currentVersion = appUpdater.currentVersion,
                updateState = updateState,
                isControllerActive = isControllerActive,
                onOpenGame = { game, openFilters ->
                    scope.launch { preferencesRepository.recordGameOpened(game.id) }
                    navController.navigate("map/${game.id}?openFilters=$openFilters")
                },
                onToggleFavorite = { gameId ->
                    scope.launch { preferencesRepository.toggleFavorite(gameId) }
                },
                onOpenUpdater = {
                    showUpdaterDialog = true
                    scope.launch { appUpdater.checkForUpdates(silent = false) }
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
        ) { backStackEntry ->
            val gameId = backStackEntry.arguments?.getString("gameId") ?: return@composable
            val openFilters = backStackEntry.arguments?.getBoolean("openFilters") ?: false
            val game = CuratedGameCatalog.findById(gameId) ?: return@composable
            val filterState = allFilters[game.id] ?: SavedGameFilterState(gameId = game.id)

            InteractiveMapScreen(
                game = game,
                filterState = filterState,
                isControllerActive = isControllerActive,
                openFiltersInitially = openFilters,
                onBack = { navController.popBackStack() },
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
                onControllerUsed = onControllerUsed
            )
        }
    }

    if (showUpdaterDialog) {
        UpdaterDialog(
            state = updateState,
            currentVersion = appUpdater.currentVersion,
            canInstallPackages = appUpdater.canInstallPackages(),
            onDismiss = {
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
            onInstallApk = { file -> appUpdater.launchApkInstaller(file) },
            onOpenInstallPermission = { appUpdater.openInstallPermissionSettings() },
            onOpenReleasePage = { url -> appUpdater.openReleasePage(url) }
        )
    }
}
