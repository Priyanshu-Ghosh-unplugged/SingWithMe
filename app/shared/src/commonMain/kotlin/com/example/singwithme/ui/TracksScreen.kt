package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.singwithme.model.KaraokeTrack
import com.example.singwithme.model.SingSessionState
import com.example.singwithme.model.StemControlState
import com.example.singwithme.model.StemType
import com.example.singwithme.model.TrackSearchResult
import com.example.singwithme.model.TrackSourceType
import com.example.singwithme.viewmodel.SingViewModel
import kotlin.math.roundToInt

/**
 * SingWithMe — Tracks, StemDeck Multi-Stem Mixer, YouTube/Spotify Import & Karaoke Deck
 */
@Composable
fun TracksScreen(
    state: SingSessionState,
    viewModel: SingViewModel,
    modifier: Modifier = Modifier
) {
    val audioPickerLauncher = rememberAudioFilePickerLauncher(
        onAudioFilePicked = { fileName, bytes ->
            viewModel.onImportTrackFile(fileName, bytes)
        }
    )

    val lrcPickerLauncher = rememberLrcFilePickerLauncher(
        onLrcFilePicked = { _, lrcText ->
            viewModel.onImportLrcLyrics(lrcText)
        }
    )

    val tracksState = state.tracksState

    var activeStudioTab by remember {
        mutableStateOf(
            try {
                MixerModuleTab.valueOf(tracksState.activeStudioTabName)
            } catch (_: Exception) {
                MixerModuleTab.AUTOTUNE
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StudioTokens.SpaceLG, vertical = StudioTokens.SpaceMD),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
    ) {
        // 1. Header & Import Actions + Track Carousel
        TracksHeaderAndCarousel(
            tracksState = tracksState,
            onOpenImportDialog = viewModel::onOpenImportDialog,
            onLaunchAudioPicker = { audioPickerLauncher.launchAudioPicker() },
            onDismissMessage = viewModel::onDismissTracksMessage,
            onSelectTrack = viewModel::onSelectTrack,
            onDeleteTrack = viewModel::onDeleteUploadedTrack
        )

        // 2. StemDeck 6-Stem Mixer Console
        StemDeckMixerConsole(
            tracksState = tracksState,
            onApplyPreset = viewModel::onApplyStemPreset,
            onStemMuteToggle = viewModel::onStemMuteToggle,
            onStemSoloToggle = viewModel::onStemSoloToggle,
            onStemVolumeChanged = viewModel::onStemVolumeChanged
        )

        // 3. Synchronized Karaoke Stage
        SynchronizedKaraokeStage(
            tracksState = tracksState,
            onLaunchLrcPicker = { lrcPickerLauncher.launchLrcPicker() },
            onToggleKaraokeRecording = viewModel::onToggleKaraokeRecording,
            onStemMuteToggle = viewModel::onStemMuteToggle,
            onAddToQueue = viewModel::onAddToKaraokeQueue
        )

        // 4. Now Playing Transport & Interactive Waveform
        NowPlayingTransportCard(
            tracksState = tracksState,
            onPlayToggle = viewModel::onTracksPlayToggle,
            onPositionChanged = viewModel::onTracksPositionChanged
        )

        // 5. Pitch & Tempo Practice Tools
        PitchTempoPracticeTools(
            pitchShiftSemitones = tracksState.pitchShiftSemitones,
            tempoMultiplier = tracksState.tempoMultiplier,
            onPitchShiftChanged = viewModel::onTracksPitchShiftChanged,
            onTempoChanged = viewModel::onTracksTempoChanged
        )

        // 6. Live Studio Settings & Modulations
        TracksStudioRackSection(
            state = state,
            viewModel = viewModel,
            activeStudioTab = activeStudioTab,
            onActiveTabChanged = { tab ->
                activeStudioTab = tab
                viewModel.onTracksStudioTabChanged(tab.name)
            }
        )
    }

    // 7. YouTube & Spotify Import Dialog Overlay
    if (tracksState.showImportDialog) {
        Dialog(
            onDismissRequest = viewModel::onCloseImportDialog,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            YouTubeSpotifyImportDialog(
                currentTab = tracksState.importSourceTab,
                urlInput = tracksState.importUrlInput,
                searchQuery = tracksState.searchQueryInput,
                isSearching = tracksState.isSearchingTracks,
                searchResults = tracksState.searchResults,
                onTabChanged = { viewModel.onOpenImportDialog(it) },
                onUrlChanged = viewModel::onImportUrlInputChanged,
                onSearchChanged = viewModel::onSearchQueryInputChanged,
                onSelectResult = viewModel::onSelectSearchResult,
                onSubmitUrl = viewModel::onSubmitImportUrl,
                onDismiss = viewModel::onCloseImportDialog
            )
        }
    }

    // 8. Pro Audio DAW Loading Modal Overlay
    if (tracksState.isProcessingUpload) {
        Dialog(
            onDismissRequest = { /* Modal processing in progress */ },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            TrackUploadLoadingOverlay(
                progressPercent = tracksState.uploadProgressPercent,
                stage = tracksState.uploadProcessingStage,
                statusMessage = tracksState.uploadProcessingMessage ?: "Extracting stems with Demucs..."
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TracksHeaderAndCarousel(
    tracksState: com.example.singwithme.model.TracksState,
    onOpenImportDialog: (TrackSourceType) -> Unit,
    onLaunchAudioPicker: () -> Unit,
    onDismissMessage: () -> Unit,
    onSelectTrack: (KaraokeTrack) -> Unit,
    onDeleteTrack: (String) -> Unit
) {
    val colors = SingTheme.colors
    val currentTrack = tracksState.selectedTrack

    Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
        StudioResponsiveHeaderRow(
            leading = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "BACKING TRACKS & STEMS",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )
                        StudioBadge(
                            text = "DEMUCS 6-STEM AI",
                            containerColor = colors.accentPrimary.copy(alpha = 0.15f),
                            contentColor = colors.accentPrimary,
                            borderColor = colors.accentPrimary.copy(alpha = 0.4f)
                        )
                    }
                    Text(
                        text = "StemDeck isolation: Vocals, Drums, Bass, Guitar, Piano & Other",
                        color = colors.outline,
                        fontSize = 10.sp
                    )
                }
            },
            trailing = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioButton(
                        text = "▶ YOUTUBE",
                        onClick = { onOpenImportDialog(TrackSourceType.YOUTUBE) },
                        size = StudioButtonSize.SM,
                        variant = StudioButtonVariant.OUTLINE,
                        accentOverride = Color(0xFFFF5555)
                    )
                    StudioButton(
                        text = "♫ SPOTIFY",
                        onClick = { onOpenImportDialog(TrackSourceType.SPOTIFY) },
                        size = StudioButtonSize.SM,
                        variant = StudioButtonVariant.OUTLINE,
                        accentOverride = Color(0xFF1DB954)
                    )
                    StudioButton(
                        text = "+ FILE",
                        onClick = onLaunchAudioPicker,
                        size = StudioButtonSize.SM,
                        variant = StudioButtonVariant.OUTLINE,
                        accentOverride = colors.accentPrimary
                    )
                }
            }
        )

        val msg = tracksState.uploadProcessingMessage
        if (!tracksState.isProcessingUpload && msg != null) {
            val isError = msg.startsWith("⚠️")
            val bg = if (isError) colors.surfaceContainerLow else colors.successContainer
            val border = if (isError) colors.warningRed else colors.success
            val textColor = if (isError) colors.warningRed else colors.onSuccessContainer
            val bannerShape = RoundedCornerShape(StudioTokens.RadiusElement)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bannerShape)
                    .background(bg)
                    .border(1.dp, border, bannerShape)
                    .clickable(onClick = onDismissMessage)
                    .padding(horizontal = StudioTokens.SpaceMD, vertical = StudioTokens.SpaceSM)
            ) {
                Text(
                    text = "$msg (Tap to dismiss)",
                    color = textColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        if (tracksState.availableTracks.isNotEmpty()) {
            val scrollTracks = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollTracks),
                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                tracksState.availableTracks.forEach { track ->
                    val isSelected = currentTrack != null && track.id == currentTrack.id
                    val cardBorder = if (isSelected) colors.accentPrimary else colors.outlineVariant
                    val sourceBadgeColor = when (track.sourceType) {
                        TrackSourceType.YOUTUBE -> Color(0xFFFF4444)
                        TrackSourceType.SPOTIFY -> Color(0xFF1DB954)
                        TrackSourceType.LOCAL_FILE -> colors.accentPrimary
                    }
                    val cardShape = RoundedCornerShape(StudioTokens.RadiusContainer)

                    Box(
                        modifier = Modifier
                            .width(210.dp)
                            .clip(cardShape)
                            .background(colors.surfaceContainerLow)
                            .border(1.dp, cardBorder, cardShape)
                            .clickable { onSelectTrack(track) }
                            .padding(StudioTokens.SpaceMD)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = track.sourceType.name,
                                    color = sourceBadgeColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = formatMmSs(track.durationSec),
                                        style = StudioTokens.TelemetryValueStyle,
                                        color = colors.outline,
                                        fontSize = 10.sp
                                    )
                                    if (track.isUserUploaded) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteTrack(track.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "✕",
                                                color = colors.warningRed,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = track.title,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "${track.artist} • ${track.originalKey} • ${track.bpm} BPM",
                                color = colors.outline,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StemDeckMixerConsole(
    tracksState: com.example.singwithme.model.TracksState,
    onApplyPreset: (String) -> Unit,
    onStemMuteToggle: (StemType) -> Unit,
    onStemSoloToggle: (StemType) -> Unit,
    onStemVolumeChanged: (StemType, Float) -> Unit
) {
    val colors = SingTheme.colors
    val presets = remember {
        listOf(
            "KARAOKE" to "KARAOKE",
            "SOLO_VOCALS" to "VOCALS SOLO",
            "DRUM_BASS" to "D&B",
            "ACOUSTIC" to "ACOUSTIC",
            "FULL_MIX" to "FULL MIX"
        )
    }

    StudioCard(padding = StudioTokens.SpaceMD) {
        StudioResponsiveHeaderRow(
            leading = {
                Text(
                    text = "STEMDECK MULTI-STEM MIXER",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
            },
            trailing = {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (presetKey, label) ->
                        StudioChip(
                            text = label,
                            selected = tracksState.activeStemPreset == presetKey,
                            onClick = { onApplyPreset(presetKey) },
                            minHeight = StudioTokens.ControlHeightSM
                        )
                    }
                }
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            StemType.entries.forEach { stemType ->
                val ctrl = tracksState.stemControls[stemType] ?: StemControlState(stemType)
                val stemColor = Color(stemType.defaultColorHex)
                val rowShape = RoundedCornerShape(StudioTokens.RadiusElement)
                val pct = if (ctrl.isMuted) 0 else (ctrl.volume * 100).roundToInt()

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(colors.surfaceContainerLowest)
                        .border(
                            1.dp,
                            if (ctrl.isSolo) colors.warningAmber else if (ctrl.isMuted) colors.warningRed.copy(alpha = 0.4f) else colors.outlineVariant.copy(alpha = 0.45f),
                            rowShape
                        )
                        .padding(horizontal = StudioTokens.SpaceSM, vertical = StudioTokens.SpaceSM)
                ) {
                    val isNarrow = maxWidth < 340.dp

                    val muteBtn: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(StudioTokens.RadiusInner))
                                .background(if (ctrl.isMuted) colors.warningRed else colors.surfaceContainer)
                                .border(1.dp, if (ctrl.isMuted) colors.warningRed else colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusInner))
                                .clickable { onStemMuteToggle(stemType) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "M",
                                color = if (ctrl.isMuted) Color.White else colors.outline,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    val soloBtn: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(StudioTokens.RadiusInner))
                                .background(if (ctrl.isSolo) Color(0xFFFFB300) else colors.surfaceContainer)
                                .border(1.dp, if (ctrl.isSolo) Color(0xFFFFB300) else colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusInner))
                                .clickable { onStemSoloToggle(stemType) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "S",
                                color = if (ctrl.isSolo) Color.Black else colors.outline,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    val stemSlider: @Composable (Modifier) -> Unit = { sliderMod ->
                        StudioSlider(
                            value = (if (ctrl.isMuted) 0f else ctrl.volume).coerceIn(0f, 1.5f),
                            onValueChange = { onStemVolumeChanged(stemType, it) },
                            valueRange = 0f..1.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = stemColor,
                                activeTrackColor = stemColor,
                                inactiveTrackColor = colors.surfaceContainer
                            ),
                            modifier = sliderMod
                        )
                    }

                    if (isNarrow) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = stemType.icon, fontSize = 13.sp)
                                    Text(
                                        text = stemType.displayName.uppercase(),
                                        color = if (ctrl.isMuted) colors.outline else colors.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                muteBtn()
                                soloBtn()
                                Text(
                                    text = if (ctrl.isMuted) "MUTE" else "$pct%",
                                    style = StudioTokens.TelemetryValueStyle,
                                    color = if (ctrl.isMuted) colors.warningRed else stemColor,
                                    fontSize = 10.sp,
                                    modifier = Modifier.width(44.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                            stemSlider(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                        ) {
                            Row(
                                modifier = Modifier.width(84.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = stemType.icon, fontSize = 13.sp)
                                Text(
                                    text = stemType.displayName.uppercase(),
                                    color = if (ctrl.isMuted) colors.outline else colors.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            muteBtn()
                            soloBtn()
                            stemSlider(Modifier.weight(1f))
                            Text(
                                text = if (ctrl.isMuted) "MUTE" else "$pct%",
                                style = StudioTokens.TelemetryValueStyle,
                                color = if (ctrl.isMuted) colors.warningRed else stemColor,
                                fontSize = 10.sp,
                                modifier = Modifier.width(44.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SynchronizedKaraokeStage(
    tracksState: com.example.singwithme.model.TracksState,
    onLaunchLrcPicker: () -> Unit,
    onToggleKaraokeRecording: () -> Unit,
    onStemMuteToggle: (StemType) -> Unit,
    onAddToQueue: (KaraokeTrack) -> Unit
) {
    val colors = SingTheme.colors
    val currentTrack = tracksState.selectedTrack
    val lyrics = currentTrack?.lyricsLines ?: emptyList()
    val currentSec = tracksState.currentPositionSec.toInt()
    val activeLineIdx = if (lyrics.isNotEmpty()) {
        lyrics.indexOfLast { it.first <= currentSec }.coerceAtLeast(0)
    } else 0

    val prevLineText = if (lyrics.isNotEmpty() && activeLineIdx > 0) {
        lyrics[activeLineIdx - 1].second
    } else if (currentTrack != null) {
        "♪ [Intro] - Ready to Sing..."
    } else {
        "Select a song or paste a YouTube/Spotify link above"
    }

    val currentLineText = if (lyrics.isNotEmpty()) {
        lyrics.getOrNull(activeLineIdx)?.second ?: "♪ [Singing Section]"
    } else if (currentTrack != null) {
        "♪ [Demucs Stems Isolated - Sing Along with Mic]"
    } else {
        "Ready for Karaoke"
    }

    val nextLineText = if (lyrics.isNotEmpty()) {
        lyrics.getOrNull(activeLineIdx + 1)?.second ?: "♪ [Continuing Melody...]"
    } else if (currentTrack != null) {
        "♪ [Chorus & Vocal Climax]"
    } else {
        "Live vocal cancellation ready"
    }

    StudioCard(
        containerColor = colors.surfaceContainerLowest,
        padding = StudioTokens.SpaceMD
    ) {
        StudioResponsiveHeaderRow(
            leading = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "SYNCHRONIZED KARAOKE STAGE",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StudioBadge(
                        text = "LRCLIB SYNC",
                        containerColor = colors.accentSecondary.copy(alpha = 0.15f),
                        contentColor = colors.accentSecondary,
                        borderColor = colors.accentSecondary.copy(alpha = 0.4f)
                    )
                }
            },
            trailing = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioButton(
                        text = "IMPORT .LRC",
                        onClick = onLaunchLrcPicker,
                        size = StudioButtonSize.SM,
                        variant = StudioButtonVariant.OUTLINE,
                        accentOverride = colors.accentPrimary
                    )

                    val isRecordingKaraoke = tracksState.isKaraokeRecording
                    StudioButton(
                        text = if (isRecordingKaraoke) "⏹ STOP RECORDING" else "🔴 SING & RECORD",
                        onClick = onToggleKaraokeRecording,
                        size = StudioButtonSize.SM,
                        variant = if (isRecordingKaraoke) StudioButtonVariant.DANGER else StudioButtonVariant.PRIMARY
                    )
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                .background(colors.waveformBg)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                .padding(StudioTokens.SpaceMD),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                Text(
                    text = prevLineText,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(StudioTokens.RadiusInner))
                        .background(Color(0xFF151C2C))
                        .border(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    colors.accentPrimary,
                                    Color(0xFFFFB300),
                                    colors.accentSecondary
                                )
                            ),
                            RoundedCornerShape(StudioTokens.RadiusInner)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentLineText,
                        color = Color(0xFFF8FAFC),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = nextLineText,
                    color = Color(0xFFA6B0C0),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
        ) {
            val isLeadMuted = (tracksState.stemControls[StemType.VOCALS]?.isMuted == true) ||
                (tracksState.stemControls[StemType.VOCALS]?.volume ?: 1f) < 0.05f

            StudioButton(
                text = if (isLeadMuted) "✓ LEAD VOCALS OFF (KARAOKE)" else "🎙️ LEAD VOCALS ON",
                onClick = { onStemMuteToggle(StemType.VOCALS) },
                size = StudioButtonSize.SM,
                variant = if (isLeadMuted) StudioButtonVariant.SUCCESS else StudioButtonVariant.OUTLINE
            )

            if (currentTrack != null) {
                StudioButton(
                    text = "+ ADD TO QUEUE (${tracksState.karaokeQueue.size})",
                    onClick = { onAddToQueue(currentTrack) },
                    size = StudioButtonSize.SM,
                    variant = StudioButtonVariant.OUTLINE,
                    accentOverride = colors.accentPrimary
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTransportCard(
    tracksState: com.example.singwithme.model.TracksState,
    onPlayToggle: () -> Unit,
    onPositionChanged: (Float) -> Unit
) {
    val colors = SingTheme.colors
    val currentTrack = tracksState.selectedTrack

    StudioCard(padding = StudioTokens.SpaceMD) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                Text(
                    text = currentTrack?.title ?: "No Song Selected",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${currentTrack?.artist ?: "Select or import audio above"} • ${currentTrack?.originalKey ?: "C"} • ${currentTrack?.bpm ?: 120} BPM",
                    color = colors.outline,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = FontFamily.Monospace
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (currentTrack != null) colors.accentPrimary else colors.surfaceContainerHigh)
                    .clickable(
                        enabled = currentTrack != null,
                        onClick = onPlayToggle
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (tracksState.isPreparingPlayback) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colors.textOnAccent,
                        strokeWidth = 2.dp
                    )
                } else {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val w = size.width
                        val h = size.height
                        if (tracksState.isPlaying) {
                            val barW = w * 0.28f
                            drawRoundRect(
                                color = colors.textOnAccent,
                                topLeft = Offset(w * 0.14f, 0f),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                            drawRoundRect(
                                color = colors.textOnAccent,
                                topLeft = Offset(w * 0.58f, 0f),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        } else {
                            val playPath = Path().apply {
                                moveTo(w * 0.15f, 0f)
                                lineTo(w * 0.95f, h * 0.5f)
                                lineTo(w * 0.15f, h)
                                close()
                            }
                            drawPath(
                                path = playPath,
                                color = if (currentTrack != null) colors.textOnAccent else colors.outline,
                                style = Fill
                            )
                        }
                    }
                }
            }
        }

        if (tracksState.isPreparingPlayback) {
            Text(
                text = tracksState.uploadProcessingMessage ?: "Preparing audio & 6-stem isolation...",
                color = colors.accentPrimary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        val trackDur = (currentTrack?.durationSec ?: 0).toFloat()
        val progressFraction = if (trackDur > 0f) {
            (tracksState.currentPositionSec / trackDur).coerceIn(0f, 1f)
        } else 0f

        TrackWaveformCanvas(
            isPlaying = tracksState.isPlaying && !tracksState.isPreparingPlayback,
            trackDurationSec = trackDur,
            progressFraction = progressFraction,
            peaksList = currentTrack?.waveformPeaks ?: emptyList(),
            onPositionChanged = onPositionChanged
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatMmSs(tracksState.currentPositionSec.toInt()),
                style = StudioTokens.TelemetryValueStyle,
                color = colors.outline
            )
            Text(
                text = formatMmSs(currentTrack?.durationSec ?: 0),
                style = StudioTokens.TelemetryValueStyle,
                color = colors.outline
            )
        }
    }
}

@Composable
private fun TrackWaveformCanvas(
    isPlaying: Boolean,
    trackDurationSec: Float,
    progressFraction: Float,
    peaksList: List<Float>,
    onPositionChanged: (Float) -> Unit
) {
    val colors = SingTheme.colors
    val progressState = rememberUpdatedState(progressFraction)
    val peaksState = rememberUpdatedState(peaksList)
    val isPlayingState = rememberUpdatedState(isPlaying)

    val waveformDrawModifier = remember(colors) {
        Modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val centerY = h / 2f
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f), 0f)
            val dashColor = colors.outlineVariant.copy(alpha = 0.35f)
            val accentColor = colors.accentPrimary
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
            val barSpacing = 6.dp.toPx()
            val barWidth = 3.dp.toPx()
            val numBars = (w / barSpacing).toInt().coerceAtLeast(16)
            val playheadStrokePx = 2.dp.toPx()
            val playheadRadiusPx = 4.dp.toPx()

            onDrawBehind {
                val progress = progressState.value
                val peaks = peaksState.value
                val playing = isPlayingState.value

                drawLine(
                    color = dashColor,
                    start = Offset(0f, centerY),
                    end = Offset(w, centerY),
                    strokeWidth = 1f,
                    pathEffect = dashEffect
                )

                val denom = (numBars - 1).coerceAtLeast(1)
                for (i in 0 until numBars) {
                    val xFrac = i.toFloat() / denom
                    val bx = i * barSpacing + (barSpacing / 2f)
                    if (bx > w) break

                    val rawPeak = if (peaks.isNotEmpty()) {
                        val peakIdx = (xFrac * (peaks.size - 1)).toInt().coerceIn(0, peaks.size - 1)
                        peaks[peakIdx]
                    } else 0.25f

                    val dynamicAmp = if (playing) {
                        rawPeak.coerceIn(0.14f, 0.95f)
                    } else {
                        (rawPeak * 0.78f).coerceIn(0.10f, 0.72f)
                    }

                    val halfBarH = (h * 0.40f) * dynamicAmp
                    val barAlpha = if (xFrac <= progress) 1.0f else 0.35f

                    drawLine(
                        brush = gradientBrush,
                        start = Offset(bx, centerY - halfBarH),
                        end = Offset(bx, centerY + halfBarH),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round,
                        alpha = barAlpha
                    )
                }

                val playheadX = w * progress
                drawLine(
                    color = accentColor,
                    start = Offset(playheadX, 2f),
                    end = Offset(playheadX, h - 2f),
                    strokeWidth = playheadStrokePx,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accentColor,
                    radius = playheadRadiusPx,
                    center = Offset(playheadX, centerY)
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(StudioTokens.RadiusElement))
            .background(colors.waveformBg)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
            .pointerInput(trackDurationSec) {
                detectTapGestures { offset ->
                    if (trackDurationSec > 0f) {
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onPositionChanged(frac * trackDurationSec)
                    }
                }
            }
            .then(waveformDrawModifier)
    )
}

@Composable
private fun PitchTempoPracticeTools(
    pitchShiftSemitones: Int,
    tempoMultiplier: Float,
    onPitchShiftChanged: (Int) -> Unit,
    onTempoChanged: (Float) -> Unit
) {
    val colors = SingTheme.colors

    StudioCard(padding = StudioTokens.SpaceMD) {
        Text(
            text = "PITCH & TEMPO PRACTICE TOOLS",
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        )

        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Key Transposition", color = colors.textSecondary, fontSize = 11.sp)
                val textSt = if (pitchShiftSemitones == 0) "Original Key (0 st)" else "${if (pitchShiftSemitones > 0) "+" else ""}$pitchShiftSemitones semitones"
                Text(
                    text = textSt,
                    style = StudioTokens.TelemetryValueStyle,
                    color = colors.accentPrimary
                )
            }

            StudioSlider(
                value = pitchShiftSemitones.toFloat().coerceIn(-12f, 12f),
                onValueChange = { onPitchShiftChanged(it.roundToInt()) },
                valueRange = -12f..12f,
                steps = 23,
                accentColor = colors.accentPrimary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Playback Tempo (Speed)", color = colors.textSecondary, fontSize = 11.sp)
                val tempoPct = (tempoMultiplier * 100).roundToInt()
                val tempoMult = ((tempoMultiplier * 10).roundToInt() / 10f)
                Text(
                    text = "$tempoPct% (${tempoMult}x)",
                    style = StudioTokens.TelemetryValueStyle,
                    color = colors.accentTertiaryContainer
                )
            }

            StudioSlider(
                value = tempoMultiplier.coerceIn(0.5f, 1.5f),
                onValueChange = onTempoChanged,
                valueRange = 0.5f..1.5f,
                accentColor = colors.accentTertiaryContainer
            )
        }
    }
}

@Composable
private fun TracksStudioRackSection(
    state: SingSessionState,
    viewModel: SingViewModel,
    activeStudioTab: MixerModuleTab,
    onActiveTabChanged: (MixerModuleTab) -> Unit
) {
    val colors = SingTheme.colors
    val tracksState = state.tracksState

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
                            text = "Live synced with Studio & Records — affects mic & karaoke takes",
                            color = colors.outline,
                            fontSize = 10.sp
                        )
                    }
                }
            },
            trailing = {
                StudioButton(
                    text = if (tracksState.isStudioRackExpanded) "COLLAPSE" else "EXPAND RACK",
                    onClick = { viewModel.onTracksStudioRackToggle() },
                    size = StudioButtonSize.SM,
                    variant = if (tracksState.isStudioRackExpanded) StudioButtonVariant.SECONDARY else StudioButtonVariant.PRIMARY
                )
            }
        )

        val atState = state.autoTuneState
        val fxState = state.voiceEffectsState
        val revState = state.reverbState

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioChip(
                text = "🎵 AUTOTUNE: ${if (atState.isEnabled) "${atState.key.displayName} ${atState.scale.displayName} (${(atState.amount * 100).toInt()}%)" else "OFF"}",
                selected = activeStudioTab == MixerModuleTab.AUTOTUNE,
                onClick = { onActiveTabChanged(MixerModuleTab.AUTOTUNE) },
                selectedColor = colors.accentPrimary.copy(alpha = 0.22f),
                onSelectedColor = colors.accentPrimary,
                minHeight = StudioTokens.ControlHeightSM
            )

            StudioChip(
                text = "🎙️ FX: ${if (fxState.effect != com.example.singwithme.dsp.VoiceEffectType.NONE) fxState.effect.displayName.uppercase() else "CLEAN"}",
                selected = activeStudioTab == MixerModuleTab.VOICE_FX,
                onClick = { onActiveTabChanged(MixerModuleTab.VOICE_FX) },
                selectedColor = colors.accentSecondary.copy(alpha = 0.22f),
                onSelectedColor = colors.accentSecondary,
                minHeight = StudioTokens.ControlHeightSM
            )

            StudioChip(
                text = "👥 HARMONY: ${if (state.harmonizerState.isEnabled) state.harmonizerState.mode.displayName else "OFF"}",
                selected = activeStudioTab == MixerModuleTab.HARMONIZER,
                onClick = { onActiveTabChanged(MixerModuleTab.HARMONIZER) },
                selectedColor = colors.accentTertiaryContainer.copy(alpha = 0.22f),
                onSelectedColor = colors.accentTertiaryContainer,
                minHeight = StudioTokens.ControlHeightSM
            )

            StudioChip(
                text = "✨ REVERB: ${if (revState.isEnabled) "${(revState.wetDryMix * 100).toInt()}%" else "OFF"}",
                selected = activeStudioTab == MixerModuleTab.REVERB_DELAY,
                onClick = { onActiveTabChanged(MixerModuleTab.REVERB_DELAY) },
                selectedColor = colors.success.copy(alpha = 0.22f),
                onSelectedColor = colors.success,
                minHeight = StudioTokens.ControlHeightSM
            )

            val gStr = if (state.inputGainDb >= 0) "+${state.inputGainDb.toInt()}" else "${state.inputGainDb.toInt()}"
            StudioChip(
                text = "🎚️ GAIN: $gStr dB",
                selected = activeStudioTab == MixerModuleTab.GAIN_GATE,
                onClick = { onActiveTabChanged(MixerModuleTab.GAIN_GATE) },
                selectedColor = colors.accentPrimary.copy(alpha = 0.22f),
                onSelectedColor = colors.accentPrimary,
                minHeight = StudioTokens.ControlHeightSM
            )
        }

        AnimatedVisibility(visible = tracksState.isStudioRackExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                    .background(colors.surfaceContainerLowest)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(StudioTokens.RadiusElement))
                    .padding(StudioTokens.SpaceMD),
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
            ) {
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
                            onClick = { onActiveTabChanged(tab) },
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
}

/**
 * YouTube & Spotify Track Importer & Search Dialog (vertically scrollable for short/landscape screens)
 */
@Composable
fun YouTubeSpotifyImportDialog(
    currentTab: TrackSourceType,
    urlInput: String,
    searchQuery: String,
    isSearching: Boolean,
    searchResults: List<TrackSearchResult>,
    onTabChanged: (TrackSourceType) -> Unit,
    onUrlChanged: (String) -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectResult: (TrackSearchResult) -> Unit,
    onSubmitUrl: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC070B12))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(StudioTokens.RadiusDialog))
                .background(colors.surfaceContainerLow)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(colors.accentPrimary, colors.accentSecondary, colors.accentTertiary)
                    ),
                    shape = RoundedCornerShape(StudioTokens.RadiusDialog)
                )
                .padding(StudioTokens.SpaceLG)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
            ) {
                // Header with close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "🎵", fontSize = 16.sp)
                        Text(
                            text = "IMPORT WEB TRACK & STEMS",
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✕",
                            color = colors.outline,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Source Tabs: YouTube vs Spotify
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                ) {
                    StudioChip(
                        text = "▶ YOUTUBE",
                        selected = currentTab == TrackSourceType.YOUTUBE,
                        onClick = { onTabChanged(TrackSourceType.YOUTUBE) },
                        selectedColor = Color(0xFFFF0000).copy(alpha = 0.22f),
                        onSelectedColor = Color(0xFFFF6666),
                        minHeight = StudioTokens.ControlHeightMD,
                        modifier = Modifier.weight(1f)
                    )

                    StudioChip(
                        text = "♫ SPOTIFY",
                        selected = currentTab == TrackSourceType.SPOTIFY,
                        onClick = { onTabChanged(TrackSourceType.SPOTIFY) },
                        selectedColor = Color(0xFF1DB954).copy(alpha = 0.22f),
                        onSelectedColor = Color(0xFF1DB954),
                        minHeight = StudioTokens.ControlHeightMD,
                        modifier = Modifier.weight(1f)
                    )
                }

                // URL Paste Field & Submit
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (currentTab == TrackSourceType.SPOTIFY) "Paste Spotify Track URL (open.spotify.com/track/...)" else "Paste YouTube Video Link (youtube.com/watch?v=...)",
                        color = colors.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = onUrlChanged,
                            placeholder = {
                                Text(
                                    text = if (currentTab == TrackSourceType.SPOTIFY) "https://open.spotify.com/track/..." else "https://www.youtube.com/watch?v=...",
                                    color = colors.outline.copy(alpha = 0.5f),
                                    fontSize = 11.sp
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(StudioTokens.RadiusElement),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = colors.surfaceContainerLowest,
                                unfocusedContainerColor = colors.surfaceContainerLowest,
                                focusedIndicatorColor = colors.accentPrimary,
                                unfocusedIndicatorColor = colors.outlineVariant,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            )
                        )

                        StudioButton(
                            text = "EXTRACT",
                            onClick = { onSubmitUrl(urlInput) },
                            size = StudioButtonSize.LG,
                            variant = StudioButtonVariant.PRIMARY
                        )
                    }
                }

                // Search Bar & Live Results
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSearching) "Searching live catalog..." else "Search Any Song on YouTube / Spotify",
                            color = if (isSearching) colors.accentPrimary else colors.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = colors.accentPrimary,
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChanged,
                        placeholder = {
                            Text(
                                text = "Search e.g. Queen, Adele, Ed Sheeran, Kesariya...",
                                color = colors.outline.copy(alpha = 0.5f),
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(StudioTokens.RadiusElement),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceContainerLowest,
                            unfocusedContainerColor = colors.surfaceContainerLowest,
                            focusedIndicatorColor = colors.accentPrimary,
                            unfocusedIndicatorColor = colors.outlineVariant,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )

                    // Results List
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        searchResults.forEach { result ->
                            val resultShape = RoundedCornerShape(StudioTokens.RadiusElement)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(resultShape)
                                    .background(colors.surfaceContainerLowest)
                                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), resultShape)
                                    .clickable { onSelectResult(result) }
                                    .padding(StudioTokens.SpaceSM),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)
                                ) {
                                    Text(text = result.thumbnailEmoji, fontSize = 16.sp)
                                    Column {
                                        Text(
                                            text = result.title,
                                            color = colors.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${result.artist} • ${formatMmSs(result.durationSec)}",
                                            color = colors.outline,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                StudioButton(
                                    text = "SEPARATE",
                                    onClick = { onSelectResult(result) },
                                    size = StudioButtonSize.SM,
                                    variant = StudioButtonVariant.OUTLINE,
                                    accentOverride = colors.accentPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * High-visibility Glassmorphic Pro-Audio DAW Loading Overlay
 */
@Composable
fun TrackUploadLoadingOverlay(
    progressPercent: Int,
    stage: String,
    statusMessage: String,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE6070B12))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(StudioTokens.RadiusDialog))
                .background(colors.surfaceContainerLow)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(colors.accentPrimary, colors.accentSecondary, colors.accentTertiary)
                    ),
                    shape = RoundedCornerShape(StudioTokens.RadiusDialog)
                )
                .padding(StudioTokens.Space2XL)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                        Text(
                            text = "DEMUCS 6-STEM AI PROCESSOR",
                            color = colors.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }

                    EqualizerMiniBars(color = colors.accentPrimary)
                }

                val animatedProgress by animateFloatAsState(
                    targetValue = (progressPercent / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${(animatedProgress * 100).roundToInt()}%",
                        style = StudioTokens.TelemetryValueStyle.copy(
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1).sp
                        ),
                        color = colors.textPrimary
                    )

                    val stageLabel = when (stage) {
                        "BUFFERING" -> "STAGE 1/5 • BUFFERING STREAM"
                        "DECODING" -> "STAGE 2/5 • 48kHz DECODING"
                        "STEM_ISOLATION" -> "STAGE 3/5 • DEMUCS 6-STEM ISOLATION"
                        "ACOUSTIC_ANALYSIS" -> "STAGE 4/5 • LRCLIB SYNC & VAD"
                        "FINALIZING" -> "STAGE 5/5 • CACHING SESSION"
                        "COMPLETED" -> "STAGE 5/5 • READY TO SING"
                        else -> "PROCESSING AUDIO"
                    }

                    StudioBadge(
                        text = stageLabel,
                        containerColor = colors.accentPrimary.copy(alpha = 0.15f),
                        contentColor = colors.accentPrimary,
                        borderColor = colors.accentPrimary.copy(alpha = 0.5f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(StudioTokens.RadiusInner))
                        .background(colors.surfaceContainerLowest)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(StudioTokens.RadiusInner))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(8.dp)
                            .clip(RoundedCornerShape(StudioTokens.RadiusInner))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(colors.accentPrimary, colors.accentSecondary, colors.accentTertiary)
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(colors.surfaceContainerLowest)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(StudioTokens.RadiusElement))
                        .padding(StudioTokens.SpaceMD),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PipelineStageRow(
                        title = "1. Buffer Audio Stream",
                        isPassed = progressPercent >= 18,
                        isActive = stage == "BUFFERING" || (progressPercent < 18 && stage.isEmpty())
                    )
                    PipelineStageRow(
                        title = "2. 48kHz Audio Decoding",
                        isPassed = progressPercent >= 38,
                        isActive = stage == "DECODING" || (progressPercent in 18..37)
                    )
                    PipelineStageRow(
                        title = "3. Demucs 6-Stem Neural Extraction",
                        isPassed = progressPercent >= 78,
                        isActive = stage == "STEM_ISOLATION" || (progressPercent in 38..77)
                    )
                    PipelineStageRow(
                        title = "4. LRCLIB Synced Lyrics & Phrasing",
                        isPassed = progressPercent >= 90,
                        isActive = stage == "ACOUSTIC_ANALYSIS" || (progressPercent in 78..89)
                    )
                    PipelineStageRow(
                        title = "5. Waveform & Session Cache",
                        isPassed = progressPercent >= 100,
                        isActive = stage == "FINALIZING" || stage == "COMPLETED" || progressPercent >= 90
                    )
                }

                Text(
                    text = statusMessage,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PipelineStageRow(
    title: String,
    isPassed: Boolean,
    isActive: Boolean
) {
    val colors = SingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = if (isPassed || isActive) colors.textPrimary else colors.outline,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )

        val statusText = when {
            isPassed -> "[✓]"
            isActive -> "[▶]"
            else -> "[○]"
        }
        val statusColor = when {
            isPassed -> colors.success
            isActive -> colors.accentPrimary
            else -> colors.outline
        }

        Text(
            text = statusText,
            color = statusColor,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EqualizerMiniBars(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition()
    val h1 = transition.animateFloat(
        initialValue = 4f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )
    val h2 = transition.animateFloat(
        initialValue = 14f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(330, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )
    val h3 = transition.animateFloat(
        initialValue = 6f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )
    val h4 = transition.animateFloat(
        initialValue = 16f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(370, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )
    val h5 = transition.animateFloat(
        initialValue = 8f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )

    Canvas(modifier = modifier.width(27.dp).height(18.dp)) {
        val barWidthPx = 3.dp.toPx()
        val stepPx = 6.dp.toPx()
        val corner = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        val hPx = size.height

        val b0 = h1.value.dp.toPx().coerceAtMost(hPx)
        drawRoundRect(color = color, topLeft = Offset(0f, hPx - b0), size = Size(barWidthPx, b0), cornerRadius = corner)

        val b1 = h2.value.dp.toPx().coerceAtMost(hPx)
        drawRoundRect(color = color, topLeft = Offset(stepPx, hPx - b1), size = Size(barWidthPx, b1), cornerRadius = corner)

        val b2 = h3.value.dp.toPx().coerceAtMost(hPx)
        drawRoundRect(color = color, topLeft = Offset(stepPx * 2f, hPx - b2), size = Size(barWidthPx, b2), cornerRadius = corner)

        val b3 = h4.value.dp.toPx().coerceAtMost(hPx)
        drawRoundRect(color = color, topLeft = Offset(stepPx * 3f, hPx - b3), size = Size(barWidthPx, b3), cornerRadius = corner)

        val b4 = h5.value.dp.toPx().coerceAtMost(hPx)
        drawRoundRect(color = color, topLeft = Offset(stepPx * 4f, hPx - b4), size = Size(barWidthPx, b4), cornerRadius = corner)
    }
}

private fun formatMmSs(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    val sStr = if (s < 10) "0$s" else "$s"
    return "$m:$sStr"
}
