package com.example.singwithme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.model.SingSessionState

/**
 * Audio I/O Hardware Routing Patchbay
 * - Uses StudioCard (12dp radius) & concentric IoInputCard (8dp radius)
 * - Uses StudioResponsiveHeaderRow so Output Monitor header & telemetry badge never collide on narrow phones
 */
@Composable
fun AudioRoutingSection(
    state: SingSessionState,
    onSelectInputDevice: (String?) -> Unit,
    onSelectOutputDevice: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors

    StudioCard(
        modifier = modifier,
        padding = StudioTokens.SpaceMD
    ) {
        // Header: Title + ROUTED & SAFE status badge
        StudioResponsiveHeaderRow(
            leading = {
                Text(
                    text = "AUDIO I/O ROUTING",
                    style = StudioTokens.SectionTitleStyle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailing = {
                StudioBadge(
                    text = if (state.isOutputDeviceConnected) "ROUTED & SAFE" else "OUTPUT REQUIRED",
                    containerColor = if (state.isOutputDeviceConnected) colors.success else colors.warningRed,
                    contentColor = if (state.isOutputDeviceConnected) colors.onSuccess else Color.White
                )
            }
        )

        // 1. INPUT HARDWARE (MICROPHONE)
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "INPUT HARDWARE (MICROPHONE)",
                color = colors.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.5.sp
            )

            val inputDevices = state.availableInputDevices
            val inputScroll = rememberScrollState()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(inputScroll),
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                if (inputDevices.isEmpty()) {
                    IoInputCard(
                        name = state.selectedInputDevice?.name ?: "Built-in Mic",
                        typeLabel = "BUILT-IN",
                        icon = "🎙️",
                        isSelected = true,
                        onClick = {}
                    )
                } else {
                    inputDevices.forEach { device ->
                        val isSelected = state.selectedInputDevice?.id == device.id
                        val icon = when {
                            device.name.contains("headset", ignoreCase = true) ||
                                device.name.contains("h2w", ignoreCase = true) -> "🎧"
                            device.name.contains("usb", ignoreCase = true) -> "🔌"
                            device.isBluetooth -> "📶"
                            else -> "🎙️"
                        }
                        val typeLabel = when {
                            device.name.contains("headset", ignoreCase = true) ||
                                device.name.contains("h2w", ignoreCase = true) -> "HEADSET"
                            device.isBluetooth -> "BLUETOOTH"
                            device.name.contains("usb", ignoreCase = true) -> "USB AUDIO"
                            else -> "BUILT-IN"
                        }

                        IoInputCard(
                            name = device.name,
                            typeLabel = typeLabel,
                            icon = icon,
                            isSelected = isSelected,
                            onClick = { onSelectInputDevice(device.id) }
                        )
                    }
                }
            }
        }

        // Divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant.copy(alpha = 0.5f))
        )

        // 2. OUTPUT MONITOR
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            StudioResponsiveHeaderRow(
                leading = {
                    Text(
                        text = "OUTPUT MONITOR",
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                },
                trailing = {
                    Text(
                        text = if (state.isAudioJackConnected) "<10ms WIRED"
                        else if (state.isBluetoothConnected) "WIRELESS BT SYNC"
                        else if (state.isOutputDeviceConnected) "SYSTEM AUDIO OUT"
                        else "NO MONITOR DETECTED",
                        color = if (state.isOutputDeviceConnected) colors.accentSecondary else colors.warningRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )

            val outputDevices = state.availableOutputDevices
            val outputScroll = rememberScrollState()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(outputScroll),
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                if (outputDevices.isEmpty()) {
                    val outName = state.connectedDeviceName ?: if (state.isAudioJackConnected) "h2w" else "System Output"
                    val outTypeLabel = if (state.isAudioJackConnected) "LOW LATENCY JACK"
                    else if (state.isBluetoothConnected) "BLUETOOTH A2DP"
                    else if (state.isOutputDeviceConnected) "SYSTEM AUDIO"
                    else "SPEAKER (MUTED)"
                    IoInputCard(
                        name = outName,
                        typeLabel = outTypeLabel,
                        icon = if (state.isAudioJackConnected) "⚡" else "🔊",
                        isSelected = state.isOutputDeviceConnected,
                        onClick = {}
                    )
                } else {
                    outputDevices.forEach { device ->
                        val isSelected = state.selectedOutputDevice?.id == device.id ||
                            (state.selectedOutputDevice == null && state.connectedDeviceName == device.name)
                        val icon = when {
                            device.name.contains("headphone", ignoreCase = true) ||
                                device.name.contains("headset", ignoreCase = true) ||
                                device.name.contains("h2w", ignoreCase = true) -> "🎧"
                            device.name.contains("usb", ignoreCase = true) ||
                                device.name.contains("dac", ignoreCase = true) -> "🔌"
                            device.isBluetooth -> "📶"
                            device.name.contains("jack", ignoreCase = true) -> "⚡"
                            else -> "🔊"
                        }
                        val typeLabel = when {
                            device.name.contains("headphone", ignoreCase = true) ||
                                device.name.contains("headset", ignoreCase = true) ||
                                device.name.contains("h2w", ignoreCase = true) -> "HEADPHONES"
                            device.isBluetooth -> "BLUETOOTH"
                            device.name.contains("usb", ignoreCase = true) -> "USB AUDIO"
                            device.isWiredJack -> "WIRED JACK"
                            else -> "SYSTEM OUT"
                        }

                        IoInputCard(
                            name = device.name,
                            typeLabel = typeLabel,
                            icon = icon,
                            isSelected = isSelected,
                            onClick = { onSelectOutputDevice(device.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IoInputCard(
    name: String,
    typeLabel: String,
    icon: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = SingTheme.colors
    val borderColor = if (isSelected) colors.accentPrimary else colors.outlineVariant
    val shape = RoundedCornerShape(StudioTokens.RadiusElement)

    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .widthIn(min = 112.dp, max = 148.dp)
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(if (isSelected) colors.accentPrimary.copy(alpha = 0.08f) else colors.surfaceContainer)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = StudioTokens.SpaceMD, vertical = StudioTokens.SpaceSM)
    ) {
        Text(text = icon, fontSize = 14.sp)
        Text(
            text = name,
            color = colors.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = typeLabel,
            color = if (isSelected) colors.accentPrimary else colors.textMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
