package com.cordless.mappoint.ui.map
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import com.cordless.mappoint.platform.DesktopWindowControlButtons
import com.cordless.mappoint.platform.LocalDesktopWindowChrome
import com.cordless.mappoint.platform.PlatformBackHandler
import com.cordless.mappoint.platform.desktopMouseWheelZoom
import com.cordless.mappoint.platform.rememberAppImageBitmap
import com.cordless.mappoint.platform.rememberAppPainter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.GameMapEntry
import com.cordless.mappoint.data.model.MapCategoryPreset
import com.cordless.mappoint.data.model.MapGenieDatasetLoader
import com.cordless.mappoint.data.model.NativeMapMarkers
import com.cordless.mappoint.data.model.NativeMapPin
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.ui.controller.ControllerHintPill
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.theme.MapPointColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private val DrawerEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val ATLAS_CELL_PX = 96

private data class ResolvedPin(
    val pin: NativeMapPin,
    val iconKey: String,
    val color: Color,
    val spriteX: Int,
    val spriteY: Int,
    val spriteW: Int,
    val spriteH: Int
)

private data class CategoryCell(
    val preset: MapCategoryPreset,
    val totalPins: Int,
    val foundPins: Int
)

private sealed interface FilterRowEntry {
    val stableKey: String

    data class SectionTitle(val title: String, val isCollapsed: Boolean) : FilterRowEntry {
        override val stableKey: String = "sec_$title"
    }

    data class GroupHeader(
        val groupName: String,
        val itemLabels: List<String>,
        val visibleCount: Int
    ) : FilterRowEntry {
        override val stableKey: String = "grp_$groupName"
    }

    data class CategoryPair(
        val left: CategoryCell,
        val right: CategoryCell?
    ) : FilterRowEntry {
        override val stableKey: String = "pair_${left.preset.id}_${right?.preset?.id ?: "none"}"
    }
}

private enum class ProgressTab(val label: String) {
    ALL("All"),
    UNFOUND("Unfound"),
    FOUND("Found")
}

private data class QuickAction(
    val id: String,
    val label: String,
    val active: Boolean = false,
    val onRun: () -> Unit
)

/**
 * 100% Native 60/120fps MapGenie Tile & Sprite Atlas Map Engine:
 * - Renders bundled genuine MapGenie z=11 base map instantaneously on frame 1, then streams
 *   live high-res MapGenie XYZ tiles up to z=16 (street-level Vice City detail) via RAM+Disk cache.
 * - Uses genuine pixel-for-pixel MapGenie icon sprite atlas (`atlas_gta6.png`) on BOTH map & sidebar.
 * - Seamless infinite ocean/border background color matching each game's real map edge (zero black void).
 * - Smooth zero-stutter 60/120fps hardware gamepad (Left Stick + held D-Pad + Triggers/Right Stick) & touch.
 * - 1:1 native MapGenie Left Pull-Out Filter Sidebar + Right Progress Panel + Day/Night toggle (no ads/socials).
 */
@Composable
fun InteractiveMapScreen(
    game: GameMapEntry,
    filterState: SavedGameFilterState,
    appSettings: AppSettings = AppSettings(),
    isControllerActive: Boolean,
    isInputActive: Boolean,
    openFiltersInitially: Boolean,
    onBack: () -> Unit,
    onUpdateFilter: ((SavedGameFilterState) -> SavedGameFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onOpenCheats: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onControllerUsed: () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    fun pulseHaptic() {
        if (appSettings.hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }
    val tileCache = remember { SlippyTileCache() }
    DisposableEffect(tileCache) {
        val unregister = CacheStorageManager.onClearRequested { tileCache.clearMemoryCache() }
        onDispose { unregister() }
    }

    val activeSubRegion = remember(game.id, game.subRegions, filterState.activeSubRegionId) {
        if (game.subRegions.isEmpty()) null
        else game.subRegions.firstOrNull { it.id == filterState.activeSubRegionId } ?: game.subRegions.first()
    }
    val activeDatasetKey = activeSubRegion?.datasetKey?.takeIf { it.isNotBlank() } ?: game.datasetKey
    val activeDataset = remember(activeDatasetKey) { MapGenieDatasetLoader.load(activeDatasetKey) }
    val activeLabels = remember(activeDataset) { activeDataset?.labels.orEmpty() }
    val textMeasurer = rememberTextMeasurer()
    val measuredLabels = remember(activeLabels, textMeasurer) {
        val shadow = Shadow(color = Color(0xE605070C), offset = Offset(0f, 1.5f), blurRadius = 5f)
        val styleT1 = TextStyle(
            color = Color(0xF5FFFFFF),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.4.sp,
            shadow = shadow
        )
        val styleT2 = TextStyle(
            color = Color(0xE8F1F5F9),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            shadow = shadow
        )
        val styleT3 = TextStyle(
            color = Color(0xDCE2E8F0),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            shadow = shadow
        )
        activeLabels.map { lbl ->
            val st = when (lbl.tier) {
                1 -> styleT1
                2 -> styleT2
                else -> styleT3
            }
            lbl to textMeasurer.measure(lbl.title.uppercase(), style = st)
        }
    }
    val activeCategories = remember(game.id, activeDataset) {
        activeDataset?.categories?.ifEmpty { game.categories } ?: game.categories
    }
    val activeMapRes = activeSubRegion?.mapPreviewRes?.takeIf { it.isNotBlank() } ?: game.mapPreviewRes
    val activeRegionDisplayName = activeSubRegion?.name ?: game.regionName

    val baseMapBitmap = rememberAppImageBitmap(activeMapRes)
    val atlasBitmap = game.atlasRes?.let { rememberAppImageBitmap(it) }

    val allResolvedPins = remember(game.id, activeSubRegion?.id, activeCategories) {
        val catMap = activeCategories.associateBy { it.label.lowercase() }
        NativeMapMarkers.markersFor(game.id, activeSubRegion?.id).map { pin ->
            val meta = catMap[pin.categoryLabel.lowercase()]
            ResolvedPin(
                pin = pin,
                iconKey = meta?.iconKey ?: "collectible",
                color = meta?.color ?: MapPointColors.AmberAccent,
                spriteX = meta?.spriteX ?: -1,
                spriteY = meta?.spriteY ?: -1,
                spriteW = meta?.spriteW ?: 0,
                spriteH = meta?.spriteH ?: 0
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

    var collapsedSections by remember(game.id) { mutableStateOf(emptySet<String>()) }

    // Build authentic MapGenie 2-Column Section -> Group -> CategoryPair hierarchy!
    val filterRows = remember(activeCategories, allResolvedPins, filterState, foundSet, collapsedSections) {
        val q = filterState.searchQuery.trim().lowercase()
        val pinsByCat = allResolvedPins.groupBy { it.pin.categoryLabel.lowercase() }
        buildList {
            activeCategories.groupBy { it.section }.forEach { (sectionName, sectionCats) ->
                val matchingInSection = if (q.isEmpty()) sectionCats else sectionCats.filter {
                    it.label.lowercase().contains(q) || it.group.lowercase().contains(q)
                }
                if (matchingInSection.isEmpty()) return@forEach
                val isCollapsed = q.isEmpty() && sectionName in collapsedSections
                add(FilterRowEntry.SectionTitle(sectionName, isCollapsed))
                if (isCollapsed) return@forEach
                sectionCats.groupBy { it.group }.forEach { (groupName, groupItems) ->
                    val filtered = if (q.isEmpty()) groupItems else groupItems.filter {
                        it.label.lowercase().contains(q) || groupName.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) return@forEach
                    val labels = groupItems.map { it.label }
                    val visCount = labels.count { filterState.isItemVisible(it) }
                    add(FilterRowEntry.GroupHeader(groupName, labels, visCount))
                    val cells = filtered.map { preset ->
                        val list = pinsByCat[preset.label.lowercase()].orEmpty()
                        val found = list.count { it.pin.id.lowercase() in foundSet }
                        CategoryCell(preset, list.size, found)
                    }
                    // MapGenie CSS column-count: 2 flows top-to-bottom down left column, then right column!
                    val half = (cells.size + 1) / 2
                    for (r in 0 until half) {
                        val leftCell = cells[r]
                        val rightCell = cells.getOrNull(r + half)
                        add(FilterRowEntry.CategoryPair(leftCell, rightCell))
                    }
                }
            }
        }
    }

    var showLeftFilters by remember { mutableStateOf(openFiltersInitially) }
    var showRightProgress by remember { mutableStateOf(false) }
    var showMapSwitcher by remember { mutableStateOf(false) }
    var showQuickMenu by remember { mutableStateOf(false) }
    var cleanHudMode by remember { mutableStateOf(false) }
    var inspectedPin by remember { mutableStateOf<ResolvedPin?>(null) }
    var snappedPin by remember { mutableStateOf<ResolvedPin?>(null) }
    var lightboxUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var lightboxIndex by remember { mutableIntStateOf(0) }

    // Right Progress Drawer state (All | Unfound | Found + inline search + controller cursor!)
    var progressTab by remember(game.id) { mutableStateOf(ProgressTab.ALL) }
    var progressSearch by remember(game.id) { mutableStateOf("") }
    var progressCursorIndex by remember { mutableIntStateOf(0) }
    val progressListState = rememberLazyListState()

    val progressPins = remember(visiblePins, foundSet, progressTab, progressSearch) {
        val pq = progressSearch.trim().lowercase()
        visiblePins.filter { rp ->
            val found = rp.pin.id.lowercase() in foundSet
            val tabOk = when (progressTab) {
                ProgressTab.ALL -> true
                ProgressTab.UNFOUND -> !found
                ProgressTab.FOUND -> found
            }
            val searchOk = pq.isEmpty() ||
                rp.pin.title.lowercase().contains(pq) ||
                rp.pin.categoryLabel.lowercase().contains(pq) ||
                rp.pin.region.lowercase().contains(pq)
            tabOk && searchOk
        }
    }

    LaunchedEffect(progressPins.size) {
        if (progressCursorIndex >= progressPins.size) {
            progressCursorIndex = (progressPins.size - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(progressCursorIndex, showRightProgress) {
        if (showRightProgress && isControllerActive && progressPins.isNotEmpty()) {
            progressListState.animateScrollToItem(progressCursorIndex.coerceIn(0, progressPins.lastIndex))
        }
    }

    // Map Switcher & Quick Menu controller cursors
    var switcherCursorIndex by remember(game.id) { mutableIntStateOf(0) }
    var quickMenuCursorIndex by remember { mutableIntStateOf(0) }

    // Bumped ONLY when a new async tile finishes decoding on IO thread
    var tileRedrawVersion by remember { mutableIntStateOf(0) }

    // Silky GPU camera state (zoom up to 24x for street-level z=16 tiles on ALL MapGenie maps!)
    val hasLiveTiles = activeDataset?.tilePattern != null || game.tileBaseUrl != null
    val maxZoom = if (hasLiveTiles) 24f else 6.0f
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var cameraAnimJob by remember { mutableStateOf<Job?>(null) }

    // Intercept Android Back gesture / hardware Back button to close active overlays cleanly layer-by-layer!
    val hasDismissableOverlay = lightboxUrls.isNotEmpty() || showQuickMenu || showMapSwitcher ||
        showLeftFilters || showRightProgress || inspectedPin != null || cleanHudMode
    PlatformBackHandler(enabled = hasDismissableOverlay) {
        when {
            lightboxUrls.isNotEmpty() -> lightboxUrls = emptyList()
            showQuickMenu -> showQuickMenu = false
            showMapSwitcher -> showMapSwitcher = false
            showLeftFilters -> showLeftFilters = false
            showRightProgress -> showRightProgress = false
            inspectedPin != null -> inspectedPin = null
            cleanHudMode -> cleanHudMode = false
        }
    }

    // Tell GamepadInputBus when we are in smooth analog map mode so sticks NEVER emit choppy discrete pulses!
    val anyOverlayOpen = showLeftFilters || showRightProgress || showMapSwitcher || showQuickMenu || lightboxUrls.isNotEmpty()
    DisposableEffect(isInputActive, anyOverlayOpen) {
        GamepadInputBus.analogMapPanActive = isInputActive && !anyOverlayOpen
        onDispose { GamepadInputBus.analogMapPanActive = false }
    }

    var filterCursorIndex by remember { mutableIntStateOf(1) }
    var filterCursorCol by remember { mutableIntStateOf(0) }
    val filterListState = rememberLazyListState()

    LaunchedEffect(filterRows.size) {
        if (filterCursorIndex >= filterRows.size) {
            filterCursorIndex = (filterRows.size - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(filterCursorIndex, showLeftFilters) {
        if (showLeftFilters && isControllerActive && filterRows.isNotEmpty()) {
            filterListState.animateScrollToItem(filterCursorIndex.coerceIn(0, filterRows.lastIndex))
        }
    }

    fun computeMapDims(vw: Float, vh: Float, bmp: ImageBitmap?): Pair<Float, Float> {
        val aspect = if (bmp != null && bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else 1f
        // Fit the full map cleanly inside the viewport (height-fit on landscape, width-fit on portrait) so nothing is cropped!
        val fitH = vh * 0.98f
        val fitW = fitH * aspect
        return if (fitW <= vw) fitW to fitH else vw to (vw / aspect)
    }

    /**
     * Automatically frames the playable landmass (2nd..98th percentile of real markers) to fill ~84%
     * of the screen so NO map ever opens zoomed way out into a tiny dot!
     */
    fun computeAutoFitCamera(
        pins: List<ResolvedPin>,
        vw: Float,
        vh: Float,
        bmp: ImageBitmap?
    ): Pair<Float, Offset> {
        if (vw <= 0f || vh <= 0f || pins.size < 3) return 1.15f to Offset.Zero
        val xs = pins.map { it.pin.x }.sorted()
        val ys = pins.map { it.pin.y }.sorted()
        val lo = (pins.size * 0.02f).toInt().coerceIn(0, pins.lastIndex)
        val hi = (pins.size * 0.98f).toInt().coerceIn(lo, pins.lastIndex)
        val minX = xs[lo]
        val maxX = xs[hi]
        val minY = ys[lo]
        val maxY = ys[hi]
        val spanX = (maxX - minX).coerceAtLeast(0.18f)
        val spanY = (maxY - minY).coerceAtLeast(0.18f)
        val (baseW, baseH) = computeMapDims(vw, vh, bmp)
        val zoomX = (vw * 0.84f) / (baseW * spanX)
        val zoomY = (vh * 0.84f) / (baseH * spanY)
        val fitZoom = minOf(zoomX, zoomY).coerceIn(1.08f, 3.25f)
        val centerX = (minX + maxX) * 0.5f
        val centerY = (minY + maxY) * 0.5f
        val rawPan = Offset(
            x = -(centerX - 0.5f) * baseW * fitZoom,
            y = -(centerY - 0.5f) * baseH * fitZoom
        )
        return fitZoom to rawPan
    }

    fun clampPan(rawPan: Offset, curZoom: Float, vw: Float, vh: Float, bmp: ImageBitmap?): Offset {
        val (baseW, baseH) = computeMapDims(vw, vh, bmp)
        val maxX = (baseW * curZoom * 0.56f).coerceAtLeast(vw * 0.35f)
        val maxY = (baseH * curZoom * 0.56f).coerceAtLeast(vh * 0.35f)
        return Offset(rawPan.x.coerceIn(-maxX, maxX), rawPan.y.coerceIn(-maxY, maxY))
    }

    fun animateCameraTo(targetZoom: Float, targetPan: Offset, durationMs: Int = 280) {
        cameraAnimJob?.cancel()
        val startZ = zoom
        val startP = panOffset
        val endZ = targetZoom.coerceIn(0.65f, maxZoom)
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        val endP = if (vw > 0f && vh > 0f) clampPan(targetPan, endZ, vw, vh, baseMapBitmap) else targetPan
        cameraAnimJob = scope.launch {
            val anim = Animatable(0f)
            anim.animateTo(1f, animationSpec = tween(durationMs, easing = DrawerEase)) {
                val t = value
                zoom = startZ + (endZ - startZ) * t
                panOffset = Offset(
                    x = startP.x + (endP.x - startP.x) * t,
                    y = startP.y + (endP.y - startP.y) * t
                )
            }
        }
    }

    var lastFittedKey by remember { mutableStateOf("") }
    LaunchedEffect(game.id, activeSubRegion?.id, appSettings.aspectRatio, viewportSize, allResolvedPins.size, baseMapBitmap) {
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        val regionKey = activeSubRegion?.id ?: ""
        val fitKey = "${game.id}_${regionKey.ifBlank { "main" }}_${appSettings.aspectRatio.name}"
        if (vw > 0f && vh > 0f && lastFittedKey != fitKey) {
            val canRestore = appSettings.rememberMapCamera &&
                filterState.savedZoom > 0.1f &&
                filterState.savedCameraRegionId == regionKey
            if (canRestore) {
                val restoredZ = filterState.savedZoom.coerceIn(0.65f, maxZoom)
                val (baseW, baseH) = computeMapDims(vw, vh, baseMapBitmap)
                val restoredPan = clampPan(
                    Offset(
                        x = -(filterState.savedCenterX - 0.5f) * baseW * restoredZ,
                        y = -(filterState.savedCenterY - 0.5f) * baseH * restoredZ
                    ),
                    restoredZ, vw, vh, baseMapBitmap
                )
                zoom = restoredZ
                panOffset = restoredPan
            } else {
                val (fitZ, fitP) = computeAutoFitCamera(allResolvedPins, vw, vh, baseMapBitmap)
                zoom = fitZ
                panOffset = fitP
            }
            lastFittedKey = fitKey
        }
    }

    // Resolution-independent debounced camera persistence so returning from Cheats/Settings/relaunch lands on the exact street!
    LaunchedEffect(zoom, panOffset, activeSubRegion?.id, appSettings.rememberMapCamera) {
        if (!appSettings.rememberMapCamera) return@LaunchedEffect
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        if (vw <= 0f || vh <= 0f || lastFittedKey.isEmpty()) return@LaunchedEffect
        delay(650L)
        val (baseW, baseH) = computeMapDims(vw, vh, baseMapBitmap)
        if (baseW <= 0f || baseH <= 0f || zoom <= 0f) return@LaunchedEffect
        val centerX = (0.5f - panOffset.x / (baseW * zoom)).coerceIn(0f, 1f)
        val centerY = (0.5f - panOffset.y / (baseH * zoom)).coerceIn(0f, 1f)
        val regionKey = activeSubRegion?.id ?: ""
        val changed = filterState.savedCameraRegionId != regionKey ||
            abs(filterState.savedCenterX - centerX) > 0.004f ||
            abs(filterState.savedCenterY - centerY) > 0.004f ||
            abs(filterState.savedZoom - zoom) > 0.04f
        if (changed) {
            onUpdateFilter {
                it.copy(
                    savedCenterX = centerX,
                    savedCenterY = centerY,
                    savedZoom = zoom,
                    savedCameraRegionId = regionKey
                )
            }
        }
    }

    fun zoomAroundCenter(targetZoom: Float, curZoom: Float, curPan: Offset, vw: Float, vh: Float, bmp: ImageBitmap?): Pair<Float, Offset> {
        val clampedZoom = targetZoom.coerceIn(0.65f, maxZoom)
        val ratio = if (curZoom > 0f) clampedZoom / curZoom else 1f
        val nextPan = clampPan(Offset(curPan.x * ratio, curPan.y * ratio), clampedZoom, vw, vh, bmp)
        return clampedZoom to nextPan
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
        val targetZoom = if (hasLiveTiles) 4.2f else 2.2f
        val (baseW, baseH) = computeMapDims(vw, vh, baseMapBitmap)
        val targetPan = Offset(
            x = -(rp.pin.x - 0.5f) * baseW * targetZoom,
            y = -(rp.pin.y - 0.5f) * baseH * targetZoom
        )
        animateCameraTo(targetZoom, targetPan, durationMs = 300)
        inspectedPin = rp
        showRightProgress = false
        showLeftFilters = false
        showQuickMenu = false
        pulseHaptic()
    }

    // Silky 60/120fps continuous analog stick + held D-Pad + trigger zoom loop (0% CPU at rest, 0 stutter!)
    val latestPins by rememberUpdatedState(visiblePins)
    val latestBmp by rememberUpdatedState(baseMapBitmap)
    val latestSettings by rememberUpdatedState(appSettings)
    LaunchedEffect(isInputActive, anyOverlayOpen) {
        if (!isInputActive || anyOverlayOpen) return@LaunchedEffect
        val activeFlow = combine(
            GamepadInputBus.leftStick,
            GamepadInputBus.rightStick,
            GamepadInputBus.dpadVector,
            GamepadInputBus.triggerZoom
        ) { ls, rs, dp, tz ->
            ls != Offset.Zero || rs != Offset.Zero || dp != Offset.Zero || tz != 0f
        }

        while (true) {
            activeFlow.first { it }
            cameraAnimJob?.cancel()
            var lastNanos = 0L
            var lastSnapCheckMs = 0L
            var velX = 0f
            var velY = 0f

            while (true) {
                val ls = GamepadInputBus.leftStick.value
                val rs = GamepadInputBus.rightStick.value
                val dp = GamepadInputBus.dpadVector.value
                val tz = GamepadInputBus.triggerZoom.value
                val cfg = latestSettings

                val inputX = if (ls.x != 0f) ls.x else dp.x * 0.85f
                val inputY = if (ls.y != 0f) ls.y else dp.y * 0.85f
                val rsDir = if (cfg.invertRightStickZoom) rs.y else -rs.y
                val zoomInput = when {
                    tz != 0f -> tz
                    rs.y != 0f -> rsDir
                    else -> 0f
                }

                val hasVelocity = hypot(velX, velY) > 6f
                if (inputX == 0f && inputY == 0f && zoomInput == 0f && !hasVelocity) break

                withFrameNanos { nanos ->
                    if (lastNanos != 0L) {
                        val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.04f)
                        val vw = viewportSize.width.toFloat()
                        val vh = viewportSize.height.toFloat()

                        // Smoothly interpolate pan velocity for buttery console glide + inertia
                        val panSpeed = 820f * cfg.panSensitivity
                        val targetVelX = -inputX * panSpeed
                        val targetVelY = -inputY * panSpeed
                        val blend = (14f * dt).coerceIn(0f, 1f)
                        velX += (targetVelX - velX) * blend
                        velY += (targetVelY - velY) * blend

                        var curZoom = zoom
                        var curPan = panOffset

                        if (zoomInput != 0f) {
                            // Exponential zoom feels identically smooth at 1x and 20x!
                            val factor = kotlin.math.exp(zoomInput * 1.65f * cfg.zoomSensitivity * dt)
                            val res = zoomAroundCenter(curZoom * factor, curZoom, curPan, vw, vh, latestBmp)
                            curZoom = res.first
                            curPan = res.second
                        }

                        if (velX != 0f || velY != 0f) {
                            curPan = clampPan(
                                Offset(curPan.x + velX * dt, curPan.y + velY * dt),
                                curZoom, vw, vh, latestBmp
                            )
                        }

                        zoom = curZoom
                        panOffset = curPan

                        // Throttled snap detection (never triggers 60Hz recomposition while panning!)
                        val nowMs = System.nanoTime() / 1_000_000L
                        if (nowMs - lastSnapCheckMs > 120L) {
                            lastSnapCheckMs = nowMs
                            val nextSnap = findNearestPin(
                                targetX = vw / 2f,
                                targetY = vh / 2f,
                                radiusPx = with(density) { 34.dp.toPx() },
                                pins = latestPins,
                                vw = vw,
                                vh = vh,
                                bmp = latestBmp,
                                curPan = curPan,
                                curZoom = curZoom
                            )
                            if (nextSnap?.pin?.id != snappedPin?.pin?.id) {
                                snappedPin = nextSnap
                            }
                        }
                    }
                    lastNanos = nanos
                }
            }

            // Final accurate snap check when stick comes to rest
            val vw = viewportSize.width.toFloat()
            val vh = viewportSize.height.toFloat()
            snappedPin = findNearestPin(
                targetX = vw / 2f,
                targetY = vh / 2f,
                radiusPx = with(density) { 36.dp.toPx() },
                pins = latestPins,
                vw = vw,
                vh = vh,
                bmp = latestBmp,
                curPan = panOffset,
                curZoom = zoom
            )
        }
    }

    // Handheld Quick Command Bar actions (accessible via SELECT button on any controller!)
    val latestAllPins by rememberUpdatedState(allResolvedPins)
    val quickActions = remember(
        game.id,
        activeSubRegion?.id,
        game.nightTileBaseUrl,
        game.subRegions.size,
        filterState.nightMode,
        filterState.hideFound,
        cleanHudMode,
        onOpenCheats,
        onOpenSettings
    ) {
        buildList {
            add(QuickAction("filters", "Filters") {
                showQuickMenu = false
                cleanHudMode = false
                showLeftFilters = true
            })
            add(QuickAction("locations", "Locations") {
                showQuickMenu = false
                cleanHudMode = false
                showRightProgress = true
            })
            if (game.nightTileBaseUrl != null) {
                add(QuickAction("daynight", if (filterState.nightMode) "Day Map" else "Night Map", active = filterState.nightMode) {
                    showQuickMenu = false
                    pulseHaptic()
                    onUpdateFilter { it.copy(nightMode = !it.nightMode) }
                })
            }
            if (game.id == "gta-6" && onOpenCheats != null) {
                add(QuickAction("cheats", "VI Cheats") {
                    showQuickMenu = false
                    onOpenCheats()
                })
            }
            if (game.subRegions.size > 1) {
                add(QuickAction("planets", "Switch Map") {
                    showQuickMenu = false
                    cleanHudMode = false
                    switcherCursorIndex = game.subRegions.indexOfFirst { it.id == activeSubRegion?.id }.coerceAtLeast(0)
                    showMapSwitcher = true
                })
            }
            add(QuickAction("hidefound", "Hide Found", active = filterState.hideFound) {
                pulseHaptic()
                onUpdateFilter { it.copy(hideFound = !it.hideFound) }
            })
            add(QuickAction("cleanhud", if (cleanHudMode) "Show HUD" else "Clean Map", active = cleanHudMode) {
                showQuickMenu = false
                cleanHudMode = !cleanHudMode
            })
            add(QuickAction("recenter", "Recenter") {
                showQuickMenu = false
                val vw = viewportSize.width.toFloat()
                val vh = viewportSize.height.toFloat()
                if (vw > 0f && vh > 0f) {
                    val (fitZ, fitP) = computeAutoFitCamera(latestAllPins, vw, vh, latestBmp)
                    animateCameraTo(fitZ, fitP)
                }
            })
            if (onOpenSettings != null) {
                add(QuickAction("settings", "Settings") {
                    showQuickMenu = false
                    onOpenSettings()
                })
            }
        }
    }

    // Hardware button handler (full controller coverage across Map, Filters, Progress, Map Switcher, Lightbox & Quick Menu!)
    val latestShowLeft by rememberUpdatedState(showLeftFilters)
    val latestShowRight by rememberUpdatedState(showRightProgress)
    val latestShowMapSwitcher by rememberUpdatedState(showMapSwitcher)
    val latestShowQuickMenu by rememberUpdatedState(showQuickMenu)
    val latestLightboxUrls by rememberUpdatedState(lightboxUrls)
    val latestLightboxOpen by rememberUpdatedState(lightboxUrls.isNotEmpty())
    val latestInspected by rememberUpdatedState(inspectedPin)
    val latestSnapped by rememberUpdatedState(snappedPin)
    val latestFilterRows by rememberUpdatedState(filterRows)
    val latestCursor by rememberUpdatedState(filterCursorIndex)
    val latestFoundSet by rememberUpdatedState(foundSet)
    val latestProgressPins by rememberUpdatedState(progressPins)
    val latestProgressCursor by rememberUpdatedState(progressCursorIndex)
    val latestProgressTab by rememberUpdatedState(progressTab)
    val latestSwitcherCursor by rememberUpdatedState(switcherCursorIndex)
    val latestQuickActions by rememberUpdatedState(quickActions)
    val latestQuickCursor by rememberUpdatedState(quickMenuCursorIndex)

    LaunchedEffect(isInputActive) {
        if (!isInputActive) return@LaunchedEffect
        GamepadInputBus.buttons.collect { btn ->
            when {
                latestLightboxOpen -> {
                    val count = latestLightboxUrls.size
                    when (btn) {
                        GamepadButton.LEFT, GamepadButton.LB -> if (count > 1) {
                            lightboxIndex = (lightboxIndex - 1 + count) % count
                        }
                        GamepadButton.RIGHT, GamepadButton.RB -> if (count > 1) {
                            lightboxIndex = (lightboxIndex + 1) % count
                        }
                        GamepadButton.B, GamepadButton.A -> lightboxUrls = emptyList()
                        else -> {}
                    }
                }

                latestShowQuickMenu -> {
                    val actions = latestQuickActions
                    when (btn) {
                        GamepadButton.LEFT, GamepadButton.LB -> if (actions.isNotEmpty()) {
                            quickMenuCursorIndex = (latestQuickCursor - 1 + actions.size) % actions.size
                        }
                        GamepadButton.RIGHT, GamepadButton.RB -> if (actions.isNotEmpty()) {
                            quickMenuCursorIndex = (latestQuickCursor + 1) % actions.size
                        }
                        GamepadButton.A -> actions.getOrNull(latestQuickCursor)?.onRun?.invoke()
                        GamepadButton.B, GamepadButton.SELECT -> showQuickMenu = false
                        else -> {}
                    }
                }

                latestShowMapSwitcher -> {
                    val regions = game.subRegions
                    when (btn) {
                        GamepadButton.UP -> if (regions.isNotEmpty()) {
                            switcherCursorIndex = (latestSwitcherCursor - 1 + regions.size) % regions.size
                        }
                        GamepadButton.DOWN -> if (regions.isNotEmpty()) {
                            switcherCursorIndex = (latestSwitcherCursor + 1) % regions.size
                        }
                        GamepadButton.A -> {
                            val chosen = regions.getOrNull(latestSwitcherCursor)
                            if (chosen != null) {
                                showMapSwitcher = false
                                inspectedPin = null
                                pulseHaptic()
                                onUpdateFilter { it.copy(activeSubRegionId = chosen.id) }
                            }
                        }
                        GamepadButton.B -> showMapSwitcher = false
                        else -> {}
                    }
                }

                latestShowLeft -> {
                    val rows = latestFilterRows
                    fun stepCursor(delta: Int) {
                        if (rows.isEmpty()) return
                        var next = (latestCursor + delta + rows.size) % rows.size
                        var guard = 0
                        while (rows[next] is FilterRowEntry.SectionTitle && guard < rows.size) {
                            next = (next + delta + rows.size) % rows.size
                            guard++
                        }
                        filterCursorIndex = next
                    }
                    when (btn) {
                        GamepadButton.DOWN -> stepCursor(1)
                        GamepadButton.UP -> stepCursor(-1)
                        GamepadButton.LEFT -> filterCursorCol = 0
                        GamepadButton.RIGHT -> filterCursorCol = 1
                        GamepadButton.A -> {
                            pulseHaptic()
                            when (val entry = rows.getOrNull(latestCursor)) {
                                is FilterRowEntry.SectionTitle -> {
                                    collapsedSections = if (entry.title in collapsedSections) {
                                        collapsedSections - entry.title
                                    } else {
                                        collapsedSections + entry.title
                                    }
                                }
                                is FilterRowEntry.GroupHeader -> onUpdateFilter { it.toggleGroup(entry.itemLabels) }
                                is FilterRowEntry.CategoryPair -> {
                                    val cell = if (filterCursorCol == 1 && entry.right != null) entry.right else entry.left
                                    onUpdateFilter { it.toggleItem(cell.preset.label) }
                                }
                                else -> {}
                            }
                        }
                        GamepadButton.Y -> {
                            val entry = rows.getOrNull(latestCursor)
                            if (entry is FilterRowEntry.CategoryPair) {
                                pulseHaptic()
                                val cell = if (filterCursorCol == 1 && entry.right != null) entry.right else entry.left
                                onUpdateFilter { it.soloItem(cell.preset.label) }
                            }
                        }
                        GamepadButton.LB -> { pulseHaptic(); onUpdateFilter { it.showAll() } }
                        GamepadButton.RB -> { pulseHaptic(); onUpdateFilter { it.hideAll() } }
                        GamepadButton.SELECT -> { pulseHaptic(); onUpdateFilter { it.copy(hideFound = !it.hideFound) } }
                        GamepadButton.X, GamepadButton.B -> showLeftFilters = false
                        else -> {}
                    }
                }

                latestShowRight -> {
                    val list = latestProgressPins
                    when (btn) {
                        GamepadButton.DOWN -> if (list.isNotEmpty()) {
                            progressCursorIndex = (latestProgressCursor + 1).coerceAtMost(list.lastIndex)
                        }
                        GamepadButton.UP -> if (list.isNotEmpty()) {
                            progressCursorIndex = (latestProgressCursor - 1).coerceAtLeast(0)
                        }
                        GamepadButton.LB -> {
                            val tabs = ProgressTab.entries
                            progressTab = tabs[(tabs.indexOf(latestProgressTab) - 1 + tabs.size) % tabs.size]
                            progressCursorIndex = 0
                        }
                        GamepadButton.RB -> {
                            val tabs = ProgressTab.entries
                            progressTab = tabs[(tabs.indexOf(latestProgressTab) + 1) % tabs.size]
                            progressCursorIndex = 0
                        }
                        GamepadButton.A -> {
                            list.getOrNull(latestProgressCursor)?.let { jumpToPin(it) }
                        }
                        GamepadButton.Y -> {
                            list.getOrNull(latestProgressCursor)?.let { rp ->
                                pulseHaptic()
                                val isFound = rp.pin.id.lowercase() in latestFoundSet
                                onUpdateFilter { it.setMarkerFound(rp.pin.id, !isFound) }
                            }
                        }
                        GamepadButton.B, GamepadButton.START -> showRightProgress = false
                        else -> {}
                    }
                }

                else -> {
                    val vw = viewportSize.width.toFloat()
                    val vh = viewportSize.height.toFloat()
                    when (btn) {
                        GamepadButton.X -> {
                            inspectedPin = null
                            cleanHudMode = false
                            showLeftFilters = true
                        }
                        GamepadButton.START -> {
                            inspectedPin = null
                            cleanHudMode = false
                            showRightProgress = true
                        }
                        GamepadButton.SELECT -> {
                            quickMenuCursorIndex = 0
                            showQuickMenu = true
                        }
                        GamepadButton.B -> {
                            when {
                                latestInspected != null -> inspectedPin = null
                                cleanHudMode -> cleanHudMode = false
                                else -> onBack()
                            }
                        }
                        GamepadButton.A -> {
                            val target = latestInspected ?: latestSnapped
                            if (target != null) {
                                pulseHaptic()
                                if (latestInspected?.pin?.id == target.pin.id) {
                                    val isFound = target.pin.id.lowercase() in latestFoundSet
                                    onUpdateFilter { it.setMarkerFound(target.pin.id, !isFound) }
                                } else {
                                    inspectedPin = target
                                }
                            }
                        }
                        GamepadButton.Y -> {
                            val (fitZ, fitP) = computeAutoFitCamera(latestAllPins, vw, vh, latestBmp)
                            animateCameraTo(fitZ, fitP)
                        }
                        GamepadButton.LB -> {
                            val res = zoomAroundCenter(zoom / 1.4f, zoom, panOffset, vw, vh, latestBmp)
                            animateCameraTo(res.first, res.second, durationMs = 150)
                        }
                        GamepadButton.RB -> {
                            val res = zoomAroundCenter(zoom * 1.4f, zoom, panOffset, vw, vh, latestBmp)
                            animateCameraTo(res.first, res.second, durationMs = 150)
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    // Seamless infinite border/ocean color matching the map's actual edge!
    val isNight = filterState.nightMode && game.nightTileBaseUrl != null
    val baseBorderColor = activeSubRegion?.mapBorderColor ?: game.mapBorderColor
    val activeBorderColor = if (isNight) (game.nightBorderColor ?: baseBorderColor) else baseBorderColor
    val activeTilePattern = if (isNight) {
        game.nightTileBaseUrl
    } else {
        activeDataset?.tilePattern ?: activeSubRegion?.tileBaseUrl ?: game.tileBaseUrl
    }
    val tileBaseZ = activeDataset?.baseZ ?: 11
    val tileOriginX = activeDataset?.originX ?: 1018
    val tileOriginY = activeDataset?.originY ?: 1018
    val tileGridCols = activeDataset?.gridCols ?: 4
    val tileGridRows = activeDataset?.gridRows ?: 4
    val tileMaxZ = activeDataset?.maxZ ?: game.maxTileZoom
    val tileNamespace = "${game.id}_${activeSubRegion?.id ?: "main"}_${if (isNight) "night" else "day"}"

    val markerScale = appSettings.markerSize.scaleFactor
    val pinRadiusPx = with(density) { (14f * markerScale).dp.toPx() }
    val selectedPinRadiusPx = with(density) { (17.5f * markerScale).dp.toPx() }
    val showHints = isControllerActive && appSettings.showControllerHints

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(activeBorderColor)
            .onSizeChanged { viewportSize = it }
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        val isCompactW = screenW < 760.dp
        val isVeryCompactW = screenW < 540.dp
        val isCompactH = screenH < 580.dp

        // Silky 60/120fps GPU Canvas: Seamless Ocean + Genuine MapGenie Slippy Tiles + Genuine Atlas Sprites!
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .desktopMouseWheelZoom { zoomFactor, pointerPos ->
                    cameraAnimJob?.cancel()
                    val vw = viewportSize.width.toFloat()
                    val vh = viewportSize.height.toFloat()
                    if (vw > 0f && vh > 0f) {
                        val adjustedFactor = zoomFactor.pow(latestSettings.zoomSensitivity)
                        val nextZoom = (zoom * adjustedFactor).coerceIn(0.65f, maxZoom)
                        val ratio = nextZoom / zoom
                        val cx = vw / 2f
                        val cy = vh / 2f
                        val dx = pointerPos.x - cx
                        val dy = pointerPos.y - cy
                        val shiftedPan = Offset(
                            x = dx - (dx - panOffset.x) * ratio,
                            y = dy - (dy - panOffset.y) * ratio
                        )
                        zoom = nextZoom
                        panOffset = clampPan(shiftedPan, nextZoom, vw, vh, latestBmp)
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        cameraAnimJob?.cancel()
                        if (snappedPin != null) snappedPin = null
                        val vw = size.width.toFloat()
                        val vh = size.height.toFloat()
                        val (nextZoom, zoomedPan) = zoomAroundCenter(zoom * gestureZoom, zoom, panOffset, vw, vh, latestBmp)
                        zoom = nextZoom
                        panOffset = clampPan(zoomedPan + pan, nextZoom, vw, vh, latestBmp)
                    }
                }
                .pointerInput(visiblePins, baseMapBitmap, markerScale) {
                    detectTapGestures { tap ->
                        snappedPin = null
                        showQuickMenu = false
                        val hit = findNearestPin(
                            targetX = tap.x,
                            targetY = tap.y,
                            radiusPx = with(density) { (28f * markerScale).coerceAtLeast(24f).dp.toPx() },
                            pins = visiblePins,
                            vw = size.width.toFloat(),
                            vh = size.height.toFloat(),
                            bmp = baseMapBitmap,
                            curPan = panOffset,
                            curZoom = zoom
                        )
                        val next = when {
                            hit == null -> null
                            inspectedPin?.pin?.id == hit.pin.id -> null
                            else -> hit
                        }
                        if (next?.pin?.id != inspectedPin?.pin?.id && hit != null) {
                            pulseHaptic()
                        }
                        inspectedPin = next
                    }
                }
        ) {
            // Read tileRedrawVersion inside DrawScope so newly decoded tiles repaint automatically
            @Suppress("UNUSED_VARIABLE")
            val tv = tileRedrawVersion

            val bmp = baseMapBitmap
            val vw = size.width
            val vh = size.height
            val (baseW, baseH) = computeMapDims(vw, vh, bmp)
            val scaledW = baseW * zoom
            val scaledH = baseH * zoom
            val cx = vw / 2f
            val cy = vh / 2f
            val mapLeft = cx + panOffset.x - scaledW / 2f
            val mapTop = cy + panOffset.y - scaledH / 2f

            // 1. Instant frame-1 bundled base map (FilterQuality.High + sub-pixel transform — ZERO jitter!)
            if (bmp != null && !isNight) {
                withTransform({
                    translate(left = mapLeft, top = mapTop)
                    scale(scaleX = scaledW / bmp.width.toFloat(), scaleY = scaledH / bmp.height.toFloat(), pivot = Offset.Zero)
                }) {
                    drawImage(
                        image = bmp,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(bmp.width, bmp.height),
                        filterQuality = FilterQuality.High
                    )
                }
            }

            // 2. Zero-flash Pyramidal MapGenie slippy tile streaming (z = baseZ..maxZ, FilterQuality.High!)
            if (activeTilePattern != null && (isNight || scaledW > 820f)) {
                val basePixelWidth = (tileGridCols * 256f).coerceAtLeast(512f)
                // Kick in sharper tiles slightly earlier (0.78x) so roads & text stay razor crisp
                val rawZ = tileBaseZ + floor(ln((scaledW / (basePixelWidth * 0.78f)).coerceAtLeast(1f)) / ln(2f)).toInt()
                val targetZ = rawZ.coerceIn(tileBaseZ, tileMaxZ)
                val zScale = 1 shl (targetZ - tileBaseZ)
                val totalCols = tileGridCols * zScale
                val totalRows = tileGridRows * zScale
                val originXAtZ = tileOriginX * zScale
                val originYAtZ = tileOriginY * zScale
                val tileScreenW = scaledW / totalCols
                val tileScreenH = scaledH / totalRows

                val minCol = floor((-mapLeft) / tileScreenW).toInt().coerceIn(0, totalCols - 1)
                val maxCol = ceil((vw - mapLeft) / tileScreenW).toInt().coerceIn(0, totalCols - 1)
                val minRow = floor((-mapTop) / tileScreenH).toInt().coerceIn(0, totalRows - 1)
                val maxRow = ceil((vh - mapTop) / tileScreenH).toInt().coerceIn(0, totalRows - 1)

                for (r in minRow..maxRow) {
                    val topPx = floor(mapTop + r * tileScreenH)
                    val bottomPx = ceil(mapTop + (r + 1) * tileScreenH)
                    val drawH = (bottomPx - topPx).coerceAtLeast(1f)
                    for (c in minCol..maxCol) {
                        val absTx = originXAtZ + c
                        val absTy = originYAtZ + r
                        val leftPx = floor(mapLeft + c * tileScreenW)
                        val rightPx = ceil(mapLeft + (c + 1) * tileScreenW)
                        val drawW = (rightPx - leftPx).coerceAtLeast(1f)

                        val tileBmp = tileCache.getTile(
                            cacheNamespace = tileNamespace,
                            tilePattern = activeTilePattern,
                            z = targetZ,
                            tx = absTx,
                            ty = absTy,
                            scope = scope,
                            onTileReady = { v -> tileRedrawVersion = v }
                        )
                        if (tileBmp != null) {
                            drawImage(
                                image = tileBmp,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(tileBmp.width, tileBmp.height),
                                dstOffset = IntOffset(leftPx.toInt(), topPx.toInt()),
                                dstSize = IntSize(drawW.toInt(), drawH.toInt()),
                                filterQuality = FilterQuality.High
                            )
                        } else {
                            // PYRAMIDAL FALLBACK: keep crisp parent tile visible while child tile loads -> ZERO flashing!
                            var parentZ = targetZ - 1
                            while (parentZ >= tileBaseZ) {
                                val shift = targetZ - parentZ
                                val pTx = absTx shr shift
                                val pTy = absTy shr shift
                                val parentBmp = tileCache.peekCachedTile(tileNamespace, parentZ, pTx, pTy)
                                if (parentBmp != null) {
                                    val subDiv = 1 shl shift
                                    val subCol = absTx - (pTx shl shift)
                                    val subRow = absTy - (pTy shl shift)
                                    val srcW = (parentBmp.width / subDiv).coerceAtLeast(1)
                                    val srcH = (parentBmp.height / subDiv).coerceAtLeast(1)
                                    val srcX = (subCol * srcW).coerceIn(0, (parentBmp.width - srcW).coerceAtLeast(0))
                                    val srcY = (subRow * srcH).coerceIn(0, (parentBmp.height - srcH).coerceAtLeast(0))
                                    drawImage(
                                        image = parentBmp,
                                        srcOffset = IntOffset(srcX, srcY),
                                        srcSize = IntSize(srcW, srcH),
                                        dstOffset = IntOffset(leftPx.toInt(), topPx.toInt()),
                                        dstSize = IntSize(drawW.toInt(), drawH.toInt()),
                                        filterQuality = FilterQuality.High
                                    )
                                    break
                                }
                                parentZ--
                            }
                        }
                    }
                }
            }

            // 2.5. Draw crisp zoom-aware official Region / City / District labels (zero overlap, 60fps pre-measured!)
            if (appSettings.showRegionLabels && measuredLabels.isNotEmpty()) {
                val placedBoxes = ArrayList<FloatArray>(48)
                for ((lbl, layoutResult) in measuredLabels) {
                    val minZoomForTier = when (lbl.tier) {
                        1 -> 0.85f
                        2 -> 2.1f
                        else -> 3.8f
                    }
                    if (zoom < minZoomForTier) continue
                    val lx = cx + panOffset.x + (lbl.x - 0.5f) * scaledW
                    val ly = cy + panOffset.y + (lbl.y - 0.5f) * scaledH
                    val tw = layoutResult.size.width.toFloat()
                    val th = layoutResult.size.height.toFloat()
                    val left = lx - tw / 2f
                    val top = ly - th / 2f
                    if (left + tw < 0f || left > vw || top + th < 0f || top > vh) continue

                    val pad = 10f
                    var overlaps = false
                    for (b in placedBoxes) {
                        if (left - pad < b[2] && left + tw + pad > b[0] && top - pad < b[3] && top + th + pad > b[1]) {
                            overlaps = true
                            break
                        }
                    }
                    if (overlaps) continue
                    placedBoxes.add(floatArrayOf(left, top, left + tw, top + th))

                    drawText(
                        textLayoutResult = layoutResult,
                        topLeft = Offset(left, top)
                    )
                }
            }

            // 3. Draw genuine MapGenie atlas sprite icons (or fallback vector blips) on GPU Canvas
            val selectedId = inspectedPin?.pin?.id ?: (if (isControllerActive) snappedPin?.pin?.id else null)
            val atlas = atlasBitmap
            for (rp in visiblePins) {
                val px = cx + panOffset.x + (rp.pin.x - 0.5f) * scaledW
                val py = cy + panOffset.y + (rp.pin.y - 0.5f) * scaledH
                if (px < -40f || px > vw + 40f || py < -40f || py > vh + 40f) continue

                val isSelected = rp.pin.id == selectedId
                val isFound = rp.pin.id.lowercase() in foundSet
                val alpha = if (isFound) 0.40f else 1f

                if (atlas != null && rp.spriteX >= 0 && rp.spriteY >= 0 && rp.spriteW > 0 && rp.spriteH > 0) {
                    val iconH = (((if (isSelected) 36f else 28f) * markerScale).dp.toPx()).roundToInt()
                    val aspect = (rp.spriteW.toFloat() / rp.spriteH.toFloat()).coerceIn(0.55f, 1.5f)
                    val iconW = (iconH * aspect).roundToInt().coerceAtLeast(1)
                    val halfW = iconW / 2
                    val halfH = iconH / 2
                    val ringR = maxOf(halfW, halfH) * 1.22f
                    if (isSelected) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.25f),
                            radius = ringR,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = ringR,
                            center = Offset(px, py),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                    drawImage(
                        image = atlas,
                        srcOffset = IntOffset(rp.spriteX, rp.spriteY),
                        srcSize = IntSize(rp.spriteW, rp.spriteH),
                        dstOffset = IntOffset(px.roundToInt() - halfW, py.roundToInt() - halfH),
                        dstSize = IntSize(iconW, iconH),
                        alpha = alpha,
                        filterQuality = FilterQuality.High
                    )
                    if (isFound) {
                        drawCircle(
                            color = MapPointColors.SuccessGreen,
                            radius = 4.5.dp.toPx(),
                            center = Offset(px + halfW * 0.65f, py + halfH * 0.65f)
                        )
                    }
                } else {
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
        }

        // Magnetic Center Reticle when Controller is active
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
                        color = if (snappedPin != null) Color.White else Color.White.copy(alpha = 0.65f),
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

        // Slim invisible top-center window drag zone on Windows (zero visible bar — 100% full-bleed map!)
        val desktopChrome = LocalDesktopWindowChrome.current
        if (desktopChrome != null) {
            desktopChrome.dragArea(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.36f)
                    .height(22.dp)
            ) {
                Spacer(Modifier.fillMaxSize())
            }
        }

        // Compact Floating Top-Left HUD Island (adapts cleanly to 4:3 & hides smoothly in Companion Clean Map Mode!)
        val leftHudMaxW = when {
            isVeryCompactW -> (screenW * 0.48f).coerceAtLeast(148.dp)
            isCompactW -> (screenW * 0.48f).coerceAtMost(300.dp)
            else -> 420.dp
        }
        AnimatedVisibility(
            visible = !cleanHudMode,
            enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = tween(180, easing = DrawerEase)),
            exit = fadeOut(tween(120)) + slideOutVertically(targetOffsetY = { -it / 2 }, animationSpec = tween(140)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = if (isCompactW) 8.dp else 12.dp, top = if (isCompactH) 8.dp else 10.dp)
        ) {
        Surface(
            modifier = Modifier.widthIn(max = leftHudMaxW),
            shape = RoundedCornerShape(14.dp),
            color = MapPointColors.SurfaceDark.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(
                    start = if (isCompactW) 4.dp else 6.dp,
                    end = if (isCompactW) 9.dp else 12.dp,
                    top = 4.dp,
                    bottom = 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactW) 6.dp else 8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(if (isCompactW) 30.dp else 34.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Hub",
                        tint = MapPointColors.InkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Surface(
                    onClick = {
                        showRightProgress = false
                        showMapSwitcher = false
                        inspectedPin = null
                        showLeftFilters = !showLeftFilters
                    },
                    shape = RoundedCornerShape(9.dp),
                    color = if (showLeftFilters) MapPointColors.AmberAccent else Color.White.copy(alpha = 0.94f)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (isVeryCompactW) 7.dp else 10.dp,
                            vertical = 6.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Filters",
                            tint = MapPointColors.Obsidian,
                            modifier = Modifier.size(15.dp)
                        )
                        if (!isVeryCompactW) {
                            Text(
                                text = "Filters",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MapPointColors.Obsidian
                            )
                        }
                    }
                }

                if (!isVeryCompactW) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(Color.White.copy(alpha = 0.12f))
                    )
                }

                if (!isCompactW) {
                    Image(
                        painter = rememberAppPainter(game.logoRes),
                        contentDescription = game.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(20.dp)
                            .widthIn(max = 68.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = activeRegionDisplayName,
                        fontSize = if (isCompactW) 12.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MapPointColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val summary = filterState.summaryLabel() ?: "All markers"
                    Text(
                        text = "$summary · $foundCount/${allResolvedPins.size}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (filterState.hasActiveFilter) MapPointColors.AmberAccent else MapPointColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        }

        // Compact Floating Top-Right Action Island (Map Switcher, VI Cheats, Progress, Clean Map, Settings, Desktop Controls)
        AnimatedVisibility(
            visible = !cleanHudMode,
            enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = tween(180, easing = DrawerEase)),
            exit = fadeOut(tween(120)) + slideOutVertically(targetOffsetY = { -it / 2 }, animationSpec = tween(140)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(end = if (isCompactW) 8.dp else 12.dp, top = if (isCompactH) 8.dp else 10.dp)
        ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MapPointColors.SurfaceDark.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (isCompactW) 5.dp else 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactW) 4.dp else 6.dp)
            ) {
                if (game.subRegions.size > 1) {
                    Surface(
                        onClick = {
                            showLeftFilters = false
                            showRightProgress = false
                            inspectedPin = null
                            showMapSwitcher = !showMapSwitcher
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (showMapSwitcher) game.accentColor else MapPointColors.SurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (showMapSwitcher) game.accentColor else game.accentColor.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompactW) 7.dp else 10.dp,
                                vertical = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = "Switch Map",
                                tint = if (showMapSwitcher) MapPointColors.Obsidian else game.accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            if (!isVeryCompactW) {
                                Text(
                                    text = activeRegionDisplayName,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showMapSwitcher) MapPointColors.Obsidian else MapPointColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = if (isCompactW) 72.dp else 130.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (showMapSwitcher) MapPointColors.Obsidian else MapPointColors.InkSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                if (game.id == "gta-6" && onOpenCheats != null) {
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
                                        listOf(Color(0xFF3D1638), Color(0xFF23193B), Color(0xFF132C42))
                                    )
                                )
                                .padding(horizontal = if (isVeryCompactW) 7.dp else 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Image(
                                painter = rememberAppPainter("logo_gta6_vi"),
                                contentDescription = "Cheats",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(14.dp)
                            )
                            if (!isVeryCompactW) {
                                Text(
                                    text = "Cheats",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD6EC)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        showLeftFilters = false
                        showMapSwitcher = false
                        inspectedPin = null
                        showRightProgress = !showRightProgress
                    },
                    modifier = Modifier.size(if (isCompactW) 30.dp else 34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = "Progress & Features",
                        tint = if (showRightProgress) MapPointColors.AmberAccent else MapPointColors.InkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = {
                        showLeftFilters = false
                        showRightProgress = false
                        showMapSwitcher = false
                        showQuickMenu = false
                        cleanHudMode = true
                        pulseHaptic()
                    },
                    modifier = Modifier.size(if (isCompactW) 30.dp else 34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Clean Map Mode",
                        tint = MapPointColors.InkSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                if (onOpenSettings != null) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(if (isCompactW) 30.dp else 34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MapPointColors.InkSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                if (desktopChrome != null) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    DesktopWindowControlButtons(chrome = desktopChrome)
                }
            }
        }
        }

        // Companion / Clean Map Mode restore pill (tiny translucent top-right trigger when HUD is hidden!)
        AnimatedVisibility(
            visible = cleanHudMode && !showLeftFilters && !showRightProgress,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(end = 10.dp, top = 10.dp)
        ) {
            Surface(
                onClick = {
                    cleanHudMode = false
                    pulseHaptic()
                },
                shape = RoundedCornerShape(10.dp),
                color = Color(0xBD111318),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = "Show HUD",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "HUD",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Multi-Map / Planet Switcher Popover (Borderlands 3 & any multi-map game)
        AnimatedVisibility(
            visible = showMapSwitcher && game.subRegions.size > 1,
            enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { -it / 6 }, animationSpec = tween(180)),
            exit = fadeOut(tween(120)) + slideOutVertically(targetOffsetY = { -it / 6 }, animationSpec = tween(140)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 74.dp, end = 12.dp)
        ) {
            Surface(
                modifier = Modifier.width(310.dp),
                shape = RoundedCornerShape(14.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SWITCH MAP · ${game.subRegions.size} PLANETS",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.2.sp,
                            color = MapPointColors.InkMuted
                        )
                        IconButton(
                            onClick = { showMapSwitcher = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = MapPointColors.InkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    game.subRegions.forEachIndexed { idx, region ->
                        val isCurrent = region.id == activeSubRegion?.id
                        val isFocused = isControllerActive && idx == switcherCursorIndex
                        val regionPins = remember(game.id, region.id) {
                            NativeMapMarkers.markersFor(game.id, region.id)
                        }
                        val regionFound = remember(regionPins, foundSet) {
                            regionPins.count { it.id.lowercase() in foundSet }
                        }
                        Surface(
                            onClick = {
                                showMapSwitcher = false
                                inspectedPin = null
                                pulseHaptic()
                                onUpdateFilter { it.copy(activeSubRegionId = region.id) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isFocused -> Color(0xFF232836)
                                isCurrent -> game.accentColor.copy(alpha = 0.16f)
                                else -> MapPointColors.SurfaceElevated
                            },
                            border = BorderStroke(
                                width = if (isFocused) 1.5.dp else 1.dp,
                                color = when {
                                    isFocused -> Color.White.copy(alpha = 0.85f)
                                    isCurrent -> game.accentColor
                                    else -> MapPointColors.BorderSubtle
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = rememberAppPainter(region.mapPreviewRes.ifBlank { game.mapPreviewRes }),
                                    contentDescription = region.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            1.dp,
                                            if (isCurrent) game.accentColor else MapPointColors.BorderSubtle,
                                            RoundedCornerShape(8.dp)
                                        )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = region.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) game.accentColor else MapPointColors.InkPrimary
                                    )
                                    if (region.subtitle.isNotBlank()) {
                                        Text(
                                            text = region.subtitle,
                                            fontSize = 11.sp,
                                            color = MapPointColors.InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "$regionFound/${regionPins.size} found",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (regionFound > 0) MapPointColors.SuccessGreen else MapPointColors.InkMuted
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Active",
                                        tint = game.accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom-Right MapGenie Controls: Day | Night Toggle (for GTA VI) + Zoom +/- + Recenter
        AnimatedVisibility(
            visible = !cleanHudMode && !showLeftFilters && !showRightProgress,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = if (isCompactW) 10.dp else 14.dp, bottom = if (showHints || showQuickMenu) 54.dp else 14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(if (isCompactH) 6.dp else 8.dp)
            ) {
                MapControlButton(Icons.Rounded.Add, "Zoom In") {
                    val res = zoomAroundCenter(zoom * 1.45f, zoom, panOffset, viewportSize.width.toFloat(), viewportSize.height.toFloat(), baseMapBitmap)
                    animateCameraTo(res.first, res.second, durationMs = 150)
                }
                MapControlButton(Icons.Rounded.Remove, "Zoom Out") {
                    val res = zoomAroundCenter(zoom / 1.45f, zoom, panOffset, viewportSize.width.toFloat(), viewportSize.height.toFloat(), baseMapBitmap)
                    animateCameraTo(res.first, res.second, durationMs = 150)
                }
                MapControlButton(Icons.Rounded.MyLocation, "Recenter") {
                    val (fitZ, fitP) = computeAutoFitCamera(
                        allResolvedPins,
                        viewportSize.width.toFloat(),
                        viewportSize.height.toFloat(),
                        baseMapBitmap
                    )
                    animateCameraTo(fitZ, fitP, durationMs = 280)
                }

                // Authentic GTA VI MapGenie Day | Night pill toggle
                if (game.nightTileBaseUrl != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = (game.sidebarTint ?: MapPointColors.SurfaceDark).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { onUpdateFilter { it.copy(nightMode = false) } },
                                shape = RoundedCornerShape(16.dp),
                                color = if (!isNight) Color.White else Color.Transparent
                            ) {
                                Text(
                                    text = "Day",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isNight) Color(0xFF281725) else Color.White
                                )
                            }
                            Surface(
                                onClick = { onUpdateFilter { it.copy(nightMode = true) } },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isNight) Color.White else Color.Transparent
                            ) {
                                Text(
                                    text = "Night",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNight) Color(0xFF1F2150) else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact 1-line Hover Pill when controller reticle snaps to a pin (NEVER auto-opens photo/desc — tap or press A to unfold!)
        val hoverPin = if (inspectedPin == null && isControllerActive && !showLeftFilters && !showRightProgress) snappedPin else null
        var renderedHoverPin by remember { mutableStateOf<ResolvedPin?>(null) }
        if (hoverPin != null) renderedHoverPin = hoverPin
        AnimatedVisibility(
            visible = hoverPin != null,
            enter = fadeIn(tween(130)) + slideInVertically(initialOffsetY = { it / 3 }, animationSpec = tween(150, easing = DrawerEase)),
            exit = fadeOut(tween(100)) + slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(120)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    start = if (isCompactW) 10.dp else 14.dp,
                    end = if (isCompactW) 78.dp else 120.dp,
                    bottom = if (showHints) 54.dp else 14.dp
                )
        ) {
            renderedHoverPin?.let { rp ->
                val pillMaxW = (screenW - (if (isCompactW) 92.dp else 136.dp)).coerceIn(180.dp, 290.dp)
                Surface(
                    onClick = { inspectedPin = rp },
                    modifier = Modifier.widthIn(max = pillMaxW),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xF2111318),
                    border = BorderStroke(1.dp, Color(0xFF2B303C)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpriteOrBlipIcon(
                            atlasBitmap = atlasBitmap,
                            spriteX = rp.spriteX,
                            spriteY = rp.spriteY,
                            spriteW = rp.spriteW,
                            spriteH = rp.spriteH,
                            iconKey = rp.iconKey,
                            color = rp.color,
                            sizeDp = 18
                        )
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = rp.pin.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF3F5F9),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = rp.pin.categoryLabel,
                                fontSize = 10.sp,
                                color = Color(0xFF8A91A0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Unfold details",
                            tint = Color(0xFF9BA3B4),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Unfoldable Marker Inspector Card (Bottom-Left): unfolds ONLY on explicit icon click / A press, folds cleanly when clicked again!
        var renderedInspectedPin by remember { mutableStateOf<ResolvedPin?>(null) }
        if (inspectedPin != null) renderedInspectedPin = inspectedPin
        AnimatedVisibility(
            visible = inspectedPin != null && !showLeftFilters && !showRightProgress,
            enter = expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(200, easing = DrawerEase)) + fadeIn(tween(150)),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(160, easing = DrawerEase)) + fadeOut(tween(110)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    start = if (isCompactW) 10.dp else 14.dp,
                    end = if (isCompactW) 78.dp else 120.dp,
                    bottom = if (showHints) 54.dp else 14.dp
                )
        ) {
            renderedInspectedPin?.let { rp ->
                val isFound = rp.pin.id.lowercase() in foundSet
                val mediaUrls = rp.pin.mediaUrls
                var photoIndex by remember(rp.pin.id) { mutableIntStateOf(0) }
                val activePhotoUrl = mediaUrls.getOrNull(photoIndex.coerceIn(0, (mediaUrls.size - 1).coerceAtLeast(0)))
                val photoBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = activePhotoUrl) {
                    value = activePhotoUrl?.let { RemotePhotoCache.loadPhoto(it) }
                }

                val detailScrollState = rememberScrollState(0)
                LaunchedEffect(rp.pin.id) { detailScrollState.scrollTo(0) }

                val cardMaxW = (screenW - (if (isCompactW) 92.dp else 136.dp)).coerceIn(220.dp, 324.dp)
                val bodyMaxH = (screenH * 0.40f).coerceIn(132.dp, 264.dp)
                val photoH = if (isCompactH) 92.dp else 128.dp

                Surface(
                    modifier = Modifier.widthIn(min = 220.dp, max = cardMaxW),
                    shape = RoundedCornerShape(11.dp),
                    color = Color(0xF7111318),
                    border = BorderStroke(1.dp, Color(0xFF282C36)),
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Clickable Compact Header — tap header or tap the icon again to fold cleanly away
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { inspectedPin = null },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpriteOrBlipIcon(
                                atlasBitmap = atlasBitmap,
                                spriteX = rp.spriteX,
                                spriteY = rp.spriteY,
                                spriteW = rp.spriteW,
                                spriteH = rp.spriteH,
                                iconKey = rp.iconKey,
                                color = rp.color,
                                sizeDp = 24
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rp.pin.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 18.sp,
                                    color = Color(0xFFF3F5F9),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rp.pin.categoryLabel} · ${rp.pin.region}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF8A91A0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Fold details",
                                tint = Color(0xFF8A91A0),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Compact scrollable body (photo + full description + clean hairline spec table)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = bodyMaxH)
                                .verticalScroll(detailScrollState),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Compact Reference Photo (click to expand full-screen HD)
                            if (mediaUrls.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(photoH)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0A0B0E))
                                        .border(1.dp, Color(0xFF232730), RoundedCornerShape(8.dp))
                                        .clickable {
                                            lightboxUrls = mediaUrls
                                            lightboxIndex = photoIndex
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (photoBitmap != null) {
                                        Image(
                                            bitmap = photoBitmap!!,
                                            contentDescription = rp.pin.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFF8A91A0)
                                        )
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp),
                                        shape = RoundedCornerShape(5.dp),
                                        color = Color.Black.copy(alpha = 0.6f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fullscreen,
                                            contentDescription = "Expand photo",
                                            tint = Color.White,
                                            modifier = Modifier.padding(3.dp).size(13.dp)
                                        )
                                    }

                                    if (mediaUrls.size > 1) {
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.Black.copy(alpha = 0.72f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                            ) {
                                                IconButton(
                                                    onClick = { photoIndex = (photoIndex - 1 + mediaUrls.size) % mediaUrls.size },
                                                    modifier = Modifier.size(20.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                                Text(
                                                    text = "${photoIndex + 1}/${mediaUrls.size}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                                IconButton(
                                                    onClick = { photoIndex = (photoIndex + 1) % mediaUrls.size },
                                                    modifier = Modifier.size(20.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Full Description (untruncated, crisp editorial typography)
                            if (rp.pin.description.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    rp.pin.description.split("\n").forEach { line ->
                                        val trimmed = line.trim()
                                        if (trimmed.isEmpty()) {
                                            Spacer(Modifier.height(2.dp))
                                        } else if (trimmed.endsWith(":") && trimmed.length <= 36 && !trimmed.startsWith("•")) {
                                            Text(
                                                text = trimmed.removeSuffix(":"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFDCE0E8),
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        } else if (line.startsWith("    • ")) {
                                            Text(
                                                text = line.trimStart(),
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp,
                                                color = Color(0xFFB4BAC6),
                                                modifier = Modifier.padding(start = 12.dp)
                                            )
                                        } else if (trimmed.startsWith("• ")) {
                                            Text(
                                                text = trimmed,
                                                fontSize = 12.sp,
                                                lineHeight = 16.5.sp,
                                                color = Color(0xFFC2C7D2),
                                                modifier = Modifier.padding(start = 2.dp)
                                            )
                                        } else {
                                            Text(
                                                text = trimmed,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp,
                                                color = Color(0xFFC8CDD8)
                                            )
                                        }
                                    }
                                }
                            }

                            // Clean, compact hairline spec table (all metadata: Sell Value, Register Cost, Security, Access, Tracker, Vehicle/Location Specs)
                            if (rp.pin.specs.isNotEmpty()) {
                                val orderedSpecs = remember(rp.pin.specs) {
                                    val priority = mapOf(
                                        "sell value" to 0,
                                        "cost to register" to 1,
                                        "take value" to 2,
                                        "price" to 3,
                                        "reward" to 4,
                                        "membership cost" to 5,
                                        "security" to 6,
                                        "access" to 7,
                                        "tracker" to 8
                                    )
                                    rp.pin.specs.sortedBy { priority[it.first.lowercase()] ?: 50 }
                                }

                                HorizontalDivider(thickness = 1.dp, color = Color(0xFF222630))

                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    orderedSpecs.chunked(2).forEach { rowPairs ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            rowPairs.forEach { (rawKey, rawVal) ->
                                                val keyLower = rawKey.lowercase()
                                                val valLower = rawVal.lowercase()
                                                val displayKey = when (keyLower) {
                                                    "cost to register" -> "Register"
                                                    "body condition" -> "Condition"
                                                    "membership cost" -> "Membership"
                                                    else -> rawKey
                                                }
                                                val dotColor: Color? = when {
                                                    keyLower == "security" && ("alarm" in valLower || "high" in valLower || "max" in valLower || "heavy" in valLower) ->
                                                        Color(0xFFF87171)
                                                    keyLower == "security" && "med" in valLower ->
                                                        Color(0xFFFBBF24)
                                                    keyLower == "access" && "locked" in valLower && "unlocked" !in valLower ->
                                                        Color(0xFFF87171)
                                                    keyLower == "tracker" && valLower != "none" ->
                                                        Color(0xFFFBBF24)
                                                    else -> null
                                                }
                                                val valueColor = when {
                                                    keyLower == "sell value" || keyLower == "take value" || keyLower == "reward" ->
                                                        Color(0xFF86EFAC)
                                                    else -> Color(0xFFECEFF4)
                                                }
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = displayKey,
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF7D8494),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(end = 6.dp)
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (dotColor != null) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(dotColor)
                                                            )
                                                        }
                                                        Text(
                                                            text = rawVal,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = valueColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (rowPairs.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Sleek compact Mark as Found button
                        Button(
                            onClick = {
                                pulseHaptic()
                                onUpdateFilter { it.setMarkerFound(rp.pin.id, !isFound) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFound) MapPointColors.SuccessGreen.copy(alpha = 0.16f) else Color(0xFF1C2029),
                                contentColor = if (isFound) MapPointColors.SuccessGreen else Color(0xFFECEFF4)
                            ),
                            border = BorderStroke(1.dp, if (isFound) MapPointColors.SuccessGreen.copy(alpha = 0.5f) else Color(0xFF2D323E))
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isFound) "Found" else "Mark as Found",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen HD Reference Photo Lightbox Overlay
        AnimatedVisibility(
            visible = lightboxUrls.isNotEmpty(),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120))
        ) {
            val activeUrl = lightboxUrls.getOrNull(lightboxIndex.coerceIn(0, (lightboxUrls.size - 1).coerceAtLeast(0)))
            val fullBmp by produceState<ImageBitmap?>(initialValue = null, key1 = activeUrl) {
                value = activeUrl?.let { RemotePhotoCache.loadPhoto(it) }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE606070A))
                    .clickable { lightboxUrls = emptyList() }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (fullBmp != null) {
                    Image(
                        bitmap = fullBmp!!,
                        contentDescription = "Reference photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    CircularProgressIndicator(color = game.accentColor)
                }

                IconButton(
                    onClick = { lightboxUrls = emptyList() },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }

                if (lightboxUrls.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(onClick = { lightboxIndex = (lightboxIndex - 1 + lightboxUrls.size) % lightboxUrls.size }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = Color.White)
                        }
                        Text(
                            text = "${lightboxIndex + 1} / ${lightboxUrls.size}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { lightboxIndex = (lightboxIndex + 1) % lightboxUrls.size }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Handheld Quick Command Bar (toggled by SELECT button — gives 100% gamepad access to Day/Night, Cheats, Planets, Hide Found, Clean Map & Settings!)
        AnimatedVisibility(
            visible = showQuickMenu && !showLeftFilters && !showRightProgress,
            enter = fadeIn(tween(140)) + slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(170, easing = DrawerEase)),
            exit = fadeOut(tween(110)) + slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(130)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp, start = 10.dp, end = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFA111318),
                border = BorderStroke(1.dp, Color(0xFF2F3544)),
                shadowElevation = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickActions.forEachIndexed { idx, action ->
                        val isFocused = idx == quickMenuCursorIndex
                        Surface(
                            onClick = {
                                quickMenuCursorIndex = idx
                                action.onRun()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                isFocused -> Color(0xFFF3F5F9)
                                action.active -> MapPointColors.SuccessGreen.copy(alpha = 0.16f)
                                else -> Color(0xFF1B1F29)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isFocused -> Color.White
                                    action.active -> MapPointColors.SuccessGreen.copy(alpha = 0.5f)
                                    else -> Color(0xFF2B303D)
                                }
                            )
                        ) {
                            Text(
                                text = action.label,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = 11.5.sp,
                                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                                color = when {
                                    isFocused -> Color(0xFF0A0B0E)
                                    action.active -> MapPointColors.SuccessGreen
                                    else -> Color(0xFFECEFF4)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Controller Hint Bar
        AnimatedVisibility(
            visible = showHints && !cleanHudMode && !showQuickMenu && !showLeftFilters && !showRightProgress,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp, start = 10.dp, end = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactW) 9.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("LS", "Pan")
                    ControllerHintPill("RT/LT", "Zoom")
                    ControllerHintPill(
                        "A",
                        when {
                            inspectedPin != null -> "Found"
                            snappedPin != null -> "Details"
                            else -> "Select"
                        },
                        MapPointColors.AmberAccent
                    )
                    ControllerHintPill("X", "Filters", MapPointColors.AmberAccent)
                    ControllerHintPill("SEL", "Menu")
                    ControllerHintPill("B", if (inspectedPin != null) "Hide" else "Hub")
                }
            }
        }

        // Subtle backdrop click-catcher ONLY for Right Progress panel (NEVER wash/dim the map when Left Filters are open!)
        AnimatedVisibility(
            visible = showRightProgress,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(130))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x38000000))
                    .clickable { showRightProgress = false }
            )
        }

        // Native Pull-Out Filter Sidebar (solid opaque surface -> ZERO black shadow outline artifacts, ZERO grey screen wash!)
        val isPlumTheme = game.sidebarTint != null
        val sidebarBg = if (isPlumTheme) Color(0xFF7D4B7A) else MapPointColors.SurfaceDark
        val sidebarGradient = if (isPlumTheme) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF955D8D),
                    Color(0xFF855381),
                    Color(0xFF78487A),
                    Color(0xFF6A3E6C)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    MapPointColors.SurfaceDark,
                    MapPointColors.Obsidian
                )
            )
        }
        val pillBg = if (isPlumTheme) Color.White.copy(alpha = 0.16f) else MapPointColors.SurfaceElevated
        val groupLabelColor = if (isPlumTheme) Color(0xFFFFD4A8) else MapPointColors.AmberAccent

        AnimatedVisibility(
            visible = showLeftFilters,
            enter = slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(240, easing = DrawerEase)) + fadeIn(tween(160)),
            exit = slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(190, easing = DrawerEase)) + fadeOut(tween(130)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxHeight()) {
                val drawerWidth = (maxWidth * 0.85f).coerceAtMost(416.dp)
                val tabWidth = 26.dp
                // Single unified Box so the '<' collapse tab is physically welded flush onto the drawer's straight right edge!
                Box(
                    modifier = Modifier
                        .width(drawerWidth + tabWidth - 2.dp)
                        .fillMaxHeight()
                ) {
                    // Attached '<' collapse tab drawn cleanly behind/flush with the drawer edge (no gap, no dark seam!)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 36.dp)
                            .size(width = tabWidth, height = 44.dp)
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(if (isPlumTheme) Color(0xFF8F5888) else MapPointColors.SurfaceDark)
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                            )
                            .clickable { showLeftFilters = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Collapse Filters",
                            tint = Color(0xFFFFFAFA),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(drawerWidth),
                        shape = RoundedCornerShape(24.dp),
                        color = sidebarBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 0.dp
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(sidebarGradient)
                    ) {
                        // Genuine MapGenie GTA VI Palm-Tree Silhouette anchored at bottom!
                        if (game.sidebarBgRes != null) {
                            Image(
                                painter = rememberAppPainter(game.sidebarBgRes),
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                alpha = 0.36f,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                            )
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Centered Vice Header (adapts cleanly for compact 4:3 heights!)
                            Column(
                                modifier = Modifier.padding(
                                    start = if (isCompactW) 14.dp else 18.dp,
                                    end = if (isCompactW) 14.dp else 18.dp,
                                    top = if (isCompactH) 10.dp else 14.dp,
                                    bottom = if (isCompactH) 6.dp else 10.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactH) 6.dp else 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = rememberAppPainter(game.sidebarLogoRes ?: game.logoRes),
                                    contentDescription = game.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.height(
                                        when {
                                            isCompactH && game.sidebarLogoRes != null -> 34.dp
                                            isCompactH -> 24.dp
                                            game.sidebarLogoRes != null -> 54.dp
                                            else -> 32.dp
                                        }
                                    )
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = game.title.uppercase(),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.4.sp,
                                        color = Color(0xFFFFFAFA),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "INTERACTIVE MAP · ${activeRegionDisplayName.uppercase()}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp,
                                        color = Color(0xFFFFFAFA).copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Compact Planet / Map Switcher strip inside the sidebar too!
                                if (game.subRegions.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        game.subRegions.forEach { region ->
                                            val isCurrent = region.id == activeSubRegion?.id
                                            Surface(
                                                onClick = {
                                                    inspectedPin = null
                                                    panOffset = Offset.Zero
                                                    zoom = 1.25f
                                                    onUpdateFilter { it.copy(activeSubRegionId = region.id) }
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (isCurrent) game.accentColor else pillBg
                                            ) {
                                                Text(
                                                    text = region.name,
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isCurrent) MapPointColors.Obsidian else Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                // MapGenie full-pill Show All | Hide All buttons
                                val allShown = !filterState.isHideAllBase && filterState.disabledItems.isEmpty()
                                val allHidden = filterState.isHideAllBase && filterState.enabledItems.isEmpty()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { onUpdateFilter { it.showAll() } },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (allShown) Color.White.copy(alpha = 0.28f) else pillBg
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Show All",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFFAFA)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onUpdateFilter { it.hideAll() } },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (allHidden) Color.White.copy(alpha = 0.28f) else pillBg
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Hide All",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFFAFA)
                                            )
                                        }
                                    }
                                }

                                // Sleek compact 36dp pill Search bar (maximizes category scroll space on 4:3 handhelds!)
                                var localSearch by remember(filterState.searchQuery) { mutableStateOf(filterState.searchQuery) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.Black.copy(alpha = 0.16f))
                                        .border(1.dp, Color(0xFFFFFAFA).copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                        if (localSearch.isEmpty()) {
                                            Text(
                                                text = "Search categories…",
                                                color = Color(0xFFFFFAFA).copy(alpha = 0.62f),
                                                fontSize = 12.5.sp
                                            )
                                        }
                                        BasicTextField(
                                            value = localSearch,
                                            onValueChange = { v ->
                                                localSearch = v
                                                onUpdateFilter { it.copy(searchQuery = v) }
                                            },
                                            singleLine = true,
                                            textStyle = TextStyle(color = Color(0xFFFFFAFA), fontSize = 12.5.sp),
                                            cursorBrush = SolidColor(Color(0xFFFFFAFA)),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (localSearch.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = Color(0xFFFFFAFA).copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable {
                                                    localSearch = ""
                                                    onUpdateFilter { it.copy(searchQuery = "") }
                                                }
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = Color(0xFFFFFAFA).copy(alpha = 0.80f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Compact Found + Hide Found strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Found: $foundCount / ${allResolvedPins.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFFFFAFA).copy(alpha = 0.85f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clickable { onUpdateFilter { it.copy(hideFound = !it.hideFound) } }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (filterState.hideFound) MapPointColors.SuccessGreen else Color(0xFFFFFAFA).copy(alpha = 0.75f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Hide Found",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (filterState.hideFound) MapPointColors.SuccessGreen else Color(0xFFFFFAFA).copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }

                            // TRUE 2-COLUMN MAPGENIE CATEGORY GRID (Section -> Peach Group Header -> 2-Col Icon+Title+Count!)
                            LazyColumn(
                                state = filterListState,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp)
                            ) {
                                itemsIndexed(filterRows, key = { _, e -> e.stableKey }) { index, entry ->
                                    val isRowCursor = isControllerActive && index == filterCursorIndex
                                    when (entry) {
                                        is FilterRowEntry.SectionTitle -> {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        collapsedSections = if (entry.title in collapsedSections) {
                                                            collapsedSections - entry.title
                                                        } else {
                                                            collapsedSections + entry.title
                                                        }
                                                    }
                                                    .padding(top = 14.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = if (entry.isCollapsed) "+" else "—",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFFFFAFA).copy(alpha = 0.85f)
                                                )
                                                Text(
                                                    text = entry.title,
                                                    fontSize = 19.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = (-0.3).sp,
                                                    color = Color(0xFFFFFAFA)
                                                )
                                            }
                                        }

                                        is FilterRowEntry.GroupHeader -> {
                                            val isActive = entry.visibleCount > 0
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isRowCursor) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                                                    .clickable {
                                                        filterCursorIndex = index
                                                        onUpdateFilter { it.toggleGroup(entry.itemLabels) }
                                                    }
                                                    .padding(top = 10.dp, bottom = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = entry.groupName.uppercase(),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.6.sp,
                                                    color = if (isActive) groupLabelColor else groupLabelColor.copy(alpha = 0.42f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        is FilterRowEntry.CategoryPair -> {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 1.5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                MapGenieCategoryCell(
                                                    cell = entry.left,
                                                    atlasBitmap = atlasBitmap,
                                                    isVisible = filterState.isItemVisible(entry.left.preset.label),
                                                    isFocused = isRowCursor && filterCursorCol == 0,
                                                    modifier = Modifier.weight(1f),
                                                    onToggle = {
                                                        filterCursorIndex = index
                                                        filterCursorCol = 0
                                                        onUpdateFilter { it.toggleItem(entry.left.preset.label) }
                                                    },
                                                    onSolo = {
                                                        filterCursorIndex = index
                                                        filterCursorCol = 0
                                                        onUpdateFilter { it.soloItem(entry.left.preset.label) }
                                                    }
                                                )
                                                if (entry.right != null) {
                                                    MapGenieCategoryCell(
                                                        cell = entry.right,
                                                        atlasBitmap = atlasBitmap,
                                                        isVisible = filterState.isItemVisible(entry.right.preset.label),
                                                        isFocused = isRowCursor && filterCursorCol == 1,
                                                        modifier = Modifier.weight(1f),
                                                        onToggle = {
                                                            filterCursorIndex = index
                                                            filterCursorCol = 1
                                                            onUpdateFilter { it.toggleItem(entry.right.preset.label) }
                                                        },
                                                        onSolo = {
                                                            filterCursorIndex = index
                                                            filterCursorCol = 1
                                                            onUpdateFilter { it.soloItem(entry.right.preset.label) }
                                                        }
                                                    )
                                                } else {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (isControllerActive) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.22f))
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ControllerHintPill("A", "Toggle", Color.White)
                                    ControllerHintPill("Y", "Only")
                                    ControllerHintPill("LB", "All")
                                    ControllerHintPill("RB", "None")
                                    ControllerHintPill("SEL", "Found")
                                }
                            }
                        }
                    }
                    }
                }
            }
        }

        // Right Pull-Out Progress & Locations Panel (full controller support, All/Unfound/Found tabs + inline search!)
        AnimatedVisibility(
            visible = showRightProgress,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(240, easing = DrawerEase)) + fadeIn(tween(160)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(190, easing = DrawerEase)) + fadeOut(tween(130)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .width((screenW * 0.85f).coerceAtMost(380.dp)),
                color = sidebarBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = if (isCompactH) 10.dp else 14.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Progress & Locations",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "$foundCount / ${allResolvedPins.size} found · ${progressPins.size} shown",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            }
                            IconButton(onClick = { showRightProgress = false }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            color = MapPointColors.SuccessGreen,
                            trackColor = Color.Black.copy(alpha = 0.3f)
                        )

                        // All | Unfound | Found segmented tabs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProgressTab.entries.forEach { tab ->
                                val selected = progressTab == tab
                                Surface(
                                    onClick = {
                                        progressTab = tab
                                        progressCursorIndex = 0
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) Color.White else Color.Black.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.14f))
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color(0xFF0A0B0E) else Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }

                        // Compact 34dp inline search input
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.22f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(15.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (progressSearch.isEmpty()) {
                                    Text("Filter locations…", fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f))
                                }
                                BasicTextField(
                                    value = progressSearch,
                                    onValueChange = {
                                        progressSearch = it
                                        progressCursorIndex = 0
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                    cursorBrush = SolidColor(Color.White),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (progressSearch.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { progressSearch = "" }
                                )
                            }
                        }
                    }

                    LazyColumn(
                        state = progressListState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(progressPins, key = { _, rp -> rp.pin.id }) { idx, rp ->
                            val isFound = rp.pin.id.lowercase() in foundSet
                            val isFocused = isControllerActive && idx == progressCursorIndex
                            Surface(
                                onClick = {
                                    progressCursorIndex = idx
                                    jumpToPin(rp)
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isFocused) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.22f),
                                border = BorderStroke(
                                    width = if (isFocused) 1.5.dp else 1.dp,
                                    color = if (isFocused) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SpriteOrBlipIcon(
                                        atlasBitmap = atlasBitmap,
                                        spriteX = rp.spriteX,
                                        spriteY = rp.spriteY,
                                        spriteW = rp.spriteW,
                                        spriteH = rp.spriteH,
                                        iconKey = rp.iconKey,
                                        color = rp.color,
                                        sizeDp = 22,
                                        alpha = if (isFound) 0.45f else 1f
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rp.pin.title,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isFound) Color.White.copy(alpha = 0.5f) else Color.White,
                                            textDecoration = if (isFound) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${rp.pin.categoryLabel} · ${rp.pin.region}",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.6f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            pulseHaptic()
                                            onUpdateFilter { it.setMarkerFound(rp.pin.id, !isFound) }
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = if (isFound) "Unmark Found" else "Mark Found",
                                            tint = if (isFound) MapPointColors.SuccessGreen else Color.White.copy(alpha = 0.25f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isControllerActive) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.22f))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ControllerHintPill("A", "Jump", Color.White)
                            ControllerHintPill("Y", "Found")
                            ControllerHintPill("LB/RB", "Tab")
                            ControllerHintPill("B", "Close")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MapGenieCategoryCell(
    cell: CategoryCell,
    atlasBitmap: ImageBitmap?,
    isVisible: Boolean,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
    onSolo: () -> Unit
) {
    val preset = cell.preset
    val alpha = if (isVisible) 1f else 0.45f
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (isFocused) Color.White.copy(alpha = 0.20f) else Color.Transparent)
            .combinedClickable(
                onClick = onToggle,
                onLongClick = onSolo
            )
            .padding(horizontal = 2.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        SpriteOrBlipIcon(
            atlasBitmap = atlasBitmap,
            spriteX = preset.spriteX,
            spriteY = preset.spriteY,
            spriteW = preset.spriteW,
            spriteH = preset.spriteH,
            iconKey = preset.iconKey,
            color = preset.color,
            sizeDp = 17,
            alpha = alpha
        )
        Text(
            text = preset.label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.25.sp,
            color = Color(0xFFFFFAFA).copy(alpha = alpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (cell.totalPins > 0) {
            Text(
                text = if (cell.foundPins > 0) "${cell.foundPins}/${cell.totalPins}" else "${cell.totalPins}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFFFFAFA).copy(alpha = if (isVisible) 0.92f else 0.45f)
            )
        }
    }
}

@Composable
private fun SpriteOrBlipIcon(
    atlasBitmap: ImageBitmap?,
    spriteX: Int,
    spriteY: Int,
    spriteW: Int,
    spriteH: Int,
    iconKey: String,
    color: Color,
    sizeDp: Int,
    alpha: Float = 1f
) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        if (atlasBitmap != null && spriteX >= 0 && spriteY >= 0 && spriteW > 0 && spriteH > 0) {
            val scale = minOf(size.width / spriteW.toFloat(), size.height / spriteH.toFloat())
            val dstW = (spriteW * scale).roundToInt().coerceAtLeast(1)
            val dstH = (spriteH * scale).roundToInt().coerceAtLeast(1)
            val offX = ((size.width - dstW) / 2f).roundToInt()
            val offY = ((size.height - dstH) / 2f).roundToInt()
            drawImage(
                image = atlasBitmap,
                srcOffset = IntOffset(spriteX, spriteY),
                srcSize = IntSize(spriteW, spriteH),
                dstOffset = IntOffset(offX, offY),
                dstSize = IntSize(dstW, dstH),
                alpha = alpha,
                filterQuality = FilterQuality.High
            )
        } else {
            with(GameBlipRenderer) {
                drawMapBlip(
                    iconKey = iconKey,
                    tint = color,
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension / 2.2f,
                    isFound = alpha < 0.8f,
                    isSelected = false
                )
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
