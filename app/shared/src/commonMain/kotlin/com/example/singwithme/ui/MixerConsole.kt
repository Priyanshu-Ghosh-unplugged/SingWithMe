package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.dsp.HarmonyMode
import com.example.singwithme.dsp.VoiceEffectType
import com.example.singwithme.model.DelayState
import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import com.example.singwithme.model.ReverbState
import com.example.singwithme.model.SingSessionState
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * DSP Processor Module tabs (Ableton Live / Hardware Rack Device Selector)
 */
enum class MixerModuleTab(val label: String, val shortLabel: String, val icon: String) {
    ALL("FULL CONSOLE", "CONSOLE", "🎛️"),
    GAIN_GATE("GAIN & GATE", "GAIN/GATE", "🎚️"),
    AUTOTUNE("AUTO-TUNE", "AUTOTUNE", "🎵"),
    EQUALIZER("12-CH EQ", "12-CH EQ", "📊"),
    COMPRESSOR("COMPRESSOR", "COMP", "⚡"),
    HARMONIZER("HARMONIES", "VOX", "👥"),
    VOICE_FX("VOICE FX", "FX", "🎙️"),
    REVERB_DELAY("REVERB & DELAY", "TIME", "✨")
}

@Composable
fun MixerConsole(
    state: SingSessionState,
    onGainChanged: (Float) -> Unit,
    onNoiseGateChanged: (Float) -> Unit,
    onAutoTuneToggle: (Boolean) -> Unit,
    onAutoTuneKeyChanged: (MusicalKey) -> Unit,
    onAutoTuneScaleChanged: (MusicalScale) -> Unit,
    onAutoTuneAmountChanged: (Float) -> Unit,
    onAutoTuneSpeedChanged: (Float) -> Unit,
    onEqBassChanged: (Float) -> Unit,
    onEqMidChanged: (Float) -> Unit,
    onEqTrebleChanged: (Float) -> Unit,
    onFullEqBandChanged: (Int, Float) -> Unit = { _, _ -> },
    onFullEqAllBandsChanged: (FloatArray) -> Unit = {},
    onFullEqReset: () -> Unit = {},
    onFullEqToggle: (Boolean) -> Unit = {},
    onCompressorToggle: (Boolean) -> Unit = {},
    onCompressorThresholdChanged: (Float) -> Unit = {},
    onCompressorRatioChanged: (Float) -> Unit = {},
    onCompressorAttackChanged: (Float) -> Unit = {},
    onCompressorReleaseChanged: (Float) -> Unit = {},
    onCompressorMakeupChanged: (Float) -> Unit = {},
    onHarmonizerToggle: (Boolean) -> Unit = {},
    onHarmonizerDoublerMixChanged: (Float) -> Unit = {},
    onHarmonizerHarmonyMixChanged: (Float) -> Unit = {},
    onModeChanged: (HarmonyMode) -> Unit = {},
    onVoiceEffectChanged: (VoiceEffectType) -> Unit = {},
    onVoiceEffectIntensityChanged: (Float) -> Unit = {},
    onVoiceEffectParameterChanged: (Float) -> Unit = {},
    onReverbDecayChanged: (Float) -> Unit,
    onReverbMixChanged: (Float) -> Unit,
    onReverbToggle: (Boolean) -> Unit,
    onDelayToggle: (Boolean) -> Unit,
    onDelayTimeChanged: (Float) -> Unit,
    onDelayFeedbackChanged: (Float) -> Unit,
    onDelayMixChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(MixerModuleTab.ALL) }
    val colors = SingTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StudioTokens.SpaceLG),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
    ) {
        // --- DSP PROCESSOR MODULES SWITCHER ---
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            StudioResponsiveHeaderRow(
                leading = {
                    Text(
                        text = "DSP PROCESSOR MODULES",
                        style = StudioTokens.SectionTitleStyle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailing = {
                    Text(
                        text = if (activeTab == MixerModuleTab.ALL) "SHOWING ALL" else "SOLO: ${activeTab.label}",
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )

            val scrollTabs = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollTabs),
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                MixerModuleTab.entries.forEach { tab ->
                    StudioChip(
                        text = tab.label,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        minHeight = 36.dp
                    )
                }
            }
        }

        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.GAIN_GATE) {
            GainAndGateStrip(
                state = state,
                onGainChanged = onGainChanged,
                onNoiseGateChanged = onNoiseGateChanged
            )
        }

        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.AUTOTUNE) {
            AutoTuneSection(
                state = state,
                onToggle = onAutoTuneToggle,
                onKeyChanged = onAutoTuneKeyChanged,
                onScaleChanged = onAutoTuneScaleChanged,
                onAmountChanged = onAutoTuneAmountChanged,
                onSpeedChanged = onAutoTuneSpeedChanged
            )
        }

        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.EQUALIZER) {
            StudioEqualizer12Band(
                state = state,
                onBandChanged = onFullEqBandChanged,
                onAllBandsChanged = onFullEqAllBandsChanged,
                onReset = onFullEqReset,
                onToggle = onFullEqToggle
            )
        }

        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.COMPRESSOR) {
            CompressorSection(
                state = state,
                onToggle = onCompressorToggle,
                onThresholdChanged = onCompressorThresholdChanged,
                onRatioChanged = onCompressorRatioChanged,
                onAttackChanged = onCompressorAttackChanged,
                onReleaseChanged = onCompressorReleaseChanged,
                onMakeupChanged = onCompressorMakeupChanged
            )
        }

        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.HARMONIZER) {
            HarmonizerSection(
                state = state,
                onToggle = onHarmonizerToggle,
                onDoublerMixChanged = onHarmonizerDoublerMixChanged,
                onHarmonyMixChanged = onHarmonizerHarmonyMixChanged,
                onModeChanged = onModeChanged
            )
        }

        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.VOICE_FX) {
            VoiceEffectsSection(
                state = state,
                onEffectChanged = onVoiceEffectChanged,
                onIntensityChanged = onVoiceEffectIntensityChanged,
                onParameterChanged = onVoiceEffectParameterChanged
            )
        }

        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.REVERB_DELAY) {
            FxSection(
                state = state,
                onReverbToggle = onReverbToggle,
                onReverbDecayChanged = onReverbDecayChanged,
                onReverbMixChanged = onReverbMixChanged,
                onDelayToggle = onDelayToggle,
                onDelayTimeChanged = onDelayTimeChanged,
                onDelayFeedbackChanged = onDelayFeedbackChanged,
                onDelayMixChanged = onDelayMixChanged
            )
        }
    }
}

/**
 * 2-Column Mixer Channel Strip: Master Input Gain & Noise Gate
 */
@Composable
fun GainAndGateStrip(
    state: SingSessionState,
    onGainChanged: (Float) -> Unit,
    onNoiseGateChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    var isClipGuardActive by remember { mutableStateOf(true) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
    ) {
        // Left Strip: Master Input Gain
        StudioCard(
            modifier = Modifier.weight(1f),
            padding = StudioTokens.SpaceMD
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "INPUT GAIN",
                    color = colors.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val gainInt = state.inputGainDb.toInt()
                Text(
                    text = "${if (gainInt > 0) "+" else ""}$gainInt dB",
                    color = colors.accentPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    style = StudioTokens.TelemetryValueStyle.copy(fontSize = 18.sp),
                    maxLines = 1
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StudioSlider(
                    value = state.inputGainDb,
                    onValueChange = onGainChanged,
                    valueRange = -24.0f..24.0f,
                    accentColor = colors.accentPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "-24", color = colors.textMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "0", color = colors.textMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "+24", color = colors.textMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
            }

            StudioButton(
                text = if (isClipGuardActive) "🛡️ CLIP GUARD" else "GUARD: OFF",
                onClick = { isClipGuardActive = !isClipGuardActive },
                size = StudioButtonSize.SM,
                variant = if (isClipGuardActive) StudioButtonVariant.OUTLINE else StudioButtonVariant.SUBTLE,
                accentOverride = if (isClipGuardActive) colors.accentPrimary else null,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Right Strip: Noise Gate / Squelch
        StudioCard(
            modifier = Modifier.weight(1f),
            padding = StudioTokens.SpaceMD
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "NOISE GATE",
                    color = colors.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${state.noiseGateThresholdDb.toInt()} dB",
                    color = colors.accentSecondary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    style = StudioTokens.TelemetryValueStyle.copy(fontSize = 18.sp),
                    maxLines = 1
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StudioSlider(
                    value = state.noiseGateThresholdDb,
                    onValueChange = onNoiseGateChanged,
                    valueRange = -80.0f..0.0f,
                    accentColor = colors.accentSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "-80", color = colors.textMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "-40", color = colors.textMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "0", color = colors.textMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // Non-interactive status indicator (visually distinct from clickable CLIP GUARD button)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = StudioTokens.ControlHeightSM)
                    .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                    .background(colors.surfaceContainerLowest)
                    .border(1.dp, colors.accentSecondary.copy(alpha = 0.45f), RoundedCornerShape(StudioTokens.RadiusElement))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.isNoiseGateActive) "● GATE CLOSED" else "○ GATE OPEN",
                    color = colors.accentSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Autotune / Pitch Fix Matrix
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoTuneSection(
    state: SingSessionState,
    onToggle: (Boolean) -> Unit,
    onKeyChanged: (MusicalKey) -> Unit,
    onScaleChanged: (MusicalScale) -> Unit,
    onAmountChanged: (Float) -> Unit,
    onSpeedChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val at = state.autoTuneState
    val isEnabled = at.isEnabled
    val colors = SingTheme.colors

    StudioCard(
        modifier = modifier,
        borderColor = if (isEnabled) colors.accentPrimary else colors.outlineVariant,
        padding = StudioTokens.SpaceMD
    ) {
        // Header: Icon + Title + Power Switch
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
                Text(text = "⚡", fontSize = 14.sp)
                Text(
                    text = "AUTOTUNE / PITCH FIX",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.textOnAccent,
                    checkedTrackColor = colors.accentPrimary,
                    uncheckedThumbColor = colors.textMuted,
                    uncheckedTrackColor = colors.surfaceContainerHighest
                )
            )
        }

        AnimatedVisibility(visible = isEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)) {
                // OLED Pitch Tuner Readout Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(colors.surfaceContainerLowest)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                        .padding(horizontal = StudioTokens.SpaceMD, vertical = StudioTokens.SpaceSM),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (at.isPitchDetected) "VOCAL: ${at.detectedPitchHz.toInt()} Hz (${at.detectedNote})"
                            else if (state.isMicLive) "VOCAL: DETECTING..."
                            else "VOCAL: IDLE",
                            color = colors.accentTertiaryContainer,
                            style = StudioTokens.TelemetryValueStyle,
                            maxLines = 1
                        )
                        Text(
                            text = if (at.isPitchDetected) "${at.detectedNote} → ${at.targetNote}" else "--",
                            color = colors.textPrimary,
                            style = StudioTokens.TelemetryValueStyle,
                            maxLines = 1
                        )
                        Text(
                            text = if (at.isPitchDetected) "LOCK: ${at.targetNote}" else "LOCK: ${at.key.displayName}",
                            color = colors.accentPrimary,
                            style = StudioTokens.TelemetryValueStyle,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.surfaceContainerHighest)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(36.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.accentPrimary)
                        )
                    }
                }

                // Style Presets
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "STYLE PRESET",
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                    ) {
                        StudioChip(
                            text = "T-Pain",
                            selected = at.speed <= 0.05f && at.amount >= 0.95f,
                            onClick = { onSpeedChanged(0.0f); onAmountChanged(1.0f) },
                            minHeight = 36.dp,
                            modifier = Modifier.weight(1f)
                        )
                        StudioChip(
                            text = "Pop Studio",
                            selected = at.speed in 0.10f..0.25f && at.amount in 0.75f..0.90f,
                            onClick = { onSpeedChanged(0.15f); onAmountChanged(0.85f) },
                            minHeight = 36.dp,
                            modifier = Modifier.weight(1f)
                        )
                        StudioChip(
                            text = "Natural",
                            selected = at.speed >= 0.45f,
                            onClick = { onSpeedChanged(0.55f); onAmountChanged(0.60f) },
                            minHeight = 36.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Musical Key (Root) - Chromatic Keybed
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "MUSICAL KEY (ROOT)",
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isDesktop = maxWidth >= 600.dp
                        if (isDesktop) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)
                            ) {
                                MusicalKey.entries.forEach { key ->
                                    KeyChip(
                                        key = key,
                                        isSelected = at.key == key,
                                        onClick = { onKeyChanged(key) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)
                                ) {
                                    MusicalKey.entries.take(6).forEach { key ->
                                        KeyChip(
                                            key = key,
                                            isSelected = at.key == key,
                                            onClick = { onKeyChanged(key) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)
                                ) {
                                    MusicalKey.entries.drop(6).take(6).forEach { key ->
                                        KeyChip(
                                            key = key,
                                            isSelected = at.key == key,
                                            onClick = { onKeyChanged(key) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Scale Mode
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SCALE MODE",
                        color = colors.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                    val scrollScales = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollScales),
                        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                    ) {
                        MusicalScale.entries.forEach { scale ->
                            StudioChip(
                                text = scale.displayName,
                                selected = at.scale == scale,
                                onClick = { onScaleChanged(scale) },
                                selectedColor = colors.accentSecondary,
                                onSelectedColor = colors.textOnAccent,
                                minHeight = 34.dp
                            )
                        }
                    }
                }

                // Precision Calibrated Sliders: responsive 2-col on wide, stacked on narrow phones
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val sideBySide = maxWidth >= 460.dp
                    if (sideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
                        ) {
                            RetuneSpeedControl(at.speed, onSpeedChanged, Modifier.weight(1f))
                            CorrectionStrengthControl(at.amount, onAmountChanged, Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                            RetuneSpeedControl(at.speed, onSpeedChanged, Modifier.fillMaxWidth())
                            CorrectionStrengthControl(at.amount, onAmountChanged, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RetuneSpeedControl(
    speed: Float,
    onSpeedChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RETUNE SPEED",
                color = colors.textMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (speed <= 0.05f) "HARD (0%)" else "FAST (${(speed * 100).toInt()}%)",
                color = colors.accentPrimary,
                style = StudioTokens.TelemetryValueStyle,
                maxLines = 1
            )
        }
        StudioSlider(
            value = speed,
            onValueChange = onSpeedChanged,
            valueRange = 0.0f..1.0f,
            accentColor = colors.accentPrimary
        )
    }
}

@Composable
private fun CorrectionStrengthControl(
    amount: Float,
    onAmountChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CORRECTION STRENGTH",
                color = colors.textMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${(amount * 100).toInt()}%",
                color = colors.accentPrimary,
                style = StudioTokens.TelemetryValueStyle,
                maxLines = 1
            )
        }
        StudioSlider(
            value = amount,
            onValueChange = onAmountChanged,
            valueRange = 0.0f..1.0f,
            accentColor = colors.accentPrimary
        )
    }
}

@Composable
private fun KeyChip(
    key: MusicalKey,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val isAccidental = key.displayName.contains("#")
    val shape = RoundedCornerShape(StudioTokens.RadiusElement)

    Box(
        modifier = modifier
            .heightIn(min = StudioTokens.ControlHeightMD)
            .clip(shape)
            .background(
                if (isSelected) colors.accentPrimary
                else if (isAccidental) colors.surfaceContainerLowest
                else colors.surfaceContainer
            )
            .border(1.dp, if (isSelected) colors.accentPrimary else colors.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = key.displayName,
            color = if (isSelected) colors.textOnAccent else colors.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ---------------------------------------------------------------------------
// 4. VOCAL DYNAMICS COMPRESSOR WITH LIVE GAIN REDUCTION METERING
// ---------------------------------------------------------------------------
@Composable
fun CompressorSection(
    state: SingSessionState,
    onToggle: (Boolean) -> Unit,
    onThresholdChanged: (Float) -> Unit,
    onRatioChanged: (Float) -> Unit,
    onAttackChanged: (Float) -> Unit,
    onReleaseChanged: (Float) -> Unit,
    onMakeupChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val comp = state.compressorState
    val isEnabled = comp.isEnabled
    val liveGr = comp.liveGainReductionDb
    val colors = SingTheme.colors

    StudioCard(
        modifier = modifier,
        borderColor = if (isEnabled) colors.accentSecondary else colors.outlineVariant,
        padding = StudioTokens.SpaceMD
    ) {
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
                Text(text = "⚡", fontSize = 14.sp)
                Text(
                    text = "VOCAL COMPRESSOR",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isEnabled) {
                    StudioBadge(
                        text = "GR ${((liveGr * 10).roundToInt() / 10.0f)} dB",
                        containerColor = colors.surfaceContainer,
                        contentColor = colors.accentSecondary,
                        borderColor = colors.accentSecondary.copy(alpha = 0.5f)
                    )
                }
            }

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.textOnAccent,
                    checkedTrackColor = colors.accentSecondary,
                    uncheckedThumbColor = colors.textMuted,
                    uncheckedTrackColor = colors.surfaceContainerHighest
                )
            )
        }

        AnimatedVisibility(visible = isEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                val grFraction = (abs(liveGr) / 18.0f).coerceIn(0.0f, 1.0f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.surfaceContainerLowest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = grFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.accentSecondary)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "THRESHOLD", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "${comp.thresholdDb.toInt()} dB", color = colors.accentSecondary, style = StudioTokens.TelemetryValueStyle)
                }
                StudioSlider(
                    value = comp.thresholdDb,
                    onValueChange = onThresholdChanged,
                    valueRange = -40.0f..0.0f,
                    accentColor = colors.accentSecondary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "RATIO", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "${((comp.ratio * 10).roundToInt() / 10.0f)}:1", color = colors.accentSecondary, style = StudioTokens.TelemetryValueStyle)
                }
                StudioSlider(
                    value = comp.ratio,
                    onValueChange = onRatioChanged,
                    valueRange = 1.0f..12.0f,
                    accentColor = colors.accentSecondary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "MAKEUP GAIN", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "+${((comp.makeupGainDb * 10).roundToInt() / 10.0f)} dB", color = colors.accentSecondary, style = StudioTokens.TelemetryValueStyle)
                }
                StudioSlider(
                    value = comp.makeupGainDb,
                    onValueChange = onMakeupChanged,
                    valueRange = 0.0f..18.0f,
                    accentColor = colors.accentSecondary
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5. HARMONIZER & MULTI-VOICE CHORUS
// ---------------------------------------------------------------------------
@Composable
fun HarmonizerSection(
    state: SingSessionState,
    onToggle: (Boolean) -> Unit,
    onDoublerMixChanged: (Float) -> Unit,
    onHarmonyMixChanged: (Float) -> Unit,
    onModeChanged: (HarmonyMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val harm = state.harmonizerState
    val isEnabled = harm.isEnabled
    val colors = SingTheme.colors

    StudioCard(
        modifier = modifier,
        borderColor = if (isEnabled) colors.accentTertiaryContainer else colors.outlineVariant,
        padding = StudioTokens.SpaceMD
    ) {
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
                Text(text = "👥", fontSize = 14.sp)
                Text(
                    text = "HARMONIZER & CHOIR",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.textOnAccent,
                    checkedTrackColor = colors.accentTertiaryContainer,
                    uncheckedThumbColor = colors.textMuted,
                    uncheckedTrackColor = colors.surfaceContainerHighest
                )
            )
        }

        AnimatedVisibility(visible = isEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                val scrollModes = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollModes),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                ) {
                    HarmonyMode.entries.forEach { mode ->
                        StudioChip(
                            text = mode.displayName,
                            selected = harm.mode == mode,
                            onClick = { onModeChanged(mode) },
                            selectedColor = colors.accentTertiaryContainer,
                            onSelectedColor = Color.White,
                            minHeight = 34.dp
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "DOUBLER MIX", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "${(harm.doublerMix * 100).toInt()}%", color = colors.accentTertiaryContainer, style = StudioTokens.TelemetryValueStyle)
                }
                StudioSlider(
                    value = harm.doublerMix,
                    onValueChange = onDoublerMixChanged,
                    valueRange = 0.0f..1.0f,
                    accentColor = colors.accentTertiaryContainer
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "HARMONY MIX", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "${(harm.harmonyMix * 100).toInt()}%", color = colors.accentTertiaryContainer, style = StudioTokens.TelemetryValueStyle)
                }
                StudioSlider(
                    value = harm.harmonyMix,
                    onValueChange = onHarmonyMixChanged,
                    valueRange = 0.0f..1.0f,
                    accentColor = colors.accentTertiaryContainer
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 6. CREATIVE VOICE EFFECTS SECTION
// ---------------------------------------------------------------------------
@Composable
fun VoiceEffectsSection(
    state: SingSessionState,
    onEffectChanged: (VoiceEffectType) -> Unit,
    onIntensityChanged: (Float) -> Unit,
    onParameterChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val ves = state.voiceEffectsState
    val isCustomEffect = ves.effect != VoiceEffectType.NONE
    val colors = SingTheme.colors

    StudioCard(
        modifier = modifier,
        borderColor = if (isCustomEffect) colors.accentPrimary else colors.outlineVariant,
        padding = StudioTokens.SpaceMD
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = "🎙️", fontSize = 14.sp)
            Text(
                text = "CREATIVE VOICE EFFECTS",
                color = colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val scrollFx = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollFx),
            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
        ) {
            VoiceEffectType.entries.forEach { effect ->
                StudioChip(
                    text = effect.displayName,
                    selected = ves.effect == effect,
                    onClick = { onEffectChanged(effect) },
                    minHeight = 34.dp
                )
            }
        }

        AnimatedVisibility(visible = isCustomEffect) {
            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "EFFECT INTENSITY", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "${(ves.intensity * 100).toInt()}%", color = colors.accentPrimary, style = StudioTokens.TelemetryValueStyle)
                }
                StudioSlider(
                    value = ves.intensity,
                    onValueChange = onIntensityChanged,
                    valueRange = 0.0f..1.0f,
                    accentColor = colors.accentPrimary
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 8. STUDIO TIME-BASED FX (DELAY & REVERB)
// ---------------------------------------------------------------------------
@Composable
fun FxSection(
    state: SingSessionState,
    onReverbToggle: (Boolean) -> Unit,
    onReverbDecayChanged: (Float) -> Unit,
    onReverbMixChanged: (Float) -> Unit,
    onDelayToggle: (Boolean) -> Unit,
    onDelayTimeChanged: (Float) -> Unit,
    onDelayFeedbackChanged: (Float) -> Unit,
    onDelayMixChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
    ) {
        // REVERB CARD
        StudioCard(
            borderColor = if (state.reverbState.isEnabled) colors.accentPrimary else colors.outlineVariant,
            padding = StudioTokens.SpaceMD
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "✨", fontSize = 14.sp)
                    Text(
                        text = "STUDIO REVERB",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = state.reverbState.isEnabled,
                    onCheckedChange = onReverbToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.textOnAccent,
                        checkedTrackColor = colors.accentPrimary,
                        uncheckedThumbColor = colors.textMuted,
                        uncheckedTrackColor = colors.surfaceContainerHighest
                    )
                )
            }

            AnimatedVisibility(visible = state.reverbState.isEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "DECAY TIME", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text(text = "${((state.reverbState.decayTimeSec * 10).roundToInt() / 10.0f)}s", color = colors.accentPrimary, style = StudioTokens.TelemetryValueStyle)
                    }
                    StudioSlider(
                        value = state.reverbState.decayTimeSec,
                        onValueChange = onReverbDecayChanged,
                        valueRange = ReverbState.MIN_DECAY..ReverbState.MAX_DECAY,
                        accentColor = colors.accentPrimary
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "WET / DRY MIX", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text(text = "${(state.reverbState.wetDryMix * 100).toInt()}%", color = colors.accentPrimary, style = StudioTokens.TelemetryValueStyle)
                    }
                    StudioSlider(
                        value = state.reverbState.wetDryMix,
                        onValueChange = onReverbMixChanged,
                        valueRange = 0.0f..1.0f,
                        accentColor = colors.accentPrimary
                    )
                }
            }
        }

        // DELAY / ECHO CARD
        StudioCard(
            borderColor = if (state.delayState.isEnabled) colors.accentSecondary else colors.outlineVariant,
            padding = StudioTokens.SpaceMD
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "🔁", fontSize = 14.sp)
                    Text(
                        text = "STUDIO DELAY / ECHO",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = state.delayState.isEnabled,
                    onCheckedChange = onDelayToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.textOnAccent,
                        checkedTrackColor = colors.accentSecondary,
                        uncheckedThumbColor = colors.textMuted,
                        uncheckedTrackColor = colors.surfaceContainerHighest
                    )
                )
            }

            AnimatedVisibility(visible = state.delayState.isEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "DELAY TIME", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text(text = "${state.delayState.timeMs.toInt()} ms", color = colors.accentSecondary, style = StudioTokens.TelemetryValueStyle)
                    }
                    StudioSlider(
                        value = state.delayState.timeMs,
                        onValueChange = onDelayTimeChanged,
                        valueRange = DelayState.MIN_TIME_MS..DelayState.MAX_TIME_MS,
                        accentColor = colors.accentSecondary
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 340.dp
                        if (sideBySide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
                            ) {
                                DelayFeedbackControl(state.delayState.feedback, onDelayFeedbackChanged, Modifier.weight(1f))
                                DelayMixControl(state.delayState.wetDryMix, onDelayMixChanged, Modifier.weight(1f))
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                                DelayFeedbackControl(state.delayState.feedback, onDelayFeedbackChanged, Modifier.fillMaxWidth())
                                DelayMixControl(state.delayState.wetDryMix, onDelayMixChanged, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DelayFeedbackControl(
    feedback: Float,
    onFeedbackChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = "FEEDBACK", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            Text(text = "${(feedback * 100).toInt()}%", color = colors.accentSecondary, style = StudioTokens.TelemetryValueStyle)
        }
        StudioSlider(
            value = feedback,
            onValueChange = onFeedbackChanged,
            valueRange = DelayState.MIN_FEEDBACK..DelayState.MAX_FEEDBACK,
            accentColor = colors.accentSecondary
        )
    }
}

@Composable
private fun DelayMixControl(
    mix: Float,
    onMixChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = "WET MIX", color = colors.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            Text(text = "${(mix * 100).toInt()}%", color = colors.accentSecondary, style = StudioTokens.TelemetryValueStyle)
        }
        StudioSlider(
            value = mix,
            onValueChange = onMixChanged,
            valueRange = 0.0f..1.0f,
            accentColor = colors.accentSecondary
        )
    }
}
