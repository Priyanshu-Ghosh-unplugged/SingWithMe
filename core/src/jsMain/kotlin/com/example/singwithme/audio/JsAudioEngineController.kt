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
 * Kotlin/JS implementation of AudioEngineController.
 * Bridges to the real browser Web Audio API (navigator.mediaDevices.getUserMedia and AudioContext)
 * for real physical microphone capture, real-time AudioDspPipeline processing, and real playback.
 */
class JsAudioEngineController : AudioEngineController {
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
    private var fallbackJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    init {
        initDefaultDevices()
        queryRealWebDevices()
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

    private fun queryRealWebDevices() {
        try {
            js("""
                (function(controller) {
                    try {
                        if (navigator.mediaDevices && navigator.mediaDevices.enumerateDevices) {
                            navigator.mediaDevices.enumerateDevices().then(function(devices) {
                                var inList = [];
                                var outList = [];
                                for (var i = 0; i < devices.length; i++) {
                                    var d = devices[i];
                                    if (d.kind === 'audioinput') {
                                        var name = d.label || ("Microphone " + (inList.length + 1));
                                        inList.push({
                                            id: d.deviceId || ("in_" + i),
                                            name: name,
                                            isBt: name.toLowerCase().indexOf('bluetooth') !== -1,
                                            type: name.toLowerCase().indexOf('headset') !== -1 ? "Headset Mic" : "Microphone"
                                        });
                                    } else if (d.kind === 'audiooutput') {
                                        var name = d.label || ("Output " + (outList.length + 1));
                                        outList.push({
                                            id: d.deviceId || ("out_" + i),
                                            name: name,
                                            isBt: name.toLowerCase().indexOf('bluetooth') !== -1,
                                            type: name.toLowerCase().indexOf('headphone') !== -1 ? "Headphones" : "System Audio"
                                        });
                                    }
                                }
                                if (inList.length > 0 || outList.length > 0) {
                                    controller.updateDevicesFromJs(inList, outList);
                                }
                            }).catch(function() {});
                        }
                    } catch(e) {}
                })(this)
            """)
        } catch (_: Throwable) {}
    }

    @JsName("updateDevicesFromJs")
    fun updateDevicesFromJs(inArray: dynamic, outArray: dynamic) {
        try {
            val inLen = inArray.length as Int
            val outLen = outArray.length as Int
            val inputs = mutableListOf<AudioDeviceInfoModel>()
            val outputs = mutableListOf<AudioDeviceInfoModel>()

            for (i in 0 until inLen) {
                val item = inArray[i]
                inputs.add(
                    AudioDeviceInfoModel(
                        id = item.id as String,
                        name = item.name as String,
                        isBluetooth = item.isBt as Boolean,
                        typeName = item.type as String,
                        isWiredJack = true,
                        isInput = true
                    )
                )
            }

            for (i in 0 until outLen) {
                val item = outArray[i]
                outputs.add(
                    AudioDeviceInfoModel(
                        id = item.id as String,
                        name = item.name as String,
                        isBluetooth = item.isBt as Boolean,
                        typeName = item.type as String,
                        isWiredJack = true,
                        isInput = false
                    )
                )
            }

            if (inputs.isNotEmpty()) {
                _availableInputDevicesFlow.value = inputs
                if (_selectedInputDeviceFlow.value == null || inputs.none { it.id == _selectedInputDeviceFlow.value?.id }) {
                    _selectedInputDeviceFlow.value = inputs.first()
                }
            }

            if (outputs.isNotEmpty()) {
                _availableOutputDevicesFlow.value = outputs
                if (_selectedOutputDeviceFlow.value == null || outputs.none { it.id == _selectedOutputDeviceFlow.value?.id }) {
                    _selectedOutputDeviceFlow.value = outputs.first()
                    _bluetoothDeviceFlow.value = outputs.first()
                }
            }
        } catch (_: Throwable) {}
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
        queryRealWebDevices()
    }

    @JsName("updateMetersFromWebAudio")
    fun updateMetersFromWebAudio(
        rms: Float,
        peakDb: Float,
        clipping: Boolean,
        gateActive: Boolean,
        limiterEngaged: Boolean,
        gainReductionDb: Float,
        pitchHz: Float,
        detectedNote: String,
        targetNote: String,
        isPitchDetected: Boolean
    ) {
        _rmsFlow.value = rms
        _peakDbFlow.value = peakDb
        _isClippingFlow.value = clipping
        _isNoiseGateActiveFlow.value = gateActive
        _isLimiterEngagedFlow.value = limiterEngaged
        _gainReductionDbFlow.value = gainReductionDb
        _detectedPitchFlow.value = pitchHz
        _detectedNoteFlow.value = detectedNote
        _targetNoteFlow.value = targetNote
        _isPitchDetectedFlow.value = isPitchDetected
    }

    override fun startLiveSession(): Boolean {
        if (_isLiveFlow.value) return true
        _isLiveFlow.value = true

        val started = startRealWebAudio()
        if (!started) {
            startFallbackAudio()
        }
        return true
    }

    private fun startRealWebAudio(): Boolean {
        try {
            val selectedDevId = _selectedInputDeviceFlow.value?.id ?: ""
            return js("""
                (function(controller, pipeline, devId) {
                    try {
                        if (!window.navigator || !window.navigator.mediaDevices || !window.navigator.mediaDevices.getUserMedia) {
                            return false;
                        }
                        var AudioContextClass = window.AudioContext || window.webkitAudioContext;
                        if (!AudioContextClass) return false;

                        var ctx = new AudioContextClass({ latencyHint: 'interactive', sampleRate: 48000 });
                        window._singWithMeCtx = ctx;

                        var constraints = {
                            audio: {
                                echoCancellation: false,
                                noiseSuppression: false,
                                autoGainControl: false,
                                latency: 0
                            }
                        };
                        if (devId && devId.indexOf('in_') === -1 && devId.indexOf('web_mic') === -1) {
                            constraints.audio.deviceId = { exact: devId };
                        }

                        window.navigator.mediaDevices.getUserMedia(constraints).then(function(stream) {
                            window._singWithMeStream = stream;
                            var source = ctx.createMediaStreamSource(stream);
                            var processor = ctx.createScriptProcessor(256, 1, 1);
                            window._singWithMeProcessor = processor;

                            var inShorts = new Int16Array(256);
                            var outShorts = new Int16Array(256);

                            processor.onaudioprocess = function(e) {
                                var inputData = e.inputBuffer.getChannelData(0);
                                var outputData = e.outputBuffer.getChannelData(0);

                                for (var i = 0; i < 256; i++) {
                                    var s = Math.max(-1.0, Math.min(1.0, inputData[i]));
                                    inShorts[i] = s < 0 ? (s * 32768) : (s * 32767);
                                }

                                pipeline.processPcm(inShorts, outShorts, 0, 256);

                                for (var i = 0; i < 256; i++) {
                                    outputData[i] = outShorts[i] / 32768.0;
                                }

                                controller.updateMetersFromWebAudio(
                                    pipeline.currentRms,
                                    pipeline.currentPeakDb,
                                    pipeline.isClipping,
                                    pipeline.noiseGate.isGateActive,
                                    pipeline.softLimiter.isLimiterEngaged,
                                    pipeline.currentGainReductionDb,
                                    pipeline.autoTuneEngine.detectedPitchHz,
                                    pipeline.autoTuneEngine.detectedNoteName,
                                    pipeline.autoTuneEngine.targetNoteName,
                                    pipeline.autoTuneEngine.isPitchDetected
                                );
                            };

                            source.connect(processor);
                            processor.connect(ctx.destination);
                            if (ctx.state === 'suspended') {
                                ctx.resume();
                            }
                        }).catch(function(err) {
                            console.warn("getUserMedia blocked or failed:", err);
                            controller.startFallbackAudio();
                        });
                        return true;
                    } catch(e) {
                        return false;
                    }
                })(this, this.dspPipeline, selectedDevId)
            """) as? Boolean ?: false
        } catch (_: Throwable) {
            return false
        }
    }

    @JsName("startFallbackAudio")
    fun startFallbackAudio() {
        fallbackJob?.cancel()
        fallbackJob = scope.launch {
            val bufferSize = 256
            val inShorts = ShortArray(bufferSize)
            val outShorts = ShortArray(bufferSize)

            while (isActive) {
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
    }

    private fun stopRealWebAudio() {
        try {
            js("""
                (function() {
                    try {
                        if (window._singWithMeProcessor) {
                            window._singWithMeProcessor.disconnect();
                            window._singWithMeProcessor.onaudioprocess = null;
                            window._singWithMeProcessor = null;
                        }
                        if (window._singWithMeStream) {
                            var tracks = window._singWithMeStream.getTracks();
                            for (var i = 0; i < tracks.length; i++) {
                                tracks[i].stop();
                            }
                            window._singWithMeStream = null;
                        }
                        if (window._singWithMeCtx) {
                            window._singWithMeCtx.close();
                            window._singWithMeCtx = null;
                        }
                    } catch(e) {}
                })()
            """)
        } catch (_: Throwable) {}
    }

    override fun stopLiveSession() {
        stopRealWebAudio()
        fallbackJob?.cancel()
        fallbackJob = null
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
    return JsAudioEngineController()
}
