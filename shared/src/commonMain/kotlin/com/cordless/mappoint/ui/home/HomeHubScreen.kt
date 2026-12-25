package com.cordless.mappoint.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.cordless.mappoint.platform.DesktopWindowControlButtons
import com.cordless.mappoint.platform.LocalDesktopWindowChrome
import com.cordless.mappoint.platform.PlatformBackHandler
import com.cordless.mappoint.platform.rememberAppPainter
import com.cordless.mappoint.ui.theme.MapPointLogo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.GameMapEntry
import com.cordless.mappoint.data.model.NativeMapMarkers
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.data.updater.UpdateUiState
import com.cordless.mappoint.ui.controller.ControllerHintPill
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.theme.MapPointColors

@Composable
fun HomeHubScreen(
    games: List<GameMapEntry>,
    filterStates: Map<String, SavedGameFilterState>,
    favoriteIds: Set<String>,
    lastOpenedGameId: String?,
    currentVersion: String,
    updateState: UpdateUiState,
    appSettings: AppSettings = AppSettings(),
    isControllerActive: Boolean,
    isInputActive: Boolean,
    onOpenGame: (GameMapEntry, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenUpdater: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenCheats: () -> Unit = {},
    onControllerUsed: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
    ) {
    val isNarrowWidth = maxWidth < 540.dp
    val isCompactHeight = maxHeight < 580.dp
    val heroHeight = when {
        maxHeight < 540.dp -> 166.dp
        maxHeight < 680.dp -> 194.dp
        else -> 224.dp
    }
    val gridColumns = when {
        maxWidth >= 980.dp -> 3
        maxWidth >= 560.dp -> 2
        else -> 1
    }

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    PlatformBackHandler(enabled = searchVisible) {
        searchVisible = false
        searchQuery = ""
    }
    var sortMode by remember { mutableStateOf("curated") }
    val gridState = rememberLazyGridState()

    val orderedGames = remember(games, favoriteIds, searchQuery, sortMode, filterStates) {
        val filtered = games.filter { game ->
            searchQuery.isBlank() ||
                game.title.contains(searchQuery, ignoreCase = true) ||
                game.regionName.contains(searchQuery, ignoreCase = true) ||
                game.studio.contains(searchQuery, ignoreCase = true)
        }
        when (sortMode) {
            "az" -> filtered.sortedBy { it.title }
            "progress" -> filtered.sortedByDescending { filterStates[it.id]?.foundCount ?: 0 }
            "pinned" -> filtered.filter { it.id in favoriteIds }.ifEmpty { filtered }
            else -> filtered.sortedByDescending { it.id in favoriteIds }
        }
    }

    var selectedGameId by remember { mutableStateOf(lastOpenedGameId ?: games.first().id) }
    var hasSyncedInitialGame by remember { mutableStateOf(false) }
    LaunchedEffect(lastOpenedGameId) {
        if (!hasSyncedInitialGame && lastOpenedGameId != null) {
            selectedGameId = lastOpenedGameId
            hasSyncedInitialGame = true
        }
    }

    val selectedIndex = remember(orderedGames, selectedGameId) {
        orderedGames.indexOfFirst { it.id == selectedGameId }.coerceAtLeast(0)
    }
    val activeGame = orderedGames.getOrElse(selectedIndex) { games.first() }

    // Scroll grid smoothly to selected card whenever selection changes (separate effect so it is NEVER cancelled!)
    LaunchedEffect(selectedIndex, isControllerActive) {
        if (isControllerActive && orderedGames.isNotEmpty()) {
            // Item 0 = Hero, Item 1 = Controls, Item 2+ = Game Cards
            if (selectedIndex < gridColumns) {
                gridState.animateScrollToItem(0)
            } else {
                val itemIdx = selectedIndex + 2
                val visible = gridState.layoutInfo.visibleItemsInfo
                val alreadyVisible = visible.any {
                    it.index == itemIdx &&
                        it.offset.y >= 0 &&
                        it.offset.y + it.size.height <= gridState.layoutInfo.viewportEndOffset
                }
                if (!alreadyVisible) {
                    gridState.animateScrollToItem((itemIdx - gridColumns).coerceAtLeast(1))
                }
            }
        }
    }

    // Latest refs for stable single-collector Gamepad loop (never restarts on card change!)
    val latestGames by rememberUpdatedState(orderedGames)
    val latestSelectedIdx by rememberUpdatedState(selectedIndex)
    val latestActiveGame by rememberUpdatedState(activeGame)
    val latestCols by rememberUpdatedState(gridColumns)
    val latestSortMode by rememberUpdatedState(sortMode)

    LaunchedEffect(isInputActive) {
        if (!isInputActive) return@LaunchedEffect
        GamepadInputBus.buttons.collect { button ->
            val list = latestGames
            if (list.isEmpty()) return@collect
            val idx = latestSelectedIdx
            val cols = latestCols
            when (button) {
                GamepadButton.RIGHT -> {
                    val next = (idx + 1) % list.size
                    selectedGameId = list[next].id
                }
                GamepadButton.LEFT -> {
                    val prev = (idx - 1 + list.size) % list.size
                    selectedGameId = list[prev].id
                }
                GamepadButton.DOWN -> {
                    val next = (idx + cols).coerceAtMost(list.lastIndex)
                    selectedGameId = list[next].id
                }
                GamepadButton.UP -> {
                    val prev = (idx - cols).coerceAtLeast(0)
                    selectedGameId = list[prev].id
                }
                GamepadButton.A -> onOpenGame(latestActiveGame, false)
                GamepadButton.X -> onOpenGame(latestActiveGame, true)
                GamepadButton.Y -> onOpenUpdater()
                GamepadButton.START, GamepadButton.SELECT -> onOpenSettings()
                GamepadButton.RB -> onToggleFavorite(latestActiveGame.id)
                GamepadButton.B -> {
                    if (searchVisible) {
                        searchVisible = false
                        searchQuery = ""
                    }
                }
                GamepadButton.LB -> {
                    val modes = listOf("curated", "progress", "az", "pinned")
                    sortMode = modes[(modes.indexOf(latestSortMode) + 1) % modes.size]
                }
                else -> {}
            }
        }
    }

    val hasUpdateAvailable = updateState is UpdateUiState.UpdateAvailable ||
        updateState is UpdateUiState.ReadyToInstall

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Single Unified Top Bar: sleek monochrome white drop-pin + bubbly logo on left, actions + window controls on right
            val desktopChrome = LocalDesktopWindowChrome.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (desktopChrome != null) {
                    desktopChrome.dragArea(Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            MapPointLogo(iconSize = 21.dp, fontSizeSp = 19f)
                        }
                    }
                } else {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        MapPointLogo(iconSize = 21.dp, fontSizeSp = 19f)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MapPointColors.InkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MapPointColors.InkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenUpdater,
                        shape = RoundedCornerShape(8.dp),
                        color = if (hasUpdateAvailable) MapPointColors.AmberDim else MapPointColors.SurfaceDark,
                        border = BorderStroke(
                            1.dp,
                            if (hasUpdateAvailable) MapPointColors.AmberAccent else MapPointColors.BorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Updates",
                                tint = if (hasUpdateAvailable) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (hasUpdateAvailable) "Update" else "v$currentVersion",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasUpdateAvailable) MapPointColors.AmberAccent else MapPointColors.InkSecondary
                            )
                            if (hasUpdateAvailable) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MapPointColors.AmberAccent)
                                )
                            }
                        }
                    }

                    if (desktopChrome != null) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .width(1.dp)
                                .height(20.dp)
                                .background(MapPointColors.BorderStrong)
                        )
                        DesktopWindowControlButtons(chrome = desktopChrome)
                    }
                }
            }

            HorizontalDivider(color = MapPointColors.BorderSubtle)

            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    placeholder = { Text("Search games, regions, or studios…") },
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MapPointColors.BorderStrong,
                        unfocusedBorderColor = MapPointColors.BorderSubtle,
                        focusedContainerColor = MapPointColors.SurfaceDark,
                        unfocusedContainerColor = MapPointColors.SurfaceDark
                    )
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                state = gridState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = if (isNarrowWidth) 12.dp else 18.dp,
                    end = if (isNarrowWidth) 12.dp else 18.dp,
                    top = if (isCompactHeight) 10.dp else 14.dp,
                    bottom = if (isControllerActive && appSettings.showControllerHints) 64.dp else 22.dp
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isNarrowWidth) 10.dp else 14.dp)
            ) {
                // Item 0: Spotlight Hero
                item(span = { GridItemSpan(gridColumns) }) {
                    SpotlightHeroBanner(
                        game = activeGame,
                        filterState = filterStates[activeGame.id],
                        isFavorite = activeGame.id in favoriteIds,
                        isLastPlayed = activeGame.id == lastOpenedGameId,
                        bannerHeight = heroHeight,
                        isCompact = isCompactHeight || isNarrowWidth,
                        onLaunchMap = { onOpenGame(activeGame, false) },
                        onOpenFilters = { onOpenGame(activeGame, true) },
                        onToggleFavorite = { onToggleFavorite(activeGame.id) }
                    )
                }

                // Item 1: Section & Sort Bar
                item(span = { GridItemSpan(gridColumns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isNarrowWidth) "LIBRARY · ${orderedGames.size}" else "ATLAS LIBRARY · ${orderedGames.size}",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.2.sp,
                            color = MapPointColors.InkMuted,
                            maxLines = 1
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(
                                "curated" to "Curated",
                                "progress" to "Found",
                                "az" to "A–Z",
                                "pinned" to "Pinned"
                            ).forEach { (key, label) ->
                                val selected = sortMode == key
                                Surface(
                                    onClick = { sortMode = key },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (selected) MapPointColors.SurfaceInteractive else MapPointColors.SurfaceDark,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MapPointColors.BorderStrong else MapPointColors.BorderSubtle
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MapPointColors.InkPrimary else MapPointColors.InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Item 2+: Game Atlas Cards
                itemsIndexed(orderedGames, key = { _, game -> game.id }) { _, game ->
                    GameAtlasCard(
                        game = game,
                        filterState = filterStates[game.id],
                        isFavorite = game.id in favoriteIds,
                        isSelected = game.id == activeGame.id,
                        isControllerActive = isControllerActive,
                        onClick = {
                            selectedGameId = game.id
                            onOpenGame(game, false)
                        },
                        onFilterClick = {
                            selectedGameId = game.id
                            onOpenGame(game, true)
                        }
                    )
                }
            }
        }

        // Controller Prompt Bar
        AnimatedVisibility(
            visible = isControllerActive && appSettings.showControllerHints,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp, start = 10.dp, end = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isNarrowWidth) 9.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("A", "Open", MapPointColors.AmberAccent)
                    ControllerHintPill("X", "Filters")
                    ControllerHintPill("LB", "Sort")
                    ControllerHintPill("RB", "Pin")
                    ControllerHintPill("START", "Settings")
                    ControllerHintPill("Y", "Update")
                }
            }
        }
    }
    }
}

@Composable
private fun SpotlightHeroBanner(
    game: GameMapEntry,
    filterState: SavedGameFilterState?,
    isFavorite: Boolean,
    isLastPlayed: Boolean = false,
    bannerHeight: androidx.compose.ui.unit.Dp = 224.dp,
    isCompact: Boolean = false,
    onLaunchMap: () -> Unit,
    onOpenFilters: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val totalPins = remember(game.id) { NativeMapMarkers.markersFor(game.id).size }
    val foundCount = filterState?.foundCount ?: 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MapPointColors.BorderStrong, RoundedCornerShape(14.dp))
            .clickable(onClick = onLaunchMap)
    ) {
        AnimatedContent(
            targetState = game,
            transitionSpec = {
                fadeIn(tween(220, easing = FastOutSlowInEasing))
                    .togetherWith(fadeOut(tween(160, easing = FastOutSlowInEasing)))
            },
            label = "heroSwap"
        ) { target ->
            val savedSummary = if (target.id == game.id) filterState?.summaryLabel() else null
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = rememberAppPainter(target.keyArtRes),
                    contentDescription = target.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x1E0A0B0E),
                                0.45f to Color(0x800A0B0E),
                                1.0f to Color(0xF50A0B0E)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xD60A0B0E),
                                0.55f to Color(0x380A0B0E),
                                1.0f to Color.Transparent
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isCompact) 10.dp else 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (isLastPlayed && target.id == game.id) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFF3F5F9)
                            ) {
                                Text(
                                    text = "CONTINUE",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = MapPointColors.Obsidian
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MapPointColors.Obsidian.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, MapPointColors.BorderSubtle)
                        ) {
                            Text(
                                text = "${target.studio} · ${target.releaseYear}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                color = MapPointColors.InkSecondary
                            )
                        }
                        if (foundCount > 0 && target.id == game.id) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MapPointColors.Obsidian.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, MapPointColors.SuccessGreen.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "$foundCount/$totalPins Found",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MapPointColors.SuccessGreen
                                )
                            }
                        }
                        if (savedSummary != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MapPointColors.Obsidian.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, MapPointColors.AmberAccent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = savedSummary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MapPointColors.AmberAccent
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onToggleFavorite,
                        shape = CircleShape,
                        color = MapPointColors.Obsidian.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, MapPointColors.BorderSubtle)
                    ) {
                        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Pin",
                                tint = if (isFavorite) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(if (isCompact) 12.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                ) {
                    Image(
                        painter = rememberAppPainter(target.logoRes),
                        contentDescription = "${target.title} logo",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart,
                        modifier = Modifier
                            .height(if (isCompact) 32.dp else 42.dp)
                            .fillMaxWidth(0.62f)
                    )

                    Text(
                        text = "${target.regionName} — ${target.subtitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MapPointColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(
                            onClick = onLaunchMap,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MapPointColors.InkPrimary,
                                contentColor = MapPointColors.Obsidian
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Map", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenFilters,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MapPointColors.BorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MapPointColors.Obsidian.copy(alpha = 0.78f),
                                contentColor = MapPointColors.InkPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Filters")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameAtlasCard(
    game: GameMapEntry,
    filterState: SavedGameFilterState?,
    isFavorite: Boolean,
    isSelected: Boolean,
    isControllerActive: Boolean,
    onClick: () -> Unit,
    onFilterClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.022f else 1f,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "cScale"
    )
    val borderW by animateDpAsState(
        targetValue = if (isSelected) 2.5.dp else 1.dp,
        animationSpec = tween(150),
        label = "cBorderW"
    )
    val borderCol by animateColorAsState(
        targetValue = if (isSelected) MapPointColors.InkPrimary else MapPointColors.BorderSubtle,
        animationSpec = tween(160),
        label = "cBorderC"
    )

    val totalPins = remember(game.id) { NativeMapMarkers.markersFor(game.id).size }
    val foundCount = filterState?.foundCount ?: 0
    val savedSummary = filterState?.summaryLabel()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.2f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(13.dp))
            .border(borderW, borderCol, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = rememberAppPainter(game.keyArtRes),
            contentDescription = game.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(if (isSelected) 0x0A0A0B0E else 0x260A0B0E),
                        0.48f to Color(0x660A0B0E),
                        1.0f to Color(0xF20A0B0E)
                    )
                )
        )

        // Top-left: Controller A · OPEN badge or Found count
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isSelected && isControllerActive) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MapPointColors.InkPrimary
                ) {
                    Text(
                        text = "A · OPEN",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MapPointColors.Obsidian
                    )
                }
            }
            if (foundCount > 0) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, MapPointColors.SuccessGreen.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MapPointColors.SuccessGreen, modifier = Modifier.size(11.dp))
                        Text(
                            text = "$foundCount",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MapPointColors.SuccessGreen
                        )
                    }
                }
            }
        }

        // Top-right: Pinned + Saved Filter pill
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MapPointColors.Obsidian.copy(alpha = 0.82f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = "Pinned", tint = MapPointColors.AmberAccent, modifier = Modifier.size(13.dp))
                }
            }
            if (savedSummary != null) {
                Surface(
                    onClick = onFilterClick,
                    shape = RoundedCornerShape(6.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MapPointColors.AmberAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = savedSummary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MapPointColors.AmberAccent,
                        maxLines = 1
                    )
                }
            }
        }

        // Bottom Official Logo + Region
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Image(
                painter = rememberAppPainter(game.logoRes),
                contentDescription = "${game.title} logo",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier
                    .height(30.dp)
                    .fillMaxWidth(0.68f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = game.regionName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MapPointColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Text(
                    text = if (totalPins > 0) "$totalPins pins" else "${game.categories.size} cats",
                    style = MaterialTheme.typography.labelSmall,
                    color = MapPointColors.InkMuted,
                    maxLines = 1
                )
            }
        }
    }
}
