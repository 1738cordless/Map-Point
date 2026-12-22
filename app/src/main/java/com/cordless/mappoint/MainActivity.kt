package com.cordless.mappoint

import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cordless.mappoint.ui.controller.AndroidGamepadBridge
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.theme.MapPointTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        AndroidGamepadBridge.syncInitialConnection()
        val app = application as MapPointApplication

        setContent {
            val isControllerActive by GamepadInputBus.isControllerActive.collectAsState()
            MapPointTheme {
                MapPointApp(
                    preferencesRepository = app.preferencesRepository,
                    appUpdater = app.appUpdater,
                    isControllerActive = isControllerActive,
                    onControllerUsed = {}
                )
            }
        }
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
