package com.cordless.mappoint.ui.home

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.data.model.GameMapEntry
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.data.updater.UpdateUiState
import com.cordless.mappoint.ui.controller.ControllerHintPill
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
    onOpenGame: (GameMapEntry, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenUpdater: () -> Unit,
    onControllerUsed: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 640
    val gridColumns = if (isWideScreen) 2 else 1

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val orderedGames = remember(games, favoriteIds, searchQuery) {
        games
            .filter { game ->
                searchQuery.isBlank() ||
                    game.title.contains(searchQuery, ignoreCase = true) ||
                    game.regionName.contains(searchQuery, ignoreCase = true) ||
                    game.studio.contains(searchQuery, ignoreCase = true)
            }
            .sortedByDescending { it.id in favoriteIds }
    }

    val initialSpotlight = remember(games, lastOpenedGameId) {
        games.find { it.id == lastOpenedGameId } ?: games.first()
    }
    var spotlightGame by remember { mutableStateOf(initialSpotlight) }
    val activeSpotlight = orderedGames.find { it.id == spotlightGame.id }
        ?: orderedGames.firstOrNull()
        ?: games.first()

    val hasUpdateAvailable = updateState is UpdateUiState.UpdateAvailable ||
        updateState is UpdateUiState.ReadyToInstall

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
            .onPreviewKeyEvent { ev ->
                if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (ev.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_BUTTON_Y -> {
                            onControllerUsed()
                            onOpenUpdater()
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_X -> {
                            onControllerUsed()
                            onOpenGame(activeSpotlight, true)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_R1 -> {
                            onControllerUsed()
                            onToggleFavorite(activeSpotlight.id)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(MapPointColors.SurfaceElevated)
                            .border(1.dp, MapPointColors.AmberAccent.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = MapPointColors.AmberAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "MAP POINT",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp,
                            color = MapPointColors.InkPrimary
                        )
                        Text(
                            text = "Curated Interactive Atlas",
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
                            contentDescription = "Search games",
                            tint = MapPointColors.InkSecondary
                        )
                    }

                    // Version & In-App Updater Pill
                    Surface(
                        onClick = onOpenUpdater,
                        shape = RoundedCornerShape(10.dp),
                        color = if (hasUpdateAvailable) MapPointColors.AmberDim else MapPointColors.SurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (hasUpdateAvailable) MapPointColors.AmberAccent else MapPointColors.BorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Updates",
                                tint = if (hasUpdateAvailable) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                                modifier = Modifier.size(15.dp)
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
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MapPointColors.AmberAccent)
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Search Bar
            AnimatedVisibility(visible = searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 12.dp),
                    placeholder = { Text("Filter curated games or regions…") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MapPointColors.AmberAccent,
                        unfocusedBorderColor = MapPointColors.BorderSubtle,
                        focusedContainerColor = MapPointColors.SurfaceDark,
                        unfocusedContainerColor = MapPointColors.SurfaceDark
                    )
                )
            }

            // Main Content: Spotlight Hero + Curated Game Atlas Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = if (isControllerActive) 68.dp else 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Banner for currently spotlighted game
                item(span = { GridItemSpan(gridColumns) }) {
                    SpotlightHeroBanner(
                        game = activeSpotlight,
                        filterState = filterStates[activeSpotlight.id],
                        isFavorite = activeSpotlight.id in favoriteIds,
                        onLaunchMap = { onOpenGame(activeSpotlight, false) },
                        onOpenFilters = { onOpenGame(activeSpotlight, true) },
                        onToggleFavorite = { onToggleFavorite(activeSpotlight.id) }
                    )
                }

                // Section Header
                item(span = { GridItemSpan(gridColumns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CURATED ATLASES",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = MapPointColors.InkMuted
                        )
                        Text(
                            text = "${orderedGames.size} Games · MapGenie Powered",
                            style = MaterialTheme.typography.labelMedium,
                            color = MapPointColors.InkMuted
                        )
                    }
                }

                // Game Art & Logo Cards
                items(orderedGames, key = { it.id }) { game ->
                    GameAtlasCard(
                        game = game,
                        filterState = filterStates[game.id],
                        isFavorite = game.id in favoriteIds,
                        isSpotlighted = game.id == activeSpotlight.id,
                        onFocused = {
                            spotlightGame = game
                        },
                        onClick = {
                            spotlightGame = game
                            onOpenGame(game, false)
                        },
                        onFilterClick = {
                            spotlightGame = game
                            onOpenGame(game, true)
                        }
                    )
                }
            }
        }

        // Subtle Controller Navigation Footer Bar (when gamepad is active)
        AnimatedVisibility(
            visible = isControllerActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("A", "Open Map", activeSpotlight.accentColor)
                    ControllerHintPill("X", "Filters", activeSpotlight.accentColor)
                    ControllerHintPill("RB", "Pin")
                    ControllerHintPill("Y", "Updater")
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
    val savedSummary = filterState?.summaryLabel()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MapPointColors.BorderStrong, RoundedCornerShape(18.dp))
            .clickable(onClick = onLaunchMap)
    ) {
        // Full-bleed Key Art
        Image(
            painter = painterResource(id = game.keyArtRes),
            contentDescription = game.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Cinematic dark gradient scrim (bottom-left weighted for razor-sharp contrast)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x28090B10),
                        0.45f to Color(0x88090B10),
                        1.0f to Color(0xF2090B10)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xCC090B10),
                        0.55f to Color(0x40090B10),
                        1.0f to Color.Transparent
                    )
                )
        )

        // Top badges (Saved filter status + Pin button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (savedSummary != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, game.accentColor.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(game.accentColor)
                        )
                        Text(
                            text = "Saved · $savedSummary",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MapPointColors.InkPrimary
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MapPointColors.BorderSubtle)
                ) {
                    Text(
                        text = "${game.studio} · ${game.releaseYear}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MapPointColors.InkSecondary
                    )
                }
            }

            Surface(
                onClick = onToggleFavorite,
                shape = CircleShape,
                color = MapPointColors.Obsidian.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, MapPointColors.BorderSubtle)
            ) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Pin game",
                        tint = if (isFavorite) game.accentColor else MapPointColors.InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Bottom Logo, Region & Primary Actions
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = game.logoRes),
                contentDescription = "${game.title} logo",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier
                    .height(44.dp)
                    .fillMaxWidth(0.65f)
            )

            Text(
                text = "${game.regionName} — ${game.subtitle}",
                style = MaterialTheme.typography.bodyMedium,
                color = MapPointColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onLaunchMap,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = game.accentColor,
                        contentColor = Color(0xFF140D06)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Open Interactive Map", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenFilters,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MapPointColors.Obsidian.copy(alpha = 0.72f),
                        contentColor = MapPointColors.InkPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Filters")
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
    isSpotlighted: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onFilterClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1f,
        label = "cardScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.5.dp else 1.dp,
        label = "cardBorder"
    )
    val borderColor = when {
        isFocused -> game.accentColor
        isSpotlighted -> game.accentColor.copy(alpha = 0.50f)
        else -> MapPointColors.BorderSubtle
    }

    val savedSummary = filterState?.summaryLabel()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.2f)
            .scale(scale)
            .clip(RoundedCornerShape(15.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(15.dp))
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) onFocused()
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        // Key Artwork
        Image(
            painter = painterResource(id = game.keyArtRes),
            contentDescription = game.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Clean bottom scrim for crisp logo & typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x18090B10),
                        0.45f to Color(0x66090B10),
                        1.0f to Color(0xEE090B10)
                    )
                )
        )

        // Top-right saved filter badge / quick filter chip
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MapPointColors.Obsidian.copy(alpha = 0.80f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = "Pinned",
                        tint = game.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (savedSummary != null) {
                Surface(
                    onClick = onFilterClick,
                    shape = RoundedCornerShape(7.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, game.accentColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = savedSummary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = game.accentColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Bottom Official Logo + Region Label
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Image(
                painter = painterResource(id = game.logoRes),
                contentDescription = "${game.title} logo",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier
                    .height(34.dp)
                    .fillMaxWidth(0.70f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = game.regionName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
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
