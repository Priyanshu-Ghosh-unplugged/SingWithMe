package com.example.singwithme

import com.example.singwithme.audio.LrclibLyricsProvider
import com.example.singwithme.audio.TrackSearchAndImportService
import com.example.singwithme.dsp.DemucsStemSeparator
import com.example.singwithme.model.StemControlState
import com.example.singwithme.model.StemType
import com.example.singwithme.model.TrackSourceType
import com.example.singwithme.viewmodel.SingViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StemDeckStemSeparationTest {

    /**
     * Synthesizes a multi-instrument test signal (bass + harmonic chords + centered vocal formants + percussive kick transients)
     * strictly for unit testing DSP separation math.
     */
    private fun createMultiInstrumentTestAudio(): Pair<ShortArray, ShortArray> {
        val durationSec = 1
        val sampleRate = 48000
        val total = durationSec * sampleRate
        val left = ShortArray(total)
        val right = ShortArray(total)
        val twoPi = 2.0 * PI

        for (i in 0 until total) {
            val t = i.toDouble() / sampleRate
            // Centered vocal formant (880 Hz + 1760 Hz)
            val vocal = 0.35 * sin(twoPi * 660.0 * t) + 0.15 * sin(twoPi * 1320.0 * t)
            // Centered sub-bass (82 Hz)
            val bass = 0.30 * sin(twoPi * 82.4 * t)
            // Wide stereo guitar/piano chord (left/right phase offset)
            val instL = 0.20 * sin(twoPi * 329.6 * t) + 0.12 * sin(twoPi * 440.0 * t)
            val instR = 0.20 * sin(twoPi * 329.6 * t + 1.2) + 0.12 * sin(twoPi * 440.0 * t + 1.5)
            // Percussive transient burst every 0.25s
            val beatPhase = t % 0.25
            val kick = if (beatPhase < 0.04) 0.35 * exp(-beatPhase * 90.0) * sin(twoPi * 110.0 * beatPhase) else 0.0

            val sL = ((vocal + bass + instL + kick) * 24000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val sR = ((vocal + bass + instR + kick) * 24000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            left[i] = sL.toShort()
            right[i] = sR.toShort()
        }
        return left to right
    }

    @Test
    fun testDemucsSixStemExtractionProducesAllStems() {
        val separator = DemucsStemSeparator(fftSize = 512, hopSize = 128)
        val sampleRate = 48000
        val (left, right) = createMultiInstrumentTestAudio()
        val mono = ShortArray(left.size) { ((left[it].toInt() + right[it].toInt()) / 2).toShort() }

        var reportedProgress = 0f
        val stems = separator.separate(
            inputPcm = mono,
            sampleRate = sampleRate,
            onProgress = { fraction, _ -> reportedProgress = fraction }
        )

        assertNotNull(stems.vocals, "Vocals stem should not be null")
        assertNotNull(stems.drums, "Drums stem should not be null")
        assertNotNull(stems.bass, "Bass stem should not be null")
        assertNotNull(stems.guitar, "Guitar stem should not be null")
        assertNotNull(stems.piano, "Piano stem should not be null")
        assertNotNull(stems.other, "Other stem should not be null")
        assertNotNull(stems.backingVocals, "Backing vocals stem should not be null")

        assertEquals(mono.size, stems.vocals?.size, "Vocals length should match input PCM")
        assertEquals(mono.size, stems.drums?.size, "Drums length should match input PCM")
        assertEquals(mono.size, stems.bass?.size, "Bass length should match input PCM")
        assertEquals(mono.size, stems.guitar?.size, "Guitar length should match input PCM")
        assertEquals(mono.size, stems.piano?.size, "Piano length should match input PCM")
        assertEquals(mono.size, stems.other?.size, "Other length should match input PCM")
        assertTrue(reportedProgress > 0.9f, "Separation progress should reach near 100%")

        // Verify partition-of-unity sum approximates original signal without DC/NaN distortion
        val fullMixControls = StemType.entries.associateWith { StemControlState(it, volume = 1.0f) }
        val reconstructed = DemucsStemSeparator.mixStems(stems, fullMixControls, masterVolume = 1.0f)
        var diffSum = 0.0
        var origEnergy = 0.0
        for (i in 1024 until mono.size - 1024) {
            diffSum += abs(mono[i].toInt() - reconstructed[i].toInt())
            origEnergy += abs(mono[i].toInt())
        }
        assertTrue(origEnergy > 0.0)
        assertTrue(diffSum / origEnergy < 0.25, "Reconstructed stem sum should closely match original input")
    }

    @Test
    fun testDemucsStereoMidSideIsolation() {
        val separator = DemucsStemSeparator(fftSize = 512, hopSize = 128)
        val (left, right) = createMultiInstrumentTestAudio()

        val stems = separator.separateStereo(left, right, 48000)
        assertNotNull(stems.vocals)
        assertNotNull(stems.backingVocals)
        assertEquals(left.size, stems.vocals?.size)

        // Centered vocal energy should exceed wide stereo backing energy
        val vocalEnergy = stems.vocals!!.sumOf { abs(it.toInt()).toLong() }
        val backingEnergy = stems.backingVocals!!.sumOf { abs(it.toInt()).toLong() }
        assertTrue(vocalEnergy > backingEnergy, "Centered lead vocal should dominate stereo side backing channel")
    }

    @Test
    fun testDemucsLongTrackDownsamplesTo24kHzAndPreservesDuration() {
        val separator = DemucsStemSeparator(fftSize = 2048, hopSize = 1024)
        // > 7_200_000 threshold (~2.5 min at 48kHz) triggers 2x downsampling to 24kHz
        val inputLen = 7_204_000
        val longInput = ShortArray(inputLen) { i ->
            if (i % 100 < 50) 3000.toShort() else (-3000).toShort()
        }
        val stems = separator.separate(
            inputPcm = longInput,
            sampleRate = 48000
        )
        assertEquals(24000, stems.sampleRate, "Long 48kHz tracks (>2.5 min) should downsample to 24kHz")
        assertEquals(inputLen / 2, stems.vocals?.size, "Downsampled stem length should be half of 48kHz input")
        assertNotNull(stems.drums)
        assertNotNull(stems.bass)
        assertNotNull(stems.guitar)
        assertNotNull(stems.piano)
        assertNotNull(stems.other)
        assertNotNull(stems.backingVocals)
    }

    @Test
    fun testDemucsStemMixerControls() {
        val separator = DemucsStemSeparator(fftSize = 256, hopSize = 64)
        val (left, _) = createMultiInstrumentTestAudio()
        val stems = separator.separate(left, 48000)

        val karaokeControls = StemType.entries.associateWith {
            StemControlState(
                stemType = it,
                volume = if (it == StemType.VOCALS) 0f else 0.85f,
                isMuted = it == StemType.VOCALS
            )
        }
        val karaokeMix = DemucsStemSeparator.mixStems(stems, karaokeControls)
        assertEquals(left.size, karaokeMix.size)

        val drumSoloControls = StemType.entries.associateWith {
            StemControlState(
                stemType = it,
                volume = 1.0f,
                isSolo = it == StemType.DRUMS
            )
        }
        val drumSoloMix = DemucsStemSeparator.mixStems(stems, drumSoloControls)
        assertEquals(left.size, drumSoloMix.size)

        val allMutedControls = StemType.entries.associateWith {
            StemControlState(stemType = it, isMuted = true)
        }
        val silentMix = DemucsStemSeparator.mixStems(stems, allMutedControls)
        assertTrue(silentMix.all { it == 0.toShort() }, "All muted mix should be completely silent")
    }

    @Test
    fun testTrackSearchAndImportServiceUrlNormalization() {
        // StemDeck normalize_youtube_url edge cases
        assertEquals(
            "https://www.youtube.com/watch?v=fJ9rUzIMcZQ",
            TrackSearchAndImportService.normalizeYoutubeUrl("https://youtu.be/fJ9rUzIMcZQ?si=abc123")
        )
        assertEquals(
            "https://www.youtube.com/watch?v=fJ9rUzIMcZQ",
            TrackSearchAndImportService.normalizeYoutubeUrl("https://www.youtube.com/shorts/fJ9rUzIMcZQ")
        )
        assertEquals(
            "https://www.youtube.com/watch?v=fJ9rUzIMcZQ",
            TrackSearchAndImportService.normalizeYoutubeUrl("https://music.youtube.com/watch?v=fJ9rUzIMcZQ&list=RDAMVMabc")
        )
        assertEquals(
            "https://www.youtube.com/watch?v=fJ9rUzIMcZQ",
            TrackSearchAndImportService.normalizeYoutubeUrl("https://www.youtube.com/watch?list=RDfJ9rUzIMcZQ")
        )
        assertEquals("fJ9rUzIMcZQ", TrackSearchAndImportService.extractYoutubeVideoId("https://youtu.be/fJ9rUzIMcZQ"))

        // Spotify URL detection
        val spUrl = "https://open.spotify.com/track/0VjIjW4GlUZAMYd2vXMi3b"
        assertEquals(TrackSourceType.SPOTIFY, TrackSearchAndImportService.detectSourceType(spUrl))
        val (spTitle, spArtist) = TrackSearchAndImportService.parseUrlMetadata(spUrl)
        assertTrue(spTitle.isNotEmpty(), "Spotify title should be parsed")
        assertTrue(spArtist.isNotEmpty(), "Spotify artist should be parsed")

        // Local quick-pick filter
        val searchResults = TrackSearchAndImportService.searchTracks("Queen")
        assertTrue(searchResults.isNotEmpty(), "Queen search should return matching tracks")
        assertTrue(searchResults.any { it.title.contains("Bohemian", ignoreCase = true) })
    }

    @Test
    fun testLrclibLyricsParsingAndRanking() {
        val cleaned = LrclibLyricsProvider.cleanTitleAndArtist(
            "Queen - Bohemian Rhapsody (Official Video) [Remastered 2011]",
            "Queen Official - Topic"
        )
        assertEquals("Bohemian Rhapsody", cleaned.track)
        assertEquals("Queen", cleaned.artist)

        val lrcSample = """
            [00:04.12] First line of song
            [00:12.50] Second line of song
            [00:20.00] Third line of song
        """.trimIndent()
        val parsed = LrclibLyricsProvider.parseLrcLyrics(lrcSample, 60)
        assertEquals(3, parsed.size)
        assertEquals(4, parsed[0].first)
        assertEquals("First line of song", parsed[0].second)

        // Ranking prefers synced lyrics within 10s window
        val rows = listOf(
            LrclibLyricsProvider.LrclibMatch(1, "Song", "Artist", "", 200.0, "", "Plain", false),
            LrclibLyricsProvider.LrclibMatch(2, "Song", "Artist", "", 203.0, "[00:01.00] Synced", "", false)
        )
        val ranked = LrclibLyricsProvider.rankMatches(rows, 200.0)
        assertEquals(2L, ranked.first().id, "Synced match within 10s window should rank first")
    }

    @Test
    fun testSingViewModelStartupLightweightAndStemActions() {
        val viewModel = SingViewModel()
        val initialState = viewModel.sessionState.tracksState

        assertNotNull(initialState.selectedTrack, "Starter track should be loaded")
        assertTrue(initialState.availableTracks.isNotEmpty(), "Available tracks should not be empty")
        // Verify zero heavy PCM allocation on startup (prevents OOM & launch freeze)
        assertNull(initialState.selectedTrack?.rawPcm, "Startup should not eagerly allocate rawPcm")
        assertNull(initialState.selectedTrack?.stems, "Startup should not eagerly allocate 7 stem arrays")

        // Stem Volume & Preset tests
        viewModel.onStemVolumeChanged(StemType.VOCALS, 0.5f)
        assertEquals(0.5f, viewModel.sessionState.tracksState.stemControls[StemType.VOCALS]?.volume)

        viewModel.onStemMuteToggle(StemType.DRUMS)
        assertTrue(viewModel.sessionState.tracksState.stemControls[StemType.DRUMS]?.isMuted == true)

        viewModel.onApplyStemPreset("KARAOKE")
        assertEquals(0.0f, viewModel.sessionState.tracksState.stemControls[StemType.VOCALS]?.volume)
        assertTrue(viewModel.sessionState.tracksState.stemControls[StemType.VOCALS]?.isMuted == true)

        viewModel.onApplyStemPreset("FULL_MIX")
        assertFalse(viewModel.sessionState.tracksState.stemControls[StemType.VOCALS]?.isMuted == true)

        // Pitch Shift (-12 to +12)
        viewModel.onTracksPitchShiftChanged(4)
        assertEquals(4, viewModel.sessionState.tracksState.pitchShiftSemitones)
        viewModel.onTracksPitchShiftChanged(-7)
        assertEquals(-7, viewModel.sessionState.tracksState.pitchShiftSemitones)

        // Studio Rack Toggle
        assertFalse(viewModel.sessionState.tracksState.isStudioRackExpanded)
        viewModel.onTracksStudioRackToggle()
        assertTrue(viewModel.sessionState.tracksState.isStudioRackExpanded)

        // Karaoke Queue
        val track = initialState.availableTracks.first()
        viewModel.onAddToKaraokeQueue(track)
        assertEquals(1, viewModel.sessionState.tracksState.karaokeQueue.size)
        viewModel.onRemoveFromKaraokeQueue(track.id)
        assertEquals(0, viewModel.sessionState.tracksState.karaokeQueue.size)
    }
}
