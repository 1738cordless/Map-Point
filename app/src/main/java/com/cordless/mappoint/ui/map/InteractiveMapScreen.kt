package com.cordless.mappoint.ui.map

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.BarChart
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.roundToInt

private val DrawerEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private data class ResolvedPin(
    val pin: NativeMapPin,
    val iconKey: String,
    val color: Color
)

private sealed interface FilterRowEntry {
    val stableKey: String

    data class GroupHeader(
        val groupName: String,
        val itemLabels: List<String>,
        val visibleCount: Int
    ) : FilterRowEntry {
        override val stableKey: String = "grp_$groupName"
    }

    data class CategoryItem(
        val preset: MapCategoryPreset,
        val totalPins: Int,
        val foundPins: Int
    ) : FilterRowEntry {
        override val stableKey: String = "cat_${preset.id}"
    }
}

/**
 * High-performance 100% Native GPU Canvas Interactive Map Engine:
 * - Decodes full-world base map asynchronously on Dispatchers.IO (zero main-thread jank).
 * - Renders base map + all 1:1 custom vector game blips in a single GPU Canvas (zero recomposition during pan/zoom).
 * - Analog stick loop suspends cleanly when idle (0% CPU at rest).
 * - 1:1 native MapGenie Left Pull-Out Filter Sidebar + Right Pull-Out Progress/Features Panel.
 */
@Composable
fun InteractiveMapScreen(
    game: GameMapEntry,
    filterState: SavedGameFilterState,
    isControllerActive: Boolean,
    isInputActive: Boolean,
    openFiltersInitially: Boolean,
    onBack: () -> Unit,
    onUpdateFilter: ((SavedGameFilterState) -> SavedGameFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onControllerUsed: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Async decode of full-world base map on Dispatchers.IO (never blocks UI thread!)
    val mapBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = game.mapPreviewRes) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeResource(context.resources, game.mapPreviewRes, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    // Precompute O(1) lookups once
    val allResolvedPins = remember(game.id) {
        val catMap = game.categories.associateBy { it.label.lowercase() }
        NativeMapMarkers.markersFor(game.id).map { pin ->
            val meta = catMap[pin.categoryLabel.lowercase()]
            ResolvedPin(
                pin = pin,
                iconKey = meta?.iconKey ?: "collectible",
                color = meta?.color ?: MapPointColors.AmberAccent
            )
        }
    }

    val foundSet = remember(filterState.foundMarkers) {
        filterState.foundMarkers.map { it.lowercase() }.toHashSet()
    }

    val visiblePins = remember(allResolvedPins, filterState, foundSet) {
        val q = filterState.searchQuery.trim().lowercase()
        allResolvedPins.filter { rp ->
            val found = rp.pin.id.lowercase() in foundSet
            val visCat = filterState.isItemVisible(rp.pin.categoryLabel)
            val visFound = !(filterState.hideFound && found)
            val matches = q.isEmpty() ||
                rp.pin.title.lowercase().contains(q) ||
                rp.pin.categoryLabel.lowercase().contains(q) ||
                rp.pin.region.lowercase().contains(q)
            visCat && visFound && matches
        }
    }

    val foundCount = remember(allResolvedPins, foundSet) {
        allResolvedPins.count { it.pin.id.lowercase() in foundSet }
    }
    val progressFraction = if (allResolvedPins.isNotEmpty()) {
        foundCount.toFloat() / allResolvedPins.size.toFloat()
    } else 0f

    // Precompute flattened MapGenie-style Filter Sidebar rows
    val filterRows = remember(game.categories, allResolvedPins, filterState, foundSet) {
        val q = filterState.searchQuery.trim().lowercase()
        val pinsByCat = allResolvedPins.groupBy { it.pin.categoryLabel.lowercase() }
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
                    val list = pinsByCat[preset.label.lowercase()].orEmpty()
                    val found = list.count { it.pin.id.lowercase() in foundSet }
                    add(FilterRowEntry.CategoryItem(preset, list.size, found))
                }
            }
        }
    }

    var showLeftFilters by remember { mutableStateOf(openFiltersInitially) }
    var showRightProgress by remember { mutableStateOf(false) }
    var inspectedPin by remember { mutableStateOf<ResolvedPin?>(null) }
    var snappedPin by remember { mutableStateOf<ResolvedPin?>(null) }

    // GPU Canvas transform state (read in DrawScope — zero recomposition!)
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1.15f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var filterCursorIndex by remember { mutableIntStateOf(0) }
    val filterListState = rememberLazyListState()

    LaunchedEffect(filterRows.size) {
        if (filterCursorIndex >= filterRows.size) {
            filterCursorIndex = (filterRows.size - 1).coerceAtLeast(0)
        }
    }

    // Separate scroll effect so cursor movement is NEVER cancelled!
    LaunchedEffect(filterCursorIndex, showLeftFilters) {
        if (showLeftFilters && isControllerActive && filterRows.isNotEmpty()) {
            filterListState.animateScrollToItem(filterCursorIndex.coerceIn(0, filterRows.lastIndex))
        }
    }

    fun computeMapDims(vw: Float, vh: Float, bmp: ImageBitmap?): Pair<Float, Float> {
        val aspect = if (bmp != null && bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else 1.2f
        val fitH = vh * 1.15f
        val fitW = fitH * aspect
        return if (fitW < vw) vw to (vw / aspect) else fitW to fitH
    }

    fun findNearestPin(
        targetX: Float,
        targetY: Float,
        radiusPx: Float,
        pins: List<ResolvedPin>,
        vw: Float,
        vh: Float,
        bmp: ImageBitmap?,
        curPan: Offset,
        curZoom: Float
    ): ResolvedPin? {
        if (vw <= 0f || vh <= 0f) return null
        val (baseW, baseH) = computeMapDims(vw, vh, bmp)
        val cx = vw / 2f
        val cy = vh / 2f
        var best: ResolvedPin? = null
        var bestDist = radiusPx
        for (rp in pins) {
            val px = cx + curPan.x + (rp.pin.x - 0.5f) * baseW * curZoom
            val py = cy + curPan.y + (rp.pin.y - 0.5f) * baseH * curZoom
            val d = hypot(px - targetX, py - targetY)
            if (d < bestDist) {
                bestDist = d
                best = rp
            }
        }
        return best
    }

    fun jumpToPin(rp: ResolvedPin) {
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        val targetZoom = 2.1f
        val (baseW, baseH) = computeMapDims(vw, vh, mapBitmap)
        zoom = targetZoom
        panOffset = Offset(
            x = -(rp.pin.x - 0.5f) * baseW * targetZoom,
            y = -(rp.pin.y - 0.5f) * baseH * targetZoom
        )
        inspectedPin = rp
        showRightProgress = false
        showLeftFilters = false
    }

    // Idle-suspending 60/120fps analog stick pan & zoom loop (0% CPU when sticks are centered!)
    val latestPins by rememberUpdatedState(visiblePins)
    val latestBmp by rememberUpdatedState(mapBitmap)
    LaunchedEffect(isInputActive, showLeftFilters, showRightProgress) {
        if (!isInputActive || showLeftFilters || showRightProgress) return@LaunchedEffect
        val activeFlow = combine(
            GamepadInputBus.leftStick,
            GamepadInputBus.rightStick,
            GamepadInputBus.triggerZoom
        ) { ls, rs, tz -> ls != Offset.Zero || rs != Offset.Zero || tz != 0f }

        while (true) {
            // Suspend completely until stick or trigger moves
            activeFlow.first { it }
            var lastNanos = 0L
            while (true) {
                val ls = GamepadInputBus.leftStick.value
                val rs = GamepadInputBus.rightStick.value
                val tz = GamepadInputBus.triggerZoom.value
                if (ls == Offset.Zero && rs == Offset.Zero && tz == 0f) break

                withFrameNanos { nanos ->
                    if (lastNanos != 0L) {
                        val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        val speed = 680f
                        val nextZoom = when {
                            tz != 0f -> (zoom + tz * 1.7f * dt).coerceIn(0.75f, 4.5f)
                            rs.y != 0f -> (zoom - rs.y * 1.7f * dt).coerceIn(0.75f, 4.5f)
                            else -> zoom
                        }
                        zoom = nextZoom
                        val maxX = (viewportSize.width * 0.9f) * nextZoom
                        val maxY = (viewportSize.height * 0.9f) * nextZoom
                        val nextPan = Offset(
                            x = (panOffset.x - ls.x * speed * dt).coerceIn(-maxX, maxX),
                            y = (panOffset.y - ls.y * speed * dt).coerceIn(-maxY, maxY)
                        )
                        panOffset = nextPan
                        snappedPin = findNearestPin(
                            targetX = viewportSize.width / 2f,
                            targetY = viewportSize.height / 2f,
                            radiusPx = with(density) { 36.dp.toPx() },
                            pins = latestPins,
                            vw = viewportSize.width.toFloat(),
                            vh = viewportSize.height.toFloat(),
                            bmp = latestBmp,
                            curPan = nextPan,
                            curZoom = nextZoom
                        )
                    }
                    lastNanos = nanos
                }
            }
        }
    }

    // Stable single-collector hardware button handler (never restarts on snap/cursor change!)
    val latestShowLeft by rememberUpdatedState(showLeftFilters)
    val latestShowRight by rememberUpdatedState(showRightProgress)
    val latestInspected by rememberUpdatedState(inspectedPin)
    val latestSnapped by rememberUpdatedState(snappedPin)
    val latestFilterRows by rememberUpdatedState(filterRows)
    val latestCursor by rememberUpdatedState(filterCursorIndex)
    val latestFoundSet by rememberUpdatedState(foundSet)

    LaunchedEffect(isInputActive) {
        if (!isInputActive) return@LaunchedEffect
        GamepadInputBus.buttons.collect { btn ->
            when {
                latestShowLeft -> {
                    val rows = latestFilterRows
                    when (btn) {
                        GamepadButton.DOWN -> if (rows.isNotEmpty()) filterCursorIndex = (latestCursor + 1) % rows.size
                        GamepadButton.UP -> if (rows.isNotEmpty()) filterCursorIndex = (latestCursor - 1 + rows.size) % rows.size
                        GamepadButton.A -> {
                            when (val entry = rows.getOrNull(latestCursor)) {
                                is FilterRowEntry.GroupHeader -> onUpdateFilter { it.toggleGroup(entry.itemLabels) }
                                is FilterRowEntry.CategoryItem -> onUpdateFilter { it.toggleItem(entry.preset.label) }
                                null -> {}
                            }
                        }
                        GamepadButton.Y -> {
                            val entry = rows.getOrNull(latestCursor)
                            if (entry is FilterRowEntry.CategoryItem) {
                                onUpdateFilter { it.soloItem(entry.preset.label) }
                            }
                        }
                        GamepadButton.LB -> onUpdateFilter { it.showAll() }
                        GamepadButton.RB -> onUpdateFilter { it.hideAll() }
                        GamepadButton.X, GamepadButton.B -> showLeftFilters = false
                        else -> {}
                    }
                }

                latestShowRight -> {
                    if (btn == GamepadButton.B || btn == GamepadButton.START) {
                        showRightProgress = false
                    }
                }

                else -> {
                    when (btn) {
                        GamepadButton.X -> {
                            inspectedPin = null
                            showLeftFilters = true
                        }
                        GamepadButton.START -> {
                            inspectedPin = null
                            showRightProgress = true
                        }
                        GamepadButton.B -> {
                            if (latestInspected != null) inspectedPin = null else onBack()
                        }
                        GamepadButton.A -> {
                            val target = latestInspected ?: latestSnapped
                            if (target != null) {
                                if (latestInspected?.pin?.id == target.pin.id) {
                                    val isFound = target.pin.id.lowercase() in latestFoundSet
                                    onUpdateFilter { it.setMarkerFound(target.pin.id, !isFound) }
                                } else {
                                    inspectedPin = target
                                }
                            }
                        }
                        GamepadButton.Y -> {
                            panOffset = Offset.Zero
                            zoom = 1.15f
                        }
                        GamepadButton.LB -> zoom = (zoom - 0.35f).coerceIn(0.75f, 4.5f)
                        GamepadButton.RB -> zoom = (zoom + 0.35f).coerceIn(0.75f, 4.5f)
                        GamepadButton.UP -> panOffset = Offset(panOffset.x, panOffset.y + 110f)
                        GamepadButton.DOWN -> panOffset = Offset(panOffset.x, panOffset.y - 110f)
                        GamepadButton.LEFT -> panOffset = Offset(panOffset.x + 110f, panOffset.y)
                        GamepadButton.RIGHT -> panOffset = Offset(panOffset.x - 110f, panOffset.y)
                    }
                }
            }
        }
    }

    val pinRadiusPx = with(density) { 14.dp.toPx() }
    val selectedPinRadiusPx = with(density) { 17.5.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
            .onSizeChanged { viewportSize = it }
    ) {
        // Single GPU Canvas: Full-World Base Map + All 1:1 Vector Game Blips (0 recomposition on pan/zoom!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(0.75f, 4.5f)
                        zoom = nextZoom
                        val maxX = (size.width * 0.9f) * nextZoom
                        val maxY = (size.height * 0.9f) * nextZoom
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (panOffset.y + pan.y).coerceIn(-maxY, maxY)
                        )
                    }
                }
                .pointerInput(visiblePins, mapBitmap) {
                    detectTapGestures { tap ->
                        val hit = findNearestPin(
                            targetX = tap.x,
                            targetY = tap.y,
                            radiusPx = with(density) { 28.dp.toPx() },
                            pins = visiblePins,
                            vw = size.width.toFloat(),
                            vh = size.height.toFloat(),
                            bmp = mapBitmap,
                            curPan = panOffset,
                            curZoom = zoom
                        )
                        inspectedPin = hit
                    }
                }
        ) {
            val bmp = mapBitmap ?: return@Canvas
            val vw = size.width
            val vh = size.height
            val (baseW, baseH) = computeMapDims(vw, vh, bmp)
            val scaledW = baseW * zoom
            val scaledH = baseH * zoom
            val cx = vw / 2f
            val cy = vh / 2f
            val left = (cx + panOffset.x - scaledW / 2f).roundToInt()
            val top = (cy + panOffset.y - scaledH / 2f).roundToInt()

            drawImage(
                image = bmp,
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(scaledW.roundToInt().coerceAtLeast(1), scaledH.roundToInt().coerceAtLeast(1))
            )

            // Draw all visible 1:1 vector blips directly on GPU Canvas
            val selectedId = inspectedPin?.pin?.id ?: (if (isControllerActive) snappedPin?.pin?.id else null)
            for (rp in visiblePins) {
                val px = cx + panOffset.x + (rp.pin.x - 0.5f) * scaledW
                val py = cy + panOffset.y + (rp.pin.y - 0.5f) * scaledH
                if (px < -40f || px > vw + 40f || py < -40f || py > vh + 40f) continue

                val isSelected = rp.pin.id == selectedId
                val isFound = rp.pin.id.lowercase() in foundSet
                with(GameBlipRenderer) {
                    drawMapBlip(
                        iconKey = rp.iconKey,
                        tint = rp.color,
                        center = Offset(px, py),
                        radius = if (isSelected) selectedPinRadiusPx else pinRadiusPx,
                        isFound = isFound,
                        isSelected = isSelected
                    )
                }
            }
        }

        // Loading spinner only while async IO decode finishes (~40ms)
        if (mapBitmap == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(26.dp),
                strokeWidth = 2.5.dp,
                color = MapPointColors.AmberAccent
            )
        }

        // Magnetic Center Reticle (Controller only)
        AnimatedVisibility(
            visible = isControllerActive && !showLeftFilters && !showRightProgress,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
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
            shape = RoundedCornerShape(11.dp),
            color = MapPointColors.SurfaceDark.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MapPointColors.BorderStrong)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MapPointColors.InkPrimary)
                }

                // Left Pull-Out Filters trigger (MapGenie style on the left!)
                Surface(
                    onClick = {
                        inspectedPin = null
                        showRightProgress = false
                        showLeftFilters = !showLeftFilters
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = MapPointColors.InkPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = "Filters", tint = MapPointColors.Obsidian, modifier = Modifier.size(15.dp))
                        Text("Filters", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MapPointColors.Obsidian)
                    }
                }

                Image(
                    painter = painterResource(id = game.logoRes),
                    contentDescription = game.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(22.dp)
                        .width(76.dp)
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
                        text = "$summary · $foundCount/${allResolvedPins.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (filterState.hasActiveFilter) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right Pull-Out Progress & Quick-Jump button
                IconButton(
                    onClick = {
                        inspectedPin = null
                        showLeftFilters = false
                        showRightProgress = !showRightProgress
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = "Progress & Quick Jump",
                        tint = if (showRightProgress) MapPointColors.AmberAccent else MapPointColors.InkSecondary
                    )
                }
            }
        }

        // Touch Zoom & Recenter Buttons
        if (!showLeftFilters && !showRightProgress) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(end = 12.dp, bottom = if (isControllerActive) 54.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapControlButton(Icons.Rounded.Add, "Zoom In") { zoom = (zoom + 0.4f).coerceIn(0.75f, 4.5f) }
                MapControlButton(Icons.Rounded.Remove, "Zoom Out") { zoom = (zoom - 0.4f).coerceIn(0.75f, 4.5f) }
                MapControlButton(Icons.Rounded.MyLocation, "Recenter") { panOffset = Offset.Zero; zoom = 1.15f }
            }
        }

        // Marker Inspector Card (Bottom-Left)
        val displayPin = inspectedPin ?: (if (isControllerActive && !showLeftFilters && !showRightProgress) snappedPin else null)
        AnimatedVisibility(
            visible = displayPin != null && !showLeftFilters && !showRightProgress,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 12.dp, end = 60.dp, bottom = if (isControllerActive) 54.dp else 16.dp)
        ) {
            displayPin?.let { rp ->
                val isFound = rp.pin.id.lowercase() in foundSet
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MapPointColors.SurfaceDark.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong),
                    shadowElevation = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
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
                                BlipLegendIcon(iconKey = rp.iconKey, tint = rp.color, size = 20.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rp.pin.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MapPointColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rp.pin.categoryLabel} · ${rp.pin.region}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MapPointColors.InkSecondary
                                )
                            }
                            IconButton(onClick = { inspectedPin = null }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MapPointColors.InkSecondary, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = rp.pin.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MapPointColors.InkSecondary
                        )

                        Button(
                            onClick = { onUpdateFilter { it.setMarkerFound(rp.pin.id, !isFound) } },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFound) MapPointColors.SuccessGreen.copy(alpha = 0.18f) else MapPointColors.SurfaceInteractive,
                                contentColor = if (isFound) MapPointColors.SuccessGreen else MapPointColors.InkPrimary
                            ),
                            border = BorderStroke(1.dp, if (isFound) MapPointColors.SuccessGreen else MapPointColors.BorderStrong)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isFound) "Marked as Found" else "Mark as Found", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Controller Hint Bar
        AnimatedVisibility(
            visible = isControllerActive && !showLeftFilters && !showRightProgress,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("LS", "Pan")
                    ControllerHintPill("LB/RB", "Zoom")
                    ControllerHintPill("A", if (snappedPin != null) "Found" else "Select", MapPointColors.AmberAccent)
                    ControllerHintPill("X", "Filters", MapPointColors.AmberAccent)
                    ControllerHintPill("START", "Progress")
                    ControllerHintPill("B", "Hub")
                }
            }
        }

        // Dimmed scrim for either pull-out panel
        AnimatedVisibility(
            visible = showLeftFilters || showRightProgress,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x80000000))
                    .clickable {
                        showLeftFilters = false
                        showRightProgress = false
                    }
            )
        }

        // 1:1 NATIVE MAPGENIE LEFT PULL-OUT FILTER SIDEBAR
        AnimatedVisibility(
            visible = showLeftFilters,
            enter = slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(220, easing = DrawerEase)),
            exit = slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(180, easing = DrawerEase)),
            modifier = Modifier.align(Alignment.CenterStart)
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
                    // Header with Game Logo + Search + Progress
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = game.logoRes),
                                    contentDescription = game.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .height(26.dp)
                                        .width(86.dp)
                                )
                                Text(
                                    text = game.regionName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MapPointColors.InkSecondary
                                )
                            }
                            IconButton(onClick = { showLeftFilters = false }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MapPointColors.InkSecondary)
                            }
                        }

                        var localSearch by remember { mutableStateOf(filterState.searchQuery) }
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
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MapPointColors.BorderStrong,
                                unfocusedBorderColor = MapPointColors.BorderSubtle,
                                focusedContainerColor = MapPointColors.Obsidian,
                                unfocusedContainerColor = MapPointColors.Obsidian
                            )
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Progress", style = MaterialTheme.typography.labelMedium, color = MapPointColors.InkSecondary)
                                Text(
                                    text = "$foundCount / ${allResolvedPins.size} (${(progressFraction * 100).roundToInt()}%)",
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

                    // Exact MapGenie SHOW ALL | HIDE ALL + Hide Found strip
                    HorizontalDivider(color = MapPointColors.BorderSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E1014))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            val allShown = !filterState.isHideAllBase && filterState.disabledItems.isEmpty()
                            val allHidden = filterState.isHideAllBase && filterState.enabledItems.isEmpty()
                            Text(
                                text = "SHOW ALL",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = if (allShown) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                                modifier = Modifier.clickable { onUpdateFilter { it.showAll() } }
                            )
                            Text("|", color = MapPointColors.BorderStrong, fontSize = 12.sp)
                            Text(
                                text = "HIDE ALL",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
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
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (filterState.hideFound) MapPointColors.SuccessGreen else MapPointColors.InkSecondary
                            )
                        }
                    }
                    HorizontalDivider(color = MapPointColors.BorderSubtle)

                    // Flat, zero-border scannable MapGenie category list with 1:1 custom vector blips
                    LazyColumn(
                        state = filterListState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        itemsIndexed(filterRows, key = { _, row -> row.stableKey }) { index, entry ->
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
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(
                                                imageVector = if (isActive) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                tint = if (isCursor) MapPointColors.AmberAccent else if (isActive) MapPointColors.InkSecondary else MapPointColors.InkMuted,
                                                modifier = Modifier.size(14.dp)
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
                                            .padding(start = 20.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            BlipLegendIcon(
                                                iconKey = preset.iconKey,
                                                tint = preset.color,
                                                size = 18.dp,
                                                alpha = if (isVisible) 1f else 0.35f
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
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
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

        // RIGHT PULL-OUT PROGRESS & QUICK-JUMP PANEL (1:1 Native MapGenie Features Panel)
        AnimatedVisibility(
            visible = showRightProgress,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(220, easing = DrawerEase)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(180, easing = DrawerEase)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.78f),
                color = MapPointColors.SurfaceDark,
                border = BorderStroke(1.dp, MapPointColors.BorderSubtle),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Progress & Jump", style = MaterialTheme.typography.titleLarge, color = MapPointColors.InkPrimary)
                            Text("Tap any category to jump to next unfound pin", style = MaterialTheme.typography.labelMedium, color = MapPointColors.InkMuted)
                        }
                        IconButton(onClick = { showRightProgress = false }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MapPointColors.InkSecondary)
                        }
                    }

                    HorizontalDivider(color = MapPointColors.BorderSubtle)

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val pinsByCat = allResolvedPins.groupBy { it.pin.categoryLabel.lowercase() }
                        val activeCats = game.categories.filter { pinsByCat[it.label.lowercase()]?.isNotEmpty() == true }
                        itemsIndexed(activeCats, key = { _, c -> c.id }) { _, cat ->
                            val list = pinsByCat[cat.label.lowercase()].orEmpty()
                            val found = list.count { it.pin.id.lowercase() in foundSet }
                            val frac = if (list.isNotEmpty()) found.toFloat() / list.size else 0f
                            val nextUnfound = list.firstOrNull { it.pin.id.lowercase() !in foundSet } ?: list.first()

                            Surface(
                                onClick = { jumpToPin(nextUnfound) },
                                shape = RoundedCornerShape(9.dp),
                                color = MapPointColors.Obsidian,
                                border = BorderStroke(1.dp, MapPointColors.BorderSubtle)
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            BlipLegendIcon(iconKey = cat.iconKey, tint = cat.color, size = 16.dp)
                                            Text(cat.label, style = MaterialTheme.typography.bodyLarge, color = MapPointColors.InkPrimary)
                                        }
                                        Text("$found / ${list.size}", style = MaterialTheme.typography.labelMedium, color = MapPointColors.InkSecondary)
                                    }
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(CircleShape),
                                        color = if (found == list.size) MapPointColors.SuccessGreen else cat.color,
                                        trackColor = MapPointColors.SurfaceElevated
                                    )
                                }
                            }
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
        color = MapPointColors.SurfaceDark.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MapPointColors.BorderStrong)
    ) {
        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = MapPointColors.InkPrimary, modifier = Modifier.size(18.dp))
        }
    }
}
