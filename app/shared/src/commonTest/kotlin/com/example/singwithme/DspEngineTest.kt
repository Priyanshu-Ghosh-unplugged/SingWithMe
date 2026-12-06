import com.example.singwithme.dsp.AudioDspPipeline
import com.example.singwithme.dsp.AutoTuneEngine
import com.example.singwithme.dsp.BiquadFilter
import com.example.singwithme.dsp.CompressorEngine
import com.example.singwithme.dsp.DelayEngine
import com.example.singwithme.dsp.EqualizerEngine
import com.example.singwithme.dsp.HarmonizerEngine
import com.example.singwithme.dsp.HarmonyMode
import com.example.singwithme.dsp.NoiseGate
import com.example.singwithme.dsp.ReverbEngine
import com.example.singwithme.dsp.SoftLimiter
import com.example.singwithme.dsp.VoiceEffectsEngine
import com.example.singwithme.dsp.VoiceEffectType
import com.example.singwithme.model.AudioDeviceInfoModel
import com.example.singwithme.model.EqState
import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import com.example.singwithme.model.SingSessionState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DspEngineTest {

    @Test
    fun testBiquadFilterLowShelfBoost() {
        val filter = BiquadFilter(48000.0f)
        filter.configure(
            BiquadFilter.FilterType.LOW_SHELF,
            centerFreqHz = 250.0f,
            gainDb = 6.0f,
            q = 0.707f
        )

        // Process a low frequency sine-like signal
        val buffer = FloatArray(100) { 0.5f }
        filter.processBuffer(buffer)

        // Output should have boosted low-frequency DC/offset
        assertTrue(buffer[50] > 0.5f, "Low shelf boost should increase low frequency amplitude")
    }

    @Test
    fun testNoiseGateAttenuatesBelowThreshold() {
        val gate = NoiseGate(48000.0f)
        gate.setThresholdDb(-40.0f) // ~0.01 linear

        // Buffer with tiny whisper / room background noise: 0.001 (-60dBFS)
        val quietBuffer = FloatArray(8000) { 0.001f }
        gate.process(quietBuffer)

        // Gate should engage and attenuate quiet signal toward zero
        assertTrue(abs(quietBuffer[7999]) < 0.0005f, "Quiet noise should be attenuated by gate")
        assertTrue(gate.isGateActive, "Gate status should report active")

        // Now feed loud singing: 0.5 (-6dBFS)
        val loudBuffer = FloatArray(8000) { 0.5f }
        gate.process(loudBuffer)

        assertTrue(abs(loudBuffer[7999]) > 0.45f, "Loud singing should pass through gate")
        assertFalse(gate.isGateActive, "Gate status should report open")
    }

    @Test
    fun testSoftLimiterPreventsClipping() {
        val limiter = SoftLimiter()
        val extremeBuffer = floatArrayOf(0.1f, 0.5f, 0.9f, 1.5f, 3.0f, -5.0f, 10.0f)
        limiter.process(extremeBuffer)

        for (sample in extremeBuffer) {
            assertTrue(abs(sample) <= 1.0f, "Sample must never exceed 1.0 peak: was $sample")
        }
        assertTrue(limiter.isLimiterEngaged, "Limiter must report engaged on extreme signals")
    }

    @Test
    fun testDelayEngineProducesEcho() {
        val delay = DelayEngine(48000.0f)
        delay.updateParameters(timeMs = 10.0f, feedbackRatio = 0.5f, wetRatio = 0.5f, enabled = true)

        // Send a single unit impulse
        val buffer = FloatArray(1000)
        buffer[0] = 1.0f

        delay.process(buffer)

        // 10ms at 48kHz = 480 samples
        val delayIndex = 480
        assertTrue(buffer[delayIndex] > 0.1f, "Delay should produce echo tap at ~480 samples")
    }

    @Test
    fun testReverbEngineAddsTail() {
        val reverb = ReverbEngine(48000.0f)
        reverb.updateParameters(decayTimeSec = 2.0f, wetRatio = 0.5f, enabled = true)

        val buffer = FloatArray(2000)
        buffer[0] = 1.0f // Impulse

        reverb.process(buffer)

        // Reverberant tail should be present after 500 samples
        var tailEnergy = 0.0f
        for (i in 500 until 1500) {
            tailEnergy += abs(buffer[i])
        }
        assertTrue(tailEnergy > 0.01f, "Reverb must generate non-zero reverberant tail")
    }

    @Test
    fun testAutoTuneScaleQuantization() {
        val autoTune = AutoTuneEngine(48000.0f)

        // In C Major: allowed notes are C, D, E, F, G, A, B (classes 0, 2, 4, 5, 7, 9, 11)
        autoTune.updateParameters(
            enabled = true,
            key = MusicalKey.C,
            scale = MusicalScale.MAJOR,
            amount = 1.0f,
            speed = 0.0f
        )

        // 60 = C4 (in scale)
        assertEquals(60, autoTune.findClosestScaleNote(60.0f))

        // 61 = C#4 (not in C Major, should snap to 60 (C) or 62 (D))
        val snapped = autoTune.findClosestScaleNote(61.0f)
        assertTrue(snapped == 60 || snapped == 62, "C#4 must snap to C4 or D4 in C Major")

        // 69 = A4 (in scale)
        assertEquals(69, autoTune.findClosestScaleNote(69.0f))

        // In Chromatic: 61 is allowed and stays 61
        autoTune.updateParameters(
            enabled = true,
            key = MusicalKey.C,
            scale = MusicalScale.CHROMATIC,
            amount = 1.0f,
            speed = 0.0f
        )
        assertEquals(61, autoTune.findClosestScaleNote(61.0f))
    }

    @Test
    fun testAutoTunePitchDetectionAndShifting() {
        val autoTune = AutoTuneEngine(48000.0f)
        autoTune.updateParameters(
            enabled = true,
            key = MusicalKey.A,
            scale = MusicalScale.CHROMATIC,
            amount = 0.9f,
            speed = 0.1f
        )

        // Generate a 440 Hz sine wave (A4 note) at 48kHz
        val sampleRate = 48000.0f
        val freq = 440.0f
        val buffer = FloatArray(2048) { i ->
            (0.6f * sin(2.0 * PI * freq * i / sampleRate)).toFloat()
        }

        autoTune.process(buffer)

        assertTrue(autoTune.isPitchDetected, "Pitch detection should detect pure 440Hz vocal tone")
        assertTrue(abs(autoTune.detectedPitchHz - 440.0f) < 8.0f, "Detected pitch should be close to 440Hz: was ${autoTune.detectedPitchHz}")
        assertEquals("A4", autoTune.detectedNoteName, "Detected note should be A4")

        // Verify output buffer integrity (no NaN or Inf)
        for (sample in buffer) {
            assertFalse(sample.isNaN(), "AutoTune output must never be NaN")
            assertFalse(sample.isInfinite(), "AutoTune output must never be Infinite")
            assertTrue(abs(sample) <= 1.0f, "AutoTune output must not exceed +/- 1.0 peak")
        }
    }

    @Test
    fun testAudioDspPipelineEndToEndPcm() {
        val pipeline = AudioDspPipeline(48000.0f)
        pipeline.setInputGainDb(3.0f)
        pipeline.updateEq(bassDb = 2.0f, midDb = 3.0f, trebleDb = -1.0f)
        pipeline.updateAutoTune(
            enabled = true,
            key = MusicalKey.C,
            scale = MusicalScale.MAJOR,
            amount = 0.85f,
            speed = 0.15f
        )

        val inputShorts = ShortArray(512) { (10000 * kotlin.math.sin(it * 0.1)).toInt().toShort() }
        val outputShorts = ShortArray(512)

        pipeline.processPcm(inputShorts, outputShorts, 0, 512)

        assertTrue(pipeline.currentRms > 0.0f, "RMS must be positive")
        assertTrue(pipeline.currentPeakDb > -50.0f, "Peak dB must reflect input signal")
        assertFalse(pipeline.isClipping, "Normal amplitude signal should not clip")

        // Test extreme clipping trigger
        val extremeShorts = ShortArray(256) { 32700.toShort() }
        pipeline.setInputGainDb(12.0f)
        pipeline.processPcm(extremeShorts, outputShorts, 0, 256)
        assertTrue(pipeline.isClipping, "Extreme amplified signal must trigger clipping indicator")
    }

    @Test
    fun testBluetoothGatingHardLockState() {
        val stateWithoutBt = SingSessionState(
            isBluetoothConnected = false,
            isAudioJackConnected = false,
            hasMicPermission = true
        )
        assertFalse(stateWithoutBt.canEngageMic, "Mic toggle must be strictly locked if no external output device is connected")

        val stateWithoutPerm = SingSessionState(
            isBluetoothConnected = true,
            hasMicPermission = false
        )
        assertFalse(stateWithoutPerm.canEngageMic, "Mic toggle must be locked without mic permission")

        val stateReadyBt = SingSessionState(
            isBluetoothConnected = true,
            isAudioJackConnected = false,
            hasMicPermission = true,
            isCallActive = false
        )
        assertTrue(stateReadyBt.canEngageMic, "Mic toggle must be enabled when Bluetooth & permissions are present")

        val stateReadyJack = SingSessionState(
            isBluetoothConnected = false,
            isAudioJackConnected = true,
            hasMicPermission = true,
            isCallActive = false
        )
        assertTrue(stateReadyJack.canEngageMic, "Mic toggle must be enabled when Audio Jack & permissions are present")
        assertTrue(stateReadyJack.isOutputDeviceConnected, "Audio Jack must count as an external output device")
    }

    @Test
    fun testInputAndOutputDeviceSelection() {
        val builtInMic = AudioDeviceInfoModel("mic_1", "Built-in Microphone", isBluetooth = false, typeName = "Mic", isInput = true)
        val headsetMic = AudioDeviceInfoModel("mic_2", "3.5mm Headset Mic", isBluetooth = false, typeName = "Headset", isWiredJack = true, isInput = true)
        val audioJackOut = AudioDeviceInfoModel("out_1", "3.5mm Audio Jack", isBluetooth = false, typeName = "Wired", isWiredJack = true, isInput = false)
        val btHeadsetOut = AudioDeviceInfoModel("out_2", "Bluetooth Headphones", isBluetooth = true, typeName = "A2DP", isInput = false)

        val state = SingSessionState(
            availableInputDevices = listOf(builtInMic, headsetMic),
            availableOutputDevices = listOf(audioJackOut, btHeadsetOut),
            selectedInputDevice = headsetMic,
            selectedOutputDevice = audioJackOut,
            isAudioJackConnected = true,
            hasMicPermission = true
        )

        assertEquals(2, state.availableInputDevices.size)
        assertEquals(2, state.availableOutputDevices.size)
        assertEquals("mic_2", state.selectedInputDevice?.id)
        assertEquals("out_1", state.selectedOutputDevice?.id)
        assertTrue(state.canEngageMic)
    }

    @Test
    fun testCompressorDynamicGainReduction() {
        val comp = CompressorEngine(48000.0f)
        // Set -20dB threshold (~0.1 linear), 4:1 ratio, fast attack, 0 makeup
        comp.updateParameters(
            enabled = true,
            threshold = -20.0f,
            compRatio = 4.0f,
            attackTimeMs = 2.0f,
            releaseTimeMs = 50.0f,
            makeupDb = 0.0f
        )

        // Feed quiet signal below threshold (0.05 linear = -26dBFS)
        val quiet = FloatArray(1000) { 0.05f }
        comp.process(quiet)
        assertTrue(comp.liveGainReductionDb > -0.5f, "Quiet signal should not trigger significant gain reduction: was ${comp.liveGainReductionDb}")

        // Feed loud signal well above threshold (0.8 linear = -1.94dBFS)
        val loud = FloatArray(4000) { 0.8f }
        comp.process(loud)
        assertTrue(comp.liveGainReductionDb < -5.0f, "Loud signal must trigger gain reduction (< -5dB): was ${comp.liveGainReductionDb}")
        assertTrue(loud[3999] < 0.8f, "Output amplitude must be compressed below input: was ${loud[3999]}")

        // Makeup gain test: adding 6dB should boost attenuated signal
        val compWithMakeup = CompressorEngine(48000.0f)
        compWithMakeup.updateParameters(
            enabled = true,
            threshold = -20.0f,
            compRatio = 4.0f,
            attackTimeMs = 2.0f,
            releaseTimeMs = 50.0f,
            makeupDb = 6.0f
        )
        val testBuffer = FloatArray(4000) { 0.8f }
        compWithMakeup.process(testBuffer)
        assertTrue(testBuffer[3999] > loud[3999], "Makeup gain should boost compressed output")
    }

    @Test
    fun testTwelveBandEqualizerBoostCut() {
        val eq = EqualizerEngine(48000.0f)
        // Boost band 6 (1.25 kHz) by +9dB
        val gains = FloatArray(EqualizerEngine.NUM_BANDS) { 0.0f }
        gains[6] = 9.0f
        eq.updateAllGains(gains, enabled = true)

        // Generate 1250 Hz sine wave
        val sampleRate = 48000.0f
        val freq = 1250.0f
        val buffer = FloatArray(2048) { i ->
            (0.2f * sin(2.0 * PI * freq * i / sampleRate)).toFloat()
        }
        val origPeak = buffer.maxOf { abs(it) }

        eq.process(buffer)
        val boostedPeak = buffer.takeLast(1024).maxOf { abs(it) }

        assertTrue(boostedPeak > origPeak * 1.5f, "1.25kHz band boost should amplify 1.25kHz sine: orig=$origPeak, boosted=$boostedPeak")

        // Flat EQ should leave audio practically unchanged
        val flatEq = EqualizerEngine(48000.0f)
        flatEq.updateAllGains(FloatArray(EqualizerEngine.NUM_BANDS) { 0.0f }, enabled = true)
        val flatBuffer = FloatArray(100) { 0.3f }
        flatEq.process(flatBuffer)
        assertEquals(0.3f, flatBuffer[50], 0.001f, "Flat EQ must pass signal unchanged")
    }

    @Test
    fun testHarmonizerDoublerAndVoiceGeneration() {
        val harmonizer = HarmonizerEngine(48000.0f)
        harmonizer.updateParameters(
            enabled = true,
            doubler = 0.5f,
            harmony = 0.5f,
            mode = HarmonyMode.HIGH_THIRD
        )

        // Feed sine wave
        val buffer = FloatArray(2048) { i ->
            (0.3f * sin(2.0 * PI * 440.0 * i / 48000.0)).toFloat()
        }

        harmonizer.process(buffer)

        var nonZeroCount = 0
        for (sample in buffer) {
            if (abs(sample) > 0.01f) nonZeroCount++
            assertFalse(sample.isNaN(), "Harmonizer output must never be NaN")
        }
        assertTrue(nonZeroCount > 1000, "Harmonizer output should contain active synthesized voice signal")
    }

    @Test
    fun testVoiceEffectsFormantAndMegaphone() {
        val fx = VoiceEffectsEngine(48000.0f)

        // 1. Formant Shift
        fx.updateParameters(VoiceEffectType.FORMANT, 0.8f, 0.2f)
        val formantBuffer = FloatArray(1024) { 0.4f }
        fx.process(formantBuffer)
        assertFalse(formantBuffer[512].isNaN())

        // 2. Megaphone
        fx.updateParameters(VoiceEffectType.MEGAPHONE, 0.9f, 0.7f)
        val megaphoneBuffer = FloatArray(1024) { (0.5 * sin(it * 0.1)).toFloat() }
        fx.process(megaphoneBuffer)
        for (s in megaphoneBuffer) {
            assertTrue(abs(s) <= 1.0f, "Megaphone distortion must soft-clip and remain in [-1, 1]")
        }

        // 3. Distortion Overdrive
        fx.updateParameters(VoiceEffectType.DISTORTION, 1.0f, 0.9f)
        val distBuffer = FloatArray(1024) { 0.8f }
        fx.process(distBuffer)
        for (s in distBuffer) {
            assertTrue(abs(s) <= 0.85f, "Distortion soft-clip must remain bounded")
        }
    }

    @Test
    fun testPipelineWithAllAdvancedEffectsEnabled() {
        val pipeline = AudioDspPipeline(48000.0f)
        pipeline.setInputGainDb(0.0f)
        pipeline.updateFullEq(FloatArray(12) { 1.0f }, enabled = true)
        pipeline.updateCompressor(enabled = true, thresholdDb = -15.0f, ratio = 4.0f, attackMs = 5.0f, releaseMs = 50.0f, makeupGainDb = 2.0f)
        pipeline.updateHarmonizer(enabled = true, doublerMix = 0.4f, harmonyMix = 0.4f, mode = HarmonyMode.HIGH_FIFTH)
        pipeline.updateVoiceEffects(effect = VoiceEffectType.MEGAPHONE, intensity = 0.7f, parameter = 0.5f)

        val inputShorts = ShortArray(512) { (15000 * sin(it * 0.15)).toInt().toShort() }
        val outputShorts = ShortArray(512)

        pipeline.processPcm(inputShorts, outputShorts, 0, 512)

        assertTrue(pipeline.currentRms > 0.0f, "Pipeline RMS must be positive with full effects active")
        assertFalse(pipeline.isClipping, "Pipeline should keep output bounded without unhandled clipping")
    }

    @Test
    fun testWavEncodingAndHeaderValidity() {
        val testPcm = ShortArray(48000) { (10000 * sin(it * 0.05)).toInt().toShort() }
        val wavBytes = com.example.singwithme.audio.WavExporter.createWavFileBytes(testPcm, 48000, 1)

        assertEquals(44 + 48000 * 2, wavBytes.size, "WAV byte size must equal 44 bytes header + sample bytes")
        // Check RIFF header
        assertEquals('R'.code.toByte(), wavBytes[0])
        assertEquals('I'.code.toByte(), wavBytes[1])
        assertEquals('F'.code.toByte(), wavBytes[2])
        assertEquals('F'.code.toByte(), wavBytes[3])
        // Check WAVE fmt
        assertEquals('W'.code.toByte(), wavBytes[8])
        assertEquals('A'.code.toByte(), wavBytes[9])
        assertEquals('V'.code.toByte(), wavBytes[10])
        assertEquals('E'.code.toByte(), wavBytes[11])
        // Check data marker
        assertEquals('d'.code.toByte(), wavBytes[36])
        assertEquals('a'.code.toByte(), wavBytes[37])
        assertEquals('t'.code.toByte(), wavBytes[38])
        assertEquals('a'.code.toByte(), wavBytes[39])
    }

    @Test
    fun testDemoMelodyPcmGeneration() {
        val pcm = com.example.singwithme.audio.WavExporter.generateDemoMelodyPcm(durationSec = 2, sampleRate = 48000)
        assertEquals(96000, pcm.size, "Generated demo PCM size must match duration * sampleRate")

        var nonZeroCount = 0
        for (sample in pcm) {
            if (sample != 0.toShort()) nonZeroCount++
        }
        assertTrue(nonZeroCount > 90000, "Demo melody must contain synthesized harmonic vocal content")
    }

    @Test
    fun testRecordingDataAndTakeStateEquality() {
        val recData1 = com.example.singwithme.model.RecordingData(
            durationSec = 10,
            samplePoints = listOf(0.2f, 0.5f, 0.8f),
            wetAudioPcm = shortArrayOf(100, 200, 300)
        )
        val recData2 = com.example.singwithme.model.RecordingData(
            durationSec = 10,
            samplePoints = listOf(0.2f, 0.5f, 0.8f),
            wetAudioPcm = shortArrayOf(100, 200, 300)
        )
        assertEquals(recData1, recData2, "RecordingData must compare content equality correctly")

        val take1 = com.example.singwithme.model.RecordedTake(
            id = "take_test",
            title = "Take Test",
            dateLabel = "Today",
            durationSec = 10,
            samplePoints = listOf(0.3f, 0.6f),
            wetAudioPcm = shortArrayOf(50, 100)
        )
        val take2 = com.example.singwithme.model.RecordedTake(
            id = "take_test",
            title = "Take Test",
            dateLabel = "Today",
            durationSec = 10,
            samplePoints = listOf(0.3f, 0.6f),
            wetAudioPcm = shortArrayOf(50, 100)
        )
        assertEquals(take1, take2, "RecordedTake must compare content equality correctly")
        assertEquals(take1.hashCode(), take2.hashCode(), "RecordedTake hash codes must match for identical content")
    }

    @Test
    fun testSettingsStateAndDspSynchronization() {
        val pipeline = AudioDspPipeline(48000.0f)
        var state = com.example.singwithme.model.SingSessionState()

        // Apply settings across shared state and pipeline
        val at = state.autoTuneState.copy(key = com.example.singwithme.model.MusicalKey.G, scale = com.example.singwithme.model.MusicalScale.PENTATONIC_MINOR, amount = 0.9f)
        val fx = state.voiceEffectsState.copy(effect = VoiceEffectType.VOCODER, intensity = 0.85f)
        val rev = state.reverbState.copy(wetDryMix = 0.45f)
        state = state.copy(
            autoTuneState = at,
            voiceEffectsState = fx,
            reverbState = rev,
            inputGainDb = 3.0f
        )

        pipeline.updateAutoTune(at.isEnabled, at.key, at.scale, at.amount, at.speed)
        pipeline.updateVoiceEffects(fx.effect, fx.intensity, fx.parameter)
        pipeline.updateReverb(rev.decayTimeSec, rev.wetDryMix, rev.isEnabled)
        pipeline.setInputGainDb(state.inputGainDb)

        assertEquals(com.example.singwithme.model.MusicalKey.G, state.autoTuneState.key)
        assertEquals(com.example.singwithme.model.MusicalScale.PENTATONIC_MINOR, state.autoTuneState.scale)
        assertEquals(VoiceEffectType.VOCODER, state.voiceEffectsState.effect)
        assertEquals(0.85f, state.voiceEffectsState.intensity)
        assertEquals(0.45f, state.reverbState.wetDryMix)
        assertEquals(3.0f, state.inputGainDb)
        assertEquals(VoiceEffectType.VOCODER, pipeline.voiceEffectsEngine.activeEffect)
    }

    @Test
    fun testRecordedTakePlayPauseStopModel() {
        val take = com.example.singwithme.model.RecordedTake(
            id = "take_1",
            title = "Acoustic Take 1",
            dateLabel = "10:30 AM",
            durationSec = 15,
            isPlaying = false,
            isPaused = false
        )
        assertFalse(take.isPlaying)
        assertFalse(take.isPaused)

        val playing = take.copy(isPlaying = true, isPaused = false)
        assertTrue(playing.isPlaying)
        assertFalse(playing.isPaused)

        val paused = playing.copy(isPaused = true)
        assertTrue(paused.isPlaying)
        assertTrue(paused.isPaused)

        val stopped = paused.copy(isPlaying = false, isPaused = false, playbackProgress = 0f)
        assertFalse(stopped.isPlaying)
        assertFalse(stopped.isPaused)
        assertEquals(0f, stopped.playbackProgress)
    }

    @Test
    fun testRecordsStateSaveDialogWorkflow() {
        var state = com.example.singwithme.model.RecordsState()
        assertFalse(state.isSaveDialogVisible)
        assertFalse(state.isRecordingPaused)

        // Start recording
        state = state.copy(isRecording = true, isRecordingPaused = false)
        assertTrue(state.isRecording)

        // Pause recording
        state = state.copy(isRecordingPaused = true)
        assertTrue(state.isRecordingPaused)

        // Resume recording
        state = state.copy(isRecordingPaused = false)
        assertFalse(state.isRecordingPaused)

        // Stop recording and show save dialog
        val customName = "My Master Take - Pop"
        state = state.copy(
            isRecording = false,
            isRecordingPaused = false,
            isSaveDialogVisible = true,
            suggestedRecordingName = "Live Take 1 (C Major)",
            pendingRecordingData = com.example.singwithme.model.RecordingData(
                durationSec = 20,
                samplePoints = listOf(0.1f, 0.2f, 0.3f)
            )
        )
        assertTrue(state.isSaveDialogVisible)
        assertEquals("Live Take 1 (C Major)", state.suggestedRecordingName)

        // Save take with custom name
        val initialCount = state.savedTakes.size
        val newTake = com.example.singwithme.model.RecordedTake(
            id = "take_${initialCount + 1}",
            title = customName,
            dateLabel = "Now",
            durationSec = state.pendingRecordingData?.durationSec ?: 0,
            samplePoints = state.pendingRecordingData?.samplePoints ?: emptyList()
        )
        state = state.copy(
            isSaveDialogVisible = false,
            pendingRecordingData = null,
            savedTakes = listOf(newTake) + state.savedTakes
        )
        assertFalse(state.isSaveDialogVisible)
        assertEquals(initialCount + 1, state.savedTakes.size)
        assertEquals(customName, state.savedTakes.first().title)
    }
}
