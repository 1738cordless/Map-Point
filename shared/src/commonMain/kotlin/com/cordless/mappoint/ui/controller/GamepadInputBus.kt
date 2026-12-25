package com.cordless.mappoint.ui.controller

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
    START, SELECT
}

/**
 * Shared cross-platform hardware gamepad & D-pad input bus.
 * - On Android: fed by AndroidGamepadBridge (KeyEvent + MotionEvent).
 * - On Windows Desktop: fed by XInputControllerPoller (xinput1_4.dll) + keyboard shortcuts.
 */
object GamepadInputBus {
    private val _isControllerActive = MutableStateFlow(false)
    val isControllerActive: StateFlow<Boolean> = _isControllerActive.asStateFlow()

    /** Live configurable analog stick deadzone (0.10f..0.28f) — prevents handheld thumbstick drift! */
    @Volatile
    var stickDeadzone: Float = 0.16f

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

    private var lastDirButton: GamepadButton? = null
    private var lastDirMs: Long = 0L

    fun setControllerActive(active: Boolean) {
        _isControllerActive.value = active
    }

    fun updateLeftStick(offset: Offset) {
        _leftStick.value = offset
    }

    fun updateRightStick(offset: Offset) {
        _rightStick.value = offset
    }

    fun updateDpadVector(offset: Offset) {
        _dpadVector.value = offset
    }

    fun updateTriggerZoom(zoom: Float) {
        _triggerZoom.value = zoom
    }

    fun emitButton(button: GamepadButton) {
        _buttons.tryEmit(button)
    }

    fun emitDirectionalDedup(dir: GamepadButton, minIntervalMs: Long, nowMs: Long = System.currentTimeMillis()) {
        if (dir == lastDirButton && nowMs - lastDirMs < minIntervalMs) return
        lastDirButton = dir
        lastDirMs = nowMs
        _buttons.tryEmit(dir)
    }

    fun deadzone(value: Float, threshold: Float): Float {
        if (abs(value) < threshold) return 0f
        val sign = if (value > 0f) 1f else -1f
        return sign * ((abs(value) - threshold) / (1f - threshold)).coerceIn(0f, 1f)
    }
}
