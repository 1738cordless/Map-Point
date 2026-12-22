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
 * - Consumes both ACTION_DOWN and ACTION_UP for mapped controller keys (no leaked clicks).
 * - Filters repeatCount > 0 on action buttons (no double navigation).
 * - Deduplicates DPAD vs HAT_X/Y presses within 70ms (no skipped cards).
 * - Never swallows keyboard typing when not coming from a controller.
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
    private var lastDirButton: GamepadButton? = null
    private var lastDirMs = 0L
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

        val mapped = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> GamepadButton.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> GamepadButton.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> GamepadButton.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadButton.RIGHT
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER -> GamepadButton.A
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (isControllerSource) GamepadButton.A else null
            KeyEvent.KEYCODE_BUTTON_B -> GamepadButton.B
            KeyEvent.KEYCODE_ESCAPE -> if (isControllerSource) GamepadButton.B else null
            KeyEvent.KEYCODE_BUTTON_X -> GamepadButton.X
            KeyEvent.KEYCODE_BUTTON_Y -> GamepadButton.Y
            KeyEvent.KEYCODE_BUTTON_L1 -> GamepadButton.LB
            KeyEvent.KEYCODE_BUTTON_R1 -> GamepadButton.RB
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> GamepadButton.START
            else -> null
        } ?: return false

        // Do not intercept pure keyboard arrows when no gamepad source
        if (!isControllerSource && mapped in listOf(GamepadButton.UP, GamepadButton.DOWN, GamepadButton.LEFT, GamepadButton.RIGHT)) {
            return false
        }

        // Consume ACTION_UP too so Compose doesn't fire stray synthetic clicks
        if (event.action == KeyEvent.ACTION_UP) return true
        if (event.action != KeyEvent.ACTION_DOWN) return false

        val isDirectional = mapped == GamepadButton.UP || mapped == GamepadButton.DOWN ||
            mapped == GamepadButton.LEFT || mapped == GamepadButton.RIGHT

        // Ignore held-key repeats on face/shoulder buttons
        if (!isDirectional && event.repeatCount > 0) return true

        if (isDirectional) {
            emitDirectionalDedup(mapped)
        } else {
            _buttons.tryEmit(mapped)
        }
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

        // Hat switch D-pad deduplicated against KEYCODE_DPAD_*
        val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
        if (hatX < -0.5f && lastHatX >= -0.5f) emitDirectionalDedup(GamepadButton.LEFT)
        if (hatX > 0.5f && lastHatX <= 0.5f) emitDirectionalDedup(GamepadButton.RIGHT)
        if (hatY < -0.5f && lastHatY >= -0.5f) emitDirectionalDedup(GamepadButton.UP)
        if (hatY > 0.5f && lastHatY <= 0.5f) emitDirectionalDedup(GamepadButton.DOWN)
        lastHatX = hatX
        lastHatY = hatY

        // Discrete menu navigation pulses from left stick
        val now = SystemClock.uptimeMillis()
        if (now - lastStickNavMs > 210L) {
            when {
                lx > 0.65f -> { emitDirectionalDedup(GamepadButton.RIGHT); lastStickNavMs = now }
                lx < -0.65f -> { emitDirectionalDedup(GamepadButton.LEFT); lastStickNavMs = now }
                ly > 0.65f -> { emitDirectionalDedup(GamepadButton.DOWN); lastStickNavMs = now }
                ly < -0.65f -> { emitDirectionalDedup(GamepadButton.UP); lastStickNavMs = now }
            }
        }
        return true
    }

    private fun emitDirectionalDedup(dir: GamepadButton) {
        val now = SystemClock.uptimeMillis()
        if (dir == lastDirButton && now - lastDirMs < 75L) return
        lastDirButton = dir
        lastDirMs = now
        _buttons.tryEmit(dir)
    }

    private fun deadzone(value: Float, threshold: Float): Float =
        if (abs(value) < threshold) 0f else value
}
