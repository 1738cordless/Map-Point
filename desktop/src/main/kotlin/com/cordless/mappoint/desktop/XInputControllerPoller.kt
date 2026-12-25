package com.cordless.mappoint.desktop

import androidx.compose.ui.geometry.Offset
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Structure
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Native Windows XInput (xinput1_4.dll / xinput1_3.dll / xinput9_1_0.dll) 60Hz controller poller.
 * Feeds Xbox, ROG Ally, Legion Go, Steam Deck (Windows), and 8BitDo controllers straight into
 * the shared [GamepadInputBus] for 1:1 parity with Android handhelds.
 */
object XInputControllerPoller {

    private interface XInputLib : Library {
        fun XInputGetState(dwUserIndex: Int, pState: XInputState): Int
    }

    @Structure.FieldOrder("wButtons", "bLeftTrigger", "bRightTrigger", "sThumbLX", "sThumbLY", "sThumbRX", "sThumbRY")
    open class XInputGamepad : Structure() {
        @JvmField var wButtons: Short = 0
        @JvmField var bLeftTrigger: Byte = 0
        @JvmField var bRightTrigger: Byte = 0
        @JvmField var sThumbLX: Short = 0
        @JvmField var sThumbLY: Short = 0
        @JvmField var sThumbRX: Short = 0
        @JvmField var sThumbRY: Short = 0
    }

    @Structure.FieldOrder("dwPacketNumber", "Gamepad")
    open class XInputState : Structure() {
        @JvmField var dwPacketNumber: Int = 0
        @JvmField var Gamepad: XInputGamepad = XInputGamepad()
    }

    private const val DPAD_UP = 0x0001
    private const val DPAD_DOWN = 0x0002
    private const val DPAD_LEFT = 0x0004
    private const val DPAD_RIGHT = 0x0008
    private const val BTN_START = 0x0010
    private const val BTN_BACK = 0x0020
    private const val BTN_LB = 0x0100
    private const val BTN_RB = 0x0200
    private const val BTN_A = 0x1000
    private const val BTN_B = 0x2000
    private const val BTN_X = 0x4000
    private const val BTN_Y = 0x8000

    @Volatile
    private var running = false

    private fun loadXInput(): XInputLib? {
        val libs = listOf("xinput1_4", "xinput1_3", "xinput9_1_0")
        for (name in libs) {
            val loaded = runCatching { Native.load(name, XInputLib::class.java) }.getOrNull()
            if (loaded != null) return loaded
        }
        return null
    }

    fun start() {
        if (running) return
        val lib = loadXInput() ?: return
        running = true

        thread(name = "MapPoint-XInput", isDaemon = true) {
            val state = XInputState()
            var prevButtons = 0
            var lastStickNavMs = 0L
            var lastDpadRepeatMs = 0L
            var activeSlot = -1

            while (running) {
                try {
                    var connected = false
                    var slotToRead = activeSlot

                    if (slotToRead >= 0) {
                        if (lib.XInputGetState(slotToRead, state) == 0) {
                            connected = true
                        } else {
                            activeSlot = -1
                            slotToRead = -1
                        }
                    }

                    if (!connected) {
                        for (i in 0..3) {
                            if (lib.XInputGetState(i, state) == 0) {
                                activeSlot = i
                                connected = true
                                break
                            }
                        }
                    }

                    if (!connected) {
                        if (prevButtons != 0) {
                            prevButtons = 0
                            GamepadInputBus.updateLeftStick(Offset.Zero)
                            GamepadInputBus.updateRightStick(Offset.Zero)
                            GamepadInputBus.updateDpadVector(Offset.Zero)
                            GamepadInputBus.updateTriggerZoom(0f)
                        }
                        Thread.sleep(250)
                        continue
                    }

                    val gp = state.Gamepad
                    val buttons = gp.wButtons.toInt() and 0xFFFF
                    val dz = GamepadInputBus.stickDeadzone.coerceIn(0.08f, 0.30f)
                    val lx = GamepadInputBus.deadzone(gp.sThumbLX / 32767f, dz)
                    // XInput Y is +up, Compose screen Y is +down
                    val ly = GamepadInputBus.deadzone(-gp.sThumbLY / 32767f, dz)
                    val rx = GamepadInputBus.deadzone(gp.sThumbRX / 32767f, (dz + 0.02f).coerceAtMost(0.32f))
                    val ry = GamepadInputBus.deadzone(-gp.sThumbRY / 32767f, (dz + 0.02f).coerceAtMost(0.32f))
                    val lTrig = (gp.bLeftTrigger.toInt() and 0xFF) / 255f
                    val rTrig = (gp.bRightTrigger.toInt() and 0xFF) / 255f
                    val trigZoom = GamepadInputBus.deadzone(rTrig - lTrig, 0.10f)

                    if (buttons != 0 || abs(lx) > 0f || abs(ly) > 0f || abs(rx) > 0f || abs(ry) > 0f || abs(trigZoom) > 0f) {
                        GamepadInputBus.setControllerActive(true)
                    }

                    GamepadInputBus.updateLeftStick(Offset(lx, ly))
                    GamepadInputBus.updateRightStick(Offset(rx, ry))
                    GamepadInputBus.updateTriggerZoom(trigZoom)

                    val dx = (if ((buttons and DPAD_RIGHT) != 0) 1f else 0f) - (if ((buttons and DPAD_LEFT) != 0) 1f else 0f)
                    val dy = (if ((buttons and DPAD_DOWN) != 0) 1f else 0f) - (if ((buttons and DPAD_UP) != 0) 1f else 0f)
                    GamepadInputBus.updateDpadVector(Offset(dx, dy))

                    val now = System.currentTimeMillis()
                    val pressed = buttons and prevButtons.inv()

                    if ((pressed and BTN_A) != 0) GamepadInputBus.emitButton(GamepadButton.A)
                    if ((pressed and BTN_B) != 0) GamepadInputBus.emitButton(GamepadButton.B)
                    if ((pressed and BTN_X) != 0) GamepadInputBus.emitButton(GamepadButton.X)
                    if ((pressed and BTN_Y) != 0) GamepadInputBus.emitButton(GamepadButton.Y)
                    if ((pressed and BTN_LB) != 0) GamepadInputBus.emitButton(GamepadButton.LB)
                    if ((pressed and BTN_RB) != 0) GamepadInputBus.emitButton(GamepadButton.RB)
                    if ((pressed and BTN_START) != 0) GamepadInputBus.emitButton(GamepadButton.START)
                    if ((pressed and BTN_BACK) != 0) GamepadInputBus.emitButton(GamepadButton.SELECT)

                    // Single-step D-pad rising edges + gentle held repeat (220ms)
                    if ((pressed and DPAD_UP) != 0) { GamepadInputBus.emitDirectionalDedup(GamepadButton.UP, 160L, now); lastDpadRepeatMs = now }
                    if ((pressed and DPAD_DOWN) != 0) { GamepadInputBus.emitDirectionalDedup(GamepadButton.DOWN, 160L, now); lastDpadRepeatMs = now }
                    if ((pressed and DPAD_LEFT) != 0) { GamepadInputBus.emitDirectionalDedup(GamepadButton.LEFT, 160L, now); lastDpadRepeatMs = now }
                    if ((pressed and DPAD_RIGHT) != 0) { GamepadInputBus.emitDirectionalDedup(GamepadButton.RIGHT, 160L, now); lastDpadRepeatMs = now }

                    if (pressed == 0 && (dx != 0f || dy != 0f) && now - lastDpadRepeatMs > 230L) {
                        when {
                            dy < 0f -> GamepadInputBus.emitDirectionalDedup(GamepadButton.UP, 210L, now)
                            dy > 0f -> GamepadInputBus.emitDirectionalDedup(GamepadButton.DOWN, 210L, now)
                            dx < 0f -> GamepadInputBus.emitDirectionalDedup(GamepadButton.LEFT, 210L, now)
                            dx > 0f -> GamepadInputBus.emitDirectionalDedup(GamepadButton.RIGHT, 210L, now)
                        }
                        lastDpadRepeatMs = now
                    }

                    // Discrete left-stick menu navigation ONLY when not panning the map
                    if (!GamepadInputBus.analogMapPanActive && now - lastStickNavMs > 220L) {
                        when {
                            lx > 0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.RIGHT, 160L, now); lastStickNavMs = now }
                            lx < -0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.LEFT, 160L, now); lastStickNavMs = now }
                            ly > 0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.DOWN, 160L, now); lastStickNavMs = now }
                            ly < -0.65f -> { GamepadInputBus.emitDirectionalDedup(GamepadButton.UP, 160L, now); lastStickNavMs = now }
                        }
                    }

                    prevButtons = buttons
                    Thread.sleep(16)
                } catch (_: Throwable) {
                    Thread.sleep(250)
                }
            }
        }
    }

    fun stop() {
        running = false
    }
}
