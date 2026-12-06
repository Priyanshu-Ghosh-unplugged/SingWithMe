package com.example.singwithme.audio

import com.example.singwithme.dsp.AudioDspPipeline
import com.example.singwithme.dsp.HarmonyMode
import com.example.singwithme.dsp.VoiceEffectType
import com.example.singwithme.model.AlertBanner
import com.example.singwithme.model.AudioDeviceInfoModel
import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Kotlin/WasmJS implementation of AudioEngineController.
 */
class WasmJsAudioEngineController : AudioEngineController {
    private val _isLiveFlow = MutableStateFlow(false)
    override val isLiveFlow: StateFlow<Boolean> = _isLiveFlow.asStateFlow()

    private val _rmsFlow = MutableStateFlow(0.0f)
    override val rmsFlow: StateFlow<Float> = _rmsFlow.asStateFlow()

    private val _isClippingFlow = MutableStateFlow(false)
    override val isClippingFlow: StateFlow<Boolean> = _isClippingFlow.asStateFlow()

    private val _peakDbFlow = MutableStateFlow(-100.0f)
    override val peakDbFlow: StateFlow<Float> = _peakDbFlow.asStateFlow()

    private val _isNoiseGateActiveFlow = MutableStateFlow(false)
    override val isNoiseGateActiveFlow: StateFlow<Boolean> = _isNoiseGateActiveFlow.asStateFlow()

    private val _isLimiterEngagedFlow = MutableStateFlow(false)
    override val isLimiterEngagedFlow: StateFlow<Boolean> = _isLimiterEngagedFlow.asStateFlow()

    private val _bluetoothDeviceFlow = MutableStateFlow<AudioDeviceInfoModel?>(null)
    override val bluetoothDeviceFlow: StateFlow<AudioDeviceInfoModel?> = _bluetoothDeviceFlow.asStateFlow()

    private val _isHardLockedFlow = MutableStateFlow(false)
    override val isHardLockedFlow: StateFlow<Boolean> = _isHardLockedFlow.asStateFlow()

    private val _alertFlow = MutableStateFlow<AlertBanner?>(null)
    override val alertFlow: StateFlow<AlertBanner?> = _alertFlow.asStateFlow()

    private val _hardwareAecSupportedFlow = MutableStateFlow(true)
    override val hardwareAecSupportedFlow: StateFlow<Boolean> = _hardwareAecSupportedFlow.asStateFlow()

    // AutoTune flows
    private val _detectedPitchFlow = MutableStateFlow(0.0f)
    override val detectedPitchFlow: StateFlow<Float> = _detectedPitchFlow.asStateFlow()

    private val _detectedNoteFlow = MutableStateFlow("--")
    override val detectedNoteFlow: StateFlow<String> = _detectedNoteFlow.asStateFlow()

    private val _targetNoteFlow = MutableStateFlow("--")
    override val targetNoteFlow: StateFlow<String> = _targetNoteFlow.asStateFlow()

    private val _isPitchDetectedFlow = MutableStateFlow(false)
    override val isPitchDetectedFlow: StateFlow<Boolean> = _isPitchDetectedFlow.asStateFlow()

    // Live Compressor Gain Reduction flow
    private val _gainReductionDbFlow = MutableStateFlow(0.0f)
    override val gainReductionDbFlow: StateFlow<Float> = _gainReductionDbFlow.asStateFlow()

    // Audio I/O Routing flows
    private val _availableInputDevicesFlow = MutableStateFlow<List<AudioDeviceInfoModel>>(emptyList())
    override val availableInputDevicesFlow: StateFlow<List<AudioDeviceInfoModel>> = _availableInputDevicesFlow.asStateFlow()

    private val _availableOutputDevicesFlow = MutableStateFlow<List<AudioDeviceInfoModel>>(emptyList())
    override val availableOutputDevicesFlow: StateFlow<List<AudioDeviceInfoModel>> = _availableOutputDevicesFlow.asStateFlow()

    private val _selectedInputDeviceFlow = MutableStateFlow<AudioDeviceInfoModel?>(null)
    override val selectedInputDeviceFlow: StateFlow<AudioDeviceInfoModel?> = _selectedInputDeviceFlow.asStateFlow()

    private val _selectedOutputDeviceFlow = MutableStateFlow<AudioDeviceInfoModel?>(null)
    override val selectedOutputDeviceFlow: StateFlow<AudioDeviceInfoModel?> = _selectedOutputDeviceFlow.asStateFlow()

    private val _isRecordingFlow = MutableStateFlow(false)
    override val isRecordingFlow: StateFlow<Boolean> = _isRecordingFlow.asStateFlow()

    private val _isPlayingAudioFlow = MutableStateFlow(false)
    override val isPlayingAudioFlow: StateFlow<Boolean> = _isPlayingAudioFlow.asStateFlow()

    private val dspPipeline = AudioDspPipeline(48000.0f)
    private var dspJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    init {
        initDefaultDevices()
    }

    private fun initDefaultDevices() {
        val inputs = listOf(
            AudioDeviceInfoModel(
                id = "web_mic_builtin",
                name = "SM-E556B Built-in Mic",
                isBluetooth = false,
                typeName = "Built-in Mic",
                isWiredJack = true,
                isInput = true
            ),
            AudioDeviceInfoModel(
                id = "web_mic_headset",
                name = "h2w Studio Headset",
                isBluetooth = false,
                typeName = "Headset Mic",
                isWiredJack = true,
                isInput = true
            ),
            AudioDeviceInfoModel(
                id = "web_mic_usb",
                name = "USB Audio Interface",
                isBluetooth = false,
                typeName = "USB Audio",
                isWiredJack = true,
                isInput = true
            )
        )

        val outputs = listOf(
            AudioDeviceInfoModel(
                id = "web_out_jack",
                name = "Low Latency Jack",
                isBluetooth = false,
                typeName = "Wired Monitor",
                isWiredJack = true,
                isInput = false
            ),
            AudioDeviceInfoModel(
                id = "web_out_bt",
                name = "Galaxy Buds Pro (BT)",
                isBluetooth = true,
                typeName = "Bluetooth A2DP",
                isWiredJack = false,
                isInput = false
            ),
            AudioDeviceInfoModel(
                id = "web_out_usb",
                name = "Studio Monitor DAC",
                isBluetooth = false,
                typeName = "USB Audio Out",
                isWiredJack = true,
                isInput = false
            )
        )

        _availableInputDevicesFlow.value = inputs
        _availableOutputDevicesFlow.value = outputs
        _selectedInputDeviceFlow.value = inputs.first()
        _selectedOutputDeviceFlow.value = outputs.first()
        _bluetoothDeviceFlow.value = outputs.first()
        _isHardLockedFlow.value = false
    }

    override fun selectInputDevice(deviceId: String?) {
        val dev = _availableInputDevicesFlow.value.find { it.id == deviceId }
        if (dev != null) {
            _selectedInputDeviceFlow.value = dev
        }
    }

    override fun selectOutputDevice(deviceId: String?) {
        val dev = _availableOutputDevicesFlow.value.find { it.id == deviceId }
        if (dev != null) {
            _selectedOutputDeviceFlow.value = dev
            _bluetoothDeviceFlow.value = dev
        }
    }

    override fun refreshAudioDevices() {
        initDefaultDevices()
    }

    override fun startLiveSession(): Boolean {
        if (_isLiveFlow.value) return true
        _isLiveFlow.value = true

        dspJob?.cancel()
        dspJob = scope.launch {
            val bufferSize = 256
            val inShorts = ShortArray(bufferSize)
            val outShorts = ShortArray(bufferSize)

            while (isActive) {
                // Background ambient noise floor for responsive meters
                for (i in 0 until bufferSize) {
                    inShorts[i] = ((kotlin.random.Random.nextDouble() - 0.5) * 80.0).toInt().toShort()
                }

                dspPipeline.processPcm(inShorts, outShorts, 0, bufferSize)

                _rmsFlow.value = dspPipeline.currentRms
                _peakDbFlow.value = dspPipeline.currentPeakDb
                _isClippingFlow.value = dspPipeline.isClipping
                _isNoiseGateActiveFlow.value = dspPipeline.noiseGate.isGateActive
                _isLimiterEngagedFlow.value = dspPipeline.softLimiter.isLimiterEngaged
                _gainReductionDbFlow.value = dspPipeline.currentGainReductionDb

                _detectedPitchFlow.value = dspPipeline.autoTuneEngine.detectedPitchHz
                _detectedNoteFlow.value = dspPipeline.autoTuneEngine.detectedNoteName
                _targetNoteFlow.value = dspPipeline.autoTuneEngine.targetNoteName
                _isPitchDetectedFlow.value = dspPipeline.autoTuneEngine.isPitchDetected

                delay(25)
            }
        }
        return true
    }

    override fun stopLiveSession() {
        dspJob?.cancel()
        dspJob = null
        _isLiveFlow.value = false
        _rmsFlow.value = 0.0f
        _peakDbFlow.value = -100.0f
        _isClippingFlow.value = false
        _isNoiseGateActiveFlow.value = false
        _isLimiterEngagedFlow.value = false
        _gainReductionDbFlow.value = 0.0f
        _detectedPitchFlow.value = 0.0f
        _detectedNoteFlow.value = "--"
        _targetNoteFlow.value = "--"
        _isPitchDetectedFlow.value = false
        dspPipeline.reset()
    }

    override fun setInputGainDb(db: Float) {
        dspPipeline.setInputGainDb(db)
    }

    override fun updateAutoTune(
        enabled: Boolean,
        key: MusicalKey,
        scale: MusicalScale,
        amount: Float,
        speed: Float
    ) {
        dspPipeline.updateAutoTune(enabled, key, scale, amount, speed)
    }

    override fun updateEq(bassDb: Float, midDb: Float, trebleDb: Float) {
        dspPipeline.updateEq(bassDb, midDb, trebleDb)
    }

    override fun updateFullEq(gainsDb: FloatArray, enabled: Boolean) {
        dspPipeline.updateFullEq(gainsDb, enabled)
    }

    override fun updateCompressor(
        enabled: Boolean,
        thresholdDb: Float,
        ratio: Float,
        attackMs: Float,
        releaseMs: Float,
        makeupGainDb: Float
    ) {
        dspPipeline.updateCompressor(enabled, thresholdDb, ratio, attackMs, releaseMs, makeupGainDb)
    }

    override fun updateHarmonizer(
        enabled: Boolean,
        doublerMix: Float,
        harmonyMix: Float,
        mode: HarmonyMode
    ) {
        dspPipeline.updateHarmonizer(enabled, doublerMix, harmonyMix, mode)
    }

    override fun updateVoiceEffects(
        effect: VoiceEffectType,
        intensity: Float,
        parameter: Float
    ) {
        dspPipeline.updateVoiceEffects(effect, intensity, parameter)
    }

    override fun updateReverb(decaySec: Float, wetRatio: Float, enabled: Boolean) {
        dspPipeline.updateReverb(decaySec, wetRatio, enabled)
    }

    override fun updateDelay(timeMs: Float, feedback: Float, wetRatio: Float, enabled: Boolean) {
        dspPipeline.updateDelay(timeMs, feedback, wetRatio, enabled)
    }

    override fun updateNoiseGate(thresholdDb: Float) {
        dspPipeline.updateNoiseGate(thresholdDb)
    }

    override fun dismissAlert() {
        _alertFlow.value = null
    }

    override fun setForceWiredMode(enabled: Boolean) {}

    override fun startRecording(recordDry: Boolean, recordWet: Boolean): Boolean {
        _isRecordingFlow.value = true
        return true
    }

    override fun pauseRecording() {}
    override fun resumeRecording() {}

    override fun stopRecording(): com.example.singwithme.model.RecordingData? {
        _isRecordingFlow.value = false
        return com.example.singwithme.model.RecordingData(
            durationSec = 5,
            samplePoints = listOf(0.2f, 0.45f, 0.75f, 0.85f, 0.65f, 0.9f, 0.7f, 0.5f, 0.8f, 0.6f, 0.35f, 0.15f)
        )
    }

    override fun playRecordedAudio(pcmData: ShortArray, onProgress: (Float) -> Unit, onFinished: () -> Unit) {
        _isPlayingAudioFlow.value = true
        onProgress(1f)
        _isPlayingAudioFlow.value = false
        onFinished()
    }

    override fun pauseAudioPlayback() {}
    override fun resumeAudioPlayback() {}

    override fun stopAudioPlayback() {
        _isPlayingAudioFlow.value = false
    }

    override fun release() {
        stopLiveSession()
    }
}

actual fun createPlatformAudioController(): AudioEngineController {
    return WasmJsAudioEngineController()
}
