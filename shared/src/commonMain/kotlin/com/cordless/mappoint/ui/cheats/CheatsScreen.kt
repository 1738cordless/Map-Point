package com.cordless.mappoint.ui.cheats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.data.model.CheatCategory
import com.cordless.mappoint.data.model.CheatEntry
import com.cordless.mappoint.data.model.Gta6CheatsCatalog
import com.cordless.mappoint.platform.rememberAppPainter
import com.cordless.mappoint.ui.controller.ControllerHintPill
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.theme.MapPointColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheatsScreen(
    isControllerActive: Boolean,
    isInputActive: Boolean,
    onBack: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<CheatCategory?>(null) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var focusedIndex by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()

    val categoriesOrder = remember {
        listOf<CheatCategory?>(
            null,
            CheatCategory.COMBAT,
            CheatCategory.ENVIRONMENT,
            CheatCategory.PLAYER,
            CheatCategory.SCREEN_FILTER,
            CheatCategory.VEHICLE
        )
    }

    val filteredCheats = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        Gta6CheatsCatalog.allCheats.filter { cheat ->
            val catOk = selectedCategory == null || cheat.category == selectedCategory
            val qOk = q.isEmpty() ||
                cheat.name.lowercase().contains(q) ||
                cheat.requirement.lowercase().contains(q) ||
                cheat.category.title.lowercase().contains(q)
            catOk && qOk
        }
    }

    LaunchedEffect(filteredCheats.size) {
        if (focusedIndex >= filteredCheats.size) {
            focusedIndex = (filteredCheats.size - 1).coerceAtLeast(0)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
    ) {
        val gridColumns = when {
            maxWidth >= 1060.dp -> 3
            maxWidth >= 660.dp -> 2
            else -> 1
        }

        val latestList by rememberUpdatedState(filteredCheats)
        val latestIdx by rememberUpdatedState(focusedIndex)
        val latestCols by rememberUpdatedState(gridColumns)
        val latestCat by rememberUpdatedState(selectedCategory)

        LaunchedEffect(focusedIndex, isControllerActive) {
            if (isControllerActive && filteredCheats.isNotEmpty()) {
                val itemIdx = focusedIndex + 1 // Item 0 = Guide Banner
                gridState.animateScrollToItem(itemIdx.coerceAtLeast(0))
            }
        }

        LaunchedEffect(isInputActive) {
            if (!isInputActive) return@LaunchedEffect
            GamepadInputBus.buttons.collect { btn ->
                val list = latestList
                val cols = latestCols
                when (btn) {
                    GamepadButton.B -> onBack()
                    GamepadButton.LB -> {
                        val cur = categoriesOrder.indexOf(latestCat).coerceAtLeast(0)
                        selectedCategory = categoriesOrder[(cur - 1 + categoriesOrder.size) % categoriesOrder.size]
                        focusedIndex = 0
                    }
                    GamepadButton.RB -> {
                        val cur = categoriesOrder.indexOf(latestCat).coerceAtLeast(0)
                        selectedCategory = categoriesOrder[(cur + 1) % categoriesOrder.size]
                        focusedIndex = 0
                    }
                    GamepadButton.RIGHT -> if (list.isNotEmpty()) focusedIndex = (latestIdx + 1) % list.size
                    GamepadButton.LEFT -> if (list.isNotEmpty()) focusedIndex = (latestIdx - 1 + list.size) % list.size
                    GamepadButton.DOWN -> if (list.isNotEmpty()) focusedIndex = (latestIdx + cols).coerceAtMost(list.lastIndex)
                    GamepadButton.UP -> if (list.isNotEmpty()) focusedIndex = (latestIdx - cols).coerceAtLeast(0)
                    else -> {}
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top Bar matching Map Point's obsidian matte chrome
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(8.dp),
                        color = MapPointColors.SurfaceDark,
                        border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                    ) {
                        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MapPointColors.InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Image(
                        painter = rememberAppPainter("logo_gta6_vi"),
                        contentDescription = "GTA VI",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(28.dp)
                    )

                    Column {
                        Text(
                            text = "GTA VI · CHEAT CODEX",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp,
                            color = MapPointColors.InkPrimary
                        )
                        Text(
                            text = "${filteredCheats.size} of ${Gta6CheatsCatalog.allCheats.size} Passwords · PS5 & Xbox Series X|S",
                            fontSize = 11.sp,
                            color = MapPointColors.InkMuted
                        )
                    }
                }

                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    }
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search Cheats",
                        tint = if (searchVisible) MapPointColors.AmberAccent else MapPointColors.InkSecondary
                    )
                }
            }

            HorizontalDivider(color = MapPointColors.BorderSubtle)

            // Expandable Search Bar
            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically(tween(170)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    placeholder = { Text("Search cheat name, effect, or unlock requirement…") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MapPointColors.AmberAccent,
                        unfocusedBorderColor = MapPointColors.BorderSubtle,
                        focusedContainerColor = MapPointColors.SurfaceDark,
                        unfocusedContainerColor = MapPointColors.SurfaceDark
                    )
                )
            }

            // Category Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categoriesOrder.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    val count = if (cat == null) Gta6CheatsCatalog.allCheats.size
                    else Gta6CheatsCatalog.allCheats.count { it.category == cat }
                    val accent = cat?.accent ?: MapPointColors.AmberAccent

                    Surface(
                        onClick = {
                            selectedCategory = cat
                            focusedIndex = 0
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) accent.copy(alpha = 0.20f) else MapPointColors.SurfaceDark,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accent else MapPointColors.BorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = cat?.title ?: "All Cheats",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accent else MapPointColors.InkSecondary
                            )
                            Text(
                                text = "$count",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) accent.copy(alpha = 0.9f) else MapPointColors.InkMuted
                            )
                        }
                    }
                }
            }

            // Cheat Cards Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                state = gridState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 4.dp,
                    bottom = if (isControllerActive) 68.dp else 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Item 0: Sleek Vice-Accented Unlock & Save Warning Banner
                item(span = { GridItemSpan(gridColumns) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF281928),
                                        Color(0xFF171922),
                                        MapPointColors.SurfaceDark
                                    )
                                )
                            )
                            .border(1.dp, Color(0x44F3B7C8), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = Color(0xFFF3B7C8),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "HOW TO USE · PROGRESS → CHEATS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp,
                                    color = Color(0xFFF3B7C8)
                                )
                            }
                            Text(
                                text = "Cheats unlock in Progress → Cheats after completing the main story. Complete each cheat's requirement before entering its password. Passwords are identical on PS5 and Xbox Series X|S (substitute LB + RB for L1 + R1).",
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MapPointColors.InkSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MapPointColors.AmberAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Make a manual save beforehand — progress made during a cheat session cannot be saved.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MapPointColors.AmberAccent
                                )
                            }
                        }
                    }
                }

                // Cheat Cards
                itemsIndexed(filteredCheats, key = { _, c -> c.id }) { idx, cheat ->
                    val isFocused = isControllerActive && idx == focusedIndex
                    CheatCard(cheat = cheat, isFocused = isFocused)
                }
            }
        }

        // Controller Hint Bar
        AnimatedVisibility(
            visible = isControllerActive,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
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
                    ControllerHintPill("LB/RB", "Category", MapPointColors.AmberAccent)
                    ControllerHintPill("D-Pad", "Browse")
                    ControllerHintPill("B", "Back")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheatCard(
    cheat: CheatEntry,
    isFocused: Boolean
) {
    val accent = cheat.category.accent
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = if (isFocused) MapPointColors.SurfaceElevated else MapPointColors.SurfaceDark,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) accent else MapPointColors.BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Effect Name + Category Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = cheat.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MapPointColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = cheat.category.badge,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = accent
                    )
                }
            }

            // Tactile D-Pad Keycap Sequence
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                cheat.password.forEach { arrow ->
                    Box(
                        modifier = Modifier
                            .size(27.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MapPointColors.SurfaceInteractive)
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = arrow,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MapPointColors.InkPrimary
                        )
                    }
                }
            }

            // Unlock Requirement
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MapPointColors.InkMuted,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(13.dp)
                )
                Text(
                    text = cheat.requirement,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MapPointColors.InkSecondary
                )
            }
        }
    }
}
