package com.cordless.mappoint.ui.cheats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.data.model.CheatCategory
import com.cordless.mappoint.data.model.CheatEntry
import com.cordless.mappoint.data.model.Gta6CheatsCatalog
import com.cordless.mappoint.platform.DesktopWindowControlButtons
import com.cordless.mappoint.platform.LocalDesktopWindowChrome
import com.cordless.mappoint.ui.controller.ControllerHintPill
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.theme.MapPointColors

private val AccentRose = Color(0xFFE46A9C)
private val AccentBlue = Color(0xFF63A8E8)
private val CanvasBg = Color(0xFF0B0C10)
private val PanelBg = Color(0xFF12141B)
private val RowFocusBg = Color(0xFF1A1E28)
private val KeycapBg = Color(0xFF1B1F29)
private val KeycapBorder = Color(0xFF2D3342)
private val Hairline = Color(0xFF1E222D)

private sealed interface CheatListItem {
    val key: String
    data class SectionHeader(val category: CheatCategory, val count: Int) : CheatListItem {
        override val key: String = "sec_${category.name}"
    }
    data class Entry(val cheat: CheatEntry, val isLastInSection: Boolean) : CheatListItem {
        override val key: String = cheat.id
    }
}

@Composable
fun CheatsScreen(
    isControllerActive: Boolean,
    isInputActive: Boolean,
    showControllerHints: Boolean = true,
    onBack: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<CheatCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var focusedRowIdx by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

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

    val listItems = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val filtered = Gta6CheatsCatalog.allCheats.filter { cheat ->
            val catOk = selectedCategory == null || cheat.category == selectedCategory
            val qOk = q.isEmpty() ||
                cheat.name.lowercase().contains(q) ||
                cheat.requirement.lowercase().contains(q) ||
                cheat.category.title.lowercase().contains(q)
            catOk && qOk
        }
        buildList {
            CheatCategory.entries.forEach { cat ->
                val inCat = filtered.filter { it.category == cat }
                if (inCat.isEmpty()) return@forEach
                add(CheatListItem.SectionHeader(cat, inCat.size))
                inCat.forEachIndexed { i, entry ->
                    add(CheatListItem.Entry(entry, isLastInSection = i == inCat.lastIndex))
                }
            }
        }
    }

    val totalMatching = remember(listItems) { listItems.count { it is CheatListItem.Entry } }

    LaunchedEffect(listItems.size) {
        if (focusedRowIdx >= listItems.size) {
            focusedRowIdx = (listItems.size - 1).coerceAtLeast(0)
        }
    }

    val latestItems by rememberUpdatedState(listItems)
    val latestIdx by rememberUpdatedState(focusedRowIdx)
    val latestCat by rememberUpdatedState(selectedCategory)

    LaunchedEffect(focusedRowIdx, isControllerActive) {
        if (isControllerActive && listItems.isNotEmpty()) {
            listState.animateScrollToItem(focusedRowIdx.coerceIn(0, listItems.lastIndex))
        }
    }

    LaunchedEffect(isInputActive) {
        if (!isInputActive) return@LaunchedEffect
        GamepadInputBus.buttons.collect { btn ->
            val items = latestItems
            when (btn) {
                GamepadButton.B -> onBack()
                GamepadButton.LB -> {
                    val cur = categoriesOrder.indexOf(latestCat).coerceAtLeast(0)
                    selectedCategory = categoriesOrder[(cur - 1 + categoriesOrder.size) % categoriesOrder.size]
                    focusedRowIdx = 0
                }
                GamepadButton.RB -> {
                    val cur = categoriesOrder.indexOf(latestCat).coerceAtLeast(0)
                    selectedCategory = categoriesOrder[(cur + 1) % categoriesOrder.size]
                    focusedRowIdx = 0
                }
                GamepadButton.DOWN -> if (items.isNotEmpty()) {
                    var next = (latestIdx + 1).coerceAtMost(items.lastIndex)
                    if (items[next] is CheatListItem.SectionHeader && next < items.lastIndex) next++
                    focusedRowIdx = next
                }
                GamepadButton.UP -> if (items.isNotEmpty()) {
                    var prev = (latestIdx - 1).coerceAtLeast(0)
                    if (items[prev] is CheatListItem.SectionHeader && prev > 0) prev--
                    focusedRowIdx = prev
                }
                else -> {}
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        val screenW = maxWidth
        val isWide = screenW >= 680.dp
        val isRowWide = screenW >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Clean, Restrained Top Header (Centered Reading Width + integrated Windows controls)
            val desktopChrome = LocalDesktopWindowChrome.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MapPointColors.InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    val titleBlock: @Composable () -> Unit = {
                        Column {
                            Text(
                                text = "Grand Theft Auto VI Cheats",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MapPointColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$totalMatching codes · PS5 & Xbox Series X|S",
                                fontSize = 12.sp,
                                color = MapPointColors.InkSecondary
                            )
                        }
                    }

                    if (desktopChrome != null) {
                        desktopChrome.dragArea(Modifier.weight(1f)) { titleBlock() }
                    } else {
                        Box(modifier = Modifier.weight(1f)) { titleBlock() }
                    }

                    // Compact minimal search input
                    if (isWide) {
                        CompactSearchInput(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            modifier = Modifier.width(if (screenW >= 820.dp) 240.dp else 176.dp)
                        )
                    }

                    if (desktopChrome != null) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(KeycapBorder)
                        )
                        DesktopWindowControlButtons(chrome = desktopChrome)
                    }
                }

                // Underline Category Tabs (Editorial Studio Style)
                Row(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    categoriesOrder.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        val count = if (cat == null) Gta6CheatsCatalog.allCheats.size
                        else Gta6CheatsCatalog.allCheats.count { it.category == cat }

                        Column(
                            modifier = Modifier
                                .clickable {
                                    selectedCategory = cat
                                    focusedRowIdx = 0
                                }
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                Text(
                                    text = cat?.title ?: "All",
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) MapPointColors.InkPrimary else MapPointColors.InkSecondary
                                )
                                Text(
                                    text = "$count",
                                    fontSize = 11.sp,
                                    color = if (isSelected) AccentRose else MapPointColors.InkMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(if (isSelected) 36.dp else 0.dp)
                                    .height(2.dp)
                                    .background(if (isSelected) AccentRose else Color.Transparent)
                            )
                        }
                    }
                }
                HorizontalDivider(color = Hairline)
            }

            // Centered Single-Column Editorial List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 920.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = if (isWide) 20.dp else 14.dp,
                    end = if (isWide) 20.dp else 14.dp,
                    top = 14.dp,
                    bottom = if (isControllerActive && showControllerHints) 68.dp else 28.dp
                )
            ) {
                if (!isWide) {
                    item(key = "mobile_search") {
                        CompactSearchInput(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        )
                    }
                }

                // Restrained, high-clarity unlock & save reference notice
                item(key = "info_notice") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = PanelBg,
                        border = BorderStroke(1.dp, Hairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = AccentBlue,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Available in Progress → Cheats after completing the main story. Complete each cheat's requirement before entering its password. Passwords are the same on PS5 and Xbox Series X|S (use LB + RB for L1 + R1).",
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = MapPointColors.InkSecondary
                                )
                                Text(
                                    text = "Make a manual save beforehand — progress made during a cheat session cannot be saved.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MapPointColors.InkPrimary.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }

                // Single-column grouped list rows
                itemsIndexed(listItems, key = { _, item -> item.key }) { index, item ->
                    when (item) {
                        is CheatListItem.SectionHeader -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.category.title.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    color = MapPointColors.InkMuted
                                )
                                Text(
                                    text = "${item.count}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MapPointColors.InkMuted
                                )
                            }
                        }

                        is CheatListItem.Entry -> {
                            val isFocused = isControllerActive && index == focusedRowIdx
                            CheatListRow(
                                cheat = item.cheat,
                                isWide = isRowWide,
                                isFocused = isFocused,
                                showBottomDivider = !item.isLastInSection
                            )
                        }
                    }
                }
            }
        }

        // Subtle Controller Hint Bar
        AnimatedVisibility(
            visible = isControllerActive && showControllerHints,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(110)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp, start = 10.dp, end = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PanelBg.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, KeycapBorder)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("LB/RB", "Category", AccentRose)
                    ControllerHintPill("D-Pad", "Scroll")
                    ControllerHintPill("B", "Back")
                }
            }
        }
    }
}

@Composable
private fun CompactSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(CanvasBg)
            .border(1.dp, KeycapBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MapPointColors.InkMuted,
            modifier = Modifier.size(15.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = "Filter cheats…",
                    fontSize = 12.5.sp,
                    color = MapPointColors.InkMuted
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MapPointColors.InkPrimary,
                    fontSize = 12.5.sp
                ),
                cursorBrush = SolidColor(AccentRose),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear",
                tint = MapPointColors.InkSecondary,
                modifier = Modifier
                    .size(15.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheatListRow(
    cheat: CheatEntry,
    isWide: Boolean,
    isFocused: Boolean,
    showBottomDivider: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isFocused) RowFocusBg else PanelBg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Subtle 2dp focus indicator bar on left edge
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(if (isWide) 54.dp else 76.dp)
                    .background(if (isFocused) AccentRose else Color.Transparent)
            )

            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = cheat.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MapPointColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cheat.requirement,
                            fontSize = 12.sp,
                            color = MapPointColors.InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    DpadSequenceRow(password = cheat.password)
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = cheat.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MapPointColors.InkPrimary
                        )
                        Text(
                            text = cheat.requirement,
                            fontSize = 12.sp,
                            color = MapPointColors.InkSecondary
                        )
                    }
                    DpadSequenceRow(password = cheat.password)
                }
            }
        }

        if (showBottomDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = Hairline
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DpadSequenceRow(password: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        password.forEach { arrow ->
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(KeycapBg)
                    .border(1.dp, KeycapBorder, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = arrow,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MapPointColors.InkPrimary
                )
            }
        }
    }
}
