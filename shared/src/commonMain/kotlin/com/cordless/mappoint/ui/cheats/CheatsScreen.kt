package com.cordless.mappoint.ui.cheats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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

// Leonida / Vice City Signature Palette
private val ViceBgTop = Color(0xFF1A0D26)
private val ViceBgMid = Color(0xFF151329)
private val ViceBgBottom = Color(0xFF0C1D30)
private val VicePink = Color(0xFFFF5CA8)
private val VicePinkSoft = Color(0xFFFFB8DE)
private val ViceBlue = Color(0xFF38BDF8)
private val ViceBlueSoft = Color(0xFFBAE6FD)
private val VicePeach = Color(0xFFFFD4A8)
private val ViceCardTop = Color(0xE8211533)
private val ViceCardBottom = Color(0xE8131B30)
private val ViceKeycapTop = Color(0xFF2B1C40)
private val ViceKeycapBottom = Color(0xFF17243D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheatsScreen(
    isControllerActive: Boolean,
    isInputActive: Boolean,
    onBack: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<CheatCategory?>(null) }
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(ViceBgTop, ViceBgMid, ViceBgBottom)
                )
            )
    ) {
        val isWide = maxWidth >= 720.dp
        val gridColumns = when {
            maxWidth >= 1080.dp -> 3
            maxWidth >= 660.dp -> 2
            else -> 1
        }

        val latestList by rememberUpdatedState(filteredCheats)
        val latestIdx by rememberUpdatedState(focusedIndex)
        val latestCols by rememberUpdatedState(gridColumns)
        val latestCat by rememberUpdatedState(selectedCategory)

        LaunchedEffect(focusedIndex, isControllerActive) {
            if (isControllerActive && filteredCheats.isNotEmpty()) {
                val itemIdx = focusedIndex + 1 // Item 0 = Leonida Guide Banner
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

        // Ambient Leonida sunset radial glow (pink top-left + electric blue bottom-right)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(VicePink.copy(alpha = 0.18f), Color.Transparent),
                        radius = 900f
                    )
                )
        )

        // Genuine GTA VI Palm-Tree Silhouette rising softly from the bottom
        Image(
            painter = rememberAppPainter("sidebar_palms_gta6"),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            alpha = 0.12f,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.55f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Leonida Glass Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xCC2C1338),
                                Color(0xCC1E1433),
                                Color(0xCC11243B)
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, VicePink.copy(alpha = 0.40f))
                ) {
                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Leonida VI Palm Emblem
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(VicePink, ViceBlue))
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF4A1845), Color(0xFF1A2948)))
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = rememberAppPainter("logo_gta6_vi"),
                            contentDescription = "GTA VI",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LEONIDA · CHEAT CODEX",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.8.sp,
                        color = Color(0xFFFFFAFA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${filteredCheats.size} / ${Gta6CheatsCatalog.allCheats.size} Cheats",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = VicePinkSoft
                        )
                        Text("·", fontSize = 11.sp, color = Color.White.copy(alpha = 0.35f))
                        Text(
                            text = "PS5 & Xbox Series X|S",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = ViceBlueSoft.copy(alpha = 0.85f)
                        )
                    }
                }

                // Inline Pill Search Bar on wide screens
                if (isWide) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.width(280.dp),
                        placeholder = {
                            Text(
                                "Search cheats or requirements…",
                                color = Color.White.copy(alpha = 0.50f),
                                fontSize = 12.sp
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = VicePinkSoft, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = ViceBlueSoft, modifier = Modifier.size(18.dp))
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VicePink,
                            unfocusedBorderColor = ViceBlue.copy(alpha = 0.35f),
                            focusedContainerColor = Color(0x660E0A18),
                            unfocusedContainerColor = Color(0x440E0A18),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            }

            // Neon Pink -> Electric Blue Accent Hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(VicePink, Color(0xFFA855F7), ViceBlue)))
            )

            // Mobile/Narrow Search Bar
            if (!isWide) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    placeholder = { Text("Search cheats or unlock requirements…", color = Color.White.copy(alpha = 0.50f), fontSize = 13.sp) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = VicePinkSoft)
                            }
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = ViceBlueSoft)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VicePink,
                        unfocusedBorderColor = ViceBlue.copy(alpha = 0.35f),
                        focusedContainerColor = Color(0x660E0A18),
                        unfocusedContainerColor = Color(0x440E0A18),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            // Neon Category Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categoriesOrder.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    val count = if (cat == null) Gta6CheatsCatalog.allCheats.size
                    else Gta6CheatsCatalog.allCheats.count { it.category == cat }
                    val accent = cat?.accent ?: VicePink

                    Surface(
                        onClick = {
                            selectedCategory = cat
                            focusedIndex = 0
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else Color.White.copy(alpha = 0.14f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = cat?.title ?: "All Cheats",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) accent else Color.White.copy(alpha = 0.10f)
                            ) {
                                Text(
                                    text = "$count",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) Color(0xFF140B1A) else Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
            }

            // Responsive Cheat Cards Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                state = gridState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 2.dp,
                    bottom = if (isControllerActive) 70.dp else 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Item 0: Vice Pink & Electric Blue Unlock & Save Guide Banner
                item(span = { GridItemSpan(gridColumns) }) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(listOf(VicePink.copy(alpha = 0.55f), ViceBlue.copy(alpha = 0.55f)))
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xDD34143B),
                                            Color(0xDD1E163A),
                                            Color(0xDD102942)
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = VicePink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "PROGRESS → CHEATS · UNLOCK GUIDE",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.2.sp,
                                            color = VicePinkSoft
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ViceBlue.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, ViceBlue.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "Xbox: LB + RB for L1 + R1",
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ViceBlueSoft
                                        )
                                    }
                                }

                                Text(
                                    text = "Cheats become available in the Progress → Cheats menu after completing the main story. Complete each cheat's additional unlock requirement before entering its password. Passwords are identical on PS5 and Xbox Series X|S.",
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = Color.White.copy(alpha = 0.84f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x33FFD4A8),
                                    border = BorderStroke(1.dp, VicePeach.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = VicePeach,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Make a manual save beforehand — progress made during a cheat session cannot be saved.",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = VicePeach
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Cheat Cards
                itemsIndexed(filteredCheats, key = { _, c -> c.id }) { idx, cheat ->
                    val isFocused = isControllerActive && idx == focusedIndex
                    LeonidaCheatCard(cheat = cheat, isFocused = isFocused)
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
                shape = RoundedCornerShape(12.dp),
                color = Color(0xF01C122B),
                border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(VicePink, ViceBlue)))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("LB/RB", "Category", VicePink)
                    ControllerHintPill("D-Pad", "Browse", ViceBlue)
                    ControllerHintPill("B", "Back")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeonidaCheatCard(
    cheat: CheatEntry,
    isFocused: Boolean
) {
    val accent = cheat.category.accent
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isFocused) 1.75.dp else 1.dp,
            color = if (isFocused) accent else Color.White.copy(alpha = 0.13f)
        ),
        shadowElevation = if (isFocused) 10.dp else 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(ViceCardTop, ViceCardBottom)))
        ) {
            // Subtle neon top accent strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, VicePink.copy(alpha = 0.55f), ViceBlue.copy(alpha = 0.55f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Row 1: Cheat Effect Name + Neon Category Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cheat.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFFAFA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = cheat.category.badge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = accent
                        )
                    }
                }

                // Row 2: Tactile Vice-Styled Console D-Pad Keycap Sequence
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    cheat.password.forEach { arrow ->
                        val arrowTint = when (arrow) {
                            "↑", "↓" -> VicePinkSoft
                            else -> ViceBlueSoft
                        }
                        Box(
                            modifier = Modifier
                                .size(29.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.verticalGradient(listOf(ViceKeycapTop, ViceKeycapBottom)))
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), ViceBlue.copy(alpha = 0.30f))),
                                    RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = arrow,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = arrowTint
                            )
                        }
                    }
                }
            }

            // Recessed Unlock Requirement Footer
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = VicePeach,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = cheat.requirement,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}
