package com.example.singwithme.audio

import com.example.singwithme.dsp.HarmonyMode
import com.example.singwithme.dsp.VoiceEffectType
import com.example.singwithme.model.AlertBanner
import com.example.singwithme.model.AudioDeviceInfoModel
import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import kotlinx.coroutines.flow.StateFlow

/**
 * Common interface for platform-specific audio controllers.
 */
interface AudioEngineController {
    val isLiveFlow: StateFlow<Boolean>
    val rmsFlow: StateFlow<Float>
    val isClippingFlow: StateFlow<Boolean>
    val peakDbFlow: StateFlow<Float>
    val isNoiseGateActiveFlow: StateFlow<Boolean>
    val isLimiterEngagedFlow: StateFlow<Boolean>
    val bluetoothDeviceFlow: StateFlow<AudioDeviceInfoModel?>
    val isHardLockedFlow: StateFlow<Boolean>
    val alertFlow: StateFlow<AlertBanner?>
    val hardwareAecSupportedFlow: StateFlow<Boolean>

    // Live AutoTune state flows
    val detectedPitchFlow: StateFlow<Float>
    val detectedNoteFlow: StateFlow<String>
    val targetNoteFlow: StateFlow<String>
    val isPitchDetectedFlow: StateFlow<Boolean>

    // Live Compressor Gain Reduction flow (dB, <= 0.0)
    val gainReductionDbFlow: StateFlow<Float>

    // Audio I/O Routing flows
    val availableInputDevicesFlow: StateFlow<List<AudioDeviceInfoModel>>
    val availableOutputDevicesFlow: StateFlow<List<AudioDeviceInfoModel>>
    val selectedInputDeviceFlow: StateFlow<AudioDeviceInfoModel?>
    val selectedOutputDeviceFlow: StateFlow<AudioDeviceInfoModel?>

    // Recording & Playback flows
    val isRecordingFlow: StateFlow<Boolean>
    val isPlayingAudioFlow: StateFlow<Boolean>

    fun startLiveSession(): Boolean
    fun stopLiveSession()
    fun setInputGainDb(db: Float)
    fun selectInputDevice(deviceId: String?)
    fun selectOutputDevice(deviceId: String?)
    fun setForceWiredMode(enabled: Boolean)
    fun updateAutoTune(enabled: Boolean, key: MusicalKey, scale: MusicalScale, amount: Float, speed: Float)
    fun updateEq(bassDb: Float, midDb: Float, trebleDb: Float)
    fun updateFullEq(gainsDb: FloatArray, enabled: Boolean)
    fun updateCompressor(enabled: Boolean, thresholdDb: Float, ratio: Float, attackMs: Float, releaseMs: Float, makeupGainDb: Float)
    fun updateHarmonizer(enabled: Boolean, doublerMix: Float, harmonyMix: Float, mode: HarmonyMode)
    fun updateVoiceEffects(effect: VoiceEffectType, intensity: Float, parameter: Float)
    fun updateReverb(decaySec: Float, wetRatio: Float, enabled: Boolean)
    fun updateDelay(timeMs: Float, feedback: Float, wetRatio: Float, enabled: Boolean)
    fun updateNoiseGate(thresholdDb: Float)
    fun refreshAudioDevices()
    fun dismissAlert()
    fun release()

    // Real-Time Recording & Playback
    fun startRecording(recordDry: Boolean = true, recordWet: Boolean = true): Boolean
    fun pauseRecording()
    fun resumeRecording()
    fun stopRecording(): com.example.singwithme.model.RecordingData?
    fun playRecordedAudio(pcmData: ShortArray, onProgress: (Float) -> Unit, onFinished: () -> Unit)
    fun playStemMix(
        stems: com.example.singwithme.model.TrackStems,
        startSample: Int,
        controlsProvider: () -> Pair<Map<com.example.singwithme.model.StemType, com.example.singwithme.model.StemControlState>, Float>,
        onProgress: (sampleIndex: Int, totalSamples: Int) -> Unit,
        onFinished: () -> Unit
    ) {
        val (controls, master) = controlsProvider()
        val mixed = com.example.singwithme.dsp.DemucsStemSeparator.mixStems(stems, controls, master)
        val total = mixed.size
        val slice = if (startSample in 1 until total) mixed.copyOfRange(startSample, total) else mixed
        playRecordedAudio(
            pcmData = slice,
            onProgress = { frac ->
                val sampleIdx = startSample + (frac * slice.size).toInt()
                onProgress(sampleIdx.coerceIn(0, total), total)
            },
            onFinished = onFinished
        )
    }
    fun pauseAudioPlayback()
    fun resumeAudioPlayback()
    fun stopAudioPlayback()
}

/**
 * Expect declaration for platform audio engine factory.
 */
expect fun createPlatformAudioController(): AudioEngineController
