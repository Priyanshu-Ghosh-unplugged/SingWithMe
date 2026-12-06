package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.singwithme.model.AlertBanner
import com.example.singwithme.model.AppNavTab
import com.example.singwithme.model.SingSessionState
import com.example.singwithme.viewmodel.SingViewModel

/**
 * Adaptive Master Studio Console Screen:
 * - Desktop Layout (width >= 840.dp): Max 1280.dp centered workspace with responsive header & 2-column rack
 * - Mobile Layout (width < 840.dp): Fluid width up to 480.dp, overflow-safe scroll area + pinned StudioBottomNavBar
 */
@Composable
fun MainScreen(
    onRequestMicrophonePermission: () -> Unit = {},
    hasMicrophonePermission: Boolean = true,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    viewModel: SingViewModel = viewModel { SingViewModel() }
) {
    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val colors = SingTheme.colors

    LaunchedEffect(hasMicrophonePermission) {
        viewModel.onPermissionResult(hasMicrophonePermission)
    }

    LaunchedEffect(state.currentNavTab) {
        scrollState.scrollTo(0)
    }

    val isLive = state.isMicLive
    val inputRms = if (isLive) state.liveRmsLevel.coerceIn(0.0f, 1.0f) else 0.0f
    val gainMultiplier = (1.0f + (state.inputGainDb / 12.0f)).coerceIn(0.1f, 2.5f)
    val compMakeup = if (state.compressorState.isEnabled) (state.compressorState.makeupGainDb / 6.0f) else 0.0f
    val reverbTail = if (state.reverbState.isEnabled) state.reverbState.wetDryMix * 0.25f else 0.0f
    val outputRms = if (isLive && !state.isNoiseGateActive) {
        ((inputRms * gainMultiplier * 0.9f) + compMakeup * 0.1f + reverbTail * 0.15f).coerceIn(0.0f, 1.0f)
    } else 0.0f

    var activeTab by remember { mutableStateOf(MixerModuleTab.ALL) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDesktop = maxWidth >= 840.dp
            val viewportWidth = maxWidth

            if (isDesktop) {
                // ==============================================================
                // DESKTOP WORKSPACE (fluid up to max-w-[1280dp])
                // ==============================================================
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DesktopTopHeader(
                        state = state,
                        viewportWidth = viewportWidth,
                        currentNavTab = state.currentNavTab,
                        onNavTabSelected = viewModel::onNavTabSelected,
                        onToggleMic = {
                            if (!state.hasMicPermission) {
                                onRequestMicrophonePermission()
                            } else {
                                viewModel.toggleMicLive()
                            }
                        },
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme
                    )

                    Spacer(modifier = Modifier.height(StudioTokens.SpaceMD))

                    Column(
                        modifier = Modifier
                            .widthIn(max = 1280.dp)
                            .fillMaxWidth()
                            .padding(horizontal = StudioTokens.Space2XL),
                        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
                    ) {
                        when (state.currentNavTab) {
                            AppNavTab.STUDIO -> {
                                // Top Row: OLED Meter Bridge + Live Mic Transport
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(modifier = Modifier.weight(0.66f)) {
                                        DualChannelMeterBridge(
                                            state = state,
                                            inputRms = inputRms,
                                            outputRms = outputRms
                                        )
                                    }

                                    Box(modifier = Modifier.weight(0.34f)) {
                                        LiveMicTransportCard(
                                            state = state,
                                            onToggleMic = {
                                                if (!state.hasMicPermission) {
                                                    onRequestMicrophonePermission()
                                                } else {
                                                    viewModel.toggleMicLive()
                                                }
                                            }
                                        )
                                    }
                                }

                                // Main Studio Rack (2 columns)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(0.48f),
                                        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
                                    ) {
                                        GainAndGateStrip(
                                            state = state,
                                            onGainChanged = viewModel::onGainChanged,
                                            onNoiseGateChanged = viewModel::onNoiseGateChanged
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
                                        VoiceEffectsSection(
                                            state = state,
                                            onEffectChanged = viewModel::onVoiceEffectChanged,
                                            onIntensityChanged = viewModel::onVoiceEffectIntensityChanged,
                                            onParameterChanged = viewModel::onVoiceEffectParameterChanged
                                        )
                                        AudioRoutingSection(
                                            state = state,
                                            onSelectInputDevice = viewModel::onSelectInputDevice,
                                            onSelectOutputDevice = viewModel::onSelectOutputDevice
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(0.52f),
                                        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
                                    ) {
                                        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.AUTOTUNE) {
                                            AutoTuneSection(
                                                state = state,
                                                onToggle = viewModel::onAutoTuneToggle,
                                                onKeyChanged = viewModel::onAutoTuneKeyChanged,
                                                onScaleChanged = viewModel::onAutoTuneScaleChanged,
                                                onAmountChanged = viewModel::onAutoTuneAmountChanged,
                                                onSpeedChanged = viewModel::onAutoTuneSpeedChanged
                                            )
                                        }
                                        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.EQUALIZER) {
                                            StudioEqualizer12Band(
                                                state = state,
                                                onBandChanged = viewModel::onFullEqBandChanged,
                                                onAllBandsChanged = viewModel::onFullEqAllBandsChanged,
                                                onReset = viewModel::onFullEqReset,
                                                onToggle = viewModel::onFullEqToggle
                                            )
                                        }
                                        if (activeTab == MixerModuleTab.ALL || activeTab == MixerModuleTab.COMPRESSOR) {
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
                                    }
                                }
                            }
                            AppNavTab.TRACKS -> {
                                TracksScreen(state = state, viewModel = viewModel)
                            }
                            AppNavTab.TRAINER -> {
                                TrainerScreen(state = state, viewModel = viewModel)
                            }
                            AppNavTab.RECORDS -> {
                                RecordsScreen(state = state, viewModel = viewModel)
                            }
                            AppNavTab.SETTINGS -> {
                                SettingsScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = onToggleTheme
                                )
                            }
                            AppNavTab.FAQ -> {
                                FaqScreen(
                                    onNavigateBack = { viewModel.onNavTabSelected(AppNavTab.SETTINGS) },
                                    onNavigateToContact = { viewModel.onNavTabSelected(AppNavTab.CONTACT_US) }
                                )
                            }
                            AppNavTab.CONTACT_US -> {
                                ContactUsScreen(
                                    onNavigateBack = { viewModel.onNavTabSelected(AppNavTab.SETTINGS) },
                                    onNavigateToFaq = { viewModel.onNavTabSelected(AppNavTab.FAQ) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(StudioTokens.Space2XL))
                    }
                }
            } else {
                // ==============================================================
                // MOBILE WORKSPACE (fluid up to 480.dp, zero bottom-bar overlap)
                // ==============================================================
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .fillMaxWidth()
                                .padding(vertical = StudioTokens.SpaceSM),
                            verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
                        ) {
                            HeaderSection(
                                state = state,
                                onDismissAlert = { viewModel.dismissAlert() },
                                onRequestPermission = onRequestMicrophonePermission,
                                onToggleMic = {
                                    if (!state.hasMicPermission) {
                                        onRequestMicrophonePermission()
                                    } else {
                                        viewModel.toggleMicLive()
                                    }
                                },
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme
                            )

                            when (state.currentNavTab) {
                                AppNavTab.STUDIO -> {
                                    LiveMicTransportCard(
                                        state = state,
                                        onToggleMic = {
                                            if (!state.hasMicPermission) {
                                                onRequestMicrophonePermission()
                                            } else {
                                                viewModel.toggleMicLive()
                                            }
                                        },
                                        modifier = Modifier.padding(horizontal = StudioTokens.SpaceLG)
                                    )

                                    DualChannelMeterBridge(
                                        state = state,
                                        inputRms = inputRms,
                                        outputRms = outputRms,
                                        modifier = Modifier.padding(horizontal = StudioTokens.SpaceLG)
                                    )

                                    AudioRoutingSection(
                                        state = state,
                                        onSelectInputDevice = viewModel::onSelectInputDevice,
                                        onSelectOutputDevice = viewModel::onSelectOutputDevice,
                                        modifier = Modifier.padding(horizontal = StudioTokens.SpaceLG)
                                    )

                                    MixerConsole(
                                        state = state,
                                        onGainChanged = viewModel::onGainChanged,
                                        onNoiseGateChanged = viewModel::onNoiseGateChanged,
                                        onAutoTuneToggle = viewModel::onAutoTuneToggle,
                                        onAutoTuneKeyChanged = viewModel::onAutoTuneKeyChanged,
                                        onAutoTuneScaleChanged = viewModel::onAutoTuneScaleChanged,
                                        onAutoTuneAmountChanged = viewModel::onAutoTuneAmountChanged,
                                        onAutoTuneSpeedChanged = viewModel::onAutoTuneSpeedChanged,
                                        onEqBassChanged = viewModel::onEqBassChanged,
                                        onEqMidChanged = viewModel::onEqMidChanged,
                                        onEqTrebleChanged = viewModel::onEqTrebleChanged,
                                        onFullEqBandChanged = viewModel::onFullEqBandChanged,
                                        onFullEqAllBandsChanged = viewModel::onFullEqAllBandsChanged,
                                        onFullEqReset = viewModel::onFullEqReset,
                                        onFullEqToggle = viewModel::onFullEqToggle,
                                        onCompressorToggle = viewModel::onCompressorToggle,
                                        onCompressorThresholdChanged = viewModel::onCompressorThresholdChanged,
                                        onCompressorRatioChanged = viewModel::onCompressorRatioChanged,
                                        onCompressorAttackChanged = viewModel::onCompressorAttackChanged,
                                        onCompressorReleaseChanged = viewModel::onCompressorReleaseChanged,
                                        onCompressorMakeupChanged = viewModel::onCompressorMakeupChanged,
                                        onHarmonizerToggle = viewModel::onHarmonizerToggle,
                                        onHarmonizerDoublerMixChanged = viewModel::onHarmonizerDoublerMixChanged,
                                        onHarmonizerHarmonyMixChanged = viewModel::onHarmonizerHarmonyMixChanged,
                                        onModeChanged = viewModel::onHarmonizerModeChanged,
                                        onVoiceEffectChanged = viewModel::onVoiceEffectChanged,
                                        onVoiceEffectIntensityChanged = viewModel::onVoiceEffectIntensityChanged,
                                        onVoiceEffectParameterChanged = viewModel::onVoiceEffectParameterChanged,
                                        onReverbDecayChanged = viewModel::onReverbDecayChanged,
                                        onReverbMixChanged = viewModel::onReverbMixChanged,
                                        onReverbToggle = viewModel::onReverbToggle,
                                        onDelayToggle = viewModel::onDelayToggle,
                                        onDelayTimeChanged = viewModel::onDelayTimeChanged,
                                        onDelayFeedbackChanged = viewModel::onDelayFeedbackChanged,
                                        onDelayMixChanged = viewModel::onDelayMixChanged
                                    )
                                }
                                AppNavTab.TRACKS -> {
                                    TracksScreen(state = state, viewModel = viewModel)
                                }
                                AppNavTab.TRAINER -> {
                                    TrainerScreen(state = state, viewModel = viewModel)
                                }
                                AppNavTab.RECORDS -> {
                                    RecordsScreen(state = state, viewModel = viewModel)
                                }
                                AppNavTab.SETTINGS -> {
                                    SettingsScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        isDarkTheme = isDarkTheme,
                                        onToggleTheme = onToggleTheme
                                    )
                                }
                                AppNavTab.FAQ -> {
                                    FaqScreen(
                                        onNavigateBack = { viewModel.onNavTabSelected(AppNavTab.SETTINGS) },
                                        onNavigateToContact = { viewModel.onNavTabSelected(AppNavTab.CONTACT_US) }
                                    )
                                }
                                AppNavTab.CONTACT_US -> {
                                    ContactUsScreen(
                                        onNavigateBack = { viewModel.onNavTabSelected(AppNavTab.SETTINGS) },
                                        onNavigateToFaq = { viewModel.onNavTabSelected(AppNavTab.FAQ) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(StudioTokens.SpaceLG))
                        }
                    }

                    // Pinned 5-button bottom nav bar cleanly anchored below scroll area
                    StudioBottomNavBar(
                        currentTab = state.currentNavTab,
                        onTabSelected = viewModel::onNavTabSelected
                    )
                }
            }
        }

        // Full Screen Flashing Alert Overlay for Speaker Disconnect
        val isSpeakerLost = state.alertBanner is AlertBanner.SpeakerLost
        AnimatedVisibility(
            visible = isSpeakerLost,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val infiniteTransitionAlert = rememberInfiniteTransition()
            val flashAlpha by infiniteTransitionAlert.animateFloat(
                initialValue = 0.85f,
                targetValue = 0.35f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400),
                    repeatMode = RepeatMode.Reverse
                )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.warningRed.copy(alpha = flashAlpha))
                    .clickable { viewModel.dismissAlert() }
                    .padding(StudioTokens.Space2XL),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(StudioTokens.RadiusDialog))
                        .background(colors.surface)
                        .border(2.dp, colors.warningRed, RoundedCornerShape(StudioTokens.RadiusDialog))
                        .padding(StudioTokens.Space2XL),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "🔴 SPEAKER LOST",
                            color = colors.warningRed,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(StudioTokens.SpaceMD))
                        Text(
                            text = "Bluetooth connection was severed.\nMicrophone was instantly auto-muted to eliminate feedback howl.",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(StudioTokens.SpaceLG))
                        StudioButton(
                            text = "TAP TO ACKNOWLEDGE",
                            onClick = { viewModel.dismissAlert() },
                            size = StudioButtonSize.LG,
                            variant = StudioButtonVariant.DANGER
                        )
                    }
                }
            }
        }
    }
}

/**
 * Overflow-safe Desktop Top Nav Bar with Brand, Telemetry, Scrollable Nav Tabs, Theme Switch & Mic Toggle
 */
@Composable
private fun DesktopTopHeader(
    state: SingSessionState,
    viewportWidth: androidx.compose.ui.unit.Dp,
    currentNavTab: AppNavTab,
    onNavTabSelected: (AppNavTab) -> Unit,
    onToggleMic: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val colors = SingTheme.colors
    val showTelemetry = viewportWidth >= 1120.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerLowest)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StudioTokens.Space2XL, vertical = StudioTokens.SpaceSM),
            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Brand + Optional Latency Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.isMicLive) colors.accentTertiaryContainer
                            else if (state.isOutputDeviceConnected) colors.success
                            else colors.outline
                        )
                )
                Text(
                    text = "SING WITH ME",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
                StudioBadge(
                    text = "PRO STUDIO",
                    containerColor = colors.surfaceContainer,
                    contentColor = colors.accentPrimary,
                    borderColor = colors.outlineVariant
                )

                if (showTelemetry) {
                    Box(
                        modifier = Modifier
                            .height(16.dp)
                            .width(1.dp)
                            .background(colors.outlineVariant)
                    )
                    Text(
                        text = if (state.isAudioJackConnected) "⚡ JACK: h2w" else "⚡ OUTPUT: WIRED",
                        color = colors.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false
                    )
                    StudioBadge(
                        text = "<10ms",
                        containerColor = colors.success,
                        contentColor = colors.onSuccess
                    )
                }
            }

            // Center: Horizontally scrollable 5-Tab Navigation Suite (never overflows)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS, Alignment.CenterHorizontally)
            ) {
                AppNavTab.entries.filter { it.isPrimaryTab }.forEach { tab ->
                    val isSelected = currentNavTab == tab
                    Row(
                        modifier = Modifier
                            .heightIn(min = StudioTokens.ControlHeightMD)
                            .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                            .background(if (isSelected) colors.accentPrimary else colors.surfaceContainer)
                            .border(
                                1.dp,
                                if (isSelected) colors.accentPrimary else colors.outlineVariant,
                                RoundedCornerShape(StudioTokens.RadiusElement)
                            )
                            .clickable { onNavTabSelected(tab) }
                            .padding(horizontal = StudioTokens.SpaceMD, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = tab.icon, fontSize = 12.sp)
                        Text(
                            text = tab.label.uppercase(),
                            color = if (isSelected) colors.textOnAccent else colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Right: Theme Switch + Interactive Mic On / Off Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                StudioThemeToggle(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    compact = viewportWidth < 1000.dp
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
                        .padding(horizontal = 10.dp, vertical = 6.dp)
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant)
        )
    }
}
