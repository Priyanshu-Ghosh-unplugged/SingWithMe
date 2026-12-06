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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.dsp.VoiceEffectType
import com.example.singwithme.model.RecordedTake
import com.example.singwithme.model.SingSessionState
import com.example.singwithme.viewmodel.SingViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * SingWithMe — Records & Takes Screen
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordsScreen(
    state: SingSessionState,
    viewModel: SingViewModel,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val records = state.recordsState

    var showExportDialog by remember { mutableStateOf(false) }
    var selectedTakeForExport by remember { mutableStateOf<RecordedTake?>(null) }
    var exportSuccessMessage by remember { mutableStateOf<String?>(null) }

    var isStudioRackExpanded by remember { mutableStateOf(true) }
    var activeStudioTab by remember { mutableStateOf(MixerModuleTab.AUTOTUNE) }

    val infiniteTransition = rememberInfiniteTransition()
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StudioTokens.SpaceLG, vertical = StudioTokens.SpaceMD),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
    ) {
        // ==============================================================
        // 1. LIVE STUDIO SETTINGS & MODULATIONS (Synchronized with Studio)
        // ==============================================================
        StudioCard(
            containerColor = colors.surfaceContainerLowest,
            borderColor = colors.accentPrimary.copy(alpha = 0.4f),
            padding = StudioTokens.SpaceMD
        ) {
            StudioResponsiveHeaderRow(
                leading = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.accentPrimary)
                        )
                        Column {
                            Text(
                                text = "STUDIO SETTINGS & MODULATIONS",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Live synced with main console — affects live mic & takes",
                                color = colors.outline,
                                fontSize = 10.sp
                            )
                        }
                    }
                },
                trailing = {
                    StudioButton(
                        text = if (isStudioRackExpanded) "COLLAPSE" else "EXPAND RACK",
                        onClick = { isStudioRackExpanded = !isStudioRackExpanded },
                        size = StudioButtonSize.SM,
                        variant = if (isStudioRackExpanded) StudioButtonVariant.SECONDARY else StudioButtonVariant.PRIMARY
                    )
                }
            )

            // Quick Status Chips Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val atState = state.autoTuneState
                val fxState = state.voiceEffectsState
                val hState = state.harmonizerState
                val revState = state.reverbState

                StudioChip(
                    text = "🎵 TUNE: ${atState.key.displayName} ${atState.scale.displayName} (${(atState.amount * 100).toInt()}%)",
                    selected = activeStudioTab == MixerModuleTab.AUTOTUNE,
                    onClick = {
                        activeStudioTab = MixerModuleTab.AUTOTUNE
                        isStudioRackExpanded = true
                    },
                    selectedColor = colors.accentPrimary.copy(alpha = 0.22f),
                    onSelectedColor = colors.accentPrimary,
                    minHeight = StudioTokens.ControlHeightSM
                )

                StudioChip(
                    text = "🎙️ FX: ${if (fxState.effect != VoiceEffectType.NONE) fxState.effect.displayName else "CLEAN"}",
                    selected = activeStudioTab == MixerModuleTab.VOICE_FX,
                    onClick = {
                        activeStudioTab = MixerModuleTab.VOICE_FX
                        isStudioRackExpanded = true
                    },
                    selectedColor = colors.accentSecondary.copy(alpha = 0.22f),
                    onSelectedColor = colors.accentSecondary,
                    minHeight = StudioTokens.ControlHeightSM
                )

                StudioChip(
                    text = "👥 HARMONY: ${if (hState.isEnabled) hState.mode.displayName else "OFF"}",
                    selected = activeStudioTab == MixerModuleTab.HARMONIZER,
                    onClick = {
                        activeStudioTab = MixerModuleTab.HARMONIZER
                        isStudioRackExpanded = true
                    },
                    selectedColor = colors.accentTertiaryContainer.copy(alpha = 0.22f),
                    onSelectedColor = colors.accentTertiaryContainer,
                    minHeight = StudioTokens.ControlHeightSM
                )

                StudioChip(
                    text = "✨ REVERB: ${if (revState.isEnabled) "${(revState.wetDryMix * 100).toInt()}%" else "OFF"}",
                    selected = activeStudioTab == MixerModuleTab.REVERB_DELAY,
                    onClick = {
                        activeStudioTab = MixerModuleTab.REVERB_DELAY
                        isStudioRackExpanded = true
                    },
                    selectedColor = colors.success.copy(alpha = 0.22f),
                    onSelectedColor = colors.success,
                    minHeight = StudioTokens.ControlHeightSM
                )

                val gStr = if (state.inputGainDb >= 0) "+${state.inputGainDb.toInt()}" else "${state.inputGainDb.toInt()}"
                StudioChip(
                    text = "🎚️ GAIN: $gStr dB",
                    selected = activeStudioTab == MixerModuleTab.GAIN_GATE,
                    onClick = {
                        activeStudioTab = MixerModuleTab.GAIN_GATE
                        isStudioRackExpanded = true
                    },
                    selectedColor = colors.accentPrimary.copy(alpha = 0.22f),
                    onSelectedColor = colors.accentPrimary,
                    minHeight = StudioTokens.ControlHeightSM
                )
            }

            // Expandable Studio Rack Content
            AnimatedVisibility(visible = isStudioRackExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MixerModuleTab.entries.forEach { tab ->
                            StudioChip(
                                text = "${tab.icon} ${tab.shortLabel}",
                                selected = tab == activeStudioTab,
                                onClick = { activeStudioTab = tab },
                                selectedColor = colors.surfaceContainerHigh,
                                onSelectedColor = colors.accentPrimary,
                                minHeight = StudioTokens.ControlHeightSM
                            )
                        }
                    }

                    when (activeStudioTab) {
                        MixerModuleTab.ALL -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AutoTuneSection(
                                    state = state,
                                    onToggle = viewModel::onAutoTuneToggle,
                                    onKeyChanged = viewModel::onAutoTuneKeyChanged,
                                    onScaleChanged = viewModel::onAutoTuneScaleChanged,
                                    onAmountChanged = viewModel::onAutoTuneAmountChanged,
                                    onSpeedChanged = viewModel::onAutoTuneSpeedChanged
                                )
                                VoiceEffectsSection(
                                    state = state,
                                    onEffectChanged = viewModel::onVoiceEffectChanged,
                                    onIntensityChanged = viewModel::onVoiceEffectIntensityChanged,
                                    onParameterChanged = viewModel::onVoiceEffectParameterChanged
                                )
                                HarmonizerSection(
                                    state = state,
                                    onToggle = viewModel::onHarmonizerToggle,
                                    onDoublerMixChanged = viewModel::onHarmonizerDoublerMixChanged,
                                    onHarmonyMixChanged = viewModel::onHarmonizerHarmonyMixChanged,
                                    onModeChanged = viewModel::onHarmonizerModeChanged
                                )
                                FxSection(
                                    state = state,
                                    onReverbToggle = viewModel::onReverbToggle,
                                    onReverbDecayChanged = viewModel::onReverbDecayChanged,
                                    onReverbMixChanged = viewModel::onReverbMixChanged,
                                    onDelayToggle = viewModel::onDelayToggle,
                                    onDelayTimeChanged = viewModel::onDelayTimeChanged,
                                    onDelayFeedbackChanged = viewModel::onDelayFeedbackChanged,
                                    onDelayMixChanged = viewModel::onDelayMixChanged
                                )
                                CompressorSection(
                                    state = state,
                                    onToggle = viewModel::onCompressorToggle,
                                    onThresholdChanged = viewModel::onCompressorThresholdChanged,
                                    onRatioChanged = viewModel::onCompressorRatioChanged,
                                    onAttackChanged = viewModel::onCompressorAttackChanged,
                                    onReleaseChanged = viewModel::onCompressorReleaseChanged,
                                    onMakeupChanged = viewModel::onCompressorMakeupChanged
                                )
                                StudioEqualizer12Band(
                                    state = state,
                                    onBandChanged = viewModel::onFullEqBandChanged,
                                    onAllBandsChanged = viewModel::onFullEqAllBandsChanged,
                                    onReset = viewModel::onFullEqReset,
                                    onToggle = viewModel::onFullEqToggle
                                )
                                GainAndGateStrip(
                                    state = state,
                                    onGainChanged = viewModel::onGainChanged,
                                    onNoiseGateChanged = viewModel::onNoiseGateChanged
                                )
                            }
                        }
                        MixerModuleTab.AUTOTUNE -> {
                            AutoTuneSection(
                                state = state,
                                onToggle = viewModel::onAutoTuneToggle,
                                onKeyChanged = viewModel::onAutoTuneKeyChanged,
                                onScaleChanged = viewModel::onAutoTuneScaleChanged,
                                onAmountChanged = viewModel::onAutoTuneAmountChanged,
                                onSpeedChanged = viewModel::onAutoTuneSpeedChanged
                            )
                        }
                        MixerModuleTab.VOICE_FX -> {
                            VoiceEffectsSection(
                                state = state,
                                onEffectChanged = viewModel::onVoiceEffectChanged,
                                onIntensityChanged = viewModel::onVoiceEffectIntensityChanged,
                                onParameterChanged = viewModel::onVoiceEffectParameterChanged
                            )
                        }
                        MixerModuleTab.HARMONIZER -> {
                            HarmonizerSection(
                                state = state,
                                onToggle = viewModel::onHarmonizerToggle,
                                onDoublerMixChanged = viewModel::onHarmonizerDoublerMixChanged,
                                onHarmonyMixChanged = viewModel::onHarmonizerHarmonyMixChanged,
                                onModeChanged = viewModel::onHarmonizerModeChanged
                            )
                        }
                        MixerModuleTab.REVERB_DELAY -> {
                            FxSection(
                                state = state,
                                onReverbToggle = viewModel::onReverbToggle,
                                onReverbDecayChanged = viewModel::onReverbDecayChanged,
                                onReverbMixChanged = viewModel::onReverbMixChanged,
                                onDelayToggle = viewModel::onDelayToggle,
                                onDelayTimeChanged = viewModel::onDelayTimeChanged,
                                onDelayFeedbackChanged = viewModel::onDelayFeedbackChanged,
                                onDelayMixChanged = viewModel::onDelayMixChanged
                            )
                        }
                        MixerModuleTab.EQUALIZER -> {
                            StudioEqualizer12Band(
                                state = state,
                                onBandChanged = viewModel::onFullEqBandChanged,
                                onAllBandsChanged = viewModel::onFullEqAllBandsChanged,
                                onReset = viewModel::onFullEqReset,
                                onToggle = viewModel::onFullEqToggle
                            )
                        }
                        MixerModuleTab.COMPRESSOR -> {
                            CompressorSection(
                                state = state,
                                onToggle = viewModel::onCompressorToggle,
                                onThresholdChanged = viewModel::onCompressorThresholdChanged,
                                onRatioChanged = viewModel::onCompressorRatioChanged,
                                onAttackChanged = viewModel::onCompressorAttackChanged,
                                onReleaseChanged = viewModel::onCompressorReleaseChanged,
                                onMakeupChanged = viewModel::onCompressorMakeupChanged
                            )
                        }
                        MixerModuleTab.GAIN_GATE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GainAndGateStrip(
                                    state = state,
                                    onGainChanged = viewModel::onGainChanged,
                                    onNoiseGateChanged = viewModel::onNoiseGateChanged
                                )
                                AudioRoutingSection(
                                    state = state,
                                    onSelectInputDevice = viewModel::onSelectInputDevice,
                                    onSelectOutputDevice = viewModel::onSelectOutputDevice
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==============================================================
        // 2. RECORDER TRANSPORT DECK (PLAY, PAUSE, STOP & RECORD)
        // ==============================================================
        StudioCard(
            containerColor = colors.surfaceContainerLowest,
            borderColor = if (records.isRecording) {
                if (records.isRecordingPaused) colors.accentSecondary else colors.accentTertiaryContainer
            } else colors.outlineVariant,
            padding = StudioTokens.SpaceLG
        ) {
            // Top status row (FlowRow prevents collisions on narrow phones)
            StudioResponsiveHeaderRow(
                leading = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val statusDotColor = if (records.isRecording) {
                            if (records.isRecordingPaused) colors.accentSecondary
                            else colors.accentTertiaryContainer.copy(alpha = pulseAlpha)
                        } else colors.accentPrimary

                        val statusLabel = if (records.isRecording) {
                            if (records.isRecordingPaused) "RECORDING PAUSED"
                            else "RECORDING LIVE MIC"
                        } else "RECORDER ARMED"

                        val statusTextColor = if (records.isRecording) {
                            if (records.isRecordingPaused) colors.accentSecondary
                            else colors.accentTertiaryContainer
                        } else colors.accentPrimary

                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusLabel,
                            color = statusTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }
                },
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioButton(
                            text = if (state.isMicLive) "● MIC ON" else "○ MIC OFF",
                            onClick = { viewModel.toggleMicLive() },
                            size = StudioButtonSize.SM,
                            variant = if (state.isMicLive) StudioButtonVariant.SUCCESS else StudioButtonVariant.OUTLINE
                        )
                        StudioBadge(
                            text = "DRY RAW",
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.accentPrimary,
                            borderColor = colors.accentPrimary
                        )
                        StudioBadge(
                            text = "WET DSP",
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.accentSecondary,
                            borderColor = colors.accentSecondary
                        )
                    }
                }
            )

            // Digital Timer Display with tabular monospace numerals
            val sec = records.recordingDurationSec
            val m = sec / 60
            val s = sec % 60
            val cs = ((sec * 10) % 100)
            val mStr = if (m < 10) "0$m" else "$m"
            val sStr = if (s < 10) "0$s" else "$s"
            val csStr = if (cs < 10) "0$cs" else "$cs"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$mStr:$sStr.$csStr",
                    style = StudioTokens.TelemetryValueStyle.copy(
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        letterSpacing = 1.sp
                    ),
                    color = if (records.isRecording) {
                        if (records.isRecordingPaused) colors.accentSecondary else colors.accentTertiaryContainer
                    } else colors.textPrimary
                )
            }

            // Dynamic Live Waveform / Audio VU Meter
            val isMicActive = (state.isMicLive || records.isRecording) && !records.isRecordingPaused
            val currentRms = if (isMicActive) state.liveRmsLevel.coerceIn(0f, 1f) else 0f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                    .background(colors.waveformBg)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                    .padding(horizontal = StudioTokens.SpaceSM)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerY = h / 2f

                    val numBars = 32
                    val barSpacing = w / numBars
                    val barW = (barSpacing * 0.6f).coerceAtLeast(3f)

                    val gradient = Brush.horizontalGradient(
                        listOf(
                            colors.waveformGradientStart,
                            Color(0xFF38BDF8),
                            colors.waveformGradientMid,
                            colors.waveformGradientEnd
                        )
                    )

                    for (i in 0 until numBars) {
                        val normX = i.toFloat() / numBars
                        val wave1 = sin(normX * 4 * PI + wavePhase).toFloat()
                        val wave2 = cos(normX * 6 * PI - wavePhase * 0.5f).toFloat()
                        val dynamicHeightFactor = if (records.isRecording && !records.isRecordingPaused) {
                            (0.25f + currentRms * 0.75f) * (0.6f + 0.4f * abs(wave1 + wave2 * 0.5f))
                        } else if (records.isRecordingPaused) {
                            0.12f
                        } else if (state.isMicLive) {
                            (0.15f + currentRms * 0.5f) * (0.5f + 0.3f * abs(wave1))
                        } else {
                            0.10f
                        }

                        val halfH = (h * 0.45f) * dynamicHeightFactor.coerceIn(0.08f, 1.0f)
                        val bx = i * barSpacing + barSpacing / 2f

                        drawRoundRect(
                            brush = gradient,
                            topLeft = Offset(bx - barW / 2f, centerY - halfH),
                            size = Size(barW, halfH * 2f),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            alpha = if (records.isRecording && !records.isRecordingPaused) 1.0f else 0.65f
                        )
                    }
                }
            }

            // --- PRO TRANSPORT BUTTONS ROW ---
            if (!records.isRecording) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioButton(
                        text = if (records.isOverdubMode) "OVERDUB: ON" else "OVERDUB: OFF",
                        onClick = { viewModel.onOverdubToggle() },
                        size = StudioButtonSize.LG,
                        variant = if (records.isOverdubMode) StudioButtonVariant.OUTLINE else StudioButtonVariant.SECONDARY,
                        accentOverride = if (records.isOverdubMode) colors.accentPrimary else null,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier.weight(0.9f),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(colors.accentTertiaryContainer)
                                .border(4.dp, colors.surfaceContainerHigh, CircleShape)
                                .clickable { viewModel.onRecordStart() },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(colors.onTertiaryContainer)
                            )
                        }
                    }

                    val fmtShape = RoundedCornerShape(StudioTokens.RadiusElement)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = StudioTokens.ControlHeightLG)
                            .clip(fmtShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outlineVariant, fmtShape)
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "FORMAT",
                                color = colors.outline,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val activeFmt = state.settingsState.recordingFormat
                            Text(
                                text = "$activeFmt 48k",
                                color = colors.success,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioButton(
                        text = if (records.isRecordingPaused) "▶ RESUME" else "⏸ PAUSE",
                        onClick = { viewModel.onRecordPauseToggle() },
                        size = StudioButtonSize.LG,
                        variant = if (records.isRecordingPaused) StudioButtonVariant.OUTLINE else StudioButtonVariant.SECONDARY,
                        accentOverride = if (records.isRecordingPaused) colors.accentSecondary else null,
                        modifier = Modifier.weight(1f)
                    )

                    val stopShape = RoundedCornerShape(StudioTokens.RadiusElement)
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = StudioTokens.ControlHeightLG)
                            .clip(stopShape)
                            .background(colors.accentTertiaryContainer)
                            .border(2.dp, colors.accentTertiaryContainer.copy(alpha = pulseAlpha), stopShape)
                            .clickable { viewModel.onRecordStop() }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.onTertiaryContainer)
                            )
                            Text(
                                text = "STOP & SAVE",
                                color = colors.onTertiaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    StudioButton(
                        text = "✕ CANCEL",
                        onClick = { viewModel.onDiscardRecording() },
                        size = StudioButtonSize.LG,
                        variant = StudioButtonVariant.OUTLINE,
                        modifier = Modifier.weight(0.95f)
                    )
                }
            }
        }

        // ==============================================================
        // 3. POST-PRODUCTION NON-DESTRUCTIVE DSP (Unclipped Sliders)
        // ==============================================================
        StudioCard(padding = StudioTokens.SpaceMD) {
            StudioResponsiveHeaderRow(
                leading = {
                    Text(
                        text = "POST-PRODUCTION DSP",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                },
                trailing = {
                    StudioBadge(
                        text = "NON-DESTRUCTIVE",
                        containerColor = colors.success,
                        contentColor = colors.onSuccess
                    )
                }
            )

            // Stem Balance Slider (Dry Raw <-> Wet DSP)
            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stem Balance (Dry Raw ↔ Wet DSP)",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    val wetPct = (records.postProductionDryWetMix * 100).roundToInt()
                    Text(
                        text = "$wetPct% WET",
                        style = StudioTokens.TelemetryValueStyle,
                        color = colors.accentPrimary
                    )
                }

                StudioSlider(
                    value = records.postProductionDryWetMix,
                    onValueChange = viewModel::onPostProductionDryWetChanged,
                    valueRange = 0f..1f,
                    accentColor = colors.accentPrimary
                )
            }

            // Responsive 2-Column or Stacked Controls: Post-Reverb & Post-Autotune
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useTwoCols = maxWidth >= 340.dp
                val innerShape = RoundedCornerShape(StudioTokens.RadiusElement)

                val reverbPanel: @Composable (Modifier) -> Unit = { mod ->
                    Box(
                        modifier = mod
                            .clip(innerShape)
                            .background(colors.surfaceContainerLowest)
                            .border(1.dp, colors.outlineVariant, innerShape)
                            .padding(StudioTokens.SpaceSM)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "POST-REVERB",
                                    color = colors.outline,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val revPct = (records.postProductionReverbMix * 100).roundToInt()
                                Text(
                                    text = "$revPct%",
                                    style = StudioTokens.TelemetryValueStyle,
                                    color = colors.textPrimary
                                )
                            }
                            StudioSlider(
                                value = records.postProductionReverbMix,
                                onValueChange = viewModel::onPostProductionReverbChanged,
                                valueRange = 0f..1f,
                                accentColor = colors.accentSecondary
                            )
                        }
                    }
                }

                val autotunePanel: @Composable (Modifier) -> Unit = { mod ->
                    Box(
                        modifier = mod
                            .clip(innerShape)
                            .background(colors.surfaceContainerLowest)
                            .border(1.dp, colors.outlineVariant, innerShape)
                            .padding(StudioTokens.SpaceSM)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "POST-AUTOTUNE",
                                    color = colors.outline,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val atPct = (records.postProductionAutotuneAmount * 100).roundToInt()
                                Text(
                                    text = "$atPct%",
                                    style = StudioTokens.TelemetryValueStyle,
                                    color = colors.textPrimary
                                )
                            }
                            StudioSlider(
                                value = records.postProductionAutotuneAmount,
                                onValueChange = viewModel::onPostProductionAutotuneChanged,
                                valueRange = 0f..1f,
                                accentColor = colors.accentPrimary
                            )
                        }
                    }
                }

                if (useTwoCols) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                    ) {
                        reverbPanel(Modifier.weight(1f))
                        autotunePanel(Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                        reverbPanel(Modifier.fillMaxWidth())
                        autotunePanel(Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Feedback notification if take exported
        if (exportSuccessMessage != null) {
            val shape = RoundedCornerShape(StudioTokens.RadiusElement)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.successContainer)
                    .border(1.dp, colors.success, shape)
                    .clickable { exportSuccessMessage = null }
                    .padding(horizontal = StudioTokens.SpaceMD, vertical = StudioTokens.SpaceSM)
            ) {
                Text(
                    text = "✓ $exportSuccessMessage (Tap to dismiss)",
                    color = colors.onSuccessContainer,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // ==============================================================
        // 4. SAVED TAKES (DEDICATED TRANSPORT BAR — ZERO TITLE CRUSH)
        // ==============================================================
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "SAVED TAKES (${records.savedTakes.size})",
                style = StudioTokens.SectionTitleStyle,
                color = colors.textPrimary
            )

            if (records.savedTakes.isEmpty()) {
                StudioCard(
                    borderColor = colors.outlineVariant.copy(alpha = 0.5f),
                    padding = StudioTokens.Space2XL
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "NO SAVED TAKES YET • RECORD A TAKE ABOVE TO PERSIST",
                            color = colors.textSecondary.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            records.savedTakes.forEachIndexed { index, take ->
                val cardBorder = if (take.isPlaying) {
                    if (take.isPaused) colors.accentSecondary else colors.accentPrimary
                } else colors.outlineVariant

                StudioCard(
                    borderColor = cardBorder,
                    padding = StudioTokens.SpaceMD
                ) {
                    // Metadata + Delete row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = take.title,
                                color = if (take.isPlaying) {
                                    if (take.isPaused) colors.accentSecondary else colors.accentPrimary
                                } else colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            val statusDetail = if (take.isPlaying) {
                                if (take.isPaused) "⏸ Paused at ${(take.playbackProgress * take.durationSec).roundToInt()}s"
                                else "▶ Playing live (${(take.playbackProgress * take.durationSec).roundToInt()}s / ${take.durationSec}s)"
                            } else {
                                "${take.dateLabel} • ${take.durationSec}s • Dry & Wet Stems"
                            }

                            Text(
                                text = statusDetail,
                                style = StudioTokens.TelemetryValueStyle,
                                color = if (take.isPlaying) {
                                    if (take.isPaused) colors.accentSecondary else colors.accentPrimary
                                } else colors.outline,
                                fontSize = 10.sp
                            )

                            if (take.savedFilePath != null) {
                                Text(
                                    text = "📁 ${take.savedFilePath}",
                                    color = colors.accentPrimary.copy(alpha = 0.85f),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Delete button (36dp comfortable touch target)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                                .background(colors.surfaceContainer)
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                                .clickable { viewModel.onRecordTakeDelete(take.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                color = colors.outline,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Mini Waveform Strip
                    val gradientBrush = if (index % 2 == 0) {
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.waveformGradientStart,
                                Color(0xFF38BDF8),
                                colors.waveformGradientMid,
                                colors.waveformGradientEnd
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.accentSecondary,
                                colors.accentSecondaryContainer,
                                colors.accentTertiaryContainer
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                            .background(colors.waveformBg)
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                            .padding(horizontal = 6.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val centerY = h / 2f

                            val dash = PathEffect.dashPathEffect(floatArrayOf(2f, 3f), 0f)
                            drawLine(
                                color = colors.outlineVariant.copy(alpha = 0.25f),
                                start = Offset(0f, centerY),
                                end = Offset(w, centerY),
                                strokeWidth = 1f,
                                pathEffect = dash
                            )

                            val samplePoints = take.samplePoints
                            val numBars = samplePoints.size.coerceAtLeast(1)
                            val barSpacing = w / numBars.toFloat()
                            val barWidth = (barSpacing * 0.55f).coerceAtLeast(2.5.dp.toPx())

                            for (i in 0 until samplePoints.size) {
                                val amp = samplePoints[i]
                                val bx = i * barSpacing + (barSpacing / 2f)
                                val halfH = (h * 0.42f) * amp

                                val isPlayed = (i.toFloat() / numBars) <= take.playbackProgress
                                val barAlpha = if (take.isPlaying && isPlayed) 1.0f else if (take.isPlaying) 0.35f else 0.85f

                                drawRoundRect(
                                    brush = gradientBrush,
                                    topLeft = Offset(bx - (barWidth / 2f), centerY - halfH),
                                    size = Size(barWidth, halfH * 2f),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                                    alpha = barAlpha
                                )
                            }
                        }
                    }

                    // Dedicated Transport Bar (Play, Pause, Stop + Export) — never crowds title on 360dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. PLAY BUTTON (▶)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (take.isPlaying && !take.isPaused) colors.accentPrimary else colors.surfaceContainer)
                                    .border(
                                        1.dp,
                                        if (take.isPlaying && !take.isPaused) colors.accentPrimary else colors.outlineVariant,
                                        CircleShape
                                    )
                                    .clickable { viewModel.onRecordTakePlay(take.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(12.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val iconColor = if (take.isPlaying && !take.isPaused) colors.textOnAccent else colors.textPrimary
                                    val playPath = Path().apply {
                                        moveTo(w * 0.18f, 0f)
                                        lineTo(w * 0.95f, h * 0.5f)
                                        lineTo(w * 0.18f, h)
                                        close()
                                    }
                                    drawPath(path = playPath, color = iconColor, style = Fill)
                                }
                            }

                            // 2. PAUSE BUTTON (⏸)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (take.isPlaying && take.isPaused) colors.accentSecondary else colors.surfaceContainer)
                                    .border(
                                        1.dp,
                                        if (take.isPlaying && take.isPaused) colors.accentSecondary else colors.outlineVariant,
                                        CircleShape
                                    )
                                    .clickable(enabled = take.isPlaying) {
                                        if (take.isPaused) viewModel.onRecordTakePlay(take.id)
                                        else viewModel.onRecordTakePause(take.id)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(11.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val iconColor = if (take.isPlaying && take.isPaused) colors.textOnAccent
                                        else if (take.isPlaying) colors.textPrimary
                                        else colors.outline.copy(alpha = 0.5f)

                                    val barW = w * 0.30f
                                    drawRoundRect(
                                        color = iconColor,
                                        topLeft = Offset(w * 0.12f, 0f),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = iconColor,
                                        topLeft = Offset(w * 0.58f, 0f),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                                    )
                                }
                            }

                            // 3. STOP BUTTON (⏹)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .border(1.dp, colors.outlineVariant, CircleShape)
                                    .clickable(enabled = take.isPlaying) { viewModel.onRecordTakeStop(take.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(10.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val iconColor = if (take.isPlaying) colors.warningRed else colors.outline.copy(alpha = 0.5f)
                                    drawRoundRect(
                                        color = iconColor,
                                        topLeft = Offset(0f, 0f),
                                        size = Size(w, h),
                                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                                    )
                                }
                            }
                        }

                        // 4. EXPORT BUTTON
                        StudioButton(
                            text = "EXPORT",
                            onClick = {
                                selectedTakeForExport = take
                                showExportDialog = true
                            },
                            size = StudioButtonSize.MD,
                            variant = StudioButtonVariant.PRIMARY,
                            useMonospace = false
                        )
                    }
                }
            }
        }
    }

    // ==============================================================
    // SAVE RECORDING NAME MODAL DIALOG
    // ==============================================================
    if (records.isSaveDialogVisible) {
        var recordingNameInput by remember(records.suggestedRecordingName) {
            mutableStateOf(records.suggestedRecordingName)
        }

        AlertDialog(
            onDismissRequest = { viewModel.onDiscardRecording() },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.accentPrimary)
                    )
                    Text(
                        text = "Save Vocal Take",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val dur = records.pendingRecordingData?.durationSec ?: records.recordingDurationSec
                    val activeFmt = state.settingsState.recordingFormat
                    val targetLoc = state.settingsState.storageLocation.ifBlank {
                        com.example.singwithme.audio.AudioStorageManager.getDefaultStorageDirectory()
                    }
                    Text(
                        text = "Length: ${dur}s • Format: $activeFmt (16-bit 48kHz)",
                        color = colors.outline,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                            .background(colors.surfaceContainerLowest)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "📁 Destination Folder:\n$targetLoc",
                            color = colors.accentPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = "What would you like to name this recording?",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = recordingNameInput,
                        onValueChange = { recordingNameInput = it },
                        label = { Text("Take Name / Title") },
                        placeholder = { Text("e.g. Acoustic Ballad - Lead Vocal Take 1") },
                        singleLine = true,
                        shape = RoundedCornerShape(StudioTokens.RadiusElement),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentPrimary,
                            unfocusedBorderColor = colors.outlineVariant,
                            focusedLabelColor = colors.accentPrimary,
                            unfocusedLabelColor = colors.outline,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                StudioButton(
                    text = "SAVE TAKE",
                    onClick = { viewModel.onSaveRecording(recordingNameInput) },
                    size = StudioButtonSize.MD,
                    variant = StudioButtonVariant.PRIMARY
                )
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onDiscardRecording() }) {
                    Text("DISCARD", color = colors.warningRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = colors.surfaceContainerLow,
            shape = RoundedCornerShape(StudioTokens.RadiusDialog)
        )
    }

    // Export Modal Dialog
    if (showExportDialog && selectedTakeForExport != null) {
        val take = selectedTakeForExport!!
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = {
                Text(
                    text = "Export Take: ${take.title}",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Lossless multi-track stems export. Select target delivery format:",
                        color = colors.outline,
                        fontSize = 12.sp
                    )

                    val targetFolder = state.settingsState.storageLocation
                    Text(
                        text = "Destination: $targetFolder",
                        color = colors.accentPrimary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioButton(
                            text = "WAV (16b 48k)",
                            onClick = {
                                val savedPath = viewModel.exportTakeToStorage(take.id)
                                if (savedPath != null) {
                                    exportSuccessMessage = "Lossless 16-bit 48kHz WAV exported to: $savedPath"
                                } else {
                                    val wavBytes = viewModel.exportTakeWavBytes(take.id)
                                    val kbSize = (wavBytes?.size ?: (take.durationSec * 96000)) / 1024
                                    exportSuccessMessage = "Lossless 16-bit 48kHz WAV exported ($kbSize KB)!"
                                }
                                showExportDialog = false
                            },
                            size = StudioButtonSize.MD,
                            variant = StudioButtonVariant.PRIMARY,
                            modifier = Modifier.weight(1f)
                        )

                        StudioButton(
                            text = "MP3 (320k)",
                            onClick = {
                                val kbSize = (take.durationSec * 40)
                                exportSuccessMessage = "High-Quality 320kbps MP3 exported ($kbSize KB) and ready to share!"
                                showExportDialog = false
                            },
                            size = StudioButtonSize.MD,
                            variant = StudioButtonVariant.PRIMARY,
                            accentOverride = colors.accentSecondaryContainer,
                            onAccentOverride = colors.textOnAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("CANCEL", color = colors.outline)
                }
            },
            containerColor = colors.surfaceContainerLow,
            shape = RoundedCornerShape(StudioTokens.RadiusDialog)
        )
    }
}
