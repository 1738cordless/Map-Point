package com.cordless.mappoint.ui.controller

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

enum class GamepadButton {
    UP, DOWN, LEFT, RIGHT,
    A, B, X, Y,
    LB, RB,
    START
}

/**
 * Activity-level hardware gamepad & D-pad input bus.
 * Captures real controller buttons and analog sticks before Compose focus or child views can drop them.
 */
object GamepadInputBus {
    private val _isControllerActive = MutableStateFlow(false)
    val isControllerActive: StateFlow<Boolean> = _isControllerActive.asStateFlow()

    private val _leftStick = MutableStateFlow(Offset.Zero)
    val leftStick: StateFlow<Offset> = _leftStick.asStateFlow()

    private val _rightStick = MutableStateFlow(Offset.Zero)
    val rightStick: StateFlow<Offset> = _rightStick.asStateFlow()

    private val _triggerZoom = MutableStateFlow(0f)
    val triggerZoom: StateFlow<Float> = _triggerZoom.asStateFlow()

    private val _buttons = MutableSharedFlow<GamepadButton>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val buttons: SharedFlow<GamepadButton> = _buttons.asSharedFlow()

    private var lastStickNavMs = 0L
    private var lastHatX = 0f
    private var lastHatY = 0f

    fun syncInitialConnection() {
        _isControllerActive.value = GamepadDetector.hasConnectedGamepad()
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val sources = event.source
        val isControllerSource =
            (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK

        if (isControllerSource) {
            _isControllerActive.value = true
        }

        if (event.action != KeyEvent.ACTION_DOWN) return false

        val mapped = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> GamepadButton.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> GamepadButton.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> GamepadButton.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadButton.RIGHT
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> GamepadButton.A
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> GamepadButton.B
            KeyEvent.KEYCODE_BUTTON_X -> GamepadButton.X
            KeyEvent.KEYCODE_BUTTON_Y -> GamepadButton.Y
            KeyEvent.KEYCODE_BUTTON_L1 -> GamepadButton.LB
            KeyEvent.KEYCODE_BUTTON_R1 -> GamepadButton.RB
            KeyEvent.KEYCODE_BUTTON_START -> GamepadButton.START
            else -> null
        } ?: return false

        // Do not swallow hardware keyboard typing when a text field is focused; only intercept real gamepad/dpad
        if (!isControllerSource && mapped == GamepadButton.A && event.keyCode == KeyEvent.KEYCODE_ENTER) {
            return false
        }

        _buttons.tryEmit(mapped)
        return true
    }

    fun handleMotionEvent(ev: MotionEvent): Boolean {
        val isJoy = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!isJoy || ev.action != MotionEvent.ACTION_MOVE) return false

        _isControllerActive.value = true

        val lx = deadzone(ev.getAxisValue(MotionEvent.AXIS_X), 0.16f)
        val ly = deadzone(ev.getAxisValue(MotionEvent.AXIS_Y), 0.16f)
        val rx = deadzone(ev.getAxisValue(MotionEvent.AXIS_Z), 0.18f)
        val ry = deadzone(ev.getAxisValue(MotionEvent.AXIS_RZ), 0.18f)

        val lTrig = maxOf(
            ev.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            ev.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        val rTrig = maxOf(
            ev.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            ev.getAxisValue(MotionEvent.AXIS_GAS)
        )

        _leftStick.value = Offset(lx, ly)
        _rightStick.value = Offset(rx, ry)
        _triggerZoom.value = deadzone(rTrig - lTrig, 0.12f)

        // Hat switch D-pad on many Android handhelds (Retroid / Odin / Xbox / 8BitDo)
        val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
        if (hatX < -0.5f && lastHatX >= -0.5f) _buttons.tryEmit(GamepadButton.LEFT)
        if (hatX > 0.5f && lastHatX <= 0.5f) _buttons.tryEmit(GamepadButton.RIGHT)
        if (hatY < -0.5f && lastHatY >= -0.5f) _buttons.tryEmit(GamepadButton.UP)
        if (hatY > 0.5f && lastHatY <= 0.5f) _buttons.tryEmit(GamepadButton.DOWN)
        lastHatX = hatX
        lastHatY = hatY

        // Also emit discrete menu nav pulses when left stick is pushed past 0.65
        val now = SystemClock.uptimeMillis()
        if (now - lastStickNavMs > 220L) {
            when {
                lx > 0.65f -> { _buttons.tryEmit(GamepadButton.RIGHT); lastStickNavMs = now }
                lx < -0.65f -> { _buttons.tryEmit(GamepadButton.LEFT); lastStickNavMs = now }
                ly > 0.65f -> { _buttons.tryEmit(GamepadButton.DOWN); lastStickNavMs = now }
                ly < -0.65f -> { _buttons.tryEmit(GamepadButton.UP); lastStickNavMs = now }
            }
        }
        return true
    }

    private fun deadzone(value: Float, threshold: Float): Float =
        if (abs(value) < threshold) 0f else value
}
