package com.cordless.mappoint.ui.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.data.model.GameMapEntry
import com.cordless.mappoint.data.model.MapCategoryPreset
import com.cordless.mappoint.data.model.NativeMapMarkers
import com.cordless.mappoint.data.model.NativeMapPin
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.ui.controller.ControllerHintPill
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.theme.MapPointColors
import kotlin.math.hypot
import kotlin.math.roundToInt

private sealed interface FilterRowEntry {
    data class GroupHeader(
        val groupName: String,
        val itemLabels: List<String>,
        val visibleCount: Int
    ) : FilterRowEntry

    data class CategoryItem(
        val preset: MapCategoryPreset,
        val totalPins: Int,
        val foundPins: Int
    ) : FilterRowEntry
}

/**
 * 100% Native Jetpack Compose Interactive Map Engine.
 * Zero WebView, zero webpages, zero grey screens, zero ads/socials.
 * Silky 60fps hardware gamepad + touch panning, zooming, magnetic reticle snapping,
 * persistent Found tracking, and D-pad navigable matte pull-out Filter Sidebar.
 */
@Composable
fun InteractiveMapScreen(
    game: GameMapEntry,
    filterState: SavedGameFilterState,
    isControllerActive: Boolean,
    openFiltersInitially: Boolean,
    onBack: () -> Unit,
    onUpdateFilter: ((SavedGameFilterState) -> SavedGameFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onControllerUsed: () -> Unit
) {
    val allPins = remember(game.id) { NativeMapMarkers.markersFor(game.id) }
    val categoryLookup = remember(game.categories) {
        game.categories.associateBy { it.label.lowercase() }
    }

    var showFilterDrawer by remember { mutableStateOf(openFiltersInitially) }
    var inspectedPin by remember { mutableStateOf<NativeMapPin?>(null) }

    // Map viewport transform (normalized pan in pixels, zoom 0.85x..4.2x)
    var zoom by remember { mutableFloatStateOf(1.25f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Hardware analog stick state
    val leftStick by GamepadInputBus.leftStick.collectAsState()
    val rightStick by GamepadInputBus.rightStick.collectAsState()
    val triggerZoom by GamepadInputBus.triggerZoom.collectAsState()

    val visiblePins = remember(allPins, filterState) {
        val q = filterState.searchQuery.trim().lowercase()
        allPins.filter { pin ->
            val found = filterState.foundMarkers.any { it.equals(pin.id, ignoreCase = true) }
            val visibleByCat = filterState.isItemVisible(pin.categoryLabel)
            val visibleByFound = !(filterState.hideFound && found)
            val matchesSearch = q.isEmpty() ||
                pin.title.lowercase().contains(q) ||
                pin.categoryLabel.lowercase().contains(q) ||
                pin.region.lowercase().contains(q)
            visibleByCat && visibleByFound && matchesSearch
        }
    }

    // Build flattened filter sidebar rows for seamless D-pad Up/Down cursor navigation
    val filterRows = remember(game.categories, allPins, filterState) {
        val q = filterState.searchQuery.trim().lowercase()
        buildList {
            game.categories.groupBy { it.group }.forEach { (groupName, groupItems) ->
                val filtered = if (q.isEmpty()) groupItems else groupItems.filter {
                    it.label.lowercase().contains(q) || groupName.lowercase().contains(q)
                }
                if (filtered.isEmpty()) return@forEach
                val labels = groupItems.map { it.label }
                val visCount = labels.count { filterState.isItemVisible(it) }
                add(FilterRowEntry.GroupHeader(groupName, labels, visCount))
                filtered.forEach { preset ->
                    val pinsInCat = allPins.filter { it.categoryLabel.equals(preset.label, ignoreCase = true) }
                    val foundInCat = pinsInCat.count { pin ->
                        filterState.foundMarkers.any { it.equals(pin.id, ignoreCase = true) }
                    }
                    add(FilterRowEntry.CategoryItem(preset, pinsInCat.size, foundInCat))
                }
            }
        }
    }

    var filterCursorIndex by remember { mutableIntStateOf(0) }
    val filterListState = rememberLazyListState()

    LaunchedEffect(filterRows.size) {
        if (filterCursorIndex >= filterRows.size) {
            filterCursorIndex = (filterRows.size - 1).coerceAtLeast(0)
        }
    }

    // Smooth 60fps analog stick panning & zooming when filter drawer is closed
    LaunchedEffect(showFilterDrawer) {
        if (showFilterDrawer) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val ls = GamepadInputBus.leftStick.value
                    val rs = GamepadInputBus.rightStick.value
                    val tz = GamepadInputBus.triggerZoom.value

                    if (ls != Offset.Zero) {
                        val speed = 640f
                        panOffset = Offset(
                            x = (panOffset.x - ls.x * speed * dt).coerceIn(-1200f * zoom, 1200f * zoom),
                            y = (panOffset.y - ls.y * speed * dt).coerceIn(-900f * zoom, 900f * zoom)
                        )
                    }
                    val zoomInput = when {
                        tz != 0f -> tz
                        rs.y != 0f -> -rs.y
                        else -> 0f
                    }
                    if (zoomInput != 0f) {
                        zoom = (zoom + zoomInput * 1.6f * dt).coerceIn(0.85f, 4.2f)
                    }
                }
                lastNanos = nanos
            }
        }
    }

    // Track snapped pin closest to center reticle for effortless controller selection
    var snappedPin by remember { mutableStateOf<NativeMapPin?>(null) }

    // Hardware button events for Map & Filter Sidebar
    LaunchedEffect(showFilterDrawer, inspectedPin, snappedPin, filterRows, filterCursorIndex) {
        GamepadInputBus.buttons.collect { btn ->
            if (showFilterDrawer) {
                when (btn) {
                    GamepadButton.DOWN -> {
                        if (filterRows.isNotEmpty()) {
                            filterCursorIndex = (filterCursorIndex + 1) % filterRows.size
                            filterListState.animateScrollToItem(filterCursorIndex)
                        }
                    }
                    GamepadButton.UP -> {
                        if (filterRows.isNotEmpty()) {
                            filterCursorIndex = (filterCursorIndex - 1 + filterRows.size) % filterRows.size
                            filterListState.animateScrollToItem(filterCursorIndex)
                        }
                    }
                    GamepadButton.A -> {
                        when (val entry = filterRows.getOrNull(filterCursorIndex)) {
                            is FilterRowEntry.GroupHeader -> {
                                onUpdateFilter { it.toggleGroup(entry.itemLabels) }
                            }
                            is FilterRowEntry.CategoryItem -> {
                                onUpdateFilter { it.toggleItem(entry.preset.label) }
                            }
                            null -> {}
                        }
                    }
                    GamepadButton.Y -> {
                        val entry = filterRows.getOrNull(filterCursorIndex)
                        if (entry is FilterRowEntry.CategoryItem) {
                            onUpdateFilter { it.soloItem(entry.preset.label) }
                        }
                    }
                    GamepadButton.LB -> onUpdateFilter { it.showAll() }
                    GamepadButton.RB -> onUpdateFilter { it.hideAll() }
                    GamepadButton.X, GamepadButton.B -> showFilterDrawer = false
                    else -> {}
                }
            } else {
                when (btn) {
                    GamepadButton.X -> {
                        inspectedPin = null
                        showFilterDrawer = true
                    }
                    GamepadButton.B -> {
                        if (inspectedPin != null) {
                            inspectedPin = null
                        } else {
                            onBack()
                        }
                    }
                    GamepadButton.A -> {
                        val target = inspectedPin ?: snappedPin
                        if (target != null) {
                            if (inspectedPin?.id == target.id) {
                                val alreadyFound = filterState.foundMarkers.any { it.equals(target.id, ignoreCase = true) }
                                onUpdateFilter { it.setMarkerFound(target.id, !alreadyFound) }
                            } else {
                                inspectedPin = target
                            }
                        }
                    }
                    GamepadButton.Y -> {
                        // Reset camera center
                        panOffset = Offset.Zero
                        zoom = 1.25f
                    }
                    GamepadButton.LB -> zoom = (zoom - 0.35f).coerceIn(0.85f, 4.2f)
                    GamepadButton.RB -> zoom = (zoom + 0.35f).coerceIn(0.85f, 4.2f)
                    GamepadButton.UP -> panOffset = Offset(panOffset.x, (panOffset.y + 110f).coerceIn(-900f * zoom, 900f * zoom))
                    GamepadButton.DOWN -> panOffset = Offset(panOffset.x, (panOffset.y - 110f).coerceIn(-900f * zoom, 900f * zoom))
                    GamepadButton.LEFT -> panOffset = Offset((panOffset.x + 110f).coerceIn(-1200f * zoom, 1200f * zoom), panOffset.y)
                    GamepadButton.RIGHT -> panOffset = Offset((panOffset.x - 110f).coerceIn(-1200f * zoom, 1200f * zoom), panOffset.y)
                    else -> {}
                }
            }
        }
    }

    val foundCount = remember(allPins, filterState.foundMarkers) {
        allPins.count { pin -> filterState.foundMarkers.any { it.equals(pin.id, ignoreCase = true) } }
    }
    val progressFraction = if (allPins.isNotEmpty()) foundCount.toFloat() / allPins.size.toFloat() else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
    ) {
        // 100% Native 60fps Zoomable & Pannable Map Viewport
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(0.85f, 4.2f)
                        zoom = nextZoom
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-1200f * nextZoom, 1200f * nextZoom),
                            y = (panOffset.y + pan.y).coerceIn(-900f * nextZoom, 900f * nextZoom)
                        )
                    }
                }
        ) {
            val density = LocalDensity.current
            val viewW = with(density) { maxWidth.toPx() }
            val viewH = with(density) { maxHeight.toPx() }

            // Base map canvas dimensions (16:10 high-detail world map)
            val baseW = maxOf(viewW, viewH * 1.45f)
            val baseH = baseW / 1.45f

            // Compute nearest pin to screen center for magnetic controller snapping
            val centerX = viewW / 2f
            val centerY = viewH / 2f
            val nearest = remember(visiblePins, panOffset, zoom, baseW, baseH, centerX, centerY) {
                var best: NativeMapPin? = null
                var bestDist = 72f // snap radius in px
                for (pin in visiblePins) {
                    val px = centerX + panOffset.x + (pin.x - 0.5f) * baseW * zoom
                    val py = centerY + panOffset.y + (pin.y - 0.5f) * baseH * zoom
                    val d = hypot(px - centerX, py - centerY)
                    if (d < bestDist) {
                        bestDist = d
                        best = pin
                    }
                }
                best
            }
            LaunchedEffect(nearest) { snappedPin = nearest }

            // Clean icon-free base map image
            Image(
                painter = painterResource(id = game.mapPreviewRes),
                contentDescription = "${game.title} interactive map",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(
                        width = with(density) { baseW.toDp() },
                        height = with(density) { baseH.toDp() }
                    )
                    .graphicsLayer {
                        translationX = panOffset.x
                        translationY = panOffset.y
                        scaleX = zoom
                        scaleY = zoom
                    }
            )

            // Native Crisp Interactive Markers (stay constant screen size at any zoom!)
            visiblePins.forEach { pin ->
                val catMeta = categoryLookup[pin.categoryLabel.lowercase()]
                val pinColor = catMeta?.color ?: MapPointColors.AmberAccent
                val iconKey = catMeta?.iconKey ?: "collectible"
                val isFound = filterState.foundMarkers.any { it.equals(pin.id, ignoreCase = true) }
                val isSelected = inspectedPin?.id == pin.id || (isControllerActive && snappedPin?.id == pin.id)

                val screenX = centerX + panOffset.x + (pin.x - 0.5f) * baseW * zoom
                val screenY = centerY + panOffset.y + (pin.y - 0.5f) * baseH * zoom

                if (screenX in -60f..(viewW + 60f) && screenY in -60f..(viewH + 60f)) {
                    val pinSizePx = with(density) { (if (isSelected) 34.dp else 28.dp).toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (screenX - pinSizePx / 2f).roundToInt(),
                                    (screenY - pinSizePx / 2f).roundToInt()
                                )
                            }
                            .size(if (isSelected) 34.dp else 28.dp)
                            .alpha(if (isFound) 0.42f else 1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xEE121419))
                            .border(
                                width = if (isSelected) 2.dp else 1.2.dp,
                                color = when {
                                    isSelected -> Color.White
                                    isFound -> MapPointColors.SuccessGreen
                                    else -> pinColor.copy(alpha = 0.7f)
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                inspectedPin = pin
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CategoryIcons.resolve(iconKey),
                            contentDescription = pin.title,
                            tint = if (isFound) MapPointColors.SuccessGreen else pinColor,
                            modifier = Modifier.size(if (isSelected) 18.dp else 15.dp)
                        )
                    }
                }
            }
        }

        // Controller Center Reticle (magnetic snap indicator)
        AnimatedVisibility(
            visible = isControllerActive && !showFilterDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .border(
                        width = 1.5.dp,
                        color = if (snappedPin != null) MapPointColors.AmberAccent else Color.White.copy(alpha = 0.65f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }

        // Top Floating Native HUD
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = RoundedCornerShape(12.dp),
            color = MapPointColors.SurfaceDark.copy(alpha = 0.93f),
            border = BorderStroke(1.dp, MapPointColors.BorderStrong)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Hub",
                        tint = MapPointColors.InkPrimary
                    )
                }

                Image(
                    painter = painterResource(id = game.logoRes),
                    contentDescription = game.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(24.dp)
                        .width(86.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.regionName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MapPointColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val summary = filterState.summaryLabel() ?: "All categories"
                    Text(
                        text = "$summary · $foundCount/${allPins.size} found",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (filterState.hasActiveFilter) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = {
                        inspectedPin = null
                        showFilterDrawer = !showFilterDrawer
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = MapPointColors.InkPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Filters",
                            tint = MapPointColors.Obsidian,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Filters",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MapPointColors.Obsidian
                        )
                    }
                }
            }
        }

        // Right-side Zoom & Recenter Buttons (Touch friendly)
        if (!showFilterDrawer) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(end = 14.dp, bottom = if (isControllerActive) 56.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapControlButton(Icons.Rounded.Add, "Zoom In") {
                    zoom = (zoom + 0.4f).coerceIn(0.85f, 4.2f)
                }
                MapControlButton(Icons.Rounded.Remove, "Zoom Out") {
                    zoom = (zoom - 0.4f).coerceIn(0.85f, 4.2f)
                }
                MapControlButton(Icons.Rounded.MyLocation, "Recenter") {
                    panOffset = Offset.Zero
                    zoom = 1.25f
                }
            }
        }

        // Marker Inspector Card (Bottom-Left) — shows inspected pin OR snapped controller pin
        val displayPin = inspectedPin ?: (if (isControllerActive && !showFilterDrawer) snappedPin else null)
        AnimatedVisibility(
            visible = displayPin != null && !showFilterDrawer,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 14.dp, end = 64.dp, bottom = if (isControllerActive) 56.dp else 18.dp)
        ) {
            displayPin?.let { pin ->
                val catMeta = categoryLookup[pin.categoryLabel.lowercase()]
                val pinColor = catMeta?.color ?: MapPointColors.AmberAccent
                val iconKey = catMeta?.iconKey ?: "collectible"
                val isFound = filterState.foundMarkers.any { it.equals(pin.id, ignoreCase = true) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MapPointColors.SurfaceDark.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong),
                    shadowElevation = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MapPointColors.SurfaceElevated)
                                    .border(1.dp, MapPointColors.BorderStrong, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CategoryIcons.resolve(iconKey),
                                    contentDescription = null,
                                    tint = pinColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pin.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MapPointColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pin.categoryLabel} · ${pin.region}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MapPointColors.InkSecondary
                                )
                            }
                            IconButton(
                                onClick = { inspectedPin = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = MapPointColors.InkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = pin.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MapPointColors.InkSecondary
                        )

                        Button(
                            onClick = {
                                onUpdateFilter { it.setMarkerFound(pin.id, !isFound) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFound) MapPointColors.SuccessGreen.copy(alpha = 0.2f) else MapPointColors.SurfaceInteractive,
                                contentColor = if (isFound) MapPointColors.SuccessGreen else MapPointColors.InkPrimary
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isFound) MapPointColors.SuccessGreen else MapPointColors.BorderStrong
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (isFound) "Marked as Found (Saved)" else "Mark as Found",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Controller Hint Bar
        AnimatedVisibility(
            visible = isControllerActive && !showFilterDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("LS", "Pan")
                    ControllerHintPill("LB/RB", "Zoom")
                    ControllerHintPill("A", if (snappedPin != null) "Mark Found" else "Select", MapPointColors.AmberAccent)
                    ControllerHintPill("X", "Filters", MapPointColors.AmberAccent)
                    ControllerHintPill("B", "Hub")
                }
            }
        }

        // Dimmed backdrop scrim when Pull-Out Filter Sidebar is open
        AnimatedVisibility(
            visible = showFilterDrawer,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000))
                    .clickable { showFilterDrawer = false }
            )
        }

        // 100% Native Matte Pull-Out Filter Sidebar (Full D-pad + Touch!)
        AnimatedVisibility(
            visible = showFilterDrawer,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(250, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(180)),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f),
                color = MapPointColors.SurfaceDark,
                border = BorderStroke(1.dp, MapPointColors.BorderSubtle),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    // Top header + search + progress
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MapPointColors.InkPrimary
                                )
                                Text(
                                    text = "Tap category title to hide group · Saved automatically",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MapPointColors.InkMuted
                                )
                            }
                            IconButton(onClick = { showFilterDrawer = false }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MapPointColors.InkSecondary)
                            }
                        }

                        var localSearch by remember(filterState.searchQuery) { mutableStateOf(filterState.searchQuery) }
                        OutlinedTextField(
                            value = localSearch,
                            onValueChange = { v ->
                                localSearch = v
                                onUpdateFilter { it.copy(searchQuery = v) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search categories or pins…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MapPointColors.InkMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(9.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MapPointColors.BorderStrong,
                                unfocusedBorderColor = MapPointColors.BorderSubtle,
                                focusedContainerColor = MapPointColors.Obsidian,
                                unfocusedContainerColor = MapPointColors.Obsidian
                            )
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Progress", style = MaterialTheme.typography.labelMedium, color = MapPointColors.InkSecondary)
                                Text(
                                    text = "$foundCount / ${allPins.size} (${(progressFraction * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MapPointColors.InkPrimary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = MapPointColors.SuccessGreen,
                                trackColor = MapPointColors.Obsidian
                            )
                        }
                    }

                    // Clean flat Show All | Hide All + Hide Found strip
                    HorizontalDivider(color = MapPointColors.BorderSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E1014))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val allShown = !filterState.isHideAllBase && filterState.disabledItems.isEmpty()
                            val allHidden = filterState.isHideAllBase && filterState.enabledItems.isEmpty()
                            Text(
                                text = "Show All",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (allShown) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                                modifier = Modifier.clickable { onUpdateFilter { it.showAll() } }
                            )
                            Text("|", color = MapPointColors.BorderStrong, fontSize = 12.sp)
                            Text(
                                text = "Hide All",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (allHidden) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                                modifier = Modifier.clickable { onUpdateFilter { it.hideAll() } }
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { onUpdateFilter { it.copy(hideFound = !it.hideFound) } }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (filterState.hideFound) MapPointColors.SuccessGreen else MapPointColors.InkSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Hide Found",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (filterState.hideFound) MapPointColors.SuccessGreen else MapPointColors.InkSecondary
                            )
                        }
                    }
                    HorizontalDivider(color = MapPointColors.BorderSubtle)

                    // Flat, zero-border scannable list with D-pad cursor highlight
                    LazyColumn(
                        state = filterListState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        itemsIndexed(filterRows) { index, entry ->
                            val isCursor = isControllerActive && index == filterCursorIndex
                            when (entry) {
                                is FilterRowEntry.GroupHeader -> {
                                    val isActive = entry.visibleCount > 0
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isCursor) MapPointColors.SurfaceInteractive else Color.Transparent)
                                            .clickable {
                                                filterCursorIndex = index
                                                onUpdateFilter { it.toggleGroup(entry.itemLabels) }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isActive) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                tint = if (isCursor) MapPointColors.AmberAccent else if (isActive) MapPointColors.InkSecondary else MapPointColors.InkMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = entry.groupName.uppercase(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp,
                                                color = if (isCursor) MapPointColors.InkPrimary else if (isActive) MapPointColors.InkSecondary else MapPointColors.InkMuted
                                            )
                                        }
                                        Text(
                                            text = "${entry.visibleCount}/${entry.itemLabels.size}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MapPointColors.InkMuted
                                        )
                                    }
                                }

                                is FilterRowEntry.CategoryItem -> {
                                    val preset = entry.preset
                                    val isVisible = filterState.isItemVisible(preset.label)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isCursor) MapPointColors.SurfaceInteractive else Color.Transparent)
                                            .clickable {
                                                filterCursorIndex = index
                                                onUpdateFilter { it.toggleItem(preset.label) }
                                            }
                                            .padding(start = 22.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = CategoryIcons.resolve(preset.iconKey),
                                                contentDescription = null,
                                                tint = if (isVisible) preset.color else preset.color.copy(alpha = 0.35f),
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = if (isVisible) MapPointColors.InkPrimary else MapPointColors.InkMuted,
                                                textDecoration = if (isVisible) TextDecoration.None else TextDecoration.LineThrough,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (entry.totalPins > 0) {
                                                Text(
                                                    text = if (entry.foundPins > 0) "${entry.foundPins}/${entry.totalPins}" else "${entry.totalPins}",
                                                    fontSize = 11.sp,
                                                    color = MapPointColors.InkMuted
                                                )
                                            }
                                            Surface(
                                                onClick = { onUpdateFilter { it.soloItem(preset.label) } },
                                                shape = RoundedCornerShape(5.dp),
                                                color = MapPointColors.SurfaceElevated,
                                                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                                            ) {
                                                Text(
                                                    text = "Only",
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MapPointColors.InkPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isControllerActive) {
                        HorizontalDivider(color = MapPointColors.BorderSubtle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0E1014))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ControllerHintPill("A", "Toggle", MapPointColors.AmberAccent)
                            ControllerHintPill("Y", "Only")
                            ControllerHintPill("LB", "All")
                            ControllerHintPill("RB", "None")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = MapPointColors.SurfaceDark.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MapPointColors.BorderStrong)
    ) {
        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MapPointColors.InkPrimary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
