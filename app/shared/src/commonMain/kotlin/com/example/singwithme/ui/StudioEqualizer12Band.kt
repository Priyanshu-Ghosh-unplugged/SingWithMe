package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.example.singwithme.dsp.EqualizerEngine
import com.example.singwithme.model.SingSessionState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 12-Channel Parametric Equalizer Rack
 * - Overflow-safe header with weight + ellipsis + consistent StudioButton sizing
 * - Concentric container radii (12dp outer -> 8dp OLED scope)
 * - Tactile 42dp rotary encoders supporting smooth vertical drag + double-tap reset
 */
@Composable
fun StudioEqualizer12Band(
    state: SingSessionState,
    onBandChanged: (Int, Float) -> Unit,
    onAllBandsChanged: (FloatArray) -> Unit = {},
    onReset: () -> Unit = {},
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val feq = state.fullEqState
    val isEnabled = feq.isEnabled
    val numBands = EqualizerEngine.NUM_BANDS
    val colors = SingTheme.colors

    var isDemoRunning by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition()
    val demoWavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    LaunchedEffect(isDemoRunning, demoWavePhase) {
        if (isDemoRunning && isEnabled) {
            val animatedGains = FloatArray(numBands) { i ->
                val wave1 = sin(demoWavePhase + i * 0.55f) * 3.8f
                val wave2 = cos(demoWavePhase * 0.7f + i * 0.28f) * 2.2f
                (wave1 + wave2).coerceIn(-10f, 10f)
            }
            onAllBandsChanged(animatedGains)
        }
    }

    StudioCard(
        modifier = modifier,
        borderColor = if (isEnabled) colors.accentPrimary.copy(alpha = 0.6f) else colors.outlineVariant,
        padding = StudioTokens.SpaceMD
    ) {
        // Overflow-safe Header: Title + Demo button + Power Switch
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
                Text(text = "📊", fontSize = 14.sp)
                Text(
                    text = "12-CH EQUALIZER",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                StudioButton(
                    text = if (isDemoRunning) "⏸ PAUSE" else "▶ DEMO",
                    onClick = { isDemoRunning = !isDemoRunning },
                    size = StudioButtonSize.SM,
                    variant = if (isDemoRunning) StudioButtonVariant.PRIMARY else StudioButtonVariant.OUTLINE,
                    enabled = isEnabled
                )

                Switch(
                    checked = isEnabled,
                    onCheckedChange = {
                        if (!it) isDemoRunning = false
                        onToggle(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.textOnAccent,
                        checkedTrackColor = colors.accentPrimary,
                        uncheckedThumbColor = colors.textMuted,
                        uncheckedTrackColor = colors.surfaceContainerHighest
                    )
                )
            }
        }

        AnimatedVisibility(visible = isEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)) {
                // EQ Presets Row
                val scrollPresets = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollPresets),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                ) {
                    StudioChip(
                        text = "Flat (0 dB)",
                        selected = feq.gainsDb.all { abs(it) < 0.1f },
                        onClick = {
                            isDemoRunning = false
                            onAllBandsChanged(FloatArray(12) { 0.0f })
                        },
                        minHeight = 34.dp
                    )
                    StudioChip(
                        text = "Animation Showcase",
                        selected = feq.gainsDb.size >= 12 && feq.gainsDb[3] > 0.8f && feq.gainsDb[8] < -0.8f,
                        onClick = {
                            isDemoRunning = false
                            val showcase = floatArrayOf(
                                0.0f, 0.0f, 0.0f, 1.0f, 2.0f, 0.0f,
                                -1.0f, 0.0f, -1.0f, -2.0f, 0.0f, 1.0f
                            )
                            onAllBandsChanged(showcase)
                        },
                        minHeight = 34.dp
                    )
                    StudioChip(
                        text = "Vocal Air & Pop",
                        selected = feq.gainsDb.size >= 12 && feq.gainsDb[11] > 3.0f,
                        onClick = {
                            isDemoRunning = false
                            val air = floatArrayOf(
                                -3.0f, -2.0f, 0.0f, 1.0f, -2.0f, 0.0f,
                                1.5f, 2.5f, 2.0f, 3.0f, 4.0f, 4.5f
                            )
                            onAllBandsChanged(air)
                        },
                        minHeight = 34.dp
                    )
                    StudioChip(
                        text = "Warm & Intimate",
                        selected = feq.gainsDb.size >= 12 && feq.gainsDb[2] > 2.0f,
                        onClick = {
                            isDemoRunning = false
                            val warm = floatArrayOf(
                                -1.0f, 1.0f, 3.0f, 2.5f, 0.0f, 1.0f,
                                0.0f, -0.5f, -1.0f, 0.5f, 1.0f, 1.5f
                            )
                            onAllBandsChanged(warm)
                        },
                        minHeight = 34.dp
                    )
                }

                // OLED Parametric Frequency Response Canvas
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val availableW = maxWidth
                    val isDesktop = availableW >= 680.dp
                    val colWidth = if (isDesktop) availableW / numBands else max(52.dp, availableW / numBands)
                    val totalW = if (isDesktop) availableW else colWidth * numBands
                    val scrollCanvas = rememberScrollState()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (!isDesktop) Modifier.horizontalScroll(scrollCanvas) else Modifier)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(totalW)
                                .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                                .background(colors.surfaceContainerLowest)
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                                .padding(vertical = StudioTokens.SpaceSM),
                            verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                        ) {
                            ParametricEqCanvas(
                                gainsDb = feq.gainsDb,
                                numBands = numBands,
                                colWidth = colWidth,
                                totalWidth = totalW,
                                height = 140.dp,
                                onBandGainChanged = { band, gain ->
                                    isDemoRunning = false
                                    onBandChanged(band, gain)
                                }
                            )

                            Row(
                                modifier = Modifier.width(totalW),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                for (i in 0 until numBands) {
                                    val gain = if (i < feq.gainsDb.size) feq.gainsDb[i] else 0.0f
                                    Box(
                                        modifier = Modifier.width(colWidth),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MiniEqRotaryKnob(
                                            freqLabel = EqualizerEngine.BAND_LABELS[i],
                                            gain = gain,
                                            onGainChange = { newG ->
                                                isDemoRunning = false
                                                onBandChanged(i, newG)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParametricEqCanvas(
    gainsDb: FloatArray,
    numBands: Int,
    colWidth: Dp,
    totalWidth: Dp,
    height: Dp,
    onBandGainChanged: (Int, Float) -> Unit
) {
    val colors = SingTheme.colors
    val maxDb = 12.0f
    val minDb = -12.0f
    val dbRange = maxDb - minDb
    var draggingBand by remember { mutableIntStateOf(-1) }

    Box(
        modifier = Modifier
            .width(totalWidth)
            .height(height)
            .pointerInput(numBands, colWidth) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val colWidthPx = colWidth.toPx()
                        val bandIndex = (offset.x / colWidthPx).toInt().coerceIn(0, numBands - 1)
                        draggingBand = bandIndex

                        val paddingY = 24.dp.toPx()
                        val availableH = size.height - paddingY * 2
                        val clampedY = (offset.y - paddingY).coerceIn(0f, availableH)
                        val fraction = 1f - (clampedY / availableH)
                        val newGain = minDb + fraction * dbRange
                        onBandGainChanged(bandIndex, newGain.coerceIn(minDb, maxDb))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (draggingBand in 0 until numBands) {
                            val paddingY = 24.dp.toPx()
                            val availableH = size.height - paddingY * 2
                            val clampedY = (change.position.y - paddingY).coerceIn(0f, availableH)
                            val fraction = 1f - (clampedY / availableH)
                            val newGain = minDb + fraction * dbRange
                            onBandGainChanged(draggingBand, newGain.coerceIn(minDb, maxDb))
                        }
                    },
                    onDragEnd = { draggingBand = -1 },
                    onDragCancel = { draggingBand = -1 }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .width(totalWidth)
                .height(height)
        ) {
            val canvasW = size.width
            val canvasH = size.height
            val colWidthPx = colWidth.toPx()

            val topPaddingPx = 24.dp.toPx()
            val bottomPaddingPx = 20.dp.toPx()
            val availablePlotH = canvasH - topPaddingPx - bottomPaddingPx
            val zeroY = topPaddingPx + availablePlotH * 0.5f

            val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
            val yPlus6 = topPaddingPx + availablePlotH * 0.25f
            val yMinus6 = topPaddingPx + availablePlotH * 0.75f

            drawLine(color = colors.outlineVariant.copy(alpha = 0.2f), start = Offset(0f, yPlus6), end = Offset(canvasW, yPlus6), pathEffect = dash, strokeWidth = 1f)
            drawLine(color = colors.outlineVariant.copy(alpha = 0.5f), start = Offset(0f, zeroY), end = Offset(canvasW, zeroY), strokeWidth = 1.25f)
            drawLine(color = colors.outlineVariant.copy(alpha = 0.2f), start = Offset(0f, yMinus6), end = Offset(canvasW, yMinus6), pathEffect = dash, strokeWidth = 1f)

            val nodePoints = mutableListOf<Offset>()
            for (i in 0 until numBands) {
                val cx = i * colWidthPx + (colWidthPx / 2f)
                val gain = if (i < gainsDb.size) gainsDb[i] else 0.0f
                val clampedGain = gain.coerceIn(minDb, maxDb)
                val fraction = (clampedGain - minDb) / dbRange
                val cy = (topPaddingPx + availablePlotH * (1.0f - fraction)).coerceIn(topPaddingPx, topPaddingPx + availablePlotH)
                nodePoints.add(Offset(cx, cy))

                drawLine(
                    color = colors.outlineVariant.copy(alpha = 0.15f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, canvasH),
                    strokeWidth = 1f
                )
            }

            if (nodePoints.isNotEmpty()) {
                val curvePath = Path()
                curvePath.moveTo(0f, zeroY)
                curvePath.lineTo(nodePoints[0].x, nodePoints[0].y)

                for (i in 0 until nodePoints.size - 1) {
                    val p0 = if (i > 0) nodePoints[i - 1] else nodePoints[i]
                    val p1 = nodePoints[i]
                    val p2 = nodePoints[i + 1]
                    val p3 = if (i + 2 < nodePoints.size) nodePoints[i + 2] else p2

                    val cp1x = p1.x + (p2.x - p0.x) / 5f
                    val cp1y = p1.y + (p2.y - p0.y) / 5f
                    val cp2x = p2.x - (p3.x - p1.x) / 5f
                    val cp2y = p2.y - (p3.y - p1.y) / 5f

                    curvePath.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                }
                curvePath.lineTo(canvasW, zeroY)

                val fillPath = Path()
                fillPath.addPath(curvePath)
                fillPath.lineTo(canvasW, canvasH)
                fillPath.lineTo(0f, canvasH)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    color = colors.accentPrimary.copy(alpha = 0.12f)
                )

                drawPath(
                    path = curvePath,
                    color = colors.accentPrimary,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                nodePoints.forEach { pt ->
                    drawCircle(
                        color = colors.surfaceContainerLowest,
                        radius = 4.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = colors.accentPrimary,
                        radius = 3.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
    }
}

/**
 * Tactile 42dp EQ rotary encoder with vertical drag gesture + double-tap reset to 0dB
 */
@Composable
private fun MiniEqRotaryKnob(
    freqLabel: String,
    gain: Float,
    onGainChange: (Float) -> Unit
) {
    val colors = SingTheme.colors
    val currentGain by rememberUpdatedState(gain)
    val normalized = ((gain + 12f) / 24f).coerceIn(0f, 1f)
    val angleDeg = -135f + normalized * 270f
    val angleRad = (angleDeg - 90f) * (PI / 180f).toFloat()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onGainChange(0f) },
                        onTap = {
                            if (abs(currentGain) > 0.2f) onGainChange(0f) else onGainChange(3f)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y + dragAmount.x * 0.4f) / 100f * 24f
                        onGainChange((currentGain + delta).coerceIn(-12f, 12f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(34.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.width / 2f - 3.dp.toPx()

                drawCircle(
                    color = colors.knobTrack,
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )

                drawCircle(
                    color = colors.surfaceContainer,
                    radius = radius * 0.72f,
                    center = Offset(cx, cy)
                )

                val tickX = cx + cos(angleRad) * (radius * 0.65f)
                val tickY = cy + sin(angleRad) * (radius * 0.65f)
                drawLine(
                    color = colors.accentPrimary,
                    start = Offset(cx, cy),
                    end = Offset(tickX, tickY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Text(
            text = freqLabel,
            color = colors.textMuted,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        val gainInt = gain.roundToInt()
        val gainStr = if (gainInt > 0) "+$gainInt" else "$gainInt"
        Text(
            text = gainStr,
            color = if (gainInt != 0) colors.accentPrimary else colors.textPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
