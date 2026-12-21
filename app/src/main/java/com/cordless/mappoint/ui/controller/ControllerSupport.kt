package com.cordless.mappoint.ui.controller

import android.view.InputDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.ui.theme.MapPointColors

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

@Composable
fun ControllerHintPill(
    button: String,
    label: String,
    accentColor: Color = MapPointColors.InkPrimary,
    modifier: Modifier = Modifier
) {
    val isBumper = button.length > 1
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = if (isBumper) 28.dp else 20.dp, minHeight = 20.dp)
                .clip(if (isBumper) RoundedCornerShape(6.dp) else CircleShape)
                .background(MapPointColors.SurfaceInteractive)
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.65f),
                    shape = if (isBumper) RoundedCornerShape(6.dp) else CircleShape
                )
                .padding(horizontal = if (isBumper) 6.dp else 0.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = button,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = label,
            color = MapPointColors.InkSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
