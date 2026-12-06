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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.model.SingSessionState
import com.example.singwithme.viewmodel.SingViewModel
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt

/**
 * SingWithMe — Vocal Trainer & Classical Indian Sargam Riyaaz Screen
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainerScreen(
    state: SingSessionState,
    viewModel: SingViewModel,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val trainer = state.trainerState
    val activeRoutine = trainer.routines.getOrNull(trainer.selectedRoutineIndex) ?: trainer.routines.first()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StudioTokens.SpaceLG, vertical = StudioTokens.SpaceMD),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
    ) {
        // --- 1. VOCAL COACH HEADER & CONTROLS ---
        StudioCard(padding = StudioTokens.SpaceMD) {
            StudioResponsiveHeaderRow(
                leading = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "VOCAL COACH & RIYAAZ TRAINER",
                            style = StudioTokens.SectionTitleStyle,
                            color = colors.accentPrimary
                        )
                        Text(
                            text = activeRoutine.title,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Voice: ${trainer.userVocalType.label} • Margin: ±25 Cents",
                            color = colors.outline,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val accuracyColor = if (trainer.liveScorePercent >= 80) colors.success else colors.accentSecondary
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                                .background(colors.surfaceContainerLowest)
                                .border(1.dp, accuracyColor, RoundedCornerShape(StudioTokens.RadiusElement))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${trainer.liveScorePercent}%",
                                    style = StudioTokens.TelemetryValueStyle,
                                    color = accuracyColor,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "ACCURACY",
                                    color = colors.outline,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        StudioButton(
                            text = if (trainer.isTrainerRunning) "STOP" else "START RIYAAZ",
                            onClick = { viewModel.onTrainerToggle() },
                            size = StudioButtonSize.MD,
                            variant = if (trainer.isTrainerRunning) StudioButtonVariant.DANGER else StudioButtonVariant.PRIMARY,
                            useMonospace = false
                        )
                    }
                }
            )

            // Quick Controls Bar: Tonic Key (Sa) scrollable chips + Guide Sound Toggle (overflow-safe)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Tonic (Sa):",
                        color = colors.outline,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = StudioTokens.SpaceXS)
                    )
                    val rootKeys = listOf("C3", "D3", "G3", "A3", "C4", "C#4", "D4")
                    rootKeys.forEach { key ->
                        StudioChip(
                            text = key,
                            selected = key == trainer.rootSaKey,
                            onClick = { viewModel.onChangeRootSa(key) },
                            minHeight = StudioTokens.ControlHeightSM
                        )
                    }
                }

                StudioButton(
                    text = if (trainer.isAudioGuideEnabled) "🔊 GUIDE: ON" else "🔈 GUIDE: OFF",
                    onClick = { viewModel.onToggleAudioGuide() },
                    size = StudioButtonSize.SM,
                    variant = if (trainer.isAudioGuideEnabled) StudioButtonVariant.PRIMARY else StudioButtonVariant.OUTLINE,
                    accentOverride = if (trainer.isAudioGuideEnabled) colors.accentPrimaryContainer else null,
                    onAccentOverride = if (trainer.isAudioGuideEnabled) colors.textPrimary else null
                )
            }
        }

        // --- 2. TARGET PITCH MONITOR (Dynamic OLED Graph with Moving Dot & Trail) ---
        StudioCard(
            containerColor = colors.surfaceContainerLowest,
            padding = StudioTokens.SpaceMD
        ) {
            StudioResponsiveHeaderRow(
                leading = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                    ) {
                        Text(
                            text = "TARGET PITCH MONITOR",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )

                        StudioChip(
                            text = if (trainer.isLooping) "🔁 LOOP: ON" else "🔁 LOOP",
                            selected = trainer.isLooping,
                            onClick = { viewModel.onToggleTrainerLoop() },
                            selectedColor = colors.accentPrimaryContainer,
                            onSelectedColor = colors.textPrimary,
                            minHeight = StudioTokens.ControlHeightSM
                        )
                    }
                },
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBadge(
                            text = "Target: ${trainer.currentNoteTarget}",
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.accentPrimary,
                            borderColor = colors.outlineVariant
                        )

                        val cents = trainer.pitchCentsOff.roundToInt()
                        val isVoiced = trainer.isUserVoiced
                        val badgeColor = when {
                            !isVoiced -> colors.surfaceContainer
                            abs(cents) <= 25 -> colors.success
                            abs(cents) <= 50 -> colors.accentPrimary
                            cents < -50 -> colors.warningAmber
                            else -> colors.warningRed
                        }
                        val statusText = when {
                            !isVoiced -> "Waiting for voice..."
                            abs(cents) <= 25 -> "IN TUNE (+0)"
                            cents < 0 -> "$cents cents (Flat)"
                            else -> "+$cents cents (Sharp)"
                        }

                        StudioBadge(
                            text = statusText,
                            containerColor = badgeColor,
                            contentColor = if (!isVoiced) colors.outline else colors.onSuccess
                        )
                    }
                }
            )

            // --- Canvas Container ---
            val infiniteTransition = rememberInfiniteTransition()
            val pulseAlpha by infiniteTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 0.85f,
                animationSpec = infiniteRepeatable(
                    animation = tween(700, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                    .background(colors.waveformBg)
                    .border(
                        1.dp,
                        colors.outlineVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(StudioTokens.RadiusElement)
                    )
            ) {
                val targetBlocks = trainer.targetBlocks
                val currentTimeSec = trainer.currentTimeSec
                val pitchTrail = trainer.pitchTrail
                val userPitchHz = trainer.liveDetectedPitchHz
                val isUserVoiced = trainer.isUserVoiced

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    val minTargetMidi = targetBlocks.minOfOrNull { it.midiNote } ?: 60f
                    val maxTargetMidi = targetBlocks.maxOfOrNull { it.midiNote } ?: 72f
                    val viewMinMidi = minTargetMidi - 2.5f
                    val viewMaxMidi = maxTargetMidi + 2.5f
                    val spanMidi = (viewMaxMidi - viewMinMidi).coerceAtLeast(6f)

                    fun midiToY(m: Float): Float {
                        return h - ((m - viewMinMidi) / spanMidi) * h
                    }

                    val distinctNotes = targetBlocks.map { Triple(it.midiNote, it.noteName, it.sargamName) }.distinctBy { it.first }
                    distinctNotes.forEach { (midi, _, _) ->
                        val gy = midiToY(midi)
                        drawLine(
                            color = colors.outlineVariant.copy(alpha = 0.20f),
                            start = Offset(0f, gy),
                            end = Offset(w, gy),
                            strokeWidth = 1f
                        )
                    }

                    val playheadFraction = 0.32f
                    val playheadX = w * playheadFraction
                    val windowDurationSec = 6.5f
                    val pixelsPerSec = w / windowDurationSec

                    targetBlocks.forEach { block ->
                        val blockStartX = playheadX + (block.startTimeSec - currentTimeSec) * pixelsPerSec
                        val blockWidth = block.durationSec * pixelsPerSec
                        val blockY = midiToY(block.midiNote)
                        val blockHeight = (h / spanMidi) * 0.70f

                        if (blockStartX + blockWidth >= 0 && blockStartX <= w) {
                            val isCurrentTarget = currentTimeSec >= block.startTimeSec &&
                                currentTimeSec < (block.startTimeSec + block.durationSec)

                            val fillColor = if (isCurrentTarget) {
                                colors.accentPrimary.copy(alpha = 0.40f)
                            } else {
                                colors.accentPrimaryContainer.copy(alpha = 0.18f)
                            }
                            val strokeColor = if (isCurrentTarget) {
                                colors.accentPrimary.copy(alpha = pulseAlpha)
                            } else {
                                colors.outlineVariant.copy(alpha = 0.55f)
                            }

                            drawRoundRect(
                                color = fillColor,
                                topLeft = Offset(blockStartX, blockY - blockHeight / 2),
                                size = Size(blockWidth.coerceAtLeast(4f), blockHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            drawRoundRect(
                                color = strokeColor,
                                topLeft = Offset(blockStartX, blockY - blockHeight / 2),
                                size = Size(blockWidth.coerceAtLeast(4f), blockHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                style = Stroke(width = if (isCurrentTarget) 1.8.dp.toPx() else 1.dp.toPx())
                            )
                        }
                    }

                    drawLine(
                        color = colors.accentPrimary.copy(alpha = 0.85f),
                        start = Offset(playheadX, 0f),
                        end = Offset(playheadX, h),
                        strokeWidth = 2.dp.toPx()
                    )

                    if (pitchTrail.isNotEmpty()) {
                        var isPathOpen = false
                        val trailPath = Path()

                        for (sample in pitchTrail) {
                            val sx = playheadX + (sample.timeSec - currentTimeSec) * pixelsPerSec
                            if (sx < 0f || sx > playheadX + 2f) {
                                if (isPathOpen && sx > playheadX + 2f) break
                                continue
                            }

                            if (sample.isVoiced && sample.midiNote > 20f) {
                                val sy = midiToY(sample.midiNote)
                                if (!isPathOpen) {
                                    trailPath.moveTo(sx, sy)
                                    isPathOpen = true
                                } else {
                                    trailPath.lineTo(sx, sy)
                                }
                            } else {
                                isPathOpen = false
                            }
                        }

                        drawPath(
                            path = trailPath,
                            color = colors.success.copy(alpha = 0.45f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = trailPath,
                            color = colors.success,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    if (isUserVoiced && userPitchHz > 45f) {
                        val userMidi = 69.0f + 12.0f * log2(userPitchHz / 440.0f)
                        val userY = midiToY(userMidi).coerceIn(4f, h - 4f)

                        val centsOff = trainer.pitchCentsOff
                        val dotColor = when {
                            abs(centsOff) <= 25f -> colors.success
                            abs(centsOff) <= 50f -> colors.accentPrimary
                            centsOff < -50f -> colors.warningAmber
                            else -> colors.warningRed
                        }

                        drawCircle(
                            color = dotColor.copy(alpha = 0.25f),
                            radius = 14.dp.toPx(),
                            center = Offset(playheadX, userY)
                        )
                        drawCircle(
                            color = dotColor.copy(alpha = 0.65f),
                            radius = 8.dp.toPx(),
                            center = Offset(playheadX, userY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4.dp.toPx(),
                            center = Offset(playheadX, userY)
                        )
                    } else {
                        val targetMidi = targetBlocks.find {
                            currentTimeSec >= it.startTimeSec && currentTimeSec < (it.startTimeSec + it.durationSec)
                        }?.midiNote ?: 60f
                        val targetY = midiToY(targetMidi)

                        drawCircle(
                            color = colors.accentPrimary.copy(alpha = 0.4f),
                            radius = 5.dp.toPx(),
                            center = Offset(playheadX, targetY),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            // Monitor Status Footer Row
            StudioResponsiveHeaderRow(
                leading = {
                    val curSec = trainer.currentTimeSec.toInt()
                    val totSec = trainer.totalExerciseSec.toInt()
                    Text(
                        text = "Time: ${curSec / 60}:${(curSec % 60).toString().padStart(2, '0')} / ${totSec / 60}:${(totSec % 60).toString().padStart(2, '0')}",
                        style = StudioTokens.TelemetryValueStyle,
                        color = colors.outline
                    )
                },
                trailing = {
                    if (state.isMicLive) {
                        StudioBadge(
                            text = "MIC LIVE • DETECTING PITCH",
                            containerColor = colors.successContainer,
                            contentColor = colors.onSuccessContainer,
                            borderColor = colors.success
                        )
                    } else {
                        StudioButton(
                            text = "MIC MUTED • TAP TO UNMUTE",
                            onClick = { viewModel.toggleMicLive() },
                            size = StudioButtonSize.SM,
                            variant = StudioButtonVariant.OUTLINE,
                            accentOverride = colors.accentSecondary
                        )
                    }
                }
            )
        }

        // --- 3. VOCAL RANGE ANALYZER (Interactive Microphone Pitch Test) ---
        StudioCard(padding = StudioTokens.SpaceMD) {
            StudioResponsiveHeaderRow(
                leading = {
                    Column {
                        Text(
                            text = "VOCAL RANGE ANALYZER",
                            style = StudioTokens.SectionTitleStyle,
                            color = colors.outline
                        )
                        Text(
                            text = "Classification: ${trainer.userVocalType.label.uppercase()}",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                trailing = {
                    StudioButton(
                        text = if (trainer.isRangeTesting) "TESTING..." else "ANALYZE RANGE",
                        onClick = {
                            if (!trainer.isRangeTesting) {
                                viewModel.onStartVocalRangeTest()
                            }
                        },
                        size = StudioButtonSize.MD,
                        variant = StudioButtonVariant.PRIMARY,
                        accentOverride = if (trainer.isRangeTesting) colors.accentSecondary else colors.accentPrimary,
                        useMonospace = false
                    )
                }
            )

            // Live Testing Instruction Banner
            if (trainer.isRangeTesting) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(colors.accentPrimaryContainer)
                        .padding(StudioTokens.SpaceSM)
                ) {
                    val prompt = if (trainer.rangeTestStep == "SING_LOW") {
                        "👇 Sing your LOWEST comfortable note ('Ahhh') • ${trainer.rangeTestCountdownSec}s remaining..."
                    } else {
                        "☝️ Great! Now sing your HIGHEST note ('Ahhh') • ${trainer.rangeTestCountdownSec}s remaining..."
                    }
                    Text(
                        text = prompt,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Range Meter Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(colors.surfaceContainerLowest)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "LOWEST",
                            color = colors.outline,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = trainer.lowestNoteDetected,
                            style = StudioTokens.TelemetryValueStyle,
                            color = colors.accentPrimary,
                            fontSize = 16.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(colors.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        colors.accentPrimary,
                                        colors.accentSecondary,
                                        colors.accentTertiaryContainer
                                    )
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(colors.surfaceContainerLowest)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "HIGHEST",
                            color = colors.outline,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = trainer.highestNoteDetected,
                            style = StudioTokens.TelemetryValueStyle,
                            color = colors.accentTertiaryContainer,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Text(
                text = "Measured Span: ${trainer.lowestNoteDetected} (${trainer.lowestHzDetected.roundToInt()} Hz) to ${trainer.highestNoteDetected} (${trainer.highestHzDetected.roundToInt()} Hz) • ${trainer.userVocalType.rangeNote}",
                color = colors.outline,
                fontSize = 11.sp
            )
        }

        // --- 4. 6 AUTHENTIC INDIAN CLASSICAL SARGAM EXERCISES ---
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "GUIDED RIYAAZ & TRADITIONAL SARGAM DRILLS",
                style = StudioTokens.SectionTitleStyle,
                color = colors.textPrimary
            )

            trainer.routines.forEachIndexed { index, routine ->
                val isSelected = index == trainer.selectedRoutineIndex
                val borderCol = if (isSelected) colors.accentPrimary else colors.outlineVariant
                val shape = RoundedCornerShape(StudioTokens.RadiusContainer)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (isSelected) colors.surfaceContainer else colors.surfaceContainerLow)
                        .border(1.dp, borderCol, shape)
                        .clickable { viewModel.onSelectTrainerRoutine(index) }
                        .padding(StudioTokens.SpaceMD)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${routine.durationMinutes} MIN RIYAAZ",
                                    color = colors.accentPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.5.sp
                                )
                                if (isSelected) {
                                    StudioBadge(
                                        text = "ACTIVE IN MONITOR",
                                        containerColor = colors.accentPrimaryContainer,
                                        contentColor = colors.textPrimary
                                    )
                                }
                            }

                            Text(
                                text = routine.title,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = routine.subtitle,
                                color = colors.outline,
                                fontSize = 11.sp
                            )

                            // Interactive Sargam Note Pills (>= 32dp touch target)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                routine.targetBlocks.forEach { block ->
                                    StudioChip(
                                        text = "${block.sargamName} (${block.noteName})",
                                        selected = false,
                                        onClick = { viewModel.playNoteTone(block.frequencyHz) },
                                        minHeight = StudioTokens.ControlHeightSM
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(StudioTokens.SpaceSM))

                        // Circular Play / Stop Button (44dp min touch target)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isSelected && trainer.isTrainerRunning) colors.accentTertiaryContainer else colors.accentPrimary)
                                .clickable {
                                    if (isSelected && trainer.isTrainerRunning) {
                                        viewModel.onTrainerToggle()
                                    } else {
                                        viewModel.onSelectTrainerRoutine(index)
                                        viewModel.onTrainerToggle()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val w = size.width
                                val h = size.height
                                val isRunningThis = isSelected && trainer.isTrainerRunning

                                if (isRunningThis) {
                                    val barW = w * 0.28f
                                    drawRoundRect(
                                        color = colors.onTertiaryContainer,
                                        topLeft = Offset(w * 0.14f, 0f),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = colors.onTertiaryContainer,
                                        topLeft = Offset(w * 0.58f, 0f),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    )
                                } else {
                                    val playPath = Path().apply {
                                        moveTo(w * 0.20f, 0f)
                                        lineTo(w * 0.95f, h * 0.5f)
                                        lineTo(w * 0.20f, h)
                                        close()
                                    }
                                    drawPath(path = playPath, color = colors.textOnAccent, style = Fill)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
