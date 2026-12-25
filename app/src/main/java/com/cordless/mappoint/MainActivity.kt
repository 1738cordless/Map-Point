package com.cordless.mappoint

import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.OrientationMode
import com.cordless.mappoint.ui.controller.AndroidGamepadBridge
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.settings.AspectRatioViewport
import com.cordless.mappoint.ui.theme.MapPointTheme

class MainActivity : ComponentActivity() {

    private var immersiveEnabled: Boolean = true

    private fun applyImmersiveBars(enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && immersiveEnabled) {
            applyImmersiveBars(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // On non-touchscreen devices (Android TV / docked console), start in controller mode immediately.
        // On touchscreen handhelds (Retroid Pocket Duo / Odin / phones), start clean in touch mode and
        // seamlessly switch to controller mode the instant any button/stick is moved!
        val hasTouchscreen = packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        if (!hasTouchscreen) {
            AndroidGamepadBridge.syncInitialConnection()
        }
        val app = application as MapPointApplication

        setContent {
            val isControllerActive by GamepadInputBus.isControllerActive.collectAsState()
            val appSettings by app.preferencesRepository.appSettings.collectAsState(initial = AppSettings())

            LaunchedEffect(appSettings.stickDeadzone) {
                GamepadInputBus.stickDeadzone = appSettings.stickDeadzone
            }

            LaunchedEffect(appSettings.keepScreenOn) {
                if (appSettings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(appSettings.immersiveFullscreen) {
                immersiveEnabled = appSettings.immersiveFullscreen
                applyImmersiveBars(appSettings.immersiveFullscreen)
            }

            LaunchedEffect(appSettings.orientation) {
                requestedOrientation = when (appSettings.orientation) {
                    OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                }
            }

            MapPointTheme {
                AspectRatioViewport(settings = appSettings) {
                    MapPointApp(
                        preferencesRepository = app.preferencesRepository,
                        appUpdater = app.appUpdater,
                        appSettings = appSettings,
                        isControllerActive = isControllerActive,
                        onControllerUsed = {}
                    )
                }
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            val isTouch = (ev.source and InputDevice.SOURCE_TOUCHSCREEN) == InputDevice.SOURCE_TOUCHSCREEN ||
                (ev.source and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS
            if (isTouch && GamepadInputBus.isControllerActive.value) {
                GamepadInputBus.setControllerActive(false)
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (AndroidGamepadBridge.handleKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (AndroidGamepadBridge.handleMotionEvent(ev)) {
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }
}
