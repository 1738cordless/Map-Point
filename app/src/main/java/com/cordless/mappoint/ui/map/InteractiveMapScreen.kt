package com.cordless.mappoint.ui.map

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.cordless.mappoint.data.model.GameMapEntry
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.ui.controller.ControllerHintPill
import com.cordless.mappoint.ui.theme.MapPointColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import kotlin.math.abs

@SuppressLint("SetJavaScriptEnabled")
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
    val scope = rememberCoroutineScope()
    var showFilterDrawer by remember { mutableStateOf(openFiltersInitially) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isPageLoaded by remember { mutableStateOf(false) }
    var discoveredCategories by remember { mutableStateOf<List<String>>(emptyList()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Continuous analog stick state for smooth 60fps map panning & zooming
    var stickX by remember { mutableFloatStateOf(0f) }
    var stickY by remember { mutableFloatStateOf(0f) }
    var zoomAxis by remember { mutableFloatStateOf(0f) }

    fun resolveTerms(labels: List<String>): List<String> {
        return labels.flatMap { label ->
            val preset = game.categories.find { it.label.equals(label, ignoreCase = true) || it.id.equals(label, ignoreCase = true) }
            preset?.matchTerms ?: listOf(label)
        }.distinct()
    }

    fun pushFilterToWebView(wv: WebView?, state: SavedGameFilterState) {
        if (wv == null) return
        val enabledTerms = resolveTerms(state.enabledItems)
        val disabledTerms = resolveTerms(state.disabledItems)
        val js = MapGenieBridge.buildApplyFilterCall(state, enabledTerms, disabledTerms)
        wv.evaluateJavascript(js, null)
    }

    // Re-apply saved filter whenever filterState changes or page finishes loading
    LaunchedEffect(filterState, isPageLoaded) {
        if (isPageLoaded) {
            delay(250)
            pushFilterToWebView(webViewRef, filterState)
        }
    }

    // Smooth gamepad pan/zoom loop
    LaunchedEffect(stickX, stickY, zoomAxis, showFilterDrawer) {
        if (showFilterDrawer) return@LaunchedEffect
        while (abs(stickX) > 0.14f || abs(stickY) > 0.14f || abs(zoomAxis) > 0.18f) {
            val wv = webViewRef
            if (wv != null) {
                if (abs(stickX) > 0.14f || abs(stickY) > 0.14f) {
                    val dx = (stickX * 26f)
                    val dy = (stickY * 26f)
                    wv.evaluateJavascript("window.__mapPointPan && window.__mapPointPan($dx, $dy);", null)
                }
                if (abs(zoomAxis) > 0.18f) {
                    val dz = -zoomAxis * 0.25f
                    wv.evaluateJavascript("window.__mapPointZoom && window.__mapPointZoom($dz);", null)
                }
            }
            delay(32)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_BUTTON_X -> {
                            onControllerUsed()
                            showFilterDrawer = !showFilterDrawer
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> {
                            if (showFilterDrawer) {
                                showFilterDrawer = false
                            } else {
                                onBack()
                            }
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_Y -> {
                            onControllerUsed()
                            if (filterState.hasActiveFilter) {
                                onClearFilters()
                            } else {
                                showFilterDrawer = true
                            }
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_L1 -> {
                            onControllerUsed()
                            webViewRef?.evaluateJavascript("window.__mapPointZoom && window.__mapPointZoom(-0.8);", null)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_R1 -> {
                            onControllerUsed()
                            webViewRef?.evaluateJavascript("window.__mapPointZoom && window.__mapPointZoom(0.8);", null)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_A -> {
                            if (!showFilterDrawer) {
                                onControllerUsed()
                                webViewRef?.evaluateJavascript("window.__mapPointClickCenter && window.__mapPointClickCenter();", null)
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        // Live Interactive MapGenie WebView
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                object : WebView(ctx) {
                    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
                        if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK &&
                            event.action == MotionEvent.ACTION_MOVE
                        ) {
                            onControllerUsed()
                            val lx = event.getAxisValue(MotionEvent.AXIS_X)
                            val ly = event.getAxisValue(MotionEvent.AXIS_Y)
                            val rz = event.getAxisValue(MotionEvent.AXIS_RZ)
                            val lTrigger = event.getAxisValue(MotionEvent.AXIS_LTRIGGER)
                            val rTrigger = event.getAxisValue(MotionEvent.AXIS_RTRIGGER)

                            stickX = if (abs(lx) > 0.14f) lx else 0f
                            stickY = if (abs(ly) > 0.14f) ly else 0f
                            zoomAxis = when {
                                abs(rTrigger - lTrigger) > 0.15f -> -(rTrigger - lTrigger)
                                abs(rz) > 0.18f -> rz
                                else -> 0f
                            }
                            return true
                        }
                        return super.onGenericMotionEvent(event)
                    }
                }.apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#090B10"))
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString = settings.userAgentString.replace("; wv", "")
                    }

                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onCategoriesDiscovered(jsonArrayStr: String) {
                                runCatching {
                                    val arr = JSONArray(jsonArrayStr)
                                    val found = buildList {
                                        for (i in 0 until arr.length()) {
                                            add(arr.getString(i))
                                        }
                                    }
                                    scope.launch {
                                        discoveredCategories = found
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onMapUrlChanged(url: String) {
                                if (url.startsWith("https://mapgenie.io/")) {
                                    scope.launch {
                                        onUpdateFilter { it.copy(lastUrl = url) }
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onMarkerFoundToggled(markerTitle: String, isFound: Boolean) {
                                scope.launch {
                                    onUpdateFilter { it.setMarkerFound(markerTitle, isFound) }
                                }
                            }
                        },
                        MapGenieBridge.JS_INTERFACE_NAME
                    )

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            return false
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isPageLoaded = false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            view?.evaluateJavascript(MapGenieBridge.buildBootstrapScript(), null)
                            isPageLoaded = true
                            CookieManager.getInstance().flush()
                        }
                    }

                    webViewRef = this
                    val startUrl = filterState.lastUrl
                        .takeIf { it.startsWith("https://mapgenie.io/${game.mapGenieSlug}") }
                        ?: game.mapGenieUrl
                    loadUrl(startUrl)
                }
            }
        )

        // Controller Crosshair Reticle (shown ONLY when a gamepad is active and filter sheet is closed)
        AnimatedVisibility(
            visible = isControllerActive && !showFilterDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .border(1.5.dp, game.accentColor.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }

        // Top Floating Native HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MapPointColors.Obsidian.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong),
                shadowElevation = 8.dp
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
                        modifier = Modifier.size(38.dp)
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
                            .height(26.dp)
                            .width(88.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.regionName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MapPointColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val summary = filterState.summaryLabel()
                        val foundLabel = if (filterState.foundCount > 0) " · ${filterState.foundCount} found" else ""
                        Text(
                            text = (summary ?: "All markers") + foundLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (summary != null) game.accentColor else MapPointColors.InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (filterState.hasActiveFilter) {
                        Surface(
                            onClick = onClearFilters,
                            shape = RoundedCornerShape(8.dp),
                            color = game.accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, game.accentColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Reset",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = game.accentColor
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear filters",
                                    tint = game.accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { showFilterDrawer = !showFilterDrawer },
                        shape = RoundedCornerShape(10.dp),
                        color = if (showFilterDrawer || filterState.hasActiveFilter) {
                            game.accentColor
                        } else {
                            MapPointColors.SurfaceInteractive
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Filters",
                                tint = if (showFilterDrawer || filterState.hasActiveFilter) {
                                    Color(0xFF110D08)
                                } else {
                                    MapPointColors.InkPrimary
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Filters",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showFilterDrawer || filterState.hasActiveFilter) {
                                    Color(0xFF110D08)
                                } else {
                                    MapPointColors.InkPrimary
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = { webViewRef?.reload() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload map",
                            tint = MapPointColors.InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (game.subRegions.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(game.subRegions, key = { it.name }) { region ->
                        val active = filterState.lastUrl.contains(region.name, ignoreCase = true) ||
                            (filterState.lastUrl.isBlank() && region == game.subRegions.first())
                        Surface(
                            onClick = {
                                onUpdateFilter { it.copy(lastUrl = region.url) }
                                webViewRef?.loadUrl(region.url)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) game.accentColor else MapPointColors.Obsidian.copy(alpha = 0.88f),
                            border = BorderStroke(
                                1.dp,
                                if (active) game.accentColor else MapPointColors.BorderStrong
                            )
                        ) {
                            Text(
                                text = region.name,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color(0xFF140D05) else MapPointColors.InkPrimary
                            )
                        }
                    }
                }
            }

            if (loadProgress in 1..99) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    color = game.accentColor,
                    trackColor = MapPointColors.SurfaceElevated
                )
            }
        }

        // Initial loading backdrop until map paints
        AnimatedVisibility(
            visible = !isPageLoaded && loadProgress < 35,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MapPointColors.SurfaceDark.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = game.accentColor
                    )
                    Text(
                        text = "Loading ${game.regionName}…",
                        style = MaterialTheme.typography.titleMedium,
                        color = MapPointColors.InkPrimary
                    )
                }
            }
        }

        // Compact Zoom Controls on Bottom-Right (great for touch & quick access)
        if (!showFilterDrawer) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = if (isControllerActive) 56.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        webViewRef?.evaluateJavascript("window.__mapPointZoom && window.__mapPointZoom(0.85);", null)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom In", tint = MapPointColors.InkPrimary)
                    }
                }
                Surface(
                    onClick = {
                        webViewRef?.evaluateJavascript("window.__mapPointZoom && window.__mapPointZoom(-0.85);", null)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom Out", tint = MapPointColors.InkPrimary)
                    }
                }
            }
        }

        // Controller Hint Bar along bottom when gamepad is active
        AnimatedVisibility(
            visible = isControllerActive && !showFilterDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MapPointColors.Obsidian.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MapPointColors.BorderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControllerHintPill("LS", "Pan")
                    ControllerHintPill("LB/RB", "Zoom")
                    ControllerHintPill("A", "Select Pin", game.accentColor)
                    ControllerHintPill("X", "Filters", game.accentColor)
                    ControllerHintPill("B", "Hub")
                }
            }
        }

        // Dimmed backdrop scrim when Filter Drawer is open (tap outside to close)
        AnimatedVisibility(
            visible = showFilterDrawer,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x9905070B))
                    .clickable { showFilterDrawer = false }
            )
        }

        // Native Controller-Friendly & Touch-Friendly Persistent Filter Drawer
        AnimatedVisibility(
            visible = showFilterDrawer,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(280, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(220)),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(220, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            MapFilterPanel(
                game = game,
                filterState = filterState,
                discoveredCategories = discoveredCategories,
                onUpdateFilter = onUpdateFilter,
                onClearFilters = onClearFilters,
                onClose = { showFilterDrawer = false }
            )
        }
    }
}

@Composable
fun MapFilterPanel(
    game: GameMapEntry,
    filterState: SavedGameFilterState,
    discoveredCategories: List<String>,
    onUpdateFilter: ((SavedGameFilterState) -> SavedGameFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onClose: () -> Unit
) {
    var localSearch by remember(filterState.searchQuery) { mutableStateOf(filterState.searchQuery) }

    val extraLiveCategories = remember(discoveredCategories, game.categories) {
        val presetNames = game.categories.map { it.label.lowercase() }.toSet()
        discoveredCategories.filter { it.lowercase() !in presetNames }.take(18)
    }

    val groupedPresets = remember(game.categories) {
        game.categories.groupBy { it.group }
    }

    val allShown = !filterState.isHideAllBase && filterState.disabledItems.isEmpty()
    val allHidden = filterState.isHideAllBase && filterState.enabledItems.isEmpty()

    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.86f)
            .padding(top = 0.dp),
        color = MapPointColors.SurfaceDark,
        border = BorderStroke(1.dp, MapPointColors.BorderStrong),
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Drawer Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Map Filters",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MapPointColors.InkPrimary
                    )
                    Text(
                        text = "Saved automatically for ${game.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MapPointColors.InkSecondary
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Filters",
                        tint = MapPointColors.InkPrimary
                    )
                }
            }

            // Progress Tracker Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MapPointColors.SurfaceElevated,
                border = BorderStroke(1.dp, MapPointColors.BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Markers Found (Saved)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MapPointColors.InkPrimary
                    )
                    Text(
                        text = "${filterState.foundCount} Found",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MapPointColors.SuccessGreen
                    )
                }
            }

            // Prominent Show All / Hide All / Hide Found Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { onUpdateFilter { it.showAll() } },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (allShown) game.accentColor else MapPointColors.SurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (allShown) game.accentColor else MapPointColors.BorderStrong
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = if (allShown) Color(0xFF140E04) else MapPointColors.InkPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Show All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allShown) Color(0xFF140E04) else MapPointColors.InkPrimary
                        )
                    }
                }

                Surface(
                    onClick = { onUpdateFilter { it.hideAll() } },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (allHidden) game.accentColor else MapPointColors.SurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (allHidden) game.accentColor else MapPointColors.BorderStrong
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = if (allHidden) Color(0xFF140E04) else MapPointColors.InkPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Hide All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allHidden) Color(0xFF140E04) else MapPointColors.InkPrimary
                        )
                    }
                }

                Surface(
                    onClick = { onUpdateFilter { it.copy(hideFound = !it.hideFound) } },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (filterState.hideFound) MapPointColors.SuccessGreen.copy(alpha = 0.18f) else MapPointColors.SurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (filterState.hideFound) MapPointColors.SuccessGreen else MapPointColors.BorderStrong
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (filterState.hideFound) MapPointColors.SuccessGreen else MapPointColors.InkPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Hide Found",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (filterState.hideFound) MapPointColors.SuccessGreen else MapPointColors.InkPrimary
                        )
                    }
                }
            }

            // Search Box (persisted!)
            OutlinedTextField(
                value = localSearch,
                onValueChange = { value ->
                    localSearch = value
                    onUpdateFilter { it.copy(searchQuery = value) }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search markers (e.g. Bank)…") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MapPointColors.InkSecondary)
                },
                trailingIcon = {
                    if (localSearch.isNotEmpty()) {
                        IconButton(onClick = {
                            localSearch = ""
                            onUpdateFilter { it.copy(searchQuery = "") }
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = game.accentColor,
                    unfocusedBorderColor = MapPointColors.BorderStrong,
                    focusedContainerColor = MapPointColors.SurfaceElevated,
                    unfocusedContainerColor = MapPointColors.SurfaceElevated
                )
            )

            // Hide Found Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MapPointColors.SurfaceElevated)
                    .clickable {
                        onUpdateFilter { it.copy(hideFound = !it.hideFound) }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = MapPointColors.InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Hide Found Markers",
                            style = MaterialTheme.typography.titleMedium,
                            color = MapPointColors.InkPrimary
                        )
                        Text(
                            text = "Keep completed collectibles out of sight",
                            style = MaterialTheme.typography.labelMedium,
                            color = MapPointColors.InkMuted
                        )
                    }
                }
                Switch(
                    checked = filterState.hideFound,
                    onCheckedChange = { checked ->
                        onUpdateFilter { it.copy(hideFound = checked) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF140E04),
                        checkedTrackColor = game.accentColor
                    )
                )
            }

            HorizontalDivider(color = MapPointColors.BorderSubtle)

            Text(
                text = "TAP CATEGORY TITLE TO HIDE/SHOW GROUP · TAP ITEM TO HIGHLIGHT",
                style = MaterialTheme.typography.labelSmall,
                color = MapPointColors.InkMuted
            )

            // Grouped Categories List
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                groupedPresets.forEach { (groupName, groupItems) ->
                    val itemLabels = groupItems.map { it.label }
                    val visibleCount = itemLabels.count { filterState.isItemVisible(it) }
                    val groupActive = visibleCount > 0

                    item(key = "group_$groupName") {
                        CategoryGroupHeaderRow(
                            title = groupName,
                            visibleCount = visibleCount,
                            totalCount = groupItems.size,
                            isActive = groupActive,
                            accentColor = game.accentColor,
                            onToggleGroup = {
                                onUpdateFilter { it.toggleGroup(itemLabels) }
                            }
                        )
                    }

                    items(groupItems, key = { it.id }) { cat ->
                        val isHighlighted = filterState.isItemVisible(cat.label)
                        CategoryToggleRow(
                            label = cat.label,
                            iconKey = cat.iconKey,
                            selected = isHighlighted,
                            accentColor = cat.color,
                            onToggle = {
                                onUpdateFilter { it.toggleItem(cat.label) }
                            },
                            onSoloOnly = {
                                onUpdateFilter { it.soloItem(cat.label) }
                            }
                        )
                    }
                }

                if (extraLiveCategories.isNotEmpty()) {
                    val liveVisibleCount = extraLiveCategories.count { filterState.isItemVisible(it) }
                    item(key = "group_live_discovered") {
                        Spacer(Modifier.height(4.dp))
                        CategoryGroupHeaderRow(
                            title = "Live Map Categories",
                            visibleCount = liveVisibleCount,
                            totalCount = extraLiveCategories.size,
                            isActive = liveVisibleCount > 0,
                            accentColor = game.accentColor,
                            onToggleGroup = {
                                onUpdateFilter { it.toggleGroup(extraLiveCategories) }
                            }
                        )
                    }
                    items(extraLiveCategories, key = { "live_$it" }) { liveName ->
                        val isHighlighted = filterState.isItemVisible(liveName)
                        CategoryToggleRow(
                            label = liveName,
                            iconKey = "collectible",
                            selected = isHighlighted,
                            accentColor = game.accentColor,
                            onToggle = {
                                onUpdateFilter { it.toggleItem(liveName) }
                            },
                            onSoloOnly = {
                                onUpdateFilter { it.soloItem(liveName) }
                            }
                        )
                    }
                }
            }

            // Bottom Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onClearFilters,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = game.accentColor,
                        contentColor = Color(0xFF140E04)
                    )
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CategoryGroupHeaderRow(
    title: String,
    visibleCount: Int,
    totalCount: Int,
    isActive: Boolean,
    accentColor: Color,
    onToggleGroup: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) MapPointColors.SurfaceInteractive else MapPointColors.Obsidian,
        animationSpec = tween(200),
        label = "groupBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) accentColor.copy(alpha = 0.45f) else MapPointColors.BorderSubtle,
        animationSpec = tween(200),
        label = "groupBorder"
    )
    Surface(
        onClick = onToggleGroup,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (isActive) "Hide category" else "Show category",
                    tint = if (isActive) accentColor else MapPointColors.InkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title.uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (isActive) MapPointColors.InkPrimary else MapPointColors.InkMuted
                )
            }

            Text(
                text = "$visibleCount/$totalCount",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) accentColor else MapPointColors.InkMuted
            )
        }
    }
}

@Composable
private fun CategoryToggleRow(
    label: String,
    iconKey: String,
    selected: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    onSoloOnly: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.14f) else MapPointColors.SurfaceElevated.copy(alpha = 0.45f),
        animationSpec = tween(180),
        label = "itemBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.65f) else MapPointColors.BorderSubtle,
        animationSpec = tween(180),
        label = "itemBorder"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "iconScale"
    )
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .scale(iconScale)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (selected) accentColor.copy(alpha = 0.22f) else MapPointColors.SurfaceInteractive
                        )
                        .border(
                            1.dp,
                            if (selected) accentColor.copy(alpha = 0.7f) else MapPointColors.BorderSubtle,
                            RoundedCornerShape(7.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIcons.resolve(iconKey),
                        contentDescription = null,
                        tint = if (selected) accentColor else MapPointColors.InkMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) MapPointColors.InkPrimary else MapPointColors.InkMuted,
                    textDecoration = if (selected) TextDecoration.None else TextDecoration.LineThrough,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = onSoloOnly,
                shape = RoundedCornerShape(6.dp),
                color = MapPointColors.SurfaceInteractive
            ) {
                Text(
                    text = "ONLY",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
    }
}
