package com.cordless.mappoint.ui.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.AspectRatioMode
import com.cordless.mappoint.data.model.MarkerSizeMode
import com.cordless.mappoint.data.model.OrientationMode
import com.cordless.mappoint.data.model.UiScaleMode
import com.cordless.mappoint.platform.DesktopWindowControlButtons
import com.cordless.mappoint.platform.LocalDesktopWindowChrome
import com.cordless.mappoint.platform.isDesktopPlatform
import com.cordless.mappoint.ui.controller.ControllerHintPill
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.map.CacheStorageManager
import com.cordless.mappoint.ui.theme.MapPointColors
import kotlinx.coroutines.launch

private val CanvasBg = Color(0xFF0A0B0E)
private val PanelBg = Color(0xFF12141A)
private val RowFocusBg = Color(0xFF1A1E28)
private val ChipBg = Color(0xFF181B23)
private val ChipActiveBg = Color(0xFFF3F5F9)
private val Hairline = Color(0xFF1E222D)
private val SubtleBorder = Color(0xFF2B303D)

private val SensitivitySteps = listOf(0.6f, 0.8f, 1.0f, 1.3f, 1.6f)
private fun formatSensitivity(v: Float): String = when {
    v <= 0.65f -> "0.6×"
    v <= 0.85f -> "0.8×"
    v <= 1.1f -> "1.0×"
    v <= 1.4f -> "1.3×"
    else -> "1.6×"
}

private val DeadzoneSteps = listOf(0.10f, 0.16f, 0.20f, 0.25f)
private fun formatDeadzone(v: Float): String = "${(v * 100f).toInt()}%"

private enum class SettingRowId {
    ASPECT_RATIO,
    UI_SCALE,
    ORIENTATION,
    IMMERSIVE_FULLSCREEN,
    KEEP_SCREEN_ON,
    MARKER_SIZE,
    REGION_LABELS,
    REMEMBER_CAMERA,
    PAN_SENSITIVITY,
    ZOOM_SENSITIVITY,
    STICK_DEADZONE,
    INVERT_RS_ZOOM,
    HAPTICS,
    CONTROLLER_HINTS,
    CLEAR_CACHE,
    AUTO_UPDATES,
    CHECK_UPDATES,
    RESET_DEFAULTS
}

private sealed interface SettingsItem {
    val key: String
    data class Section(val title: String) : SettingsItem {
        override val key: String = "sec_$title"
    }
    data class RowItem(val id: SettingRowId, val isLastInSection: Boolean = false) : SettingsItem {
        override val key: String = "row_${id.name}"
    }
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    currentVersion: String,
    isControllerActive: Boolean,
    isInputActive: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenUpdater: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isDesktop = remember { isDesktopPlatform() }
    val listState = rememberLazyListState()

    var cacheSizeLabel by remember { mutableStateOf("Calculating…") }
    var clearingCache by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val bytes = CacheStorageManager.computeCacheSizeBytes()
        cacheSizeLabel = CacheStorageManager.formatBytes(bytes)
    }

    val items = remember(isDesktop) {
        buildList {
            add(SettingsItem.Section("Display"))
            add(SettingsItem.RowItem(SettingRowId.ASPECT_RATIO))
            add(SettingsItem.RowItem(SettingRowId.UI_SCALE, isLastInSection = isDesktop))
            if (!isDesktop) {
                add(SettingsItem.RowItem(SettingRowId.ORIENTATION))
                add(SettingsItem.RowItem(SettingRowId.IMMERSIVE_FULLSCREEN))
                add(SettingsItem.RowItem(SettingRowId.KEEP_SCREEN_ON, isLastInSection = true))
            }

            add(SettingsItem.Section("Map"))
            add(SettingsItem.RowItem(SettingRowId.MARKER_SIZE))
            add(SettingsItem.RowItem(SettingRowId.REGION_LABELS))
            add(SettingsItem.RowItem(SettingRowId.REMEMBER_CAMERA, isLastInSection = true))

            add(SettingsItem.Section("Controls"))
            add(SettingsItem.RowItem(SettingRowId.PAN_SENSITIVITY))
            add(SettingsItem.RowItem(SettingRowId.ZOOM_SENSITIVITY))
            add(SettingsItem.RowItem(SettingRowId.STICK_DEADZONE))
            add(SettingsItem.RowItem(SettingRowId.INVERT_RS_ZOOM))
            if (!isDesktop) {
                add(SettingsItem.RowItem(SettingRowId.HAPTICS))
            }
            add(SettingsItem.RowItem(SettingRowId.CONTROLLER_HINTS, isLastInSection = true))

            add(SettingsItem.Section("Storage & Updates"))
            add(SettingsItem.RowItem(SettingRowId.CLEAR_CACHE))
            add(SettingsItem.RowItem(SettingRowId.AUTO_UPDATES))
            add(SettingsItem.RowItem(SettingRowId.CHECK_UPDATES))
            add(SettingsItem.RowItem(SettingRowId.RESET_DEFAULTS, isLastInSection = true))
        }
    }

    var focusedIndex by remember { mutableIntStateOf(1) } // First actual row

    fun triggerClearCache() {
        if (clearingCache) return
        clearingCache = true
        scope.launch {
            CacheStorageManager.clearAllCaches()
            val remaining = CacheStorageManager.computeCacheSizeBytes()
            cacheSizeLabel = CacheStorageManager.formatBytes(remaining)
            clearingCache = false
        }
    }

    fun adjustSetting(id: SettingRowId, delta: Int) {
        when (id) {
            SettingRowId.ASPECT_RATIO -> {
                val all = AspectRatioMode.entries
                val next = all[(all.indexOf(settings.aspectRatio) + delta + all.size) % all.size]
                onUpdateSettings { it.copy(aspectRatio = next) }
            }
            SettingRowId.UI_SCALE -> {
                val all = UiScaleMode.entries
                val next = all[(all.indexOf(settings.uiScale) + delta + all.size) % all.size]
                onUpdateSettings { it.copy(uiScale = next) }
            }
            SettingRowId.ORIENTATION -> {
                val all = OrientationMode.entries
                val next = all[(all.indexOf(settings.orientation) + delta + all.size) % all.size]
                onUpdateSettings { it.copy(orientation = next) }
            }
            SettingRowId.IMMERSIVE_FULLSCREEN -> {
                onUpdateSettings { it.copy(immersiveFullscreen = !it.immersiveFullscreen) }
            }
            SettingRowId.KEEP_SCREEN_ON -> {
                onUpdateSettings { it.copy(keepScreenOn = !it.keepScreenOn) }
            }
            SettingRowId.MARKER_SIZE -> {
                val all = MarkerSizeMode.entries
                val next = all[(all.indexOf(settings.markerSize) + delta + all.size) % all.size]
                onUpdateSettings { it.copy(markerSize = next) }
            }
            SettingRowId.REGION_LABELS -> {
                onUpdateSettings { it.copy(showRegionLabels = !it.showRegionLabels) }
            }
            SettingRowId.REMEMBER_CAMERA -> {
                onUpdateSettings { it.copy(rememberMapCamera = !it.rememberMapCamera) }
            }
            SettingRowId.PAN_SENSITIVITY -> {
                val curIdx = SensitivitySteps.indexOfFirst { kotlin.math.abs(it - settings.panSensitivity) < 0.08f }
                    .let { if (it < 0) 2 else it }
                val next = SensitivitySteps[(curIdx + delta + SensitivitySteps.size) % SensitivitySteps.size]
                onUpdateSettings { it.copy(panSensitivity = next) }
            }
            SettingRowId.ZOOM_SENSITIVITY -> {
                val curIdx = SensitivitySteps.indexOfFirst { kotlin.math.abs(it - settings.zoomSensitivity) < 0.08f }
                    .let { if (it < 0) 2 else it }
                val next = SensitivitySteps[(curIdx + delta + SensitivitySteps.size) % SensitivitySteps.size]
                onUpdateSettings { it.copy(zoomSensitivity = next) }
            }
            SettingRowId.STICK_DEADZONE -> {
                val curIdx = DeadzoneSteps.indexOfFirst { kotlin.math.abs(it - settings.stickDeadzone) < 0.03f }
                    .let { if (it < 0) 1 else it }
                val next = DeadzoneSteps[(curIdx + delta + DeadzoneSteps.size) % DeadzoneSteps.size]
                onUpdateSettings { it.copy(stickDeadzone = next) }
            }
            SettingRowId.INVERT_RS_ZOOM -> {
                onUpdateSettings { it.copy(invertRightStickZoom = !it.invertRightStickZoom) }
            }
            SettingRowId.HAPTICS -> {
                onUpdateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
            }
            SettingRowId.CONTROLLER_HINTS -> {
                onUpdateSettings { it.copy(showControllerHints = !it.showControllerHints) }
            }
            SettingRowId.CLEAR_CACHE -> triggerClearCache()
            SettingRowId.AUTO_UPDATES -> {
                onUpdateSettings { it.copy(autoCheckUpdates = !it.autoCheckUpdates) }
            }
            SettingRowId.CHECK_UPDATES -> onOpenUpdater()
            SettingRowId.RESET_DEFAULTS -> onUpdateSettings { AppSettings() }
        }
    }

    LaunchedEffect(focusedIndex, isControllerActive) {
        if (isControllerActive && focusedIndex in items.indices) {
            listState.animateScrollToItem((focusedIndex - 1).coerceAtLeast(0))
        }
    }

    val latestSettings by rememberUpdatedState(settings)
    val latestItems by rememberUpdatedState(items)
    val latestFocused by rememberUpdatedState(focusedIndex)

    LaunchedEffect(isInputActive) {
        if (!isInputActive) return@LaunchedEffect
        GamepadInputBus.buttons.collect { btn ->
            val list = latestItems
            fun stepFocus(delta: Int) {
                if (list.isEmpty()) return
                var next = (latestFocused + delta + list.size) % list.size
                var guard = 0
                while (list[next] is SettingsItem.Section && guard < list.size) {
                    next = (next + delta + list.size) % list.size
                    guard++
                }
                focusedIndex = next
            }
            when (btn) {
                GamepadButton.B -> onBack()
                GamepadButton.DOWN -> stepFocus(1)
                GamepadButton.UP -> stepFocus(-1)
                GamepadButton.RIGHT -> {
                    val row = list.getOrNull(latestFocused) as? SettingsItem.RowItem
                    if (row != null) adjustSetting(row.id, +1)
                }
                GamepadButton.LEFT -> {
                    val row = list.getOrNull(latestFocused) as? SettingsItem.RowItem
                    if (row != null) adjustSetting(row.id, -1)
                }
                GamepadButton.A -> {
                    val row = list.getOrNull(latestFocused) as? SettingsItem.RowItem
                    if (row != null) adjustSetting(row.id, +1)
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
        val isWide = maxWidth >= 560.dp
        val horizPad = if (maxWidth < 520.dp) 12.dp else 20.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Single Unified Top Bar
            val desktopChrome = LocalDesktopWindowChrome.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MapPointColors.InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    val titleContent: @Composable () -> Unit = {
                        Column {
                            Text(
                                text = "Settings",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MapPointColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${settings.aspectRatio.label} · ${settings.uiScale.label} UI · v$currentVersion",
                                fontSize = 11.5.sp,
                                color = MapPointColors.InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (desktopChrome != null) {
                        desktopChrome.dragArea(Modifier.weight(1f)) { titleContent() }
                    } else {
                        Box(modifier = Modifier.weight(1f)) { titleContent() }
                    }

                    if (desktopChrome != null) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(SubtleBorder)
                        )
                        DesktopWindowControlButtons(chrome = desktopChrome)
                    }
                }
                HorizontalDivider(color = Hairline)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = horizPad,
                    end = horizPad,
                    top = 12.dp,
                    bottom = if (isControllerActive && settings.showControllerHints) 68.dp else 28.dp
                )
            ) {
                itemsIndexed(items, key = { _, item -> item.key }) { index, item ->
                    when (item) {
                        is SettingsItem.Section -> {
                            Text(
                                text = item.title.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = MapPointColors.InkMuted,
                                modifier = Modifier.padding(top = 14.dp, bottom = 7.dp, start = 2.dp)
                            )
                        }

                        is SettingsItem.RowItem -> {
                            val isFocused = isControllerActive && index == focusedIndex
                            val isFirstInSection = index > 0 && items[index - 1] is SettingsItem.Section
                            val rowShape = when {
                                isFirstInSection && item.isLastInSection -> RoundedCornerShape(10.dp)
                                isFirstInSection -> RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
                                item.isLastInSection -> RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)
                                else -> RoundedCornerShape(0.dp)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(if (isFocused) RowFocusBg else PanelBg)
                                    .border(
                                        width = if (isFocused) 1.dp else 0.dp,
                                        color = if (isFocused) Color.White.copy(alpha = 0.28f) else Color.Transparent,
                                        shape = rowShape
                                    )
                            ) {
                                when (item.id) {
                                    SettingRowId.ASPECT_RATIO -> {
                                        SegmentedSettingRow(
                                            title = "Aspect Ratio",
                                            subtitle = "${settings.aspectRatio.subtitle} (supports 4:3, 3:2, 16:10, 16:9)",
                                            options = AspectRatioMode.entries.map { it to it.label },
                                            selected = settings.aspectRatio,
                                            isWide = isWide,
                                            onSelect = { mode ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(aspectRatio = mode) }
                                            }
                                        )
                                    }

                                    SettingRowId.UI_SCALE -> {
                                        SegmentedSettingRow(
                                            title = "UI Scale",
                                            subtitle = "Adjust text, HUD, and drawer density for your screen size",
                                            options = UiScaleMode.entries.map { it to it.label },
                                            selected = settings.uiScale,
                                            isWide = isWide,
                                            onSelect = { mode ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(uiScale = mode) }
                                            }
                                        )
                                    }

                                    SettingRowId.ORIENTATION -> {
                                        SegmentedSettingRow(
                                            title = "Screen Orientation",
                                            subtitle = "Lock handheld landscape or follow device rotation",
                                            options = OrientationMode.entries.map { it to it.label },
                                            selected = settings.orientation,
                                            isWide = isWide,
                                            onSelect = { mode ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(orientation = mode) }
                                            }
                                        )
                                    }

                                    SettingRowId.IMMERSIVE_FULLSCREEN -> {
                                        ToggleSettingRow(
                                            title = "Immersive Fullscreen",
                                            subtitle = "Hide Android status & navigation bars for edge-to-edge 4:3 & widescreen play",
                                            checked = settings.immersiveFullscreen,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(immersiveFullscreen = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.KEEP_SCREEN_ON -> {
                                        ToggleSettingRow(
                                            title = "Keep Screen Awake",
                                            subtitle = "Prevent your handheld or companion bottom screen from dimming while playing",
                                            checked = settings.keepScreenOn,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(keepScreenOn = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.MARKER_SIZE -> {
                                        SegmentedSettingRow(
                                            title = "Marker Icon Size",
                                            subtitle = "Scale map pins and icons for comfort on 4:3 or widescreen",
                                            options = MarkerSizeMode.entries.map { it to it.label },
                                            selected = settings.markerSize,
                                            isWide = isWide,
                                            onSelect = { mode ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(markerSize = mode) }
                                            }
                                        )
                                    }

                                    SettingRowId.REGION_LABELS -> {
                                        ToggleSettingRow(
                                            title = "Region & City Labels",
                                            subtitle = "Show zoom-aware region, city, and neighborhood names on maps",
                                            checked = settings.showRegionLabels,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(showRegionLabels = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.REMEMBER_CAMERA -> {
                                        ToggleSettingRow(
                                            title = "Remember Map Position",
                                            subtitle = "Restore your exact zoom level and neighborhood when returning to a map",
                                            checked = settings.rememberMapCamera,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(rememberMapCamera = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.PAN_SENSITIVITY -> {
                                        SegmentedSettingRow(
                                            title = "Pan Speed",
                                            subtitle = "Controller analog stick and D-pad map panning speed",
                                            options = SensitivitySteps.map { it to formatSensitivity(it) },
                                            selected = SensitivitySteps.minByOrNull { kotlin.math.abs(it - settings.panSensitivity) } ?: 1.0f,
                                            isWide = isWide,
                                            onSelect = { v ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(panSensitivity = v) }
                                            }
                                        )
                                    }

                                    SettingRowId.ZOOM_SENSITIVITY -> {
                                        SegmentedSettingRow(
                                            title = "Zoom Speed",
                                            subtitle = "Trigger, right-stick, and scroll-wheel zoom responsiveness",
                                            options = SensitivitySteps.map { it to formatSensitivity(it) },
                                            selected = SensitivitySteps.minByOrNull { kotlin.math.abs(it - settings.zoomSensitivity) } ?: 1.0f,
                                            isWide = isWide,
                                            onSelect = { v ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(zoomSensitivity = v) }
                                            }
                                        )
                                    }

                                    SettingRowId.STICK_DEADZONE -> {
                                        SegmentedSettingRow(
                                            title = "Stick Deadzone",
                                            subtitle = "Eliminate thumbstick drift on handheld controllers",
                                            options = DeadzoneSteps.map { it to formatDeadzone(it) },
                                            selected = DeadzoneSteps.minByOrNull { kotlin.math.abs(it - settings.stickDeadzone) } ?: 0.16f,
                                            isWide = isWide,
                                            onSelect = { v ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(stickDeadzone = v) }
                                            }
                                        )
                                    }

                                    SettingRowId.INVERT_RS_ZOOM -> {
                                        ToggleSettingRow(
                                            title = "Invert Right-Stick Zoom",
                                            subtitle = "Push right stick down to zoom in instead of up",
                                            checked = settings.invertRightStickZoom,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(invertRightStickZoom = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.HAPTICS -> {
                                        ToggleSettingRow(
                                            title = "Haptic Feedback",
                                            subtitle = "Subtle tactile click when marking Found, toggling filters, or unfolding cards",
                                            checked = settings.hapticsEnabled,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(hapticsEnabled = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.CONTROLLER_HINTS -> {
                                        ToggleSettingRow(
                                            title = "Controller Hint Bar",
                                            subtitle = "Display bottom gamepad button prompts on Hub, Map, and Cheats",
                                            checked = settings.showControllerHints,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(showControllerHints = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.CLEAR_CACHE -> {
                                        ActionSettingRow(
                                            title = "Cached Tiles & Photos",
                                            subtitle = "Currently using $cacheSizeLabel on disk",
                                            actionLabel = if (clearingCache) "Clearing…" else "Clear",
                                            icon = Icons.Rounded.DeleteOutline,
                                            onClick = {
                                                focusedIndex = index
                                                triggerClearCache()
                                            }
                                        )
                                    }

                                    SettingRowId.AUTO_UPDATES -> {
                                        ToggleSettingRow(
                                            title = "Auto-Check Updates",
                                            subtitle = "Quietly check GitHub Releases when launching Map Point",
                                            checked = settings.autoCheckUpdates,
                                            onToggle = { checked ->
                                                focusedIndex = index
                                                onUpdateSettings { it.copy(autoCheckUpdates = checked) }
                                            }
                                        )
                                    }

                                    SettingRowId.CHECK_UPDATES -> {
                                        ActionSettingRow(
                                            title = "App Version",
                                            subtitle = "Installed: v$currentVersion",
                                            actionLabel = "Check Updates",
                                            icon = Icons.Rounded.SystemUpdate,
                                            onClick = {
                                                focusedIndex = index
                                                onOpenUpdater()
                                            }
                                        )
                                    }

                                    SettingRowId.RESET_DEFAULTS -> {
                                        ActionSettingRow(
                                            title = "Reset Settings",
                                            subtitle = "Restore default display & control preferences (keeps Found markers)",
                                            actionLabel = "Reset",
                                            icon = Icons.Rounded.RestartAlt,
                                            onClick = {
                                                focusedIndex = index
                                                onUpdateSettings { AppSettings() }
                                            }
                                        )
                                    }
                                }

                                if (!item.isLastInSection) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        color = Hairline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Controller Hint Bar
        AnimatedVisibility(
            visible = isControllerActive && settings.showControllerHints,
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
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("D-Pad", "Navigate")
                    ControllerHintPill("◄/►", "Change", Color.White)
                    ControllerHintPill("A", "Toggle")
                    ControllerHintPill("B", "Back")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> SegmentedSettingRow(
    title: String,
    subtitle: String,
    options: List<Pair<T, String>>,
    selected: T,
    isWide: Boolean,
    onSelect: (T) -> Unit
) {
    val chips: @Composable () -> Unit = {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Surface(
                    onClick = { onSelect(value) },
                    shape = RoundedCornerShape(7.dp),
                    color = if (isSelected) ChipActiveBg else ChipBg,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) ChipActiveBg else SubtleBorder
                    )
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) CanvasBg else MapPointColors.InkSecondary
                    )
                }
            }
        }
    }

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MapPointColors.InkPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = MapPointColors.InkSecondary
                )
            }
            chips()
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MapPointColors.InkPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = MapPointColors.InkSecondary
                )
            }
            chips()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MapPointColors.InkPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = MapPointColors.InkSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CanvasBg,
                checkedTrackColor = Color(0xFFF3F5F9),
                uncheckedThumbColor = MapPointColors.InkSecondary,
                uncheckedTrackColor = ChipBg,
                uncheckedBorderColor = SubtleBorder
            )
        )
    }
}

@Composable
private fun ActionSettingRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MapPointColors.InkPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = MapPointColors.InkSecondary
            )
        }
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(7.dp),
            color = ChipBg,
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MapPointColors.InkPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = actionLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MapPointColors.InkPrimary
                )
            }
        }
    }
}
