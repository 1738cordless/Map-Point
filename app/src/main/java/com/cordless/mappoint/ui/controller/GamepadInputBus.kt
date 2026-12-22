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
 * - Eliminates D-pad double-fires (KEYCODE_DPAD_* vs AXIS_HAT_* deduplicated with 160ms window).
 * - Exposes smooth continuous D-pad held vector + analog sticks for silky 60/120fps map panning.
 * - Suppresses discrete stick pulses when [analogMapPanActive] is true so sticks NEVER stutter-teleport the map!
 */
object GamepadInputBus {
    private val _isControllerActive = MutableStateFlow(false)
    val isControllerActive: StateFlow<Boolean> = _isControllerActive.asStateFlow()

    private val _leftStick = MutableStateFlow(Offset.Zero)
    val leftStick: StateFlow<Offset> = _leftStick.asStateFlow()

    private val _rightStick = MutableStateFlow(Offset.Zero)
    val rightStick: StateFlow<Offset> = _rightStick.asStateFlow()

    private val _dpadVector = MutableStateFlow(Offset.Zero)
    val dpadVector: StateFlow<Offset> = _dpadVector.asStateFlow()

    private val _triggerZoom = MutableStateFlow(0f)
    val triggerZoom: StateFlow<Float> = _triggerZoom.asStateFlow()

    private val _buttons = MutableSharedFlow<GamepadButton>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val buttons: SharedFlow<GamepadButton> = _buttons.asSharedFlow()

    /** Set true while freely panning the map (drawers closed) so analog stick never emits discrete D-pad pulses. */
    @Volatile
    var analogMapPanActive: Boolean = false

    private var dpadUpHeld = false
    private var dpadDownHeld = false
    private var dpadLeftHeld = false
    private var dpadRightHeld = false
    private var hatXHeld = 0f
    private var hatYHeld = 0f

    private var lastStickNavMs = 0L
    private var lastDirButton: GamepadButton? = null
    private var lastDirMs = 0L
    private var lastHatX = 0f
    private var lastHatY = 0f

    fun syncInitialConnection() {
        _isControllerActive.value = GamepadDetector.hasConnectedGamepad()
    }

    private fun updateDpadVector() {
        val kx = (if (dpadRightHeld) 1f else 0f) - (if (dpadLeftHeld) 1f else 0f)
        val ky = (if (dpadDownHeld) 1f else 0f) - (if (dpadUpHeld) 1f else 0f)
        val x = if (kx != 0f) kx else hatXHeld
        val y = if (ky != 0f) ky else hatYHeld
        _dpadVector.value = Offset(x, y)
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val sources = event.source or (event.device?.sources ?: 0)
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

        // Do not intercept pure keyboard arrows when no gamepad source and controller is inactive
        if (!isControllerSource && !_isControllerActive.value &&
            mapped in listOf(GamepadButton.UP, GamepadButton.DOWN, GamepadButton.LEFT, GamepadButton.RIGHT)
        ) {
            return false
        }

        // Track continuous held D-pad state for smooth map panning
        if (event.action == KeyEvent.ACTION_UP) {
            when (mapped) {
                GamepadButton.UP -> dpadUpHeld = false
                GamepadButton.DOWN -> dpadDownHeld = false
                GamepadButton.LEFT -> dpadLeftHeld = false
                GamepadButton.RIGHT -> dpadRightHeld = false
                else -> {}
            }
            updateDpadVector()
            return true
        }
        if (event.action != KeyEvent.ACTION_DOWN) return false

        val isDirectional = mapped == GamepadButton.UP || mapped == GamepadButton.DOWN ||
            mapped == GamepadButton.LEFT || mapped == GamepadButton.RIGHT

        if (isDirectional) {
            when (mapped) {
                GamepadButton.UP -> dpadUpHeld = true
                GamepadButton.DOWN -> dpadDownHeld = true
                GamepadButton.LEFT -> dpadLeftHeld = true
                GamepadButton.RIGHT -> dpadRightHeld = true
                else -> {}
            }
            updateDpadVector()
            // Ignore OS auto-repeat bursts within 220ms so a single tap NEVER moves twice!
            if (event.repeatCount > 0) {
                emitDirectionalDedup(mapped, minIntervalMs = 220L)
            } else {
                emitDirectionalDedup(mapped, minIntervalMs = 160L)
            }
            return true
        }

        // Ignore held-key repeats on face/shoulder buttons
        if (event.repeatCount > 0) return true
        _buttons.tryEmit(mapped)
        return true
    }

    fun handleMotionEvent(ev: MotionEvent): Boolean {
        val isJoy = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!isJoy || ev.action != MotionEvent.ACTION_MOVE) return false

        _isControllerActive.value = true

        val lx = deadzone(ev.getAxisValue(MotionEvent.AXIS_X), 0.14f)
        val ly = deadzone(ev.getAxisValue(MotionEvent.AXIS_Y), 0.14f)
        val rx = deadzone(ev.getAxisValue(MotionEvent.AXIS_Z), 0.16f)
        val ry = deadzone(ev.getAxisValue(MotionEvent.AXIS_RZ), 0.16f)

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
        _triggerZoom.value = deadzone(rTrig - lTrig, 0.10f)

        // Hat switch D-pad (continuous + deduplicated discrete menu pulse)
        // Skip hat edge emit if the corresponding hardware KEYCODE_DPAD_* is already held!
        val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
        hatXHeld = if (abs(hatX) > 0.5f) (if (hatX > 0f) 1f else -1f) else 0f
        hatYHeld = if (abs(hatY) > 0.5f) (if (hatY > 0f) 1f else -1f) else 0f
        updateDpadVector()

        if (hatX < -0.5f && lastHatX >= -0.5f && !dpadLeftHeld) emitDirectionalDedup(GamepadButton.LEFT, 180L)
        if (hatX > 0.5f && lastHatX <= 0.5f && !dpadRightHeld) emitDirectionalDedup(GamepadButton.RIGHT, 180L)
        if (hatY < -0.5f && lastHatY >= -0.5f && !dpadUpHeld) emitDirectionalDedup(GamepadButton.UP, 180L)
        if (hatY > 0.5f && lastHatY <= 0.5f && !dpadDownHeld) emitDirectionalDedup(GamepadButton.DOWN, 180L)
        lastHatX = hatX
        lastHatY = hatY

        // Emit discrete menu nav pulses from left stick ONLY when NOT in smooth analog map panning mode!
        if (!analogMapPanActive) {
            val now = SystemClock.uptimeMillis()
            if (now - lastStickNavMs > 220L) {
                when {
                    lx > 0.65f -> { emitDirectionalDedup(GamepadButton.RIGHT, 160L); lastStickNavMs = now }
                    lx < -0.65f -> { emitDirectionalDedup(GamepadButton.LEFT, 160L); lastStickNavMs = now }
                    ly > 0.65f -> { emitDirectionalDedup(GamepadButton.DOWN, 160L); lastStickNavMs = now }
                    ly < -0.65f -> { emitDirectionalDedup(GamepadButton.UP, 160L); lastStickNavMs = now }
                }
            }
        }
        return true
    }

    private fun emitDirectionalDedup(dir: GamepadButton, minIntervalMs: Long) {
        val now = SystemClock.uptimeMillis()
        if (dir == lastDirButton && now - lastDirMs < minIntervalMs) return
        lastDirButton = dir
        lastDirMs = now
        _buttons.tryEmit(dir)
    }

    private fun deadzone(value: Float, threshold: Float): Float {
        if (abs(value) < threshold) return 0f
        // Smooth radial rescaling past deadzone for silky analog control
        val sign = if (value > 0f) 1f else -1f
        return sign * ((abs(value) - threshold) / (1f - threshold)).coerceIn(0f, 1f)
    }
}
