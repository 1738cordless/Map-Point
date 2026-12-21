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
import androidx.compose.foundation.lazy.items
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
        val soloTerms = resolveTerms(state.soloCategories)
        val hiddenTerms = resolveTerms(state.hiddenCategories)
        val js = MapGenieBridge.buildApplyFilterCall(state, soloTerms, hiddenTerms)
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
                        databaseEnabled = true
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
                        Text(
                            text = summary ?: "All markers · Saved automatically",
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

        // Native Controller-Friendly & Touch-Friendly Persistent Filter Drawer
        AnimatedVisibility(
            visible = showFilterDrawer,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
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

            // Search Box (persisted!)
            OutlinedTextField(
                value = localSearch,
                onValueChange = { value ->
                    localSearch = value
                    onUpdateFilter { it.copy(searchQuery = value) }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Filter markers by name (e.g. Bank)…") },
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
                text = "SHOW ONLY SELECTED CATEGORIES",
                style = MaterialTheme.typography.labelSmall,
                color = MapPointColors.InkMuted
            )

            // Category List (tap to toggle solo-include; persists immediately)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(game.categories, key = { it.id }) { cat ->
                    val isSelected = filterState.soloCategories.any {
                        it.equals(cat.label, ignoreCase = true)
                    }
                    CategoryToggleRow(
                        label = cat.label,
                        group = cat.group,
                        selected = isSelected,
                        accentColor = game.accentColor,
                        onToggle = {
                            onUpdateFilter { current ->
                                val next = if (isSelected) {
                                    current.soloCategories.filterNot { it.equals(cat.label, ignoreCase = true) }
                                } else {
                                    current.soloCategories + cat.label
                                }
                                current.copy(soloCategories = next, hiddenCategories = emptyList())
                            }
                        },
                        onSoloOnly = {
                            onUpdateFilter { current ->
                                current.copy(
                                    soloCategories = listOf(cat.label),
                                    hiddenCategories = emptyList()
                                )
                            }
                        }
                    )
                }

                if (extraLiveCategories.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "DISCOVERED FROM LIVE MAP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MapPointColors.InkMuted
                        )
                    }
                    items(extraLiveCategories, key = { "live_$it" }) { liveName ->
                        val isSelected = filterState.soloCategories.any {
                            it.equals(liveName, ignoreCase = true)
                        }
                        CategoryToggleRow(
                            label = liveName,
                            group = "Live Category",
                            selected = isSelected,
                            accentColor = game.accentColor,
                            onToggle = {
                                onUpdateFilter { current ->
                                    val next = if (isSelected) {
                                        current.soloCategories.filterNot { it.equals(liveName, ignoreCase = true) }
                                    } else {
                                        current.soloCategories + liveName
                                    }
                                    current.copy(soloCategories = next, hiddenCategories = emptyList())
                                }
                            },
                            onSoloOnly = {
                                onUpdateFilter { current ->
                                    current.copy(
                                        soloCategories = listOf(liveName),
                                        hiddenCategories = emptyList()
                                    )
                                }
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
                    Text("Show All")
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = game.accentColor,
                        contentColor = Color(0xFF140E04)
                    )
                ) {
                    Text("Apply & Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CategoryToggleRow(
    label: String,
    group: String,
    selected: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    onSoloOnly: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor.copy(alpha = 0.14f) else MapPointColors.SurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor.copy(alpha = 0.75f) else MapPointColors.BorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) accentColor else MapPointColors.SurfaceInteractive)
                        .border(
                            1.dp,
                            if (selected) accentColor else MapPointColors.BorderStrong,
                            RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF140E04),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MapPointColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = group,
                        style = MaterialTheme.typography.labelMedium,
                        color = MapPointColors.InkMuted
                    )
                }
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
