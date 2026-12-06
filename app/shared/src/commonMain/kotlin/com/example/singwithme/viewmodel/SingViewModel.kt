package com.example.singwithme.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.singwithme.audio.AudioEngineController
import com.example.singwithme.audio.AudioFileDecoder
import com.example.singwithme.audio.AudioFormatEncoder
import com.example.singwithme.audio.AudioStorageManager
import com.example.singwithme.storage.AppLocalStorage
import com.example.singwithme.audio.KaraokeAudioProcessor
import com.example.singwithme.audio.LrcLyricsParser
import com.example.singwithme.audio.LrclibLyricsProvider
import com.example.singwithme.audio.SargamAudioSynthesizer
import com.example.singwithme.audio.TrackSearchAndImportService
import com.example.singwithme.audio.WavExporter
import com.example.singwithme.audio.createPlatformAudioController
import com.example.singwithme.dsp.DemucsStemSeparator
import com.example.singwithme.dsp.HarmonyMode
import com.example.singwithme.dsp.UNetVocalSeparator
import com.example.singwithme.dsp.VoiceEffectType
import com.example.singwithme.dsp.WsolaTimePitchShifter
import com.example.singwithme.model.AlertBanner
import com.example.singwithme.model.AppNavTab
import com.example.singwithme.model.AudioDeviceInfoModel
import com.example.singwithme.model.AutoTuneState
import com.example.singwithme.model.CompressorState
import com.example.singwithme.model.DelayState
import com.example.singwithme.model.EqState
import com.example.singwithme.model.FullEqState
import com.example.singwithme.model.HarmonizerState
import com.example.singwithme.model.KaraokeTrack
import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import com.example.singwithme.model.PitchSamplePoint
import com.example.singwithme.model.RecordedTake
import com.example.singwithme.model.RecordingData
import com.example.singwithme.model.ReverbState
import com.example.singwithme.model.SargamExerciseCatalog
import com.example.singwithme.model.SingSessionState
import com.example.singwithme.model.StemControlState
import com.example.singwithme.model.StemType
import com.example.singwithme.model.TargetNoteBlock
import com.example.singwithme.model.TrackSearchResult
import com.example.singwithme.model.TrackSourceType
import com.example.singwithme.model.TrackStems
import com.example.singwithme.model.VocalType
import com.example.singwithme.model.VoiceEffectsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt

private data class AudioRoutingBundle(
    val availableInputs: List<AudioDeviceInfoModel> = emptyList(),
    val availableOutputs: List<AudioDeviceInfoModel> = emptyList(),
    val selectedInput: AudioDeviceInfoModel? = null,
    val selectedOutput: AudioDeviceInfoModel? = null
)

/**
 * Central Kotlin Multiplatform ViewModel orchestrating SingWithMe's entire studio and DAW workflow.
 *
 * Manages reactive [SingSessionState] across all primary modules:
 * - **Live Mic & Safety Gating:** Anti-feedback hard-lock, hardware AEC toggle, device routing, and real-time RMS/peak/GR telemetry.
 * - **Real-Time DSP Console:** Dispatches input gain, noise gate, AutoTune (key/scale/amount/speed), 12-band graphic EQ,
 *   dynamics compressor, vocal harmonizer/doubler, voice FX, delay, and Schroeder reverb parameters to [audioController].
 * - **Tracks & StemDeck:** Local/YouTube/Spotify track import, 7-stem STFT/HPSS separation, WSOLA key/tempo shifting, and LRCLIB synced lyrics.
 * - **Vocal Trainer & Riyaaz:** YIN pitch tracking canvas, vocal range classifier, and 6 Indian Classical Sargam exercises.
 * - **Multi-Track Records:** Simultaneous dry/wet recording, post-production FX remixing, and lossless WAV/multi-format export.
 */
class SingViewModel(
    private val audioController: AudioEngineController = createPlatformAudioController()
) : ViewModel() {

    private var tracksPlaybackJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var takePlaybackJob: Job? = null
    private var trainerJob: Job? = null
    private var searchJob: Job? = null
    private var pitchTempoRestartJob: Job? = null
    private var lyricsFetchJob: Job? = null

    // Pro Karaoke & StemDeck Demucs DSP Engines
    private val uNetSeparator = UNetVocalSeparator()
    private val wsolaPitchShifter = WsolaTimePitchShifter(48000)

    private val _manualState = MutableStateFlow(
        SingSessionState(
            hasMicPermission = false
        )
    )

    private val audioRoutingFlow: Flow<AudioRoutingBundle> = combine(
        audioController.availableInputDevicesFlow,
        audioController.availableOutputDevicesFlow,
        audioController.selectedInputDeviceFlow,
        audioController.selectedOutputDeviceFlow
    ) { inputs, outputs, selIn, selOut ->
        AudioRoutingBundle(inputs, outputs, selIn, selOut)
    }

    init {
        val at = _manualState.value.autoTuneState
        audioController.updateAutoTune(at.isEnabled, at.key, at.scale, at.amount, at.speed)

        val feq = _manualState.value.fullEqState
        audioController.updateFullEq(feq.gainsDb, feq.isEnabled)

        val cs = _manualState.value.compressorState
        audioController.updateCompressor(cs.isEnabled, cs.thresholdDb, cs.ratio, cs.attackMs, cs.releaseMs, cs.makeupGainDb)

        val hs = _manualState.value.harmonizerState
        audioController.updateHarmonizer(hs.isEnabled, hs.doublerMix, hs.harmonyMix, hs.mode)

        val ves = _manualState.value.voiceEffectsState
        audioController.updateVoiceEffects(ves.effect, ves.intensity, ves.parameter)

        // Instant lightweight starter metadata — zero PCM allocation or blocking I/O on Main thread!
        val quickCatalog = TrackSearchAndImportService.getQuickPickCatalog()
        val starterTracks = quickCatalog.take(4).map { cat ->
            KaraokeTrack(
                id = cat.id,
                title = cat.title,
                artist = cat.artist,
                durationSec = cat.durationSec,
                originalKey = cat.estimatedKey,
                bpm = cat.estimatedBpm,
                genre = if (cat.source == TrackSourceType.SPOTIFY) "Spotify Hits" else "YouTube Audio",
                lyricsLines = emptyList(),
                filePath = null,
                isUserUploaded = false,
                waveformPeaks = listOf(0.18f, 0.38f, 0.65f, 0.85f, 0.72f, 0.95f, 0.62f, 0.48f, 0.78f, 0.58f, 0.38f, 0.18f),
                rawPcm = null,
                accompanimentPcm = null,
                stems = null,
                sourceType = cat.source,
                sourceUrl = cat.sourceUrl
            )
        }

        _manualState.value = _manualState.value.copy(
            tracksState = _manualState.value.tracksState.copy(
                availableTracks = starterTracks,
                selectedTrack = starterTracks.firstOrNull(),
                searchResults = quickCatalog
            )
        )

        // Load persisted settings, tracks, and recorded takes asynchronously off the Main thread
        viewModelScope.launch(Dispatchers.Default) {
            val defaultStorage = AudioStorageManager.getDefaultStorageDirectory()
            val loadedSettings = AppLocalStorage.loadSettings()
            val loadedTracks = AppLocalStorage.loadTracks()
            val loadedTakes = AppLocalStorage.loadRecordedTakes()

            _manualState.update { curr ->
                val resolvedSettings = if (loadedSettings != null) {
                    loadedSettings.copy(
                        storageLocation = loadedSettings.storageLocation.ifBlank { defaultStorage }
                    )
                } else {
                    curr.settingsState.copy(
                        storageLocation = curr.settingsState.storageLocation.ifBlank { defaultStorage }
                    )
                }

                val mergedTracks = if (loadedTracks.isNotEmpty()) {
                    (loadedTracks + curr.tracksState.availableTracks).distinctBy { it.id }
                } else {
                    curr.tracksState.availableTracks
                }

                val currentSel = curr.tracksState.selectedTrack
                val resolvedSelected = if (currentSel != null && mergedTracks.any { it.id == currentSel.id }) {
                    mergedTracks.firstOrNull { it.id == currentSel.id } ?: currentSel
                } else {
                    mergedTracks.firstOrNull()
                }

                val mergedTakes = if (loadedTakes.isNotEmpty()) {
                    (curr.recordsState.savedTakes + loadedTakes).distinctBy { it.id }
                } else {
                    curr.recordsState.savedTakes
                }

                curr.copy(
                    settingsState = resolvedSettings,
                    tracksState = curr.tracksState.copy(
                        availableTracks = mergedTracks,
                        selectedTrack = resolvedSelected
                    ),
                    recordsState = curr.recordsState.copy(
                        savedTakes = mergedTakes
                    )
                )
            }

            // Lazily fetch real LRCLIB synced lyrics for the initial selected track
            val firstTrack = _manualState.value.tracksState.selectedTrack
            if (firstTrack != null && firstTrack.lyricsLines.isEmpty()) {
                val lyrics = LrclibLyricsProvider.resolveSyncedLyrics(
                    firstTrack.title,
                    firstTrack.artist,
                    firstTrack.durationSec
                )
                if (lyrics.isNotEmpty()) {
                    _manualState.update { st ->
                        val updatedList = st.tracksState.availableTracks.map {
                            if (it.id == firstTrack.id && it.lyricsLines.isEmpty()) it.copy(lyricsLines = lyrics) else it
                        }
                        val updatedSel = st.tracksState.selectedTrack?.let { sel ->
                            if (sel.id == firstTrack.id && sel.lyricsLines.isEmpty()) sel.copy(lyricsLines = lyrics) else sel
                        }
                        st.copy(tracksState = st.tracksState.copy(availableTracks = updatedList, selectedTrack = updatedSel))
                    }
                }
            }
        }
    }

    // Combine manual user parameters with live hardware flows from the audio controller
    val uiState: StateFlow<SingSessionState> = combine(
        _manualState,
        audioController.isLiveFlow,
        audioController.rmsFlow,
        audioController.peakDbFlow,
        audioController.isClippingFlow,
        audioController.isNoiseGateActiveFlow,
        audioController.isLimiterEngagedFlow,
        audioController.bluetoothDeviceFlow,
        audioController.isHardLockedFlow,
        audioController.alertFlow,
        audioController.hardwareAecSupportedFlow,
        audioController.detectedPitchFlow,
        audioController.detectedNoteFlow,
        audioController.targetNoteFlow,
        audioController.isPitchDetectedFlow,
        audioController.gainReductionDbFlow,
        audioRoutingFlow
    ) { params ->
        val manual = params[0] as SingSessionState
        val isLive = params[1] as Boolean
        val rms = params[2] as Float
        val peakDb = params[3] as Float
        val isClipping = params[4] as Boolean
        val isGateActive = params[5] as Boolean
        val isLimiter = params[6] as Boolean
        val btDevice = params[7] as? AudioDeviceInfoModel
        val isLocked = params[8] as Boolean
        val alert = params[9] as? AlertBanner
        val aecSupported = params[10] as Boolean
        val pitchHz = params[11] as Float
        val detectedNote = params[12] as String
        val targetNote = params[13] as String
        val isPitchDetected = params[14] as Boolean
        val grDb = params[15] as Float
        val routing = params[16] as AudioRoutingBundle

        val effectiveAlert = alert ?: if (isClipping) AlertBanner.ClippingWarning else manual.alertBanner

        val updatedAutoTune = manual.autoTuneState.copy(
            detectedPitchHz = pitchHz,
            detectedNote = detectedNote,
            targetNote = targetNote,
            isPitchDetected = isPitchDetected
        )

        val updatedCompressor = manual.compressorState.copy(
            liveGainReductionDb = grDb
        )

        val updatedTrainer = manual.trainerState.copy(
            liveDetectedPitchHz = pitchHz,
            liveDetectedNoteName = if (isPitchDetected) detectedNote else "--",
            isUserVoiced = isPitchDetected
        )

        val activeOutput = routing.selectedOutput ?: btDevice
        val isBt = activeOutput != null && activeOutput.isBluetooth
        val isJack = activeOutput != null && (activeOutput.isWiredJack || !activeOutput.isBluetooth)

        manual.copy(
            isMicLive = isLive,
            isBluetoothConnected = isBt,
            isAudioJackConnected = isJack,
            connectedDeviceName = activeOutput?.name,
            connectedDeviceType = activeOutput?.typeName,
            availableInputDevices = routing.availableInputs,
            availableOutputDevices = routing.availableOutputs,
            selectedInputDevice = routing.selectedInput,
            selectedOutputDevice = activeOutput,
            isHardLocked = isLocked,
            liveRmsLevel = rms,
            livePeakDb = peakDb,
            isClipping = isClipping,
            isNoiseGateActive = isGateActive,
            isLimiterEngaged = isLimiter,
            isHardwareAecSupported = aecSupported,
            autoTuneState = updatedAutoTune,
            compressorState = updatedCompressor,
            trainerState = updatedTrainer,
            alertBanner = effectiveAlert
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _manualState.value
    )

    val sessionState: SingSessionState
        get() = _manualState.value

    fun onPermissionResult(granted: Boolean) {
        _manualState.value = _manualState.value.copy(
            hasMicPermission = granted,
            alertBanner = if (!granted) AlertBanner.MicPermissionRequired else null
        )
        if (granted) {
            audioController.refreshAudioDevices()
        }
    }

    fun refreshAudioDevices() {
        audioController.refreshAudioDevices()
    }

    fun onSelectInputDevice(deviceId: String?) {
        audioController.selectInputDevice(deviceId)
    }

    fun onSelectOutputDevice(deviceId: String?) {
        audioController.selectOutputDevice(deviceId)
    }

    fun toggleMicLive() {
        val current = uiState.value

        // Check permission first
        if (!current.hasMicPermission) {
            _manualState.value = _manualState.value.copy(alertBanner = AlertBanner.MicPermissionRequired)
            return
        }

        // Output Device Gating: strictly reject if no external device (Audio Jack or Bluetooth) is connected
        if (!current.isOutputDeviceConnected || current.isHardLocked) {
            _manualState.value = _manualState.value.copy(alertBanner = AlertBanner.SpeakerLost)
            return
        }

        if (current.isMicLive) {
            audioController.stopLiveSession()
        } else {
            val success = audioController.startLiveSession()
            if (!success) {
                // If failed, audioController emits alert (e.g. CallInterrupted or SpeakerLost)
            }
        }
    }

    fun onGainChanged(db: Float) {
        val clamped = db.coerceIn(-24.0f, 12.0f)
        _manualState.value = _manualState.value.copy(inputGainDb = clamped)
        audioController.setInputGainDb(clamped)
    }

    fun onAutoTuneToggle(enabled: Boolean) {
        val newAt = _manualState.value.autoTuneState.copy(isEnabled = enabled)
        _manualState.value = _manualState.value.copy(autoTuneState = newAt)
        audioController.updateAutoTune(newAt.isEnabled, newAt.key, newAt.scale, newAt.amount, newAt.speed)
    }

    fun onAutoTuneKeyChanged(key: MusicalKey) {
        val newAt = _manualState.value.autoTuneState.copy(key = key)
        _manualState.value = _manualState.value.copy(autoTuneState = newAt)
        audioController.updateAutoTune(newAt.isEnabled, newAt.key, newAt.scale, newAt.amount, newAt.speed)
    }

    fun onAutoTuneScaleChanged(scale: MusicalScale) {
        val newAt = _manualState.value.autoTuneState.copy(scale = scale)
        _manualState.value = _manualState.value.copy(autoTuneState = newAt)
        audioController.updateAutoTune(newAt.isEnabled, newAt.key, newAt.scale, newAt.amount, newAt.speed)
    }

    fun onAutoTuneAmountChanged(amount: Float) {
        val clamped = amount.coerceIn(0.0f, 1.0f)
        val newAt = _manualState.value.autoTuneState.copy(amount = clamped)
        _manualState.value = _manualState.value.copy(autoTuneState = newAt)
        audioController.updateAutoTune(newAt.isEnabled, newAt.key, newAt.scale, newAt.amount, newAt.speed)
    }

    fun onAutoTuneSpeedChanged(speed: Float) {
        val clamped = speed.coerceIn(0.0f, 1.0f)
        val newAt = _manualState.value.autoTuneState.copy(speed = clamped)
        _manualState.value = _manualState.value.copy(autoTuneState = newAt)
        audioController.updateAutoTune(newAt.isEnabled, newAt.key, newAt.scale, newAt.amount, newAt.speed)
    }

    // --- 12-Band Graphical Equalizer Handlers ---
    fun onFullEqBandChanged(bandIndex: Int, gainDb: Float) {
        val currentGains = _manualState.value.fullEqState.gainsDb.copyOf()
        if (bandIndex in currentGains.indices) {
            currentGains[bandIndex] = gainDb.coerceIn(-12.0f, 12.0f)
            val updated = _manualState.value.fullEqState.copy(gainsDb = currentGains)
            _manualState.value = _manualState.value.copy(fullEqState = updated)
            audioController.updateFullEq(currentGains, updated.isEnabled)
        }
    }

    fun onFullEqAllBandsChanged(newGains: FloatArray) {
        val currentGains = FloatArray(12) { i ->
            if (i < newGains.size) newGains[i].coerceIn(-12.0f, 12.0f) else 0.0f
        }
        val updated = _manualState.value.fullEqState.copy(gainsDb = currentGains)
        _manualState.value = _manualState.value.copy(fullEqState = updated)
        audioController.updateFullEq(currentGains, updated.isEnabled)
    }

    fun onFullEqReset() {
        onFullEqAllBandsChanged(FloatArray(12) { 0.0f })
    }

    fun onFullEqToggle(enabled: Boolean) {
        val updated = _manualState.value.fullEqState.copy(isEnabled = enabled)
        _manualState.value = _manualState.value.copy(fullEqState = updated)
        audioController.updateFullEq(updated.gainsDb, enabled)
    }

    // --- Compressor Handlers ---
    fun onCompressorToggle(enabled: Boolean) {
        val cs = _manualState.value.compressorState.copy(isEnabled = enabled)
        _manualState.value = _manualState.value.copy(compressorState = cs)
        audioController.updateCompressor(cs.isEnabled, cs.thresholdDb, cs.ratio, cs.attackMs, cs.releaseMs, cs.makeupGainDb)
    }

    fun onCompressorThresholdChanged(thresholdDb: Float) {
        val cs = _manualState.value.compressorState.copy(thresholdDb = thresholdDb.coerceIn(-40.0f, 0.0f))
        _manualState.value = _manualState.value.copy(compressorState = cs)
        audioController.updateCompressor(cs.isEnabled, cs.thresholdDb, cs.ratio, cs.attackMs, cs.releaseMs, cs.makeupGainDb)
    }

    fun onCompressorRatioChanged(ratio: Float) {
        val cs = _manualState.value.compressorState.copy(ratio = ratio.coerceIn(1.0f, 12.0f))
        _manualState.value = _manualState.value.copy(compressorState = cs)
        audioController.updateCompressor(cs.isEnabled, cs.thresholdDb, cs.ratio, cs.attackMs, cs.releaseMs, cs.makeupGainDb)
    }

    fun onCompressorAttackChanged(attackMs: Float) {
        val cs = _manualState.value.compressorState.copy(attackMs = attackMs.coerceIn(1.0f, 50.0f))
        _manualState.value = _manualState.value.copy(compressorState = cs)
        audioController.updateCompressor(cs.isEnabled, cs.thresholdDb, cs.ratio, cs.attackMs, cs.releaseMs, cs.makeupGainDb)
    }

    fun onCompressorReleaseChanged(releaseMs: Float) {
        val cs = _manualState.value.compressorState.copy(releaseMs = releaseMs.coerceIn(20.0f, 500.0f))
        _manualState.value = _manualState.value.copy(compressorState = cs)
        audioController.updateCompressor(cs.isEnabled, cs.thresholdDb, cs.ratio, cs.attackMs, cs.releaseMs, cs.makeupGainDb)
    }

    fun onCompressorMakeupChanged(makeupGainDb: Float) {
        val cs = _manualState.value.compressorState.copy(makeupGainDb = makeupGainDb.coerceIn(0.0f, 18.0f))
        _manualState.value = _manualState.value.copy(compressorState = cs)
        audioController.updateCompressor(cs.isEnabled, cs.thresholdDb, cs.ratio, cs.attackMs, cs.releaseMs, cs.makeupGainDb)
    }

    // --- Harmonizer & Doubler Handlers ---
    fun onHarmonizerToggle(enabled: Boolean) {
        val hs = _manualState.value.harmonizerState.copy(isEnabled = enabled)
        _manualState.value = _manualState.value.copy(harmonizerState = hs)
        audioController.updateHarmonizer(hs.isEnabled, hs.doublerMix, hs.harmonyMix, hs.mode)
    }

    fun onHarmonizerDoublerMixChanged(mix: Float) {
        val hs = _manualState.value.harmonizerState.copy(doublerMix = mix.coerceIn(0.0f, 1.0f))
        _manualState.value = _manualState.value.copy(harmonizerState = hs)
        audioController.updateHarmonizer(hs.isEnabled, hs.doublerMix, hs.harmonyMix, hs.mode)
    }

    fun onHarmonizerHarmonyMixChanged(mix: Float) {
        val hs = _manualState.value.harmonizerState.copy(harmonyMix = mix.coerceIn(0.0f, 1.0f))
        _manualState.value = _manualState.value.copy(harmonizerState = hs)
        audioController.updateHarmonizer(hs.isEnabled, hs.doublerMix, hs.harmonyMix, hs.mode)
    }

    fun onHarmonizerModeChanged(mode: HarmonyMode) {
        val hs = _manualState.value.harmonizerState.copy(mode = mode)
        _manualState.value = _manualState.value.copy(harmonizerState = hs)
        audioController.updateHarmonizer(hs.isEnabled, hs.doublerMix, hs.harmonyMix, hs.mode)
    }

    // --- Creative Voice Effects Handlers ---
    fun onVoiceEffectChanged(effect: VoiceEffectType) {
        val ves = _manualState.value.voiceEffectsState.copy(effect = effect)
        _manualState.value = _manualState.value.copy(voiceEffectsState = ves)
        audioController.updateVoiceEffects(ves.effect, ves.intensity, ves.parameter)
    }

    fun onVoiceEffectIntensityChanged(intensity: Float) {
        val ves = _manualState.value.voiceEffectsState.copy(intensity = intensity.coerceIn(0.0f, 1.0f))
        _manualState.value = _manualState.value.copy(voiceEffectsState = ves)
        audioController.updateVoiceEffects(ves.effect, ves.intensity, ves.parameter)
    }

    fun onVoiceEffectParameterChanged(parameter: Float) {
        val ves = _manualState.value.voiceEffectsState.copy(parameter = parameter.coerceIn(0.0f, 1.0f))
        _manualState.value = _manualState.value.copy(voiceEffectsState = ves)
        audioController.updateVoiceEffects(ves.effect, ves.intensity, ves.parameter)
    }

    fun onNoiseGateChanged(thresholdDb: Float) {
        val clamped = thresholdDb.coerceIn(-80.0f, -10.0f)
        _manualState.value = _manualState.value.copy(noiseGateThresholdDb = clamped)
        audioController.updateNoiseGate(clamped)
    }

    fun onEqBassChanged(db: Float) {
        val clamped = db.coerceIn(EqState.MIN_DB, EqState.MAX_DB)
        val newEq = _manualState.value.eqState.copy(bassDb = clamped)
        _manualState.value = _manualState.value.copy(eqState = newEq)
        audioController.updateEq(newEq.bassDb, newEq.midDb, newEq.trebleDb)
    }

    fun onEqMidChanged(db: Float) {
        val clamped = db.coerceIn(EqState.MIN_DB, EqState.MAX_DB)
        val newEq = _manualState.value.eqState.copy(midDb = clamped)
        _manualState.value = _manualState.value.copy(eqState = newEq)
        audioController.updateEq(newEq.bassDb, newEq.midDb, newEq.trebleDb)
    }

    fun onEqTrebleChanged(db: Float) {
        val clamped = db.coerceIn(EqState.MIN_DB, EqState.MAX_DB)
        val newEq = _manualState.value.eqState.copy(trebleDb = clamped)
        _manualState.value = _manualState.value.copy(eqState = newEq)
        audioController.updateEq(newEq.bassDb, newEq.midDb, newEq.trebleDb)
    }

    fun onReverbDecayChanged(decaySec: Float) {
        val clamped = decaySec.coerceIn(ReverbState.MIN_DECAY, ReverbState.MAX_DECAY)
        val newReverb = _manualState.value.reverbState.copy(decayTimeSec = clamped)
        _manualState.value = _manualState.value.copy(reverbState = newReverb)
        audioController.updateReverb(newReverb.decayTimeSec, newReverb.wetDryMix, newReverb.isEnabled)
    }

    fun onReverbMixChanged(mix: Float) {
        val clamped = mix.coerceIn(0.0f, 1.0f)
        val newReverb = _manualState.value.reverbState.copy(wetDryMix = clamped)
        _manualState.value = _manualState.value.copy(reverbState = newReverb)
        audioController.updateReverb(newReverb.decayTimeSec, newReverb.wetDryMix, newReverb.isEnabled)
    }

    fun onReverbToggle(enabled: Boolean) {
        val newReverb = _manualState.value.reverbState.copy(isEnabled = enabled)
        _manualState.value = _manualState.value.copy(reverbState = newReverb)
        audioController.updateReverb(newReverb.decayTimeSec, newReverb.wetDryMix, newReverb.isEnabled)
    }

    fun onDelayToggle(enabled: Boolean) {
        val newDelay = _manualState.value.delayState.copy(isEnabled = enabled)
        _manualState.value = _manualState.value.copy(delayState = newDelay)
        audioController.updateDelay(newDelay.timeMs, newDelay.feedback, newDelay.wetDryMix, newDelay.isEnabled)
    }

    fun onDelayTimeChanged(timeMs: Float) {
        val clamped = timeMs.coerceIn(DelayState.MIN_TIME_MS, DelayState.MAX_TIME_MS)
        val newDelay = _manualState.value.delayState.copy(timeMs = clamped)
        _manualState.value = _manualState.value.copy(delayState = newDelay)
        audioController.updateDelay(newDelay.timeMs, newDelay.feedback, newDelay.wetDryMix, newDelay.isEnabled)
    }

    fun onDelayFeedbackChanged(feedback: Float) {
        val clamped = feedback.coerceIn(DelayState.MIN_FEEDBACK, DelayState.MAX_FEEDBACK)
        val newDelay = _manualState.value.delayState.copy(feedback = clamped)
        _manualState.value = _manualState.value.copy(delayState = newDelay)
        audioController.updateDelay(newDelay.timeMs, newDelay.feedback, newDelay.wetDryMix, newDelay.isEnabled)
    }

    fun onDelayMixChanged(mix: Float) {
        val clamped = mix.coerceIn(0.0f, 1.0f)
        val newDelay = _manualState.value.delayState.copy(wetDryMix = clamped)
        _manualState.value = _manualState.value.copy(delayState = newDelay)
        audioController.updateDelay(newDelay.timeMs, newDelay.feedback, newDelay.wetDryMix, newDelay.isEnabled)
    }

    // ==========================================
    // 🎛️ 5-TAB APP NAVIGATION & SUB-SCREENS
    // ==========================================
    fun onNavTabSelected(tab: AppNavTab) {
        _manualState.value = _manualState.value.copy(currentNavTab = tab)
    }

    // ==========================================
    // 🎵 TRACKS ACTIONS (Backing Tracks, StemDeck Stems, YouTube/Spotify & Karaoke)
    // ==========================================
    private fun trimUnusedStemsInMemory(tracks: List<KaraokeTrack>, keepTrackId: String): List<KaraokeTrack> {
        // Keep stems in RAM only for the active track (prevents Android OutOfMemoryError on multi-song sessions)
        return tracks.map { t ->
            if (t.id == keepTrackId) t.copy(rawPcm = null, accompanimentPcm = null)
            else if (t.stems != null || t.rawPcm != null || t.accompanimentPcm != null) {
                t.copy(stems = null, rawPcm = null, accompanimentPcm = null)
            } else t
        }
    }

    private fun schedulePitchTempoRestart() {
        pitchTempoRestartJob?.cancel()
        pitchTempoRestartJob = viewModelScope.launch {
            delay(180)
            val ts = _manualState.value.tracksState
            if (ts.isPlaying && ts.selectedTrack != null) {
                audioController.stopAudioPlayback()
                _manualState.update { it.copy(tracksState = it.tracksState.copy(isPlaying = false)) }
                onTracksPlayToggle()
            }
        }
    }

    fun onTracksPlayToggle() {
        val current = _manualState.value.tracksState
        val selected = current.selectedTrack ?: return
        val newPlaying = !current.isPlaying

        tracksPlaybackJob?.cancel()
        pitchTempoRestartJob?.cancel()

        if (!newPlaying) {
            audioController.stopAudioPlayback()
            _manualState.update {
                it.copy(tracksState = it.tracksState.copy(isPlaying = false, isPreparingPlayback = false))
            }
            return
        }

        _manualState.update {
            it.copy(tracksState = it.tracksState.copy(isPlaying = true, isPreparingPlayback = true))
        }

        tracksPlaybackJob = viewModelScope.launch(Dispatchers.Default) {
            var activeTrack = selected
            var stems = activeTrack.stems

            if (stems == null) {
                val trackPath = activeTrack.filePath
                var decodedAudio: com.example.singwithme.audio.LoadedAudio? = null
                var resolvedTitle = activeTrack.title
                var resolvedArtist = activeTrack.artist
                var resolvedUrl = activeTrack.sourceUrl

                if (trackPath != null) {
                    _manualState.update {
                        it.copy(tracksState = it.tracksState.copy(uploadProcessingMessage = "Decoding & separating stems for ${activeTrack.title}..."))
                    }
                    val fileBytes = AudioStorageManager.readAudioFile(trackPath)
                    if (fileBytes != null) {
                        decodedAudio = AudioFileDecoder.decodeAudioBytes(fileBytes, activeTrack.title, 48000)
                    }
                }

                val raw = activeTrack.rawPcm
                if (decodedAudio == null && raw != null) {
                    decodedAudio = com.example.singwithme.audio.LoadedAudio(
                        fileName = activeTrack.title,
                        durationSec = activeTrack.durationSec,
                        sampleRate = 48000,
                        channels = 1,
                        pcm = raw,
                        waveformPeaks = activeTrack.waveformPeaks
                    )
                }

                if (decodedAudio == null && (!resolvedUrl.isNullOrBlank() || !activeTrack.isUserUploaded || activeTrack.sourceType != TrackSourceType.LOCAL_FILE)) {
                    val fetched = TrackSearchAndImportService.fetchAndDecodeTrackAudio(
                        titleHint = activeTrack.title,
                        artistHint = activeTrack.artist,
                        durationHintSec = activeTrack.durationSec,
                        sourceType = if (activeTrack.sourceType == TrackSourceType.LOCAL_FILE) TrackSourceType.YOUTUBE else activeTrack.sourceType,
                        sourceUrl = resolvedUrl ?: "",
                        onProgress = { _, msg ->
                            _manualState.update { st ->
                                if (st.tracksState.isPreparingPlayback) {
                                    st.copy(tracksState = st.tracksState.copy(uploadProcessingMessage = msg))
                                } else st
                            }
                        }
                    )
                    if (fetched != null) {
                        decodedAudio = fetched.loadedAudio
                        resolvedTitle = fetched.title
                        resolvedArtist = fetched.artist
                        resolvedUrl = fetched.canonicalUrl
                    }
                }

                if (!isActive || !_manualState.value.tracksState.isPlaying) return@launch

                if (decodedAudio == null || decodedAudio.pcm.isEmpty()) {
                    audioController.stopAudioPlayback()
                    _manualState.update {
                        it.copy(
                            tracksState = it.tracksState.copy(
                                isPlaying = false,
                                isPreparingPlayback = false,
                                uploadProcessingMessage = "⚠️ Could not fetch audio stream for ${activeTrack.title}. Check internet connection or upload a local MP3/M4A/WAV file."
                            )
                        )
                    }
                    return@launch
                }

                _manualState.update {
                    it.copy(tracksState = it.tracksState.copy(uploadProcessingMessage = "Isolating 6 stems (Vocals, Drums, Bass, Guitar, Piano, Other)..."))
                }

                // Cache downloaded audio locally & compute peaks before clearing raw PCM buffers
                var cachedFilePath = activeTrack.filePath
                if (cachedFilePath == null) {
                    val internalDir = AudioStorageManager.getInternalStorageDirectory()
                    val safeName = "cache_${activeTrack.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.wav"
                    val wavBytes = WavExporter.createWavFileBytes(decodedAudio.pcm, decodedAudio.sampleRate, 1)
                    cachedFilePath = AudioStorageManager.saveAudioFile(internalDir, safeName, wavBytes)
                }

                val peaks = decodedAudio.waveformPeaks.ifEmpty {
                    KaraokeAudioProcessor.computeWaveformPeaks(decodedAudio.pcm, 96)
                }
                val decodedDurationSec = decodedAudio.durationSec
                val decodedSampleRate = decodedAudio.sampleRate

                stems = try {
                    val separator = DemucsStemSeparator()
                    val left = decodedAudio.leftPcm
                    val right = decodedAudio.rightPcm
                    val mono = decodedAudio.pcm
                    if (left != null && right != null) {
                        separator.separateStereo(
                            leftPcm = left,
                            rightPcm = right,
                            sampleRate = decodedSampleRate,
                            onProgress = { frac, stageMsg ->
                                val pct = (frac * 100).toInt()
                                _manualState.update { st ->
                                    if (st.tracksState.isPreparingPlayback) {
                                        st.copy(tracksState = st.tracksState.copy(uploadProcessingMessage = "$stageMsg ($pct%)"))
                                    } else st
                                }
                            },
                            isCancelled = { !isActive || !_manualState.value.tracksState.isPlaying }
                        )
                    } else {
                        separator.separate(
                            inputPcm = mono,
                            sampleRate = decodedSampleRate,
                            onProgress = { frac, stageMsg ->
                                val pct = (frac * 100).toInt()
                                _manualState.update { st ->
                                    if (st.tracksState.isPreparingPlayback) {
                                        st.copy(tracksState = st.tracksState.copy(uploadProcessingMessage = "$stageMsg ($pct%)"))
                                    } else st
                                }
                            },
                            isCancelled = { !isActive || !_manualState.value.tracksState.isPlaying }
                        )
                    }
                } catch (e: Throwable) {
                    println("Demucs separation error: ${e.message}")
                    null
                }

                if (!isActive || !_manualState.value.tracksState.isPlaying) return@launch

                if (stems == null || (stems.vocals == null && stems.drums == null && stems.other == null)) {
                    _manualState.update {
                        it.copy(
                            tracksState = it.tracksState.copy(
                                isPlaying = false,
                                isPreparingPlayback = false,
                                uploadProcessingMessage = "⚠️ Stem separation failed for ${activeTrack.title}."
                            )
                        )
                    }
                    return@launch
                }

                val syncedLyrics = if (activeTrack.lyricsLines.isNotEmpty()) {
                    activeTrack.lyricsLines
                } else {
                    LrclibLyricsProvider.resolveSyncedLyrics(resolvedTitle, resolvedArtist, decodedDurationSec)
                }

                activeTrack = activeTrack.copy(
                    title = resolvedTitle,
                    artist = resolvedArtist,
                    durationSec = decodedDurationSec.coerceAtLeast(1),
                    lyricsLines = syncedLyrics,
                    filePath = cachedFilePath,
                    waveformPeaks = peaks,
                    rawPcm = null,
                    accompanimentPcm = null,
                    stems = stems,
                    sourceUrl = resolvedUrl
                )

                _manualState.update { st ->
                    val curr = st.tracksState
                    val updatedList = trimUnusedStemsInMemory(
                        curr.availableTracks.map { if (it.id == activeTrack.id) activeTrack else it },
                        keepTrackId = activeTrack.id
                    )
                    st.copy(
                        tracksState = curr.copy(
                            selectedTrack = if (curr.selectedTrack?.id == activeTrack.id) activeTrack else curr.selectedTrack,
                            availableTracks = updatedList
                        )
                    )
                }
                AppLocalStorage.saveTracks(_manualState.value.tracksState.availableTracks)
            }

            if (!isActive || !_manualState.value.tracksState.isPlaying) return@launch

            val activeStems = stems
            val stemSampleRate = activeStems.sampleRate.coerceIn(16000, 48000)
            val totalSamples = activeStems.vocals?.size ?: activeStems.drums?.size ?: activeStems.other?.size ?: 0
            if (totalSamples == 0) {
                _manualState.update {
                    it.copy(tracksState = it.tracksState.copy(isPlaying = false, isPreparingPlayback = false))
                }
                return@launch
            }

            val latestTracksState = _manualState.value.tracksState
            val maxDurationSec = (totalSamples.toFloat() / stemSampleRate).coerceAtLeast(1f)
            val startSample = (latestTracksState.currentPositionSec * stemSampleRate).toInt().coerceIn(0, totalSamples - 1)
            val useWsola = latestTracksState.pitchShiftSemitones != 0 || abs(latestTracksState.tempoMultiplier - 1.0f) > 0.02f

            _manualState.update { st ->
                val curMsg = st.tracksState.uploadProcessingMessage
                val clearedMsg = if (curMsg != null && !curMsg.startsWith("⚠️") && !curMsg.startsWith("✓")) null else curMsg
                st.copy(
                    tracksState = st.tracksState.copy(
                        isPreparingPlayback = false,
                        uploadProcessingMessage = clearedMsg
                    )
                )
            }

            if (!useWsola) {
                // Real-time zero-restart multi-stem playback: moving faders / Mute / Solo updates audio live!
                audioController.playStemMix(
                    stems = activeStems,
                    startSample = startSample,
                    controlsProvider = {
                        val ts = _manualState.value.tracksState
                        ts.stemControls to ts.instrumentalLevel
                    },
                    onProgress = { sampleIndex, _ ->
                        val newPos = (sampleIndex.toFloat() / stemSampleRate).coerceIn(0f, maxDurationSec)
                        _manualState.update { st ->
                            val curr = st.tracksState
                            if (curr.isPlaying && curr.selectedTrack?.id == activeTrack.id && abs(newPos - curr.currentPositionSec) >= 0.20f) {
                                st.copy(tracksState = curr.copy(currentPositionSec = newPos))
                            } else st
                        }
                    },
                    onFinished = {
                        var shouldAdvance = false
                        _manualState.update { st ->
                            val curr = st.tracksState
                            if (curr.selectedTrack?.id == activeTrack.id) {
                                shouldAdvance = curr.karaokeQueue.isNotEmpty()
                                st.copy(tracksState = curr.copy(isPlaying = false, currentPositionSec = 0f))
                            } else st
                        }
                        if (shouldAdvance) {
                            viewModelScope.launch(Dispatchers.Main) {
                                onPlayNextInQueue()
                            }
                        }
                    }
                )
            } else {
                val basePcm = DemucsStemSeparator.mixStems(activeStems, latestTracksState.stemControls, latestTracksState.instrumentalLevel)
                val pcmSlice = if (startSample in 1 until basePcm.size) {
                    basePcm.copyOfRange(startSample, basePcm.size)
                } else {
                    basePcm
                }
                val shifter = if (stemSampleRate == 48000) wsolaPitchShifter else WsolaTimePitchShifter(stemSampleRate)
                val processedNative = shifter.process(
                    input = pcmSlice,
                    semitones = latestTracksState.pitchShiftSemitones,
                    tempoMultiplier = latestTracksState.tempoMultiplier
                )
                val processedPcm = if (stemSampleRate == 48000 || processedNative.isEmpty()) {
                    processedNative
                } else {
                    // Resample WSOLA output back to 48kHz for playRecordedAudio hardware playback
                    val ratio = stemSampleRate.toDouble() / 48000.0
                    val outLen = ((processedNative.size / ratio).toInt()).coerceAtLeast(1)
                    ShortArray(outLen) { idx ->
                        val srcPos = idx * ratio
                        val i0 = srcPos.toInt().coerceIn(0, processedNative.lastIndex)
                        val i1 = (i0 + 1).coerceIn(0, processedNative.lastIndex)
                        val frac = (srcPos - i0).toFloat()
                        (processedNative[i0] + (processedNative[i1] - processedNative[i0]) * frac).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }
                val initialOffsetSec = if (startSample in 1 until basePcm.size) latestTracksState.currentPositionSec else 0f
                val remainingDuration = (maxDurationSec - initialOffsetSec).coerceAtLeast(0.1f)

                audioController.playRecordedAudio(
                    pcmData = processedPcm,
                    onProgress = { fraction ->
                        val newPos = (initialOffsetSec + fraction * remainingDuration).coerceIn(0f, maxDurationSec)
                        _manualState.update { st ->
                            val curr = st.tracksState
                            if (curr.isPlaying && curr.selectedTrack?.id == activeTrack.id && abs(newPos - curr.currentPositionSec) >= 0.20f) {
                                st.copy(tracksState = curr.copy(currentPositionSec = newPos))
                            } else st
                        }
                    },
                    onFinished = {
                        var shouldAdvance = false
                        _manualState.update { st ->
                            val curr = st.tracksState
                            if (curr.selectedTrack?.id == activeTrack.id) {
                                shouldAdvance = curr.karaokeQueue.isNotEmpty()
                                st.copy(tracksState = curr.copy(isPlaying = false, currentPositionSec = 0f))
                            } else st
                        }
                        if (shouldAdvance) {
                            viewModelScope.launch(Dispatchers.Main) {
                                onPlayNextInQueue()
                            }
                        }
                    }
                )
            }
        }
    }

    fun onTracksPositionChanged(sec: Float) {
        val current = _manualState.value.tracksState
        val selected = current.selectedTrack ?: return
        val clamped = sec.coerceIn(0.0f, selected.durationSec.toFloat())
        val wasPlaying = current.isPlaying

        if (wasPlaying) {
            audioController.stopAudioPlayback()
        }

        _manualState.update {
            it.copy(tracksState = it.tracksState.copy(currentPositionSec = clamped, isPlaying = false))
        }

        if (wasPlaying) {
            onTracksPlayToggle()
        }
    }

    fun onTracksVocalRemoverToggle(active: Boolean) {
        _manualState.update { st ->
            val current = st.tracksState
            val newLevel = if (active) 0.0f else 1.0f
            val existingVocals = current.stemControls[StemType.VOCALS] ?: StemControlState(StemType.VOCALS)
            val updatedControls = current.stemControls + (StemType.VOCALS to existingVocals.copy(volume = newLevel, isMuted = active))
            st.copy(
                tracksState = current.copy(
                    isVocalRemoverActive = active,
                    vocalIsolationLevel = newLevel,
                    stemControls = updatedControls,
                    activeStemPreset = if (active) "KARAOKE" else "FULL_MIX"
                )
            )
        }
        val ts = _manualState.value.tracksState
        if (ts.isPlaying && (ts.pitchShiftSemitones != 0 || abs(ts.tempoMultiplier - 1.0f) > 0.02f)) {
            schedulePitchTempoRestart()
        }
    }

    fun onTracksVocalLevelChanged(level: Float) {
        _manualState.update { st ->
            val current = st.tracksState
            val clamped = level.coerceIn(0.0f, 1.5f)
            val existingVocals = current.stemControls[StemType.VOCALS] ?: StemControlState(StemType.VOCALS)
            val updatedControls = current.stemControls + (StemType.VOCALS to existingVocals.copy(volume = clamped, isMuted = clamped < 0.02f))
            st.copy(
                tracksState = current.copy(
                    vocalIsolationLevel = clamped,
                    isVocalRemoverActive = clamped < 0.5f,
                    stemControls = updatedControls,
                    activeStemPreset = "CUSTOM"
                )
            )
        }
        val ts = _manualState.value.tracksState
        if (ts.isPlaying && (ts.pitchShiftSemitones != 0 || abs(ts.tempoMultiplier - 1.0f) > 0.02f)) {
            schedulePitchTempoRestart()
        }
    }

    fun onTracksInstrumentalLevelChanged(level: Float) {
        _manualState.update { st ->
            val clamped = level.coerceIn(0.0f, 1.5f)
            st.copy(tracksState = st.tracksState.copy(instrumentalLevel = clamped))
        }
        val ts = _manualState.value.tracksState
        if (ts.isPlaying && (ts.pitchShiftSemitones != 0 || abs(ts.tempoMultiplier - 1.0f) > 0.02f)) {
            schedulePitchTempoRestart()
        }
    }

    fun onTracksPitchShiftChanged(semitones: Int) {
        _manualState.update { st ->
            val clamped = semitones.coerceIn(-12, 12)
            st.copy(tracksState = st.tracksState.copy(pitchShiftSemitones = clamped))
        }
        if (_manualState.value.tracksState.isPlaying) {
            schedulePitchTempoRestart()
        }
    }

    fun onTracksTempoChanged(multiplier: Float) {
        _manualState.update { st ->
            val clamped = multiplier.coerceIn(0.50f, 1.50f)
            st.copy(tracksState = st.tracksState.copy(tempoMultiplier = clamped))
        }
        if (_manualState.value.tracksState.isPlaying) {
            schedulePitchTempoRestart()
        }
    }

    fun onSelectTrack(track: KaraokeTrack) {
        audioController.stopAudioPlayback()
        tracksPlaybackJob?.cancel()
        pitchTempoRestartJob?.cancel()
        lyricsFetchJob?.cancel()

        _manualState.update { st ->
            st.copy(
                tracksState = st.tracksState.copy(
                    selectedTrack = track,
                    currentPositionSec = 0.0f,
                    isPlaying = false,
                    isPreparingPlayback = false
                )
            )
        }

        if (track.lyricsLines.isEmpty()) {
            lyricsFetchJob = viewModelScope.launch(Dispatchers.Default) {
                val lyrics = LrclibLyricsProvider.resolveSyncedLyrics(track.title, track.artist, track.durationSec)
                if (lyrics.isNotEmpty() && isActive) {
                    _manualState.update { st ->
                        val curr = st.tracksState
                        val updatedList = curr.availableTracks.map {
                            if (it.id == track.id && it.lyricsLines.isEmpty()) it.copy(lyricsLines = lyrics) else it
                        }
                        val updatedSel = curr.selectedTrack?.let { sel ->
                            if (sel.id == track.id && sel.lyricsLines.isEmpty()) sel.copy(lyricsLines = lyrics) else sel
                        }
                        st.copy(tracksState = curr.copy(availableTracks = updatedList, selectedTrack = updatedSel))
                    }
                }
            }
        }
    }

    // --- STEMDECK INDIVIDUAL STEM TRACK ACTIONS ---
    fun onStemVolumeChanged(stemType: StemType, volume: Float) {
        _manualState.update { st ->
            val current = st.tracksState
            val existing = current.stemControls[stemType] ?: StemControlState(stemType)
            val updated = existing.copy(volume = volume.coerceIn(0f, 1.5f), isMuted = volume < 0.01f && existing.isMuted)
            val newControls = current.stemControls + (stemType to updated)
            val newVocalLevel = if (stemType == StemType.VOCALS) updated.volume else current.vocalIsolationLevel
            st.copy(
                tracksState = current.copy(
                    stemControls = newControls,
                    vocalIsolationLevel = newVocalLevel,
                    activeStemPreset = "CUSTOM"
                )
            )
        }
        val ts = _manualState.value.tracksState
        if (ts.isPlaying && (ts.pitchShiftSemitones != 0 || abs(ts.tempoMultiplier - 1.0f) > 0.02f)) {
            schedulePitchTempoRestart()
        }
    }

    fun onStemMuteToggle(stemType: StemType) {
        _manualState.update { st ->
            val current = st.tracksState
            val existing = current.stemControls[stemType] ?: StemControlState(stemType)
            val updated = existing.copy(isMuted = !existing.isMuted)
            val newControls = current.stemControls + (stemType to updated)
            st.copy(tracksState = current.copy(stemControls = newControls, activeStemPreset = "CUSTOM"))
        }
        val ts = _manualState.value.tracksState
        if (ts.isPlaying && (ts.pitchShiftSemitones != 0 || abs(ts.tempoMultiplier - 1.0f) > 0.02f)) {
            schedulePitchTempoRestart()
        }
    }

    fun onStemSoloToggle(stemType: StemType) {
        _manualState.update { st ->
            val current = st.tracksState
            val existing = current.stemControls[stemType] ?: StemControlState(stemType)
            val updated = existing.copy(isSolo = !existing.isSolo)
            val newControls = current.stemControls + (stemType to updated)
            st.copy(tracksState = current.copy(stemControls = newControls, activeStemPreset = "CUSTOM"))
        }
        val ts = _manualState.value.tracksState
        if (ts.isPlaying && (ts.pitchShiftSemitones != 0 || abs(ts.tempoMultiplier - 1.0f) > 0.02f)) {
            schedulePitchTempoRestart()
        }
    }

    fun onStemPanChanged(stemType: StemType, pan: Float) {
        _manualState.update { st ->
            val current = st.tracksState
            val existing = current.stemControls[stemType] ?: StemControlState(stemType)
            val updated = existing.copy(pan = pan.coerceIn(-1f, 1f))
            val newControls = current.stemControls + (stemType to updated)
            st.copy(tracksState = current.copy(stemControls = newControls))
        }
    }

    fun onApplyStemPreset(presetName: String) {
        _manualState.update { st ->
            val current = st.tracksState
            val newControls = when (presetName) {
                "KARAOKE" -> current.stemControls.mapValues { (type, ctrl) ->
                    when (type) {
                        StemType.VOCALS -> ctrl.copy(volume = 0.0f, isMuted = true, isSolo = false)
                        StemType.BACKING_VOCALS -> ctrl.copy(volume = 0.45f, isMuted = false, isSolo = false)
                        else -> ctrl.copy(volume = 0.90f, isMuted = false, isSolo = false)
                    }
                }
                "SOLO_VOCALS" -> current.stemControls.mapValues { (type, ctrl) ->
                    if (type == StemType.VOCALS) ctrl.copy(volume = 1.0f, isMuted = false, isSolo = true)
                    else ctrl.copy(isSolo = false, isMuted = false)
                }
                "DRUM_BASS" -> current.stemControls.mapValues { (type, ctrl) ->
                    if (type == StemType.DRUMS || type == StemType.BASS) ctrl.copy(volume = 1.0f, isMuted = false, isSolo = true)
                    else ctrl.copy(isSolo = false, isMuted = false)
                }
                "ACOUSTIC" -> current.stemControls.mapValues { (type, ctrl) ->
                    if (type == StemType.GUITAR || type == StemType.PIANO) ctrl.copy(volume = 1.0f, isMuted = false, isSolo = true)
                    else ctrl.copy(isSolo = false, isMuted = false)
                }
                "FULL_MIX" -> current.stemControls.mapValues { (_, ctrl) ->
                    ctrl.copy(volume = 0.90f, isMuted = false, isSolo = false)
                }
                else -> current.stemControls
            }
            val newVocalLevel = if (presetName == "KARAOKE") 0.0f else if (presetName == "SOLO_VOCALS") 1.0f else 0.9f
            st.copy(
                tracksState = current.copy(
                    stemControls = newControls,
                    vocalIsolationLevel = newVocalLevel,
                    isVocalRemoverActive = presetName == "KARAOKE",
                    activeStemPreset = presetName
                )
            )
        }
        val ts = _manualState.value.tracksState
        if (ts.isPlaying && (ts.pitchShiftSemitones != 0 || abs(ts.tempoMultiplier - 1.0f) > 0.02f)) {
            schedulePitchTempoRestart()
        }
    }

    // --- YOUTUBE & SPOTIFY SEARCH & IMPORT ACTIONS ---
    fun onOpenImportDialog(tab: TrackSourceType = TrackSourceType.YOUTUBE) {
        val current = _manualState.value.tracksState
        val fallbackResults = if (current.searchResults.isEmpty()) {
            TrackSearchAndImportService.getQuickPickCatalog()
        } else current.searchResults
        _manualState.update {
            it.copy(
                tracksState = it.tracksState.copy(
                    showImportDialog = true,
                    importSourceTab = tab,
                    searchResults = fallbackResults
                )
            )
        }
        val q = current.searchQueryInput.trim()
        if (q.length >= 2) {
            onSearchQueryInputChanged(q)
        }
    }

    fun onCloseImportDialog() {
        searchJob?.cancel()
        _manualState.update {
            it.copy(tracksState = it.tracksState.copy(showImportDialog = false, isSearchingTracks = false))
        }
    }

    fun onImportUrlInputChanged(url: String) {
        _manualState.update {
            it.copy(tracksState = it.tracksState.copy(importUrlInput = url))
        }
    }

    fun onSearchQueryInputChanged(query: String) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            val quick = TrackSearchAndImportService.searchTracks(trimmed)
            _manualState.update {
                it.copy(
                    tracksState = it.tracksState.copy(
                        searchQueryInput = query,
                        searchResults = quick,
                        isSearchingTracks = false
                    )
                )
            }
            return
        }

        _manualState.update {
            it.copy(
                tracksState = it.tracksState.copy(
                    searchQueryInput = query,
                    isSearchingTracks = true
                )
            )
        }

        searchJob = viewModelScope.launch(Dispatchers.Default) {
            delay(320)
            val tab = _manualState.value.tracksState.importSourceTab
            val liveResults = TrackSearchAndImportService.searchTracksLive(trimmed, tab, limit = 12)
            _manualState.update { st ->
                if (st.tracksState.searchQueryInput == query) {
                    st.copy(
                        tracksState = st.tracksState.copy(
                            searchResults = liveResults,
                            isSearchingTracks = false
                        )
                    )
                } else st
            }
        }
    }

    fun onSelectSearchResult(result: TrackSearchResult) {
        onCloseImportDialog()
        importTrackFromCatalogOrUrl(
            title = result.title,
            artist = result.artist,
            durationSec = result.durationSec,
            sourceType = result.source,
            sourceUrl = result.sourceUrl,
            key = result.estimatedKey,
            bpm = result.estimatedBpm
        )
    }

    fun onSubmitImportUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return
        onCloseImportDialog()
        val sourceType = TrackSearchAndImportService.detectSourceType(trimmed)
        val canonical = if (sourceType == TrackSourceType.YOUTUBE) {
            TrackSearchAndImportService.normalizeYoutubeUrl(trimmed)
        } else trimmed
        val (title, artist) = TrackSearchAndImportService.parseUrlMetadata(canonical)
        importTrackFromCatalogOrUrl(
            title = title,
            artist = artist,
            durationSec = 0,
            sourceType = sourceType,
            sourceUrl = canonical,
            key = "C",
            bpm = 120
        )
    }

    fun importTrackFromCatalogOrUrl(
        title: String,
        artist: String,
        durationSec: Int,
        sourceType: TrackSourceType,
        sourceUrl: String,
        key: String = "C",
        bpm: Int = 120
    ) {
        viewModelScope.launch {
            _manualState.update {
                it.copy(
                    tracksState = it.tracksState.copy(
                        isProcessingUpload = true,
                        uploadProgressPercent = 6,
                        uploadProcessingStage = "BUFFERING",
                        uploadProcessingMessage = "Connecting to ${sourceType.name} stream for $title..."
                    )
                )
            }

            val newTrack = withContext(Dispatchers.Default) {
                val fetched = TrackSearchAndImportService.fetchAndDecodeTrackAudio(
                    titleHint = title,
                    artistHint = artist,
                    durationHintSec = durationSec,
                    sourceType = sourceType,
                    sourceUrl = sourceUrl,
                    onProgress = { pct, msg ->
                        val stage = if (pct < 38) "BUFFERING" else "DECODING"
                        _manualState.update { st ->
                            st.copy(
                                tracksState = st.tracksState.copy(
                                    uploadProgressPercent = pct.coerceIn(6, 42),
                                    uploadProcessingStage = stage,
                                    uploadProcessingMessage = msg
                                )
                            )
                        }
                    }
                ) ?: return@withContext null

                val decoded = fetched.loadedAudio

                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            uploadProgressPercent = 44,
                            uploadProcessingStage = "STEM_ISOLATION",
                            uploadProcessingMessage = "Demucs 6-stem extraction (Vocals, Drums, Bass, Guitar, Piano, Other)..."
                        )
                    )
                }

                val separator = DemucsStemSeparator()
                val left = decoded.leftPcm
                val right = decoded.rightPcm
                val stems = if (left != null && right != null) {
                    separator.separateStereo(
                        leftPcm = left,
                        rightPcm = right,
                        sampleRate = decoded.sampleRate,
                        onProgress = { fraction, stageMsg ->
                            val pct = 44 + (fraction * 34).toInt()
                            _manualState.update { st ->
                                st.copy(
                                    tracksState = st.tracksState.copy(
                                        uploadProgressPercent = pct,
                                        uploadProcessingMessage = "$stageMsg ($pct%)"
                                    )
                                )
                            }
                        },
                        isCancelled = { !isActive }
                    )
                } else {
                    separator.separate(
                        inputPcm = decoded.pcm,
                        sampleRate = decoded.sampleRate,
                        onProgress = { fraction, stageMsg ->
                            val pct = 44 + (fraction * 34).toInt()
                            _manualState.update { st ->
                                st.copy(
                                    tracksState = st.tracksState.copy(
                                        uploadProgressPercent = pct,
                                        uploadProcessingMessage = "$stageMsg ($pct%)"
                                    )
                                )
                            }
                        },
                        isCancelled = { !isActive }
                    )
                }

                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            uploadProgressPercent = 82,
                            uploadProcessingStage = "ACOUSTIC_ANALYSIS",
                            uploadProcessingMessage = "Analyzing key/BPM & fetching synced lyrics via LRCLIB..."
                        )
                    )
                }

                val (detectedKey, detectedBpm) = KaraokeAudioProcessor.estimateKeyAndBpm(decoded.pcm, decoded.sampleRate)
                val syncedLyrics = LrclibLyricsProvider.resolveSyncedLyrics(fetched.title, fetched.artist, fetched.durationSec)

                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            uploadProgressPercent = 92,
                            uploadProcessingStage = "FINALIZING",
                            uploadProcessingMessage = "Saving track & caching 6-stem session..."
                        )
                    )
                }

                val cleanId = "import_${sourceType.name.lowercase()}_${fetched.title.lowercase().replace(Regex("[^a-z0-9]"), "_").take(36)}_${fetched.canonicalUrl.hashCode()}"
                val internalDir = AudioStorageManager.getInternalStorageDirectory()
                val wavBytes = WavExporter.createWavFileBytes(decoded.pcm, decoded.sampleRate, 1)
                val savedPath = AudioStorageManager.saveAudioFile(internalDir, "$cleanId.wav", wavBytes)

                val peaks = decoded.waveformPeaks.ifEmpty {
                    KaraokeAudioProcessor.computeWaveformPeaks(decoded.pcm, 96)
                }

                KaraokeTrack(
                    id = cleanId,
                    title = fetched.title,
                    artist = fetched.artist,
                    durationSec = fetched.durationSec.coerceAtLeast(1),
                    originalKey = if (key != "C") key else detectedKey,
                    bpm = if (bpm != 120) bpm else detectedBpm,
                    genre = if (sourceType == TrackSourceType.SPOTIFY) "Spotify Hits" else "YouTube Audio",
                    lyricsLines = syncedLyrics,
                    filePath = savedPath,
                    isUserUploaded = true,
                    waveformPeaks = peaks,
                    rawPcm = null,
                    accompanimentPcm = null,
                    stems = stems,
                    sourceType = sourceType,
                    sourceUrl = fetched.canonicalUrl
                )
            }

            if (newTrack != null) {
                audioController.stopAudioPlayback()
                _manualState.update { st ->
                    val current = st.tracksState
                    val updatedTracks = trimUnusedStemsInMemory(
                        listOf(newTrack) + current.availableTracks.filter { it.id != newTrack.id },
                        keepTrackId = newTrack.id
                    )
                    st.copy(
                        tracksState = current.copy(
                            availableTracks = updatedTracks,
                            selectedTrack = newTrack,
                            currentPositionSec = 0f,
                            isPlaying = false,
                            isPreparingPlayback = false,
                            isProcessingUpload = false,
                            uploadProgressPercent = 100,
                            uploadProcessingStage = "COMPLETED",
                            uploadProcessingMessage = "✓ Imported & isolated 6 stems for ${newTrack.title}!"
                        )
                    )
                }

                withContext(Dispatchers.Default) {
                    AppLocalStorage.saveTracks(_manualState.value.tracksState.availableTracks)
                }
            } else {
                _manualState.update { st ->
                    st.copy(
                        tracksState = st.tracksState.copy(
                            isProcessingUpload = false,
                            uploadProgressPercent = 0,
                            uploadProcessingStage = "ERROR",
                            uploadProcessingMessage = "⚠️ Could not fetch audio stream for $title. Check internet connection or upload a local audio file."
                        )
                    )
                }
            }
        }
    }

    fun onImportTrackFile(fileName: String, bytes: ByteArray) {
        viewModelScope.launch {
            _manualState.update {
                it.copy(
                    tracksState = it.tracksState.copy(
                        isProcessingUpload = true,
                        uploadProgressPercent = 5,
                        uploadProcessingStage = "BUFFERING",
                        uploadProcessingMessage = "Reading and buffering $fileName..."
                    )
                )
            }

            val newTrack = withContext(Dispatchers.Default) {
                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            uploadProgressPercent = 18,
                            uploadProcessingStage = "DECODING",
                            uploadProcessingMessage = "Decoding audio streams (48kHz 16-bit PCM)..."
                        )
                    )
                }

                val decoded = AudioFileDecoder.decodeAudioBytes(bytes, fileName, 48000)
                if (decoded == null || decoded.pcm.isEmpty()) {
                    return@withContext null
                }

                val pcm = decoded.pcm
                val durationSec = decoded.durationSec

                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            uploadProgressPercent = 38,
                            uploadProcessingStage = "STEM_ISOLATION",
                            uploadProcessingMessage = "Demucs 6-stem extraction: Vocals, Drums, Bass, Guitar, Piano, Other..."
                        )
                    )
                }

                val separator = DemucsStemSeparator()
                val left = decoded.leftPcm
                val right = decoded.rightPcm
                val stems = if (left != null && right != null) {
                    separator.separateStereo(
                        leftPcm = left,
                        rightPcm = right,
                        sampleRate = decoded.sampleRate,
                        onProgress = { fraction, stageMsg ->
                            val pct = 38 + (fraction * 37).toInt()
                            _manualState.update { st ->
                                st.copy(
                                    tracksState = st.tracksState.copy(
                                        uploadProgressPercent = pct,
                                        uploadProcessingMessage = "$stageMsg ($pct%)"
                                    )
                                )
                            }
                        },
                        isCancelled = { !isActive }
                    )
                } else {
                    separator.separate(
                        inputPcm = pcm,
                        sampleRate = decoded.sampleRate,
                        onProgress = { fraction, stageMsg ->
                            val pct = 38 + (fraction * 37).toInt()
                            _manualState.update { st ->
                                st.copy(
                                    tracksState = st.tracksState.copy(
                                        uploadProgressPercent = pct,
                                        uploadProcessingMessage = "$stageMsg ($pct%)"
                                    )
                                )
                            }
                        },
                        isCancelled = { !isActive }
                    )
                }

                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            uploadProgressPercent = 78,
                            uploadProcessingStage = "ACOUSTIC_ANALYSIS",
                            uploadProcessingMessage = "Analyzing musical key, BPM & syncing lyrics via LRCLIB..."
                        )
                    )
                }

                val (key, bpm) = KaraokeAudioProcessor.estimateKeyAndBpm(pcm, decoded.sampleRate)
                val cleanTitle = fileName.substringBeforeLast(".")
                val lrclibLyrics = LrclibLyricsProvider.resolveSyncedLyrics(cleanTitle, "Device Upload", durationSec)

                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            uploadProgressPercent = 90,
                            uploadProcessingStage = "FINALIZING",
                            uploadProcessingMessage = "Generating waveform peaks and caching 6-stem session..."
                        )
                    )
                }

                val defaultDir = AudioStorageManager.getDefaultStorageDirectory()
                val savedPath = AudioStorageManager.saveWavFile(defaultDir, fileName, bytes)

                val peaks = decoded.waveformPeaks.ifEmpty {
                    KaraokeAudioProcessor.computeWaveformPeaks(pcm, 96)
                }

                val current = _manualState.value.tracksState
                val uniqueId = "upload_${current.availableTracks.size + 1}_${cleanTitle.replace(' ', '_')}"

                KaraokeTrack(
                    id = uniqueId,
                    title = cleanTitle,
                    artist = "Uploaded from Device",
                    durationSec = durationSec,
                    originalKey = key,
                    bpm = bpm,
                    genre = "Custom Audio",
                    lyricsLines = lrclibLyrics,
                    filePath = savedPath,
                    isUserUploaded = true,
                    waveformPeaks = peaks,
                    rawPcm = null,
                    accompanimentPcm = null,
                    stems = stems,
                    sourceType = TrackSourceType.LOCAL_FILE,
                    sourceUrl = null
                )
            }

            if (newTrack != null) {
                audioController.stopAudioPlayback()
                _manualState.update { st ->
                    val current = st.tracksState
                    val updatedTracks = trimUnusedStemsInMemory(
                        listOf(newTrack) + current.availableTracks.filter { it.id != newTrack.id },
                        keepTrackId = newTrack.id
                    )
                    st.copy(
                        tracksState = current.copy(
                            availableTracks = updatedTracks,
                            selectedTrack = newTrack,
                            currentPositionSec = 0f,
                            isPlaying = false,
                            isPreparingPlayback = false,
                            isProcessingUpload = false,
                            uploadProgressPercent = 100,
                            uploadProcessingStage = "COMPLETED",
                            uploadProcessingMessage = "✓ Successfully isolated 6 stems for ${newTrack.title}!"
                        )
                    )
                }

                withContext(Dispatchers.Default) {
                    AppLocalStorage.saveTracks(_manualState.value.tracksState.availableTracks)
                }
            } else {
                _manualState.update { st ->
                    st.copy(
                        tracksState = st.tracksState.copy(
                            isProcessingUpload = false,
                            uploadProgressPercent = 0,
                            uploadProcessingStage = "ERROR",
                            uploadProcessingMessage = "⚠️ Could not decode audio file: $fileName. Please ensure it is a valid audio format (WAV, MP3, M4A)."
                        )
                    )
                }
            }
        }
    }

    fun onImportLrcLyrics(lrcContent: String) {
        val current = _manualState.value.tracksState
        val currentTrack = current.selectedTrack ?: return

        val parsedLines = LrcLyricsParser.parseLrc(lrcContent, currentTrack.durationSec)
        if (parsedLines.isNotEmpty()) {
            val lyricsPairs = parsedLines.map { it.timestampSec to it.text }
            val updatedTrack = currentTrack.copy(lyricsLines = lyricsPairs)
            val updatedList = current.availableTracks.map {
                if (it.id == currentTrack.id) updatedTrack else it
            }
            _manualState.value = _manualState.value.copy(
                tracksState = current.copy(
                    selectedTrack = updatedTrack,
                    availableTracks = updatedList,
                    uploadProcessingMessage = "✓ Synchronized ${lyricsPairs.size} lyric lines from .LRC!"
                )
            )
            AppLocalStorage.saveTracks(updatedList)
        } else {
            _manualState.value = _manualState.value.copy(
                tracksState = current.copy(
                    uploadProcessingMessage = "⚠️ Could not find valid [mm:ss] timestamps in LRC file."
                )
            )
        }
    }

    // --- KARAOKE MODE & LIVE MIC RECORDING OVER TRACKS ---
    fun onToggleKaraokeMode(enabled: Boolean) {
        _manualState.value = _manualState.value.copy(
            tracksState = _manualState.value.tracksState.copy(isKaraokeModeActive = enabled)
        )
    }

    fun onToggleKaraokeRecording() {
        val current = _manualState.value.tracksState
        val wasRecording = current.isKaraokeRecording
        if (!wasRecording) {
            if (!_manualState.value.hasMicPermission) {
                _manualState.update {
                    it.copy(
                        alertBanner = AlertBanner.MicPermissionRequired,
                        tracksState = it.tracksState.copy(
                            uploadProcessingMessage = "⚠️ Microphone permission required for karaoke recording. Grant mic permission in Studio / Android Settings."
                        )
                    )
                }
                return
            }
            val started = audioController.startRecording(
                recordDry = _manualState.value.recordsState.recordDryTrack,
                recordWet = true
            )
            if (!started) {
                _manualState.update {
                    it.copy(
                        tracksState = it.tracksState.copy(
                            isKaraokeRecording = false,
                            uploadProcessingMessage = "⚠️ Could not access microphone for karaoke recording."
                        )
                    )
                }
                return
            }
            _manualState.update {
                it.copy(tracksState = it.tracksState.copy(isKaraokeRecording = true))
            }
            if (!current.isPlaying && current.selectedTrack != null) {
                onTracksPlayToggle()
            }
        } else {
            _manualState.update {
                it.copy(tracksState = it.tracksState.copy(isKaraokeRecording = false))
            }
            val recordingData = audioController.stopRecording()
            if (recordingData != null && (recordingData.wetAudioPcm != null || recordingData.dryAudioPcm != null || recordingData.samplePoints.isNotEmpty())) {
                saveRecordedTakeFromKaraoke(recordingData, current.selectedTrack)
            }
        }
    }

    private fun saveRecordedTakeFromKaraoke(pending: RecordingData, track: KaraokeTrack?) {
        viewModelScope.launch(Dispatchers.Default) {
            val current = _manualState.value.recordsState
            val title = "Karaoke - ${track?.title ?: "Take"}"
            val folder = _manualState.value.settingsState.storageLocation.ifEmpty { AudioStorageManager.getDefaultStorageDirectory() }
            val takeNum = current.savedTakes.size + 1
            val safeTitle = title.replace(Regex("[^a-zA-Z0-9_\\-\\s]"), "").trim().replace(' ', '_')
            val fileName = "${safeTitle}_Take${takeNum}.wav"

            val pcm = pending.wetAudioPcm ?: pending.dryAudioPcm ?: ShortArray(0)
            val wavBytes = WavExporter.createWavFileBytes(pcm)
            val savedPath = AudioStorageManager.saveAudioFile(folder, fileName, wavBytes)

            val samples = pending.samplePoints.ifEmpty {
                listOf(0.2f, 0.45f, 0.75f, 0.85f, 0.65f, 0.9f, 0.7f, 0.5f, 0.8f, 0.6f, 0.35f, 0.15f)
            }

            val newTake = RecordedTake(
                id = "karaoke_${takeNum}_${safeTitle}",
                title = title,
                dateLabel = "Today, Just now",
                durationSec = pending.durationSec.coerceAtLeast(1),
                hasDry = current.recordDryTrack,
                hasWet = true,
                samplePoints = samples,
                wetAudioPcm = pcm,
                dryAudioPcm = pending.dryAudioPcm,
                savedFilePath = savedPath ?: "$folder/$fileName"
            )

            _manualState.update { st ->
                val updatedTakes = listOf(newTake) + st.recordsState.savedTakes
                st.copy(
                    recordsState = st.recordsState.copy(
                        savedTakes = updatedTakes,
                        lastExportedFilePath = savedPath ?: "$folder/$fileName"
                    ),
                    tracksState = st.tracksState.copy(
                        uploadProcessingMessage = "✓ Saved Karaoke Take into Records library!"
                    )
                )
            }
            AppLocalStorage.saveRecordedTakes(_manualState.value.recordsState.savedTakes)
        }
    }

    fun onAddToKaraokeQueue(track: KaraokeTrack) {
        val current = _manualState.value.tracksState
        val updated = current.karaokeQueue + track
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(
                karaokeQueue = updated,
                uploadProcessingMessage = "✓ Added '${track.title}' to Karaoke Queue"
            )
        )
    }

    fun onRemoveFromKaraokeQueue(trackId: String) {
        val current = _manualState.value.tracksState
        val updated = current.karaokeQueue.filter { it.id != trackId }
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(karaokeQueue = updated)
        )
    }

    fun onPlayNextInQueue() {
        val current = _manualState.value.tracksState
        val next = current.karaokeQueue.firstOrNull() ?: return
        val remaining = current.karaokeQueue.drop(1)
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(karaokeQueue = remaining)
        )
        onSelectTrack(next)
        onTracksPlayToggle()
    }

    // --- STUDIO CONTROLS SYNCHRONIZATION IN TRACKS SECTION ---
    fun onTracksStudioRackToggle() {
        val current = _manualState.value.tracksState
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(isStudioRackExpanded = !current.isStudioRackExpanded)
        )
    }

    fun onTracksStudioTabChanged(tabName: String) {
        val current = _manualState.value.tracksState
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(activeStudioTabName = tabName, isStudioRackExpanded = true)
        )
    }

    fun onTracksMetronomeToggle() {
        val current = _manualState.value.tracksState
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(isMetronomeEnabled = !current.isMetronomeEnabled)
        )
    }

    fun onTracksLoopRegionSet(startSec: Float?, endSec: Float?) {
        val current = _manualState.value.tracksState
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(loopStartSec = startSec, loopEndSec = endSec)
        )
    }

    fun onDeleteUploadedTrack(trackId: String) {
        val current = _manualState.value.tracksState
        val target = current.availableTracks.firstOrNull { it.id == trackId }
        val remaining = current.availableTracks.filter { it.id != trackId }
        val newSelected = if (current.selectedTrack?.id == trackId) {
            remaining.firstOrNull()
        } else {
            current.selectedTrack
        }
        if (current.selectedTrack?.id == trackId && current.isPlaying) {
            audioController.stopAudioPlayback()
        }
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(
                availableTracks = remaining,
                selectedTrack = newSelected,
                isPlaying = if (current.selectedTrack?.id == trackId) false else current.isPlaying,
                currentPositionSec = if (current.selectedTrack?.id == trackId) 0f else current.currentPositionSec
            )
        )

        // Delete physical files and update persistent local manifest
        target?.filePath?.let { path ->
            AudioStorageManager.deleteFile(path)
            val ext = path.substringAfterLast('.', "")
            val accompPath = if (ext.isNotEmpty()) path.removeSuffix(".$ext") + "_accompaniment.wav" else "${path}_accompaniment.wav"
            AudioStorageManager.deleteFile(accompPath)
        }
        AppLocalStorage.saveTracks(remaining)
    }

    fun onDismissTracksMessage() {
        val current = _manualState.value.tracksState
        _manualState.value = _manualState.value.copy(
            tracksState = current.copy(uploadProcessingMessage = null)
        )
    }

    // ==========================================
    // 🎯 TRAINER ACTIONS (Pitch Monitor & Riyaaz)
    // ==========================================
    fun onTrainerToggle() {
        val current = _manualState.value.trainerState
        val nextRunning = !current.isTrainerRunning

        trainerJob?.cancel()
        audioController.stopAudioPlayback()

        if (!nextRunning) {
            _manualState.value = _manualState.value.copy(
                trainerState = current.copy(isTrainerRunning = false)
            )
            return
        }

        // Auto-engage live mic if permitted and not yet live
        if (!_manualState.value.isMicLive && _manualState.value.canEngageMic) {
            toggleMicLive()
        }

        // Play guide sound if enabled
        if (current.isAudioGuideEnabled && current.targetBlocks.isNotEmpty()) {
            val pcm = SargamAudioSynthesizer.synthesizeExercise(
                targetBlocks = current.targetBlocks,
                totalDurationSec = current.totalExerciseSec
            )
            audioController.playRecordedAudio(
                pcmData = pcm,
                onProgress = { /* handled by time tracker */ },
                onFinished = { /* handled by loop */ }
            )
        }

        _manualState.value = _manualState.value.copy(
            trainerState = current.copy(
                isTrainerRunning = true,
                currentTimeSec = 0.0f,
                timeInTargetSec = 0.0f,
                pitchTrail = emptyList(),
                liveScorePercent = 100
            )
        )

        trainerJob = viewModelScope.launch {
            var simTime = 0.0f
            val dt = 0.030f // ~33 updates/sec
            var totalVoicedFrames = 0
            var accurateVoicedFrames = 0
            val trailHistory = mutableListOf<PitchSamplePoint>()

            while (isActive) {
                delay(30)
                val curr = _manualState.value.trainerState
                if (!curr.isTrainerRunning) break

                simTime += dt

                // Check for routine completion
                if (simTime >= curr.totalExerciseSec) {
                    if (curr.isLooping) {
                        simTime = 0.0f
                        trailHistory.clear()
                        totalVoicedFrames = 0
                        accurateVoicedFrames = 0
                        if (curr.isAudioGuideEnabled) {
                            val pcm = SargamAudioSynthesizer.synthesizeExercise(
                                targetBlocks = curr.targetBlocks,
                                totalDurationSec = curr.totalExerciseSec
                            )
                            audioController.playRecordedAudio(pcm, {}, {})
                        }
                    } else {
                        // Finished
                        audioController.stopAudioPlayback()
                        _manualState.value = _manualState.value.copy(
                            trainerState = curr.copy(
                                isTrainerRunning = false,
                                currentTimeSec = curr.totalExerciseSec
                            )
                        )
                        break
                    }
                }

                // Find active target block at current time
                val activeBlock = curr.targetBlocks.find {
                    simTime >= it.startTimeSec && simTime < (it.startTimeSec + it.durationSec)
                } ?: curr.targetBlocks.minByOrNull { abs(it.startTimeSec - simTime) }
                  ?: curr.targetBlocks.firstOrNull()
                  ?: TargetNoteBlock("C4", 261.63f, 0f, 2f)

                // Read real pitch from audio controller
                val pitchHz = audioController.detectedPitchFlow.value
                val isVoiced = audioController.isPitchDetectedFlow.value && pitchHz >= 50.0f

                var centsOff = 0.0f
                val midi = if (isVoiced) 69.0f + 12.0f * log2(pitchHz / 440.0f) else 0.0f

                if (isVoiced && activeBlock.frequencyHz > 20f) {
                    totalVoicedFrames++
                    val rawCents = 1200.0f * log2(pitchHz / activeBlock.frequencyHz)
                    centsOff = ((rawCents + 600f) % 1200f + 1200f) % 1200f - 600f
                    if (abs(centsOff) <= activeBlock.targetCentTolerance) {
                        accurateVoicedFrames++
                    }
                }

                // Running accuracy score
                val currentScore = if (totalVoicedFrames > 0) {
                    ((accurateVoicedFrames * 100) / totalVoicedFrames).coerceIn(10, 100)
                } else {
                    100
                }

                // Add to pitch trail and prune old points outside 7.5-second window
                trailHistory.add(
                    PitchSamplePoint(
                        timeSec = simTime,
                        pitchHz = if (isVoiced) pitchHz else 0f,
                        midiNote = midi,
                        isVoiced = isVoiced,
                        centsOff = centsOff
                    )
                )
                while (trailHistory.isNotEmpty() && trailHistory.first().timeSec < simTime - 7.5f) {
                    trailHistory.removeAt(0)
                }

                val timeInCurrentTarget = (simTime - activeBlock.startTimeSec).coerceAtLeast(0.0f)

                _manualState.value = _manualState.value.copy(
                    trainerState = curr.copy(
                        currentTimeSec = simTime,
                        timeInTargetSec = timeInCurrentTarget,
                        currentNoteTarget = "${activeBlock.sargamName} (${activeBlock.noteName})",
                        currentTargetHz = activeBlock.frequencyHz,
                        pitchCentsOff = centsOff,
                        liveScorePercent = currentScore,
                        liveDetectedPitchHz = pitchHz,
                        isUserVoiced = isVoiced,
                        pitchTrail = trailHistory.toList()
                    )
                )
            }
        }
    }

    fun onSelectTrainerRoutine(index: Int) {
        val current = _manualState.value.trainerState
        val selectedRoutine = current.routines.getOrNull(index) ?: return
        val wasRunning = current.isTrainerRunning

        trainerJob?.cancel()
        audioController.stopAudioPlayback()

        _manualState.value = _manualState.value.copy(
            trainerState = current.copy(
                selectedRoutineIndex = index,
                targetBlocks = selectedRoutine.targetBlocks,
                totalExerciseSec = selectedRoutine.totalDurationSec,
                currentTimeSec = 0.0f,
                timeInTargetSec = 0.0f,
                pitchTrail = emptyList(),
                currentNoteTarget = selectedRoutine.targetBlocks.firstOrNull()?.let { "${it.sargamName} (${it.noteName})" } ?: "Sa",
                currentTargetHz = selectedRoutine.targetBlocks.firstOrNull()?.frequencyHz ?: current.rootSaHz,
                isTrainerRunning = false
            )
        )

        if (wasRunning) {
            onTrainerToggle()
        }
    }

    fun onToggleAudioGuide() {
        val current = _manualState.value.trainerState
        val newGuide = !current.isAudioGuideEnabled
        _manualState.value = _manualState.value.copy(
            trainerState = current.copy(isAudioGuideEnabled = newGuide)
        )
        if (current.isTrainerRunning) {
            if (!newGuide) {
                audioController.stopAudioPlayback()
            } else {
                val pcm = SargamAudioSynthesizer.synthesizeExercise(
                    targetBlocks = current.targetBlocks,
                    totalDurationSec = current.totalExerciseSec
                )
                audioController.playRecordedAudio(pcm, {}, {})
            }
        }
    }

    fun onToggleTrainerLoop() {
        val current = _manualState.value.trainerState
        _manualState.value = _manualState.value.copy(
            trainerState = current.copy(isLooping = !current.isLooping)
        )
    }

    fun onChangeRootSa(keyName: String) {
        val current = _manualState.value.trainerState
        val rootMidi = SargamExerciseCatalog.noteNameToMidi(keyName)
        val rootHz = SargamExerciseCatalog.midiToHz(rootMidi.toFloat())
        val newRoutines = SargamExerciseCatalog.createExercises(rootHz, keyName)
        val currentIdx = current.selectedRoutineIndex.coerceIn(0, newRoutines.size - 1)
        val activeRoutine = newRoutines[currentIdx]

        val wasRunning = current.isTrainerRunning
        if (wasRunning) {
            trainerJob?.cancel()
            audioController.stopAudioPlayback()
        }

        _manualState.value = _manualState.value.copy(
            trainerState = current.copy(
                rootSaKey = keyName,
                rootSaHz = rootHz,
                routines = newRoutines,
                targetBlocks = activeRoutine.targetBlocks,
                totalExerciseSec = activeRoutine.totalDurationSec,
                currentTimeSec = 0.0f,
                pitchTrail = emptyList(),
                currentNoteTarget = activeRoutine.targetBlocks.firstOrNull()?.let { "${it.sargamName} (${it.noteName})" } ?: "Sa",
                currentTargetHz = activeRoutine.targetBlocks.firstOrNull()?.frequencyHz ?: rootHz,
                isTrainerRunning = false
            )
        )

        playNoteTone(rootHz)
    }

    fun playNoteTone(frequencyHz: Float) {
        val pcm = SargamAudioSynthesizer.synthesizeTone(frequencyHz, durationSec = 0.85f)
        audioController.playRecordedAudio(pcm, {}, {})
    }

    fun onResetTrainer() {
        trainerJob?.cancel()
        audioController.stopAudioPlayback()
        val current = _manualState.value.trainerState
        _manualState.value = _manualState.value.copy(
            trainerState = current.copy(
                isTrainerRunning = false,
                currentTimeSec = 0.0f,
                timeInTargetSec = 0.0f,
                pitchTrail = emptyList(),
                liveScorePercent = 100
            )
        )
    }

    // Real dynamic vocal range analyzer listening to live mic input
    fun onStartVocalRangeTest() {
        if (!_manualState.value.isMicLive && _manualState.value.canEngageMic) {
            toggleMicLive()
        }

        viewModelScope.launch {
            val current = _manualState.value.trainerState
            _manualState.value = _manualState.value.copy(
                trainerState = current.copy(
                    isRangeTesting = true,
                    rangeTestStep = "SING_LOW",
                    rangeTestCountdownSec = 4
                )
            )

            val lowPitches = mutableListOf<Float>()
            for (sec in 4 downTo 1) {
                _manualState.value = _manualState.value.copy(
                    trainerState = _manualState.value.trainerState.copy(rangeTestCountdownSec = sec)
                )
                for (sub in 0 until 10) {
                    delay(100)
                    val hz = audioController.detectedPitchFlow.value
                    if (hz in 50.0f..1000.0f && audioController.isPitchDetectedFlow.value) {
                        lowPitches.add(hz)
                    }
                }
            }

            val validLows = lowPitches.sorted()
            val minHz = if (validLows.isNotEmpty()) {
                validLows[validLows.size / 6] // 16th percentile to discard subharmonics
            } else 130.81f // Default C3 fallback if silence

            val minMidi = (69.0f + 12.0f * log2(minHz / 440.0f)).roundToInt().coerceIn(28, 80)
            val minNoteName = SargamExerciseCatalog.midiToNoteName(minMidi)

            _manualState.value = _manualState.value.copy(
                trainerState = _manualState.value.trainerState.copy(
                    lowestNoteDetected = minNoteName,
                    lowestHzDetected = minHz,
                    rangeTestStep = "SING_HIGH",
                    rangeTestCountdownSec = 4
                )
            )

            val highPitches = mutableListOf<Float>()
            for (sec in 4 downTo 1) {
                _manualState.value = _manualState.value.copy(
                    trainerState = _manualState.value.trainerState.copy(rangeTestCountdownSec = sec)
                )
                for (sub in 0 until 10) {
                    delay(100)
                    val hz = audioController.detectedPitchFlow.value
                    if (hz in 70.0f..1200.0f && audioController.isPitchDetectedFlow.value) {
                        highPitches.add(hz)
                    }
                }
            }

            val validHighs = highPitches.sorted()
            val maxHz = if (validHighs.isNotEmpty()) {
                validHighs[(validHighs.size * 5) / 6] // 83rd percentile
            } else 440.0f // Default A4 fallback if silence

            val maxMidi = (69.0f + 12.0f * log2(maxHz / 440.0f)).roundToInt().coerceIn(minMidi + 4, 96)
            val maxNoteName = SargamExerciseCatalog.midiToNoteName(maxMidi)

            // Voice type classification based on actual vocal boundary span
            val vocalType = when {
                minMidi <= 45 && maxMidi <= 65 -> VocalType.BASS
                minMidi <= 48 && maxMidi <= 69 -> VocalType.BARITONE
                minMidi <= 53 && maxMidi <= 74 -> VocalType.TENOR
                minMidi <= 58 && maxMidi <= 79 -> VocalType.ALTO
                minMidi >= 57 || maxMidi >= 76 -> VocalType.SOPRANO
                else -> VocalType.TENOR
            }

            _manualState.value = _manualState.value.copy(
                trainerState = _manualState.value.trainerState.copy(
                    highestNoteDetected = maxNoteName,
                    highestHzDetected = maxHz,
                    userVocalType = vocalType,
                    isRangeTesting = false,
                    rangeTestStep = "DONE",
                    rangeTestCountdownSec = 0
                )
            )
        }
    }

    fun onFinishVocalRangeTest(vocalType: VocalType, low: String, high: String) {
        val current = _manualState.value.trainerState
        _manualState.value = _manualState.value.copy(
            trainerState = current.copy(
                isRangeTesting = false,
                userVocalType = vocalType,
                lowestNoteDetected = low,
                highestNoteDetected = high
            )
        )
    }

    // ==========================================
    // ⏺️ RECORDS ACTIONS (Multi-Track & Take Editor)
    // ==========================================
    fun onRecordToggle() {
        val current = _manualState.value.recordsState
        if (!current.isRecording) {
            onRecordStart()
        } else {
            onRecordStop()
        }
    }

    fun onRecordStart() {
        val current = _manualState.value.recordsState
        if (current.isRecording) return

        if (!_manualState.value.hasMicPermission) {
            _manualState.value = _manualState.value.copy(alertBanner = AlertBanner.MicPermissionRequired)
            return
        }

        // Start hardware recording session with active settings & modulations
        audioController.startRecording(
            recordDry = current.recordDryTrack,
            recordWet = current.recordWetTrack
        )

        // If mic session isn't live yet, start it
        if (!_manualState.value.isMicLive) {
            audioController.startLiveSession()
        }

        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(
                isRecording = true,
                isRecordingPaused = false,
                recordingDurationSec = 0,
                isSaveDialogVisible = false,
                pendingRecordingData = null
            )
        )
        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            var elapsedTenths = 0
            while (isActive) {
                delay(100)
                val curr = _manualState.value.recordsState
                if (!curr.isRecording) break
                if (!curr.isRecordingPaused) {
                    elapsedTenths++
                    _manualState.value = _manualState.value.copy(
                        recordsState = curr.copy(recordingDurationSec = elapsedTenths / 10)
                    )
                }
            }
        }
    }

    fun onRecordPauseToggle() {
        val current = _manualState.value.recordsState
        if (!current.isRecording) return

        val nextPaused = !current.isRecordingPaused
        if (nextPaused) {
            audioController.pauseRecording()
        } else {
            audioController.resumeRecording()
        }
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(isRecordingPaused = nextPaused)
        )
    }

    fun onRecordStop() {
        val current = _manualState.value.recordsState
        if (!current.isRecording) return

        recordingTimerJob?.cancel()
        val recResult = audioController.stopRecording()

        val dur = recResult?.durationSec?.takeIf { it > 0 }
            ?: if (current.recordingDurationSec > 0) current.recordingDurationSec else 1

        val at = _manualState.value.autoTuneState
        val fx = _manualState.value.voiceEffectsState
        val fxSuffix = if (fx.effect != VoiceEffectType.NONE) " • ${fx.effect.displayName}" else ""
        val suggestedName = "Live Take ${current.savedTakes.size + 1} (${at.key} ${at.scale.displayName}$fxSuffix)"

        val finalRecResult = recResult ?: RecordingData(
            durationSec = dur,
            samplePoints = listOf(0.2f, 0.45f, 0.75f, 0.85f, 0.65f, 0.9f, 0.7f, 0.5f, 0.8f, 0.6f, 0.35f, 0.15f)
        )

        // Check if auto-save to settings storage location is enabled
        val autoSave = _manualState.value.settingsState.autoSaveWavToStorage
        if (autoSave) {
            val folder = _manualState.value.settingsState.storageLocation.ifEmpty { AudioStorageManager.getDefaultStorageDirectory() }
            val formatToUse = _manualState.value.settingsState.recordingFormat.uppercase()
            val pcm = finalRecResult.wetAudioPcm ?: WavExporter.generateDemoMelodyPcm(finalRecResult.durationSec)
            val audioBytes = AudioFormatEncoder.encodePcm(pcm, formatToUse, sampleRate = 48000, channels = 1)
            val ext = AudioFormatEncoder.getFileExtension(formatToUse)
            val safeTitle = suggestedName.replace(Regex("[^a-zA-Z0-9_\\-\\s]"), "").trim().replace(' ', '_')
            val takeNum = current.savedTakes.size + 1
            val fileName = "${safeTitle}_Take${takeNum}.${ext}"
            val savedPath = AudioStorageManager.saveAudioFile(folder, fileName, audioBytes)

            val newTake = RecordedTake(
                id = "take_${takeNum}_${safeTitle}",
                title = suggestedName,
                dateLabel = "Today, Just now",
                durationSec = finalRecResult.durationSec.coerceAtLeast(1),
                hasDry = current.recordDryTrack,
                hasWet = current.recordWetTrack,
                samplePoints = finalRecResult.samplePoints,
                wetAudioPcm = pcm,
                dryAudioPcm = finalRecResult.dryAudioPcm,
                savedFilePath = savedPath ?: "$folder/$fileName"
            )

            val updatedTakes = listOf(newTake) + current.savedTakes
            _manualState.value = _manualState.value.copy(
                recordsState = current.copy(
                    isRecording = false,
                    isRecordingPaused = false,
                    pendingRecordingData = null,
                    isSaveDialogVisible = false,
                    lastExportedFilePath = savedPath ?: "$folder/$fileName",
                    savedTakes = updatedTakes
                )
            )
            AppLocalStorage.saveRecordedTakes(updatedTakes)
            return
        }

        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(
                isRecording = false,
                isRecordingPaused = false,
                pendingRecordingData = finalRecResult,
                suggestedRecordingName = suggestedName,
                isSaveDialogVisible = true
            )
        )
    }

    /**
     * Saves the pending recorded take to memory and writes the encoded audio file (in user-selected format)
     * directly to disk at the configured storage location.
     */
    fun onSaveRecording(name: String, targetFolder: String? = null, format: String? = null) {
        val current = _manualState.value.recordsState
        val pending = current.pendingRecordingData ?: return
        val finalTitle = name.trim().ifEmpty { current.suggestedRecordingName.ifEmpty { "Live Take ${current.savedTakes.size + 1}" } }

        val formatToUse = (format ?: _manualState.value.settingsState.recordingFormat).uppercase()
        val pcm = pending.wetAudioPcm ?: WavExporter.generateDemoMelodyPcm(pending.durationSec)
        val audioBytes = AudioFormatEncoder.encodePcm(pcm, formatToUse, sampleRate = 48000, channels = 1)
        val ext = AudioFormatEncoder.getFileExtension(formatToUse)

        val folder = targetFolder?.trim()?.ifEmpty { null }
            ?: _manualState.value.settingsState.storageLocation.ifEmpty { AudioStorageManager.getDefaultStorageDirectory() }

        val safeTitle = finalTitle.replace(Regex("[^a-zA-Z0-9_\\-\\s]"), "").trim().replace(' ', '_')
        val takeNum = current.savedTakes.size + 1
        val fileName = "${safeTitle}_Take${takeNum}.${ext}"
        val savedPath = AudioStorageManager.saveAudioFile(folder, fileName, audioBytes)

        val samples = pending.samplePoints.ifEmpty {
            listOf(0.2f, 0.45f, 0.75f, 0.85f, 0.65f, 0.9f, 0.7f, 0.5f, 0.8f, 0.6f, 0.35f, 0.15f)
        }

        val newTake = RecordedTake(
            id = "take_${takeNum}_${safeTitle}",
            title = finalTitle,
            dateLabel = "Today, Just now",
            durationSec = pending.durationSec.coerceAtLeast(1),
            hasDry = current.recordDryTrack,
            hasWet = current.recordWetTrack,
            samplePoints = samples,
            wetAudioPcm = pcm,
            dryAudioPcm = pending.dryAudioPcm,
            savedFilePath = savedPath ?: "$folder/$fileName"
        )

        val updatedTakes = listOf(newTake) + current.savedTakes
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(
                isSaveDialogVisible = false,
                pendingRecordingData = null,
                lastExportedFilePath = savedPath ?: "$folder/$fileName",
                savedTakes = updatedTakes
            )
        )
        AppLocalStorage.saveRecordedTakes(updatedTakes)
    }

    fun onDiscardRecording() {
        val current = _manualState.value.recordsState
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(
                isSaveDialogVisible = false,
                pendingRecordingData = null
            )
        )
    }

    fun onOverdubToggle() {
        val current = _manualState.value.recordsState
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(isOverdubMode = !current.isOverdubMode)
        )
    }

    fun onRecordTakePlay(takeId: String) {
        val current = _manualState.value.recordsState
        val targetTake = current.savedTakes.firstOrNull { it.id == takeId } ?: return

        // If this take was paused, resume it!
        if (targetTake.isPlaying && targetTake.isPaused) {
            audioController.resumeAudioPlayback()
            val updatedTakes = current.savedTakes.map { take ->
                if (take.id == takeId) take.copy(isPaused = false) else take
            }
            _manualState.value = _manualState.value.copy(
                recordsState = current.copy(savedTakes = updatedTakes)
            )
            return
        }

        // If it was already actively playing, do nothing
        if (targetTake.isPlaying && !targetTake.isPaused) {
            return
        }

        // Otherwise, start playing fresh off the Main thread
        audioController.stopAudioPlayback()
        takePlaybackJob?.cancel()

        _manualState.update { st ->
            val updatedTakes = st.recordsState.savedTakes.map { take ->
                if (take.id == takeId) take.copy(isPlaying = true, isPaused = false, playbackProgress = 0f)
                else take.copy(isPlaying = false, isPaused = false, playbackProgress = 0f)
            }
            st.copy(recordsState = st.recordsState.copy(savedTakes = updatedTakes))
        }

        takePlaybackJob = viewModelScope.launch(Dispatchers.Default) {
            var pcm = targetTake.wetAudioPcm
            val takeFilePath = targetTake.savedFilePath
            if (pcm == null && takeFilePath != null) {
                val fileBytes = AudioStorageManager.readAudioFile(takeFilePath)
                if (fileBytes != null) {
                    val decoded = AudioFileDecoder.decodeAudioBytes(fileBytes, takeFilePath, 48000)
                    pcm = decoded?.pcm
                }
                if (pcm != null) {
                    _manualState.update { st ->
                        val updatedWithCache = st.recordsState.savedTakes.map {
                            if (it.id == takeId) it.copy(wetAudioPcm = pcm) else it
                        }
                        st.copy(recordsState = st.recordsState.copy(savedTakes = updatedWithCache))
                    }
                }
            }
            if (!isActive) return@launch
            val finalPcm = pcm ?: WavExporter.generateDemoMelodyPcm(targetTake.durationSec)

            audioController.playRecordedAudio(
                pcmData = finalPcm,
                onProgress = { progress ->
                    _manualState.update { st ->
                        val curr = st.recordsState
                        val active = curr.savedTakes.firstOrNull { it.id == takeId }
                        if (active != null && active.isPlaying) {
                            val updated = curr.savedTakes.map {
                                if (it.id == takeId) it.copy(playbackProgress = progress.coerceIn(0f, 1f)) else it
                            }
                            st.copy(recordsState = curr.copy(savedTakes = updated))
                        } else st
                    }
                },
                onFinished = {
                    _manualState.update { st ->
                        val curr = st.recordsState
                        val reset = curr.savedTakes.map {
                            if (it.id == takeId) it.copy(isPlaying = false, isPaused = false, playbackProgress = 0f) else it
                        }
                        st.copy(recordsState = curr.copy(savedTakes = reset))
                    }
                }
            )
        }
    }

    fun onRecordTakePause(takeId: String) {
        val current = _manualState.value.recordsState
        val targetTake = current.savedTakes.firstOrNull { it.id == takeId } ?: return
        if (targetTake.isPlaying && !targetTake.isPaused) {
            audioController.pauseAudioPlayback()
            val updated = current.savedTakes.map {
                if (it.id == takeId) it.copy(isPaused = true) else it
            }
            _manualState.value = _manualState.value.copy(
                recordsState = current.copy(savedTakes = updated)
            )
        }
    }

    fun onRecordTakeStop(takeId: String) {
        val current = _manualState.value.recordsState
        val targetTake = current.savedTakes.firstOrNull { it.id == takeId } ?: return
        if (targetTake.isPlaying) {
            audioController.stopAudioPlayback()
            takePlaybackJob?.cancel()
            val updated = current.savedTakes.map {
                if (it.id == takeId) it.copy(isPlaying = false, isPaused = false, playbackProgress = 0f) else it
            }
            _manualState.value = _manualState.value.copy(
                recordsState = current.copy(savedTakes = updated)
            )
        }
    }

    fun onRecordTakeDelete(takeId: String) {
        val current = _manualState.value.recordsState
        val target = current.savedTakes.firstOrNull { it.id == takeId }
        if (target?.isPlaying == true) {
            audioController.stopAudioPlayback()
            takePlaybackJob?.cancel()
        }
        val remaining = current.savedTakes.filter { it.id != takeId }
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(savedTakes = remaining)
        )
        target?.savedFilePath?.let { path ->
            AudioStorageManager.deleteFile(path)
        }
        AppLocalStorage.saveRecordedTakes(remaining)
    }

    fun exportTakeWavBytes(takeId: String): ByteArray? {
        val take = _manualState.value.recordsState.savedTakes.firstOrNull { it.id == takeId } ?: return null
        val pcm = take.wetAudioPcm ?: WavExporter.generateDemoMelodyPcm(take.durationSec)
        return WavExporter.createWavFileBytes(pcm)
    }

    /**
     * Exports a take directly to the filesystem at targetFolder (or default storage location)
     * in the specified format (or settings configured format).
     * Returns the full saved file path.
     */
    fun exportTakeToStorage(takeId: String, targetFolder: String? = null, format: String? = null): String? {
        val take = _manualState.value.recordsState.savedTakes.firstOrNull { it.id == takeId } ?: return null
        val formatToUse = (format ?: _manualState.value.settingsState.recordingFormat).uppercase()
        val pcm = take.wetAudioPcm ?: WavExporter.generateDemoMelodyPcm(take.durationSec)
        val audioBytes = AudioFormatEncoder.encodePcm(pcm, formatToUse, sampleRate = 48000, channels = 1)
        val ext = AudioFormatEncoder.getFileExtension(formatToUse)
        val folder = targetFolder?.trim()?.ifEmpty { null }
            ?: _manualState.value.settingsState.storageLocation.ifEmpty { AudioStorageManager.getDefaultStorageDirectory() }
        val safeTitle = take.title.replace(Regex("[^a-zA-Z0-9_\\-\\s]"), "").trim().replace(' ', '_')
        val fileName = "${safeTitle}.${ext}"
        val savedPath = AudioStorageManager.saveAudioFile(folder, fileName, audioBytes)
        if (savedPath != null) {
            val updatedTakes = _manualState.value.recordsState.savedTakes.map {
                if (it.id == takeId) it.copy(savedFilePath = savedPath) else it
            }
            _manualState.value = _manualState.value.copy(
                recordsState = _manualState.value.recordsState.copy(
                    savedTakes = updatedTakes,
                    lastExportedFilePath = savedPath
                )
            )
        }
        return savedPath
    }

    fun onPostProductionDryWetChanged(mix: Float) {
        val current = _manualState.value.recordsState
        val clamped = mix.coerceIn(0.0f, 1.0f)
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(postProductionDryWetMix = clamped)
        )
    }

    fun onPostProductionReverbChanged(mix: Float) {
        val current = _manualState.value.recordsState
        val clamped = mix.coerceIn(0.0f, 1.0f)
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(postProductionReverbMix = clamped)
        )
        audioController.updateReverb(
            _manualState.value.reverbState.decayTimeSec,
            clamped,
            _manualState.value.reverbState.isEnabled
        )
    }

    fun onPostProductionAutotuneChanged(amount: Float) {
        val current = _manualState.value.recordsState
        val clamped = amount.coerceIn(0.0f, 1.0f)
        _manualState.value = _manualState.value.copy(
            recordsState = current.copy(postProductionAutotuneAmount = clamped)
        )
        val at = _manualState.value.autoTuneState
        audioController.updateAutoTune(at.isEnabled, at.key, at.scale, clamped, at.speed)
    }

    // ==========================================
    // ⚙️ SETTINGS ACTIONS (Pro Audio Config)
    // ==========================================
    fun onSettingsLatencyChanged(index: Int) {
        val label = when (index) {
            0 -> "Ultra-Low (64 smp / 1.3ms)"
            2 -> "Safe (256 smp / 5.3ms)"
            else -> "Balanced (128 smp / 2.6ms)"
        }
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(latencyMode = label, latencyModeIndex = index)
        )
        AppLocalStorage.saveSettings(_manualState.value.settingsState)
    }

    fun onSettingsSampleRateChanged(rateHz: Int) {
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(sampleRateHz = rateHz)
        )
        AppLocalStorage.saveSettings(_manualState.value.settingsState)
    }

    fun onSettingsBackgroundAudioToggle() {
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(backgroundAudioEnabled = !current.backgroundAudioEnabled)
        )
    }

    fun onSettingsForceWiredModeToggle() {
        val current = _manualState.value.settingsState
        val next = !current.forceWiredMode
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(forceWiredMode = next)
        )
        audioController.setForceWiredMode(next)
    }

    fun onSettingsMeterFpsToggle() {
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(meterFps60 = !current.meterFps60)
        )
    }

    fun onSettingsThemeToggle(themeMode: String) {
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(themeMode = themeMode)
        )
        AppLocalStorage.saveSettings(_manualState.value.settingsState)
    }

    fun onSettingsStorageLocationChanged(newPath: String) {
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(storageLocation = newPath.trim())
        )
        AppLocalStorage.saveSettings(_manualState.value.settingsState)
    }

    fun onSettingsRecordingFormatChanged(format: String) {
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(recordingFormat = format.uppercase())
        )
        AppLocalStorage.saveSettings(_manualState.value.settingsState)
    }

    fun onSettingsAutoSaveToggle(enabled: Boolean) {
        val current = _manualState.value.settingsState
        _manualState.value = _manualState.value.copy(
            settingsState = current.copy(autoSaveWavToStorage = enabled)
        )
        AppLocalStorage.saveSettings(_manualState.value.settingsState)
    }

    fun onApplyPreset(presetName: String) {
        when (presetName) {
            "Lead Pop Star" -> {
                onAutoTuneKeyChanged(MusicalKey.C)
                onAutoTuneScaleChanged(MusicalScale.MAJOR)
                onAutoTuneAmountChanged(0.85f)
                onAutoTuneSpeedChanged(0.90f)
                onReverbToggle(true)
                onReverbDecayChanged(2.2f)
                onReverbMixChanged(0.30f)
            }
            "Acoustic Warmth" -> {
                onAutoTuneKeyChanged(MusicalKey.G)
                onAutoTuneScaleChanged(MusicalScale.MAJOR)
                onAutoTuneAmountChanged(0.50f)
                onAutoTuneSpeedChanged(0.40f)
                onReverbToggle(true)
                onReverbDecayChanged(1.5f)
                onReverbMixChanged(0.20f)
                onEqBassChanged(3.0f)
            }
            "Club T-Pain", "Club T-Pain AutoTune" -> {
                onAutoTuneKeyChanged(MusicalKey.D)
                onAutoTuneScaleChanged(MusicalScale.NATURAL_MINOR)
                onAutoTuneAmountChanged(1.0f)
                onAutoTuneSpeedChanged(1.0f)
                onDelayToggle(true)
                onDelayTimeChanged(280f)
                onDelayFeedbackChanged(0.40f)
                onDelayMixChanged(0.35f)
            }
        }
    }

    fun onSavePresetToCloud(customName: String? = null) {
        val name = customName ?: "Preset ${_manualState.value.settingsState.savedPresetNames.size + 1}"
        val current = _manualState.value.settingsState
        if (!current.savedPresetNames.contains(name)) {
            _manualState.value = _manualState.value.copy(
                settingsState = current.copy(
                    savedPresetNames = current.savedPresetNames + name
                )
            )
        }
    }

    fun onHardwareAecToggle(active: Boolean) {
        _manualState.value = _manualState.value.copy(
            isHardwareAecActive = active
        )
    }

    fun dismissAlert() {
        _manualState.value = _manualState.value.copy(alertBanner = null)
        audioController.dismissAlert()
    }

    override fun onCleared() {
        super.onCleared()
        tracksPlaybackJob?.cancel()
        recordingTimerJob?.cancel()
        takePlaybackJob?.cancel()
        trainerJob?.cancel()
        searchJob?.cancel()
        pitchTempoRestartJob?.cancel()
        lyricsFetchJob?.cancel()
        audioController.release()
    }
}
