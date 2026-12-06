@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.singwithme.audio

import com.example.singwithme.dsp.AudioDspPipeline
import com.example.singwithme.dsp.HarmonyMode
import com.example.singwithme.dsp.VoiceEffectType
import com.example.singwithme.model.AlertBanner
import com.example.singwithme.model.AudioDeviceInfoModel
import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionAllowBluetooth
import platform.AVFAudio.AVAudioSessionCategoryOptionAllowBluetoothA2DP
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionModeVoiceChat
import platform.AVFAudio.AVAudioSessionPortBluetoothA2DP
import platform.AVFAudio.AVAudioSessionPortBluetoothHFP
import platform.AVFAudio.AVAudioSessionPortBluetoothLE
import platform.AVFAudio.AVAudioSessionPortDescription
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteDescription
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSSelectorFromString
import platform.Foundation.valueForKey

/**
 * iOS Implementation of AudioEngineController using AVFAudio.
 * Configures AVAudioSession with PlayAndRecord, VoiceChat mode (hardware AEC),
 * and observes route change notifications for Bluetooth disconnect auto-kill.
 */
class IosAudioEngineController : AudioEngineController {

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

    private val _isHardLockedFlow = MutableStateFlow(true)
    override val isHardLockedFlow: StateFlow<Boolean> = _isHardLockedFlow.asStateFlow()

    private val _alertFlow = MutableStateFlow<AlertBanner?>(null)
    override val alertFlow: StateFlow<AlertBanner?> = _alertFlow.asStateFlow()

    private val _hardwareAecSupportedFlow = MutableStateFlow(true) // Apple VoiceChat mode always provides hardware AEC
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

    init {
        configureAudioSession()
        pollCurrentAudioRoute()
        observeRouteChanges()
    }

    private fun configureAudioSession() {
        try {
            val session = AVAudioSession.sharedInstance()
            val options = AVAudioSessionCategoryOptionAllowBluetooth or AVAudioSessionCategoryOptionAllowBluetoothA2DP
            session.setCategory(AVAudioSessionCategoryPlayAndRecord, withOptions = options, error = null)
            session.setMode(AVAudioSessionModeVoiceChat, error = null)
        } catch (_: Exception) {}
    }

    override fun selectInputDevice(deviceId: String?) {}
    override fun selectOutputDevice(deviceId: String?) {}

    override fun refreshAudioDevices() {
        pollCurrentAudioRoute()
    }

    private fun pollCurrentAudioRoute() {
        try {
            val session = AVAudioSession.sharedInstance()
            val route = session.valueForKey("currentRoute") as? AVAudioSessionRouteDescription
            val outputs = route?.outputs ?: emptyList<Any?>()

            var btFound: AudioDeviceInfoModel? = null
            for (out in outputs) {
                val port = out as? AVAudioSessionPortDescription ?: continue
                val portType = port.portType ?: continue

                if (portType == AVAudioSessionPortBluetoothA2DP ||
                    portType == AVAudioSessionPortBluetoothHFP ||
                    portType == AVAudioSessionPortBluetoothLE
                ) {
                    val portName = port.portName ?: "Bluetooth Device"
                    btFound = AudioDeviceInfoModel(
                        id = port.UID ?: "bt_port",
                        name = portName,
                        isBluetooth = true,
                        typeName = "Apple Bluetooth ($portType)"
                    )
                    break
                }
            }

            _bluetoothDeviceFlow.value = btFound
            _selectedOutputDeviceFlow.value = btFound
            _isHardLockedFlow.value = (btFound == null)

            if (btFound == null && _isLiveFlow.value) {
                stopLiveSession()
                _alertFlow.value = AlertBanner.SpeakerLost
            }
        } catch (_: Exception) {}
    }

    private fun observeRouteChanges() {
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVAudioSessionRouteChangeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            pollCurrentAudioRoute()
        }
    }

    override fun startLiveSession(): Boolean {
        pollCurrentAudioRoute()
        if (_isHardLockedFlow.value) {
            return false
        }

        try {
            val session = AVAudioSession.sharedInstance()
            val setActiveSelector = NSSelectorFromString("setActive:error:")
            if (session.respondsToSelector(setActiveSelector)) {
                session.valueForKey("setActive")
            }
            _isLiveFlow.value = true
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    override fun stopLiveSession() {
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
    return IosAudioEngineController()
}
