package com.example.singwithme.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.model.SingSessionState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * Professional Studio Dual-Channel Waveform Meter Bridge & Transport Section.
 * - Concentric corner geometry: Container (12dp) -> Element (8dp) -> Inner (4dp)
 * - Overflow-safe channel & telemetry headers with tabular numerals ("tnum")
 * - Standardized StudioButton for MUTE/UNMUTE action (>= 38dp touch target)
 */
@Composable
fun HeroMicSection(
    state: SingSessionState,
    onToggleMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLive = state.isMicLive
    val inputRms = if (isLive) state.liveRmsLevel.coerceIn(0.0f, 1.0f) else 0.0f

    val gainMultiplier = (1.0f + (state.inputGainDb / 12.0f)).coerceIn(0.1f, 2.5f)
    val compMakeup = if (state.compressorState.isEnabled) (state.compressorState.makeupGainDb / 6.0f) else 0.0f
    val reverbTail = if (state.reverbState.isEnabled) state.reverbState.wetDryMix * 0.25f else 0.0f
    val outputRms = if (isLive && !state.isNoiseGateActive) {
        ((inputRms * gainMultiplier * 0.9f) + compMakeup * 0.1f + reverbTail * 0.15f).coerceIn(0.0f, 1.0f)
    } else 0.0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StudioTokens.SpaceLG, vertical = StudioTokens.SpaceXS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
    ) {
        LiveMicTransportCard(
            state = state,
            onToggleMic = onToggleMic
        )

        DualChannelMeterBridge(
            state = state,
            inputRms = inputRms,
            outputRms = outputRms
        )
    }
}

/**
 * Compact Live Mic & Mute Strip
 */
@Composable
fun LiveMicTransportCard(
    state: SingSessionState,
    onToggleMic: () -> Unit,
    livePulse: Float = 1f,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val isLive = state.isMicLive
    val isEnabled = state.isOutputDeviceConnected && state.hasMicPermission

    val borderColor = if (isLive) colors.accentTertiaryContainer else colors.outlineVariant
    val shape = RoundedCornerShape(StudioTokens.RadiusContainer)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onToggleMic
            )
            .padding(horizontal = StudioTokens.SpaceMD, vertical = StudioTokens.SpaceMD)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Status Icon & Details
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLive) colors.accentTertiaryContainer.copy(alpha = 0.2f * livePulse + 0.1f)
                            else colors.surfaceContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLive) "🎙️" else "🔇",
                        fontSize = 16.sp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when {
                                isLive -> "MIC IS LIVE"
                                !state.isOutputDeviceConnected -> "OUTPUT REQUIRED"
                                !state.hasMicPermission -> "PERMISSION NEEDED"
                                else -> "MIC STANDBY"
                            },
                            color = when {
                                isLive -> colors.accentTertiaryContainer
                                isEnabled -> colors.textPrimary
                                else -> colors.textMuted
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        StudioBadge(
                            text = if (isLive) "LIVE DSP" else "MUTED",
                            containerColor = if (isLive) colors.accentTertiaryContainer else colors.surfaceContainerHighest,
                            contentColor = if (isLive) colors.onTertiaryContainer else colors.textMuted
                        )
                    }

                    Text(
                        text = when {
                            isLive -> "Real-time DSP running • Tap to mute"
                            !state.isOutputDeviceConnected -> "Connect Wired Headset / BT to unmute"
                            !state.hasMicPermission -> "Microphone permission required"
                            else -> "Vocal engine ready • Tap to engage"
                        },
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: Tactile MUTE / UNMUTE Action Button
            StudioButton(
                text = if (isLive) "MUTE" else if (isEnabled) "UNMUTE" else "LOCKED",
                onClick = onToggleMic,
                size = StudioButtonSize.MD,
                variant = when {
                    isLive -> StudioButtonVariant.DANGER
                    isEnabled -> StudioButtonVariant.PRIMARY
                    else -> StudioButtonVariant.SECONDARY
                }
            )
        }
    }
}

/**
 * Dual-Channel OLED Meter Bridge
 */
@Composable
fun DualChannelMeterBridge(
    state: SingSessionState,
    inputRms: Float,
    outputRms: Float,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val outerShape = RoundedCornerShape(StudioTokens.RadiusContainer)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(colors.surfaceContainerLowest)
            .border(1.dp, colors.outlineVariant, outerShape)
            .padding(StudioTokens.SpaceMD)
    ) {
        val isDesktop = maxWidth >= 640.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
        ) {
            // Jack Telemetry Header (overflow-safe)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "⚡", fontSize = 12.sp)
                    Text(
                        text = if (state.isAudioJackConnected) "AUDIO JACK: h2w"
                        else if (state.isBluetoothConnected) "OUTPUT: BT MONITOR"
                        else "AUDIO JACK: DISCONNECTED",
                        color = colors.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StudioBadge(
                    text = if (state.isAudioJackConnected) "<10ms Low Latency"
                    else if (state.isBluetoothConnected) "BT Wireless Sync"
                    else "Output Required",
                    containerColor = if (state.isOutputDeviceConnected) colors.success else colors.warningRed,
                    contentColor = if (state.isOutputDeviceConnected) colors.onSuccess else Color.White
                )
            }

            if (isDesktop) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
                ) {
                    ExactImageWaveformCard(
                        channelTitle = "CH 1 • MIC INPUT",
                        channelSub = "ANALOG IN",
                        dbLevel = if (state.isMicLive) state.livePeakDb.toInt() else -26,
                        rms = inputRms,
                        phaseMultiplier = 1.0f,
                        phaseOffset = 0f,
                        isInput = true,
                        isGateActive = state.isNoiseGateActive && state.isMicLive,
                        isLive = state.isMicLive,
                        modifier = Modifier.weight(1f)
                    )
                    ExactImageWaveformCard(
                        channelTitle = "CH 2 • MASTER OUT",
                        channelSub = "DSP PROCESSED",
                        dbLevel = if (state.isMicLive) (state.livePeakDb + state.inputGainDb).coerceAtMost(0f).toInt() else -26,
                        rms = outputRms,
                        phaseMultiplier = 1.12f,
                        phaseOffset = 0.5f,
                        isInput = false,
                        isGateActive = false,
                        isLive = state.isMicLive,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                ExactImageWaveformCard(
                    channelTitle = "CH 1 • MIC INPUT",
                    channelSub = "ANALOG IN",
                    dbLevel = if (state.isMicLive) state.livePeakDb.toInt() else -26,
                    rms = inputRms,
                    phaseMultiplier = 1.0f,
                    phaseOffset = 0f,
                    isInput = true,
                    isGateActive = state.isNoiseGateActive && state.isMicLive,
                    isLive = state.isMicLive,
                    modifier = Modifier.fillMaxWidth()
                )
                ExactImageWaveformCard(
                    channelTitle = "CH 2 • MASTER OUT",
                    channelSub = "DSP PROCESSED",
                    dbLevel = if (state.isMicLive) (state.livePeakDb + state.inputGainDb).coerceAtMost(0f).toInt() else -26,
                    rms = outputRms,
                    phaseMultiplier = 1.12f,
                    phaseOffset = 0.5f,
                    isInput = false,
                    isGateActive = false,
                    isLive = state.isMicLive,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Dual-Waveform Vertical Pill-Bar Card with horizontal Cyan -> Blue -> Purple gradient
 */
@Composable
fun ExactImageWaveformCard(
    channelTitle: String,
    channelSub: String,
    dbLevel: Int,
    rms: Float,
    phaseMultiplier: Float = 1.0f,
    phaseOffset: Float = 0f,
    isInput: Boolean,
    isGateActive: Boolean,
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val cardShape = RoundedCornerShape(StudioTokens.RadiusElement)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, cardShape)
            .padding(StudioTokens.SpaceMD),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
    ) {
        // Channel header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isInput) colors.accentPrimary else colors.accentSecondary)
                )
                Text(
                    text = "$channelTitle [$channelSub]",
                    color = colors.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "$dbLevel dB",
                color = if (isInput) colors.accentPrimary else colors.accentSecondary,
                style = StudioTokens.TelemetryValueStyle,
                maxLines = 1,
                softWrap = false
            )
        }

        // Waveform Canvas
        val wavePhaseState = if (isLive) {
            val infiniteTransition = rememberInfiniteTransition()
            infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = (2 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(1400, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            remember { mutableFloatStateOf(0f) }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(StudioTokens.RadiusInner))
                .background(colors.waveformBg)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val wavePhase = wavePhaseState.value * phaseMultiplier + phaseOffset
                val w = size.width
                val h = size.height
                val centerY = h / 2f

                val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 4f), 0f)
                drawLine(
                    color = colors.outlineVariant.copy(alpha = 0.35f),
                    start = Offset(0f, centerY),
                    end = Offset(w, centerY),
                    strokeWidth = 1f,
                    pathEffect = dash
                )

                val gradientBrush = Brush.horizontalGradient(
                    colors = listOf(
                        colors.waveformGradientStart,
                        Color(0xFF38BDF8),
                        colors.waveformGradientMid,
                        Color(0xFF8B5CF6),
                        colors.waveformGradientEnd
                    ),
                    startX = 0f,
                    endX = w
                )

                val barSpacing = 7.dp.toPx()
                val barWidth = 3.dp.toPx()
                val numBars = (w / barSpacing).toInt().coerceAtLeast(16)

                for (i in 0 until numBars) {
                    val xFraction = i.toFloat() / (numBars - 1)
                    val x = i * barSpacing + (barSpacing / 2f)
                    if (x > w) break

                    val p1 = exp(-((xFraction - 0.22f) * (xFraction - 0.22f)) / 0.006f) * 0.88f
                    val p2 = exp(-((xFraction - 0.42f) * (xFraction - 0.42f)) / 0.012f) * 0.42f
                    val p3 = exp(-((xFraction - 0.74f) * (xFraction - 0.74f)) / 0.007f) * 0.94f
                    val p4 = exp(-((xFraction - 0.94f) * (xFraction - 0.94f)) / 0.015f) * 0.48f

                    val alt = if (i % 2 == 0) 1.0f else 0.72f
                    val combinedEnvelope = max(max(p1, p2), max(p3, p4)) * alt

                    val dynamicWave = if (isLive && !isGateActive) {
                        val ripple = sin(xFraction * 14f + wavePhase) * 0.25f + cos(xFraction * 8f - wavePhase * 1.3f) * 0.15f
                        val activeScale = 0.35f + rms * 1.1f
                        ((combinedEnvelope + ripple) * activeScale).coerceIn(0.08f, 1.0f)
                    } else {
                        (combinedEnvelope * 0.28f).coerceIn(0.06f, 0.45f)
                    }

                    val barHeight = max(4.dp.toPx(), dynamicWave * (h * 0.88f))
                    val topY = centerY - (barHeight / 2f)
                    val bottomY = centerY + (barHeight / 2f)

                    drawLine(
                        brush = gradientBrush,
                        start = Offset(x, topY),
                        end = Offset(x, bottomY),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 12-Segment Horizontal LED Meter Ladder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val activeSegments = if (isLive && !isGateActive) {
                ((rms * 12).toInt() + 4).coerceIn(1, 12)
            } else 2

            for (seg in 1..12) {
                val isLit = seg <= activeSegments
                val segColor = when {
                    !isLit -> colors.surfaceContainerHighest
                    seg > 10 -> colors.accentTertiaryContainer
                    seg > 8 -> colors.accentSecondaryContainer
                    isInput -> colors.accentPrimaryContainer
                    else -> colors.accentSecondary
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(segColor)
                )
            }
        }
    }
}
