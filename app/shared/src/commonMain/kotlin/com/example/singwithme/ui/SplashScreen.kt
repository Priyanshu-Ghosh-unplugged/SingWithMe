package com.example.singwithme.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import singwithme.app.shared.generated.resources.Res
import singwithme.app.shared.generated.resources.splash_logo

/**
 * High-end pro-audio splash screen adhering to modern DAW standards (Ableton, BandLab).
 * Features smooth entry animations, cyan/purple glow pulse, real-time buffer progress,
 * and seamless transition into the live mixing console.
 */
@Composable
fun SplashScreen(
    onDismiss: () -> Unit,
) {
    val scaleAnim = remember { Animatable(0.82f) }
    val alphaAnim = remember { Animatable(0f) }
    val contentAlphaAnim = remember { Animatable(0f) }
    var progress by remember { mutableStateOf(0f) }
    var statusText by remember { mutableStateOf("INITIALIZING AUDIO ENGINE...") }

    // Pulsing halo glow animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulseHalo")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )

    // Coordinated launch animation and DSP initialization sequence
    LaunchedEffect(Unit) {
        // Phase 1: Smooth icon scale & fade entrance
        scaleAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
        alphaAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 500, easing = LinearEasing)
        )
        contentAlphaAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 400, easing = LinearEasing)
        )

        // Phase 2: Audio engine startup simulation
        delay(200)
        progress = 0.35f
        statusText = "CALIBRATING DSP BUFFERS & FILTERS..."

        delay(350)
        progress = 0.70f
        statusText = "INITIALIZING LOW-LATENCY ROUTING..."

        delay(350)
        progress = 1.0f
        statusText = "PRO STUDIO READY"

        // Short hold at 100% before transition
        delay(300)
        // Fade out
        alphaAnim.animateTo(0f, tween(250, easing = LinearEasing))
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1E2235), // Studio deep center
                        Color(0xFF101420), // Dark slate pro mid
                        Color(0xFF0A0D14)  // Outer edge
                    ),
                    center = Offset.Unspecified,
                    radius = 1200f
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Allow instant skip on click
                onDismiss()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(24.dp)
                .alpha(alphaAnim.value)
        ) {
            // Icon with glowing ambient halo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(190.dp)
            ) {
                // Cyan / Purple Neon Ambient Glow Ring
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .scale(haloScale)
                        .alpha(haloAlpha)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF6366F1).copy(alpha = 0.45f), // Indigo/Purple
                                    Color(0xFF00E5FF).copy(alpha = 0.30f), // Neon Cyan
                                    Color.Transparent
                                )
                            )
                        )
                )

                // High-fidelity App Icon Chassis
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .scale(scaleAnim.value)
                        .shadow(24.dp, RoundedCornerShape(32.dp), spotColor = Color(0xFF00E5FF).copy(alpha = 0.35f))
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1C2233),
                                    Color(0xFF121622)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.splash_logo),
                        contentDescription = "SingWithMe Studio Logo",
                        modifier = Modifier
                            .size(108.dp)
                            .padding(4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Studio Typography Branding
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(contentAlphaAnim.value)
            ) {
                Text(
                    text = "SING WITH ME",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 4.sp,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "PRO VOCAL DSP & LIVE MONITORING CONSOLE",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                    color = Color(0xFF00E5FF).copy(alpha = 0.85f)
                )
            }

            Spacer(modifier = Modifier.height(44.dp))

            // Pro-Audio Rack Initialization Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(260.dp)
                    .alpha(contentAlphaAnim.value)
            ) {
                // Status line with live pulsing LED
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (progress >= 1f) Color(0xFF10B981) else Color(0xFF00E5FF)
                            )
                            .shadow(4.dp, CircleShape, spotColor = Color(0xFF00E5FF))
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = statusText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Sleek DAW Progress Track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF1E293B))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF3B82F6), // Blue
                                        Color(0xFF00E5FF), // Cyan
                                        Color(0xFFA855F7)  // Purple
                                    )
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Tap to skip notice
                Text(
                    text = "TAP ANYWHERE TO ENTER",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.5.sp,
                    color = Color(0xFF64748B).copy(alpha = 0.7f)
                )
            }
        }
    }
}
