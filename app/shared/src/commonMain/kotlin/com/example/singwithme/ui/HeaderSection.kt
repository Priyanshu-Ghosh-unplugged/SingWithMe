package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.model.AlertBanner
import com.example.singwithme.model.SingSessionState
import org.jetbrains.compose.resources.painterResource
import singwithme.app.shared.generated.resources.Res
import singwithme.app.shared.generated.resources.app_icon

/**
 * Overflow-safe Minimalist Studio Top Nav Bar:
 * - Bounded Brand cluster with ellipsis protection
 * - Dedicated Light/Dark Theme toggle right in the header (@impeccable)
 * - Accessible Mic On/Off switch with >= 36dp touch height
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeaderSection(
    state: SingSessionState,
    onDismissAlert: () -> Unit,
    onRequestPermission: () -> Unit,
    onToggleMic: () -> Unit = {},
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val colors = SingTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = StudioTokens.SpaceLG, vertical = StudioTokens.SpaceSM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
    ) {
        // --- TOP NAVIGATION BAR ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: App Logo + Live Status Dot + Title + PRO Badge (bounded weight prevents overflow)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.app_icon),
                        contentDescription = "SingWithMe Studio Logo",
                        modifier = Modifier.size(22.dp)
                    )
                }

                LiveStatusDot(
                    isMicLive = state.isMicLive,
                    isOutputDeviceConnected = state.isOutputDeviceConnected
                )

                Text(
                    text = "SING WITH ME",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                StudioBadge(
                    text = "PRO",
                    containerColor = colors.surfaceContainer,
                    contentColor = colors.accentPrimary,
                    borderColor = colors.outlineVariant
                )
            }

            // Right: Compact Theme Switch + Mic On/Off Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioThemeToggle(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    compact = true
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .heightIn(min = StudioTokens.ControlHeightSM)
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(if (state.isMicLive) colors.success.copy(alpha = 0.16f) else colors.surfaceContainer)
                        .border(
                            width = 1.dp,
                            color = if (state.isMicLive) colors.success else colors.outlineVariant,
                            shape = RoundedCornerShape(StudioTokens.RadiusElement)
                        )
                        .clickable(onClick = onToggleMic)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (state.isMicLive) colors.success else colors.outline.copy(alpha = 0.35f)),
                        contentAlignment = if (state.isMicLive) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (state.isMicLive) Color.White else colors.textSecondary)
                        )
                    }

                    Text(
                        text = if (state.isMicLive) "MIC ON" else "MIC OFF",
                        color = if (state.isMicLive) colors.success else colors.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // --- Alert Banner (if any) ---
        AnimatedVisibility(
            visible = state.alertBanner != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val alert = state.alertBanner
            val bannerBg = when (alert) {
                is AlertBanner.SpeakerLost -> colors.accentTertiaryContainer.copy(alpha = 0.18f)
                is AlertBanner.CallInterrupted -> colors.accentSecondaryContainer.copy(alpha = 0.18f)
                is AlertBanner.MicPermissionRequired -> colors.accentPrimaryContainer.copy(alpha = 0.15f)
                is AlertBanner.ClippingWarning -> colors.accentTertiaryContainer.copy(alpha = 0.18f)
                null -> Color.Transparent
            }
            val bannerBorder = when (alert) {
                is AlertBanner.SpeakerLost, is AlertBanner.ClippingWarning -> colors.warningRed
                is AlertBanner.CallInterrupted -> colors.accentSecondary
                is AlertBanner.MicPermissionRequired -> colors.accentPrimary
                null -> Color.Transparent
            }
            val bannerText = when (alert) {
                is AlertBanner.SpeakerLost -> "⚠️ Audio output disconnected! Live mic auto-muted to prevent feedback."
                is AlertBanner.CallInterrupted -> "📞 Audio focus interrupted for phone call."
                is AlertBanner.MicPermissionRequired -> "🎤 Microphone permission required for live singing & monitoring."
                is AlertBanner.ClippingWarning -> "⚠️ Input clipping detected! Reduce mic gain slightly."
                null -> ""
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                    .background(bannerBg)
                    .border(1.dp, bannerBorder, RoundedCornerShape(StudioTokens.RadiusElement))
                    .padding(StudioTokens.SpaceMD),
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bannerText,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(StudioTokens.RadiusInner))
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusInner))
                            .clickable(onClick = onDismissAlert),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✕",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (alert is AlertBanner.MicPermissionRequired) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        StudioButton(
                            text = "GRANT MICROPHONE PERMISSION",
                            onClick = onRequestPermission,
                            size = StudioButtonSize.SM,
                            variant = StudioButtonVariant.PRIMARY
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStatusDot(
    isMicLive: Boolean,
    isOutputDeviceConnected: Boolean
) {
    val colors = SingTheme.colors
    if (isMicLive) {
        val infiniteTransition = rememberInfiniteTransition()
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.5f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(800),
                repeatMode = RepeatMode.Reverse
            )
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(colors.accentTertiaryContainer.copy(alpha = pulseAlpha))
        )
    } else {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isOutputDeviceConnected) colors.success else colors.outline)
        )
    }
}
