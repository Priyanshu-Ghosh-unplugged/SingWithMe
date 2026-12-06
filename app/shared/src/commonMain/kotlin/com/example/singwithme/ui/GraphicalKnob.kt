package com.example.singwithme.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-precision interactive rotary graphical knob.
 *
 * Supports intuitive vertical drag gestures to twist the knob clockwise (increase)
 * or counter-clockwise (decrease) with visual arc feedback, glowing indicator pointer,
 * double-tap to reset to default value, and real-time value label.
 */
@Composable
fun GraphicalKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    label: String,
    valueDisplay: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    activeColor: Color? = null,
    defaultValue: Float = 0.0f
) {
    val colors = SingTheme.colors
    val effectiveColor = activeColor ?: colors.accentPrimary
    val totalRange = (range.endInclusive - range.start).coerceAtLeast(0.001f)
    val fraction = ((value - range.start) / totalRange).coerceIn(0.0f, 1.0f)

    // Rotary angles: 135 deg (bottom-left) to 405 deg (270 deg sweep to bottom-right)
    val startAngle = 135f
    val sweepAngle = 270f
    val currentAngle = startAngle + fraction * sweepAngle

    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Rotary Knob Canvas with Drag Gesture Detection
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(range) {
                    detectTapGestures(
                        onDoubleTap = {
                            onValueChange(defaultValue.coerceIn(range.start, range.endInclusive))
                        }
                    )
                }
                .pointerInput(range) {
                    detectDragGestures(
                        onDragStart = { accumulatedDrag = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            // Dragging upward or rightward increases value
                            val delta = -dragAmount.y + dragAmount.x * 0.5f
                            accumulatedDrag += delta
                            val sensitivity = 160f // Pixels for full sweep
                            val valueDelta = (delta / sensitivity) * totalRange
                            val newValue = (value + valueDelta).coerceIn(range.start, range.endInclusive)
                            onValueChange(newValue)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size)) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val radius = this.size.width * 0.42f
                val strokeWidth = 3.5.dp.toPx()

                // 1. Inactive background track arc
                drawArc(
                    color = colors.knobTrack,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // 2. Active illuminated gauge arc
                val activeSweep = (fraction * sweepAngle).coerceAtLeast(1f)
                drawArc(
                    color = effectiveColor,
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // 3. Central metallic knob cap body
                val capRadius = radius * 0.72f
                drawCircle(
                    color = colors.knobCap,
                    radius = capRadius,
                    center = center
                )
                drawCircle(
                    color = colors.borderFocus,
                    radius = capRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // 4. Glowing pointer needle / indicator line
                val angleRad = (currentAngle * PI / 180f).toFloat()
                val innerPoint = Offset(
                    center.x + (capRadius * 0.35f) * cos(angleRad),
                    center.y + (capRadius * 0.35f) * sin(angleRad)
                )
                val outerPoint = Offset(
                    center.x + (capRadius * 0.90f) * cos(angleRad),
                    center.y + (capRadius * 0.90f) * sin(angleRad)
                )
                drawLine(
                    color = effectiveColor,
                    start = innerPoint,
                    end = outerPoint,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Center hub dot
                drawCircle(
                    color = effectiveColor,
                    radius = 2.dp.toPx(),
                    center = center
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Value readout label
        Text(
            text = valueDisplay,
            color = if (fraction > 0.01f) effectiveColor else colors.textMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )

        // Channel / Frequency label
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
    }
}
