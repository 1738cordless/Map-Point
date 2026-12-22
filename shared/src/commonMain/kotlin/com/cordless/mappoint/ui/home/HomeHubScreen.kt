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
import com.cordless.mappoint.platform.rememberAppPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    isControllerActive: Boolean,
    isInputActive: Boolean,
    onOpenGame: (GameMapEntry, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenUpdater: () -> Unit,
    onOpenCheats: () -> Unit = {},
    onControllerUsed: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
    ) {
    val gridColumns = when {
        maxWidth >= 980.dp -> 3
        maxWidth >= 600.dp -> 2
        else -> 1
    }

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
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
                GamepadButton.RB -> onToggleFavorite(latestActiveGame.id)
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
            // Crisp Matte Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MapPointColors.SurfaceDark)
                            .border(1.dp, MapPointColors.BorderStrong, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = MapPointColors.AmberAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "MAP POINT",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp,
                            color = MapPointColors.InkPrimary
                        )
                        Text(
                            text = "${games.size} Native Interactive Atlases",
                            fontSize = 11.sp,
                            color = MapPointColors.InkMuted
                        )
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
                        }
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MapPointColors.InkSecondary
                        )
                    }

                    Surface(
                        onClick = onOpenCheats,
                        shape = RoundedCornerShape(9.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(listOf(Color(0xFFFF5CA8), Color(0xFF38BDF8)))
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF3B1536), Color(0xFF23193B), Color(0xFF122B42))
                                    )
                                )
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = rememberAppPainter("logo_gta6_vi"),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(14.dp)
                            )
                            Text(
                                text = "Cheats",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                                color = Color(0xFFFFD6EC)
                            )
                        }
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
                    start = 18.dp,
                    end = 18.dp,
                    top = 14.dp,
                    bottom = if (isControllerActive) 68.dp else 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Item 0: Spotlight Hero
                item(span = { GridItemSpan(gridColumns) }) {
                    SpotlightHeroBanner(
                        game = activeGame,
                        filterState = filterStates[activeGame.id],
                        isFavorite = activeGame.id in favoriteIds,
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
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ATLAS LIBRARY · ${orderedGames.size}",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = MapPointColors.InkMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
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
            visible = isControllerActive,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("A", "Open", MapPointColors.AmberAccent)
                    ControllerHintPill("X", "Filters")
                    ControllerHintPill("LB", "Sort")
                    ControllerHintPill("RB", "Pin")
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
    onLaunchMap: () -> Unit,
    onOpenFilters: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val totalPins = remember(game.id) { NativeMapMarkers.markersFor(game.id).size }
    val foundCount = filterState?.foundCount ?: 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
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
                        .padding(13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = rememberAppPainter(target.logoRes),
                        contentDescription = "${target.title} logo",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart,
                        modifier = Modifier
                            .height(42.dp)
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = game.regionName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MapPointColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${game.categories.size} categories",
                    style = MaterialTheme.typography.labelSmall,
                    color = MapPointColors.InkMuted
                )
            }
        }
    }
}
