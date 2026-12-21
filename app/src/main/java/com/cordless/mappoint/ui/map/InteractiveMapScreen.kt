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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
    var loadProgress by remember { mutableIntStateOf(0) }
    var isPageLoaded by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    var stickX by remember { mutableFloatStateOf(0f) }
    var stickY by remember { mutableFloatStateOf(0f) }
    var zoomAxis by remember { mutableFloatStateOf(0f) }

    // Smooth gamepad pan/zoom loop directly on MapGenie's real map
    LaunchedEffect(stickX, stickY, zoomAxis) {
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MapPointColors.Obsidian)
            .windowInsetsPadding(WindowInsets.statusBars)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_BUTTON_X -> {
                            onControllerUsed()
                            webViewRef?.evaluateJavascript("window.__mapPointToggleSidebar && window.__mapPointToggleSidebar();", null)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> {
                            onBack()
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
                            onControllerUsed()
                            webViewRef?.evaluateJavascript("window.__mapPointClickCenter && window.__mapPointClickCenter();", null)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        // Slim, unobtrusive native top bar so MapGenie's genuine map, icons, and filter sidebar get 100% of the viewport
        Surface(
            color = MapPointColors.Obsidian,
            border = BorderStroke(0.dp, Color.Transparent)
        ) {
            Column {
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
                            .width(88.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MapPointColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = game.regionName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MapPointColors.InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { webViewRef?.reload() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload map",
                            tint = MapPointColors.InkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Multi-planet switcher (e.g., Borderlands 3: Pandora, Promethea, Athenas, Eden-6, Nekrotafeyo)
                if (game.subRegions.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 4.dp)
                    ) {
                        items(game.subRegions, key = { it.name }) { region ->
                            val active = filterState.lastUrl.contains(region.name, ignoreCase = true) ||
                                (filterState.lastUrl.isBlank() && region == game.subRegions.first())
                            Surface(
                                onClick = {
                                    onUpdateFilter { it.copy(lastUrl = region.url) }
                                    webViewRef?.loadUrl(region.url)
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = if (active) MapPointColors.InkPrimary else MapPointColors.SurfaceDark,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MapPointColors.InkPrimary else MapPointColors.BorderStrong
                                )
                            ) {
                                Text(
                                    text = region.name,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MapPointColors.Obsidian else MapPointColors.InkPrimary
                                )
                            }
                        }
                    }
                }

                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = MapPointColors.AmberAccent,
                        trackColor = MapPointColors.SurfaceDark
                    )
                }
            }
        }

        // Full-bleed genuine MapGenie WebView
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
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
                        setBackgroundColor(android.graphics.Color.parseColor("#0A0B0E"))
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
                                fun onStorageSnapshot(json: String) {
                                    if (json.length > 2) {
                                        scope.launch {
                                            onUpdateFilter { it.copy(savedWebStorageJson = json) }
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
                            ): Boolean = false

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isPageLoaded = false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                view?.evaluateJavascript(
                                    MapGenieBridge.buildBootstrapScript(filterState.savedWebStorageJson),
                                    null
                                )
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

            // Controller Crosshair Reticle (shown ONLY when a gamepad is active)
            androidx.compose.animation.AnimatedVisibility(
                visible = isControllerActive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MapPointColors.AmberAccent)
                    )
                }
            }

            // Initial loading indicator
            androidx.compose.animation.AnimatedVisibility(
                visible = !isPageLoaded && loadProgress < 35,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MapPointColors.SurfaceDark.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MapPointColors.AmberAccent
                        )
                        Text(
                            text = "Loading ${game.regionName}…",
                            style = MaterialTheme.typography.titleMedium,
                            color = MapPointColors.InkPrimary
                        )
                    }
                }
            }

            // Controller Hint Bar along bottom when gamepad is active
            androidx.compose.animation.AnimatedVisibility(
                visible = isControllerActive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MapPointColors.Obsidian.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ControllerHintPill("LS", "Pan")
                        ControllerHintPill("LB/RB", "Zoom")
                        ControllerHintPill("A", "Select")
                        ControllerHintPill("X", "Sidebar")
                        ControllerHintPill("B", "Hub")
                    }
                }
            }
        }
    }
}
