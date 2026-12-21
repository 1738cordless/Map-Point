package com.cordless.mappoint

import android.graphics.Color
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.cordless.mappoint.ui.controller.GamepadDetector
import com.cordless.mappoint.ui.theme.MapPointTheme

class MainActivity : ComponentActivity() {

    private val isControllerActive = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        isControllerActive.value = GamepadDetector.hasConnectedGamepad()
        val app = application as MapPointApplication

        setContent {
            MapPointTheme {
                MapPointApp(
                    preferencesRepository = app.preferencesRepository,
                    appUpdater = app.appUpdater,
                    isControllerActive = isControllerActive.value,
                    onControllerUsed = { isControllerActive.value = true }
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val sources = event.source
        if ((sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (sources and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD ||
            (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        ) {
            isControllerActive.value = true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if ((ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
            isControllerActive.value = true
        }
        return super.dispatchGenericMotionEvent(ev)
    }
}
