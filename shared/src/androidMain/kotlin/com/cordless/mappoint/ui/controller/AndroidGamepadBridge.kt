package com.cordless.mappoint.ui.controller

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs

object GamepadDetector {
    fun hasConnectedGamepad(): Boolean {
        val deviceIds = InputDevice.getDeviceIds()
        for (id in deviceIds) {
            val device = InputDevice.getDevice(id) ?: continue
            val sources = device.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (isGamepad || isJoystick) return true
        }
        return false
    }
}

/**
 * Android Activity-level hardware gamepad & D-pad bridge feeding [GamepadInputBus].
 * Eliminates D-pad double-fires (KEYCODE_DPAD_* vs AXIS_HAT_*) and suppresses stick pulses during map pan.
 */
object AndroidGamepadBridge {
    private var dpadUpHeld = false
    private var dpadDownHeld = false
    private var dpadLeftHeld = false
    private var dpadRightHeld = false
    private var hatXHeld = 0f
    private var hatYHeld = 0f

    private var lastStickNavMs = 0L
    private var lastHatX = 0f
    private var lastHatY = 0f

    fun syncInitialConnection() {
        GamepadInputBus.setControllerActive(GamepadDetector.hasConnectedGamepad())
    }

    private fun pushDpadVector() {
        val kx = (if (dpadRightHeld) 1f else 0f) - (if (dpadLeftHeld) 1f else 0f)
        val ky = (if (dpadDownHeld) 1f else 0f) - (if (dpadUpHeld) 1f else 0f)
        val x = if (kx != 0f) kx else hatXHeld
        val y = if (ky != 0f) ky else hatYHeld
        GamepadInputBus.updateDpadVector(Offset(x, y))
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val sources = event.source or (event.device?.sources ?: 0)
        val isControllerSource =
            (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK

        if (isControllerSource) {
            GamepadInputBus.setControllerActive(true)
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
            KeyEvent.KEYCODE_BUTTON_SELECT -> GamepadButton.SELECT
            else -> null
        } ?: return false

        if (!isControllerSource && !GamepadInputBus.isControllerActive.value &&
            mapped in listOf(GamepadButton.UP, GamepadButton.DOWN, GamepadButton.LEFT, GamepadButton.RIGHT)
        ) {
            return false
        }

        if (event.action == KeyEvent.ACTION_UP) {
            when (mapped) {
                GamepadButton.UP -> dpadUpHeld = false
                GamepadButton.DOWN -> dpadDownHeld = false
                GamepadButton.LEFT -> dpadLeftHeld = false
                GamepadButton.RIGHT -> dpadRightHeld = false
                else -> {}
            }
            pushDpadVector()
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
            pushDpadVector()
            val now = SystemClock.uptimeMillis()
            if (event.repeatCount > 0) {
                GamepadInputBus.emitDirectionalDedup(mapped, minIntervalMs = 220L, nowMs = now)
            } else {
                GamepadInputBus.emitDirectionalDedup(mapped, minIntervalMs = 160L, nowMs = now)
            }
            return true
        }

        if (event.repeatCount > 0) return true
        GamepadInputBus.emitButton(mapped)
        return true
    }

    fun handleMotionEvent(ev: MotionEvent): Boolean {
        val isJoy = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!isJoy || ev.action != MotionEvent.ACTION_MOVE) return false

        val dz = GamepadInputBus.stickDeadzone.coerceIn(0.08f, 0.30f)
        val lx = GamepadInputBus.deadzone(ev.getAxisValue(MotionEvent.AXIS_X), dz)
        val ly = GamepadInputBus.deadzone(ev.getAxisValue(MotionEvent.AXIS_Y), dz)
        val rx = GamepadInputBus.deadzone(ev.getAxisValue(MotionEvent.AXIS_Z), (dz + 0.02f).coerceAtMost(0.32f))
        val ry = GamepadInputBus.deadzone(ev.getAxisValue(MotionEvent.AXIS_RZ), (dz + 0.02f).coerceAtMost(0.32f))

        val lTrig = maxOf(
            ev.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            ev.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        val rTrig = maxOf(
            ev.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            ev.getAxisValue(MotionEvent.AXIS_GAS)
        )
        val trigZoom = GamepadInputBus.deadzone(rTrig - lTrig, 0.10f)
        val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)

        // Only flip into controller mode when an actual non-zero stick/trigger/hat movement occurs
        // (avoids noisy idle joystick motion events hijacking touch mode on dual-screen handhelds!)
        if (abs(lx) > 0f || abs(ly) > 0f || abs(rx) > 0f || abs(ry) > 0f || abs(trigZoom) > 0f || abs(hatX) > 0.5f || abs(hatY) > 0.5f) {
            GamepadInputBus.setControllerActive(true)
        }

        GamepadInputBus.updateLeftStick(Offset(lx, ly))
        GamepadInputBus.updateRightStick(Offset(rx, ry))
        GamepadInputBus.updateTriggerZoom(trigZoom)

        hatXHeld = if (abs(hatX) > 0.5f) (if (hatX > 0f) 1f else -1f) else 0f
        hatYHeld = if (abs(hatY) > 0.5f) (if (hatY > 0f) 1f else -1f) else 0f
        pushDpadVector()

        val now = SystemClock.uptimeMillis()
        if (hatX < -0.5f && lastHatX >= -0.5f && !dpadLeftHeld) GamepadInputBus.emitDirectionalDedup(GamepadButton.LEFT, 180L, now)
        if (hatX > 0.5f && lastHatX <= 0.5f && !dpadRightHeld) GamepadInputBus.emitDirectionalDedup(GamepadButton.RIGHT, 180L, now)
        if (hatY < -0.5f && lastHatY >= -0.5f && !dpadUpHeld) GamepadInputBus.emitDirectionalDedup(GamepadButton.UP, 180L, now)
        if (hatY > 0.5f && lastHatY <= 0.5f && !dpadDownHeld) GamepadInputBus.emitDirectionalDedup(GamepadButton.DOWN, 180L, now)
        lastHatX = hatX
        lastHatY = hatY

        if (!GamepadInputBus.analogMapPanActive) {
            if (now - lastStickNavMs > 220L) {
                when {
                    lx > 0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.RIGHT, 160L, now); lastStickNavMs = now }
                    lx < -0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.LEFT, 160L, now); lastStickNavMs = now }
                    ly > 0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.DOWN, 160L, now); lastStickNavMs = now }
                    ly < -0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.UP, 160L, now); lastStickNavMs = now }
                }
            }
        }
        return true
    }
}
