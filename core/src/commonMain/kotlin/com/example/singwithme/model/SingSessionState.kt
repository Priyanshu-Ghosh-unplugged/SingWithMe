package com.example.singwithme.model

import com.example.singwithme.dsp.HarmonyMode
import com.example.singwithme.dsp.VoiceEffectType
import kotlin.math.log2
import kotlin.math.pow

/**
 * 5 Primary Application Navigation Tabs & Sub-screens:
 * 1. STUDIO - Live real-time vocal DSP console
 * 2. TRACKS - Backing tracks, Karaoke & Stem isolation
 * 3. TRAINER - Vocal coaching, real-time pitch target & Riyaaz
 * 4. RECORDS - Multi-track dry/wet recording studio
 * 5. SETTINGS - Pro audio engine configuration & presets
 * 6. FAQ - Frequently asked questions & user guide
 * 7. CONTACT_US - Feedback & direct support
 */
enum class AppNavTab(val label: String, val icon: String, val subtitle: String, val isPrimaryTab: Boolean = true) {
    STUDIO("Studio", "🎙️", "Live Vocal DSP Console"),
    TRACKS("Tracks", "🎵", "Backing Tracks & Karaoke"),
    TRAINER("Trainer", "🎯", "Vocal Coaching & Riyaaz"),
    RECORDS("Records", "⏺️", "Multi-Track Recording Studio"),
    SETTINGS("Settings", "⚙️", "Pro Audio Configuration"),
    FAQ("FAQ", "❓", "Frequently Asked Questions & Guide", isPrimaryTab = false),
    CONTACT_US("Contact Us", "✉️", "Support & Inquiries", isPrimaryTab = false)
}

/**
 * Supported musical scales for AutoTune pitch quantization.
 */
enum class MusicalScale(val displayName: String, val intervals: IntArray) {
    CHROMATIC("Chromatic", intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)),
    MAJOR("Major", intArrayOf(0, 2, 4, 5, 7, 9, 11)),
    NATURAL_MINOR("Minor", intArrayOf(0, 2, 3, 5, 7, 8, 10)),
    PENTATONIC_MAJOR("Pentatonic Maj", intArrayOf(0, 2, 4, 7, 9)),
    PENTATONIC_MINOR("Pentatonic Min", intArrayOf(0, 3, 5, 7, 10))
}

/**
 * Root musical key for AutoTune scale quantization.
 */
enum class MusicalKey(val displayName: String, val semitone: Int) {
    C("C", 0),
    C_SHARP("C#", 1),
    D("D", 2),
    D_SHARP("D#", 3),
    E("E", 4),
    F("F", 5),
    F_SHARP("F#", 6),
    G("G", 7),
    G_SHARP("G#", 8),
    A("A", 9),
    A_SHARP("A#", 10),
    B("B", 11)
}

/**
 * State representing real-time AutoTune and Pitch Correction parameters.
 */
data class AutoTuneState(
    val isEnabled: Boolean = true,
    val key: MusicalKey = MusicalKey.C,
    val scale: MusicalScale = MusicalScale.CHROMATIC,
    val amount: Float = 0.85f,   // 0.0 to 1.0 (Correction Strength)
    val speed: Float = 0.15f,    // 0.0 (Hard T-Pain Tune) to 1.0 (Gentle / Natural)
    val detectedPitchHz: Float = 0.0f,
    val detectedNote: String = "--",
    val targetNote: String = "--",
    val isPitchDetected: Boolean = false
)

/**
 * State representing the 3-band Equalizer parameters.
 */
data class EqState(
    val bassDb: Float = 0.0f,
    val midDb: Float = 0.0f,
    val trebleDb: Float = 0.0f
) {
    companion object {
        const val MIN_DB = -12.0f
        const val MAX_DB = 12.0f
        const val BASS_FREQ_HZ = 250.0f
        const val MID_FREQ_HZ = 1000.0f
        const val TREBLE_FREQ_HZ = 6000.0f
    }
}

/**
 * State representing the 12-band Graphical Equalizer parameters.
 */
data class FullEqState(
    val isEnabled: Boolean = true,
    val gainsDb: FloatArray = FloatArray(12) { 0.0f }
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FullEqState) return false
        return isEnabled == other.isEnabled && gainsDb.contentEquals(other.gainsDb)
    }

    override fun hashCode(): Int = 31 * isEnabled.hashCode() + gainsDb.contentHashCode()
}

/**
 * State representing the Studio Vocal Dynamics Compressor.
 */
data class CompressorState(
    val isEnabled: Boolean = true,
    val thresholdDb: Float = -20.0f, // -40dB to 0dB
    val ratio: Float = 4.0f,         // 1.0 to 12.0
    val attackMs: Float = 15.0f,     // 1ms to 50ms
    val releaseMs: Float = 100.0f,   // 20ms to 500ms
    val makeupGainDb: Float = 4.0f,  // 0dB to 18dB
    val liveGainReductionDb: Float = 0.0f // Metering: <= 0.0 dB
)

/**
 * State representing the Vocal Doubler and Pitch Harmonizer.
 */
data class HarmonizerState(
    val isEnabled: Boolean = false,
    val doublerMix: Float = 0.0f, // 0.0 to 1.0
    val harmonyMix: Float = 0.0f, // 0.0 to 1.0
    val mode: HarmonyMode = HarmonyMode.HIGH_THIRD
)

/**
 * State representing Creative Voice Effects (Formant Shifter, Vocoder, Megaphone, Distortion).
 */
data class VoiceEffectsState(
    val effect: VoiceEffectType = VoiceEffectType.NONE,
    val intensity: Float = 0.8f,  // 0.0 to 1.0
    val parameter: Float = 0.5f   // 0.0 to 1.0 (Throat size / Carrier pitch / Horn drive)
)

/**
 * State representing the Reverb parameters.
 */
data class ReverbState(
    val isEnabled: Boolean = true,
    val decayTimeSec: Float = 1.8f, // 0.1s to 5.0s
    val wetDryMix: Float = 0.25f    // 0.0 (dry) to 1.0 (wet)
) {
    companion object {
        const val MIN_DECAY = 0.1f
        const val MAX_DECAY = 5.0f
    }
}

/**
 * State representing the Delay / Echo parameters.
 */
data class DelayState(
    val isEnabled: Boolean = false,
    val timeMs: Float = 250.0f,    // 10ms to 1000ms
    val feedback: Float = 0.35f,   // 0.0 to 0.90 (0% to 90%)
    val wetDryMix: Float = 0.30f   // 0.0 to 1.0
) {
    companion object {
        const val MIN_TIME_MS = 10.0f
        const val MAX_TIME_MS = 1000.0f
        const val MIN_FEEDBACK = 0.0f
        const val MAX_FEEDBACK = 0.90f
    }
}

/**
 * High-priority visual alert banner for edge case conditions.
 */
sealed class AlertBanner {
    data object SpeakerLost : AlertBanner()
    data object CallInterrupted : AlertBanner()
    data object MicPermissionRequired : AlertBanner()
    data object ClippingWarning : AlertBanner()
}

/**
 * Information about a connected audio device.
 */
data class AudioDeviceInfoModel(
    val id: String,
    val name: String,
    val isBluetooth: Boolean,
    val typeName: String,
    val isWiredJack: Boolean = false,
    val isInput: Boolean = false
)

// =========================================================================
// 🎵 TRACKS STATE (Backing Tracks, Karaoke, StemDeck AI Stem Separation, Lyrics)
// =========================================================================

enum class StemType(val displayName: String, val icon: String, val defaultColorHex: Long) {
    VOCALS("Vocals", "🎙️", 0xFF00E5FF),
    DRUMS("Drums", "🥁", 0xFFFFB300),
    BASS("Bass", "🎸", 0xFFB388FF),
    GUITAR("Guitar", "🪕", 0xFF00E676),
    PIANO("Piano", "🎹", 0xFF448AFF),
    OTHER("Other", "✨", 0xFFFF5252),
    BACKING_VOCALS("Backing", "👥", 0xFFFF4081)
}

data class StemControlState(
    val stemType: StemType,
    val name: String = stemType.displayName,
    val volume: Float = 0.85f,     // 0.0f to 1.5f (Level Fader)
    val isMuted: Boolean = false,  // Mute switch
    val isSolo: Boolean = false,   // Solo switch
    val pan: Float = 0.0f          // -1.0f (Left) to +1.0f (Right)
)

data class TrackStems(
    val vocals: ShortArray? = null,
    val drums: ShortArray? = null,
    val bass: ShortArray? = null,
    val guitar: ShortArray? = null,
    val piano: ShortArray? = null,
    val other: ShortArray? = null,
    val backingVocals: ShortArray? = null,
    val sampleRate: Int = 48000
) {
    fun getStem(type: StemType): ShortArray? = when (type) {
        StemType.VOCALS -> vocals
        StemType.DRUMS -> drums
        StemType.BASS -> bass
        StemType.GUITAR -> guitar
        StemType.PIANO -> piano
        StemType.OTHER -> other
        StemType.BACKING_VOCALS -> backingVocals
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TrackStems) return false
        if (sampleRate != other.sampleRate) return false
        if (!vocals.contentEquals(other.vocals)) return false
        if (!drums.contentEquals(other.drums)) return false
        if (!bass.contentEquals(other.bass)) return false
        if (!guitar.contentEquals(other.guitar)) return false
        if (!piano.contentEquals(other.piano)) return false
        if (!other.other.contentEquals(other.other)) return false
        if (!backingVocals.contentEquals(other.backingVocals)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = vocals?.contentHashCode() ?: 0
        result = 31 * result + (drums?.contentHashCode() ?: 0)
        result = 31 * result + (bass?.contentHashCode() ?: 0)
        result = 31 * result + (guitar?.contentHashCode() ?: 0)
        result = 31 * result + (piano?.contentHashCode() ?: 0)
        result = 31 * result + (other?.contentHashCode() ?: 0)
        result = 31 * result + (backingVocals?.contentHashCode() ?: 0)
        result = 31 * result + sampleRate
        return result
    }
}

enum class TrackSourceType {
    LOCAL_FILE,
    YOUTUBE,
    SPOTIFY
}

data class TrackSearchResult(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int,
    val source: TrackSourceType,
    val sourceUrl: String,
    val thumbnailEmoji: String = "🎵",
    val estimatedKey: String = "C",
    val estimatedBpm: Int = 120
)

data class KaraokeTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int,
    val originalKey: String,
    val bpm: Int,
    val genre: String,
    val lyricsLines: List<Pair<Int, String>>, // (timestampSec, lyricText)
    val filePath: String? = null,
    val isUserUploaded: Boolean = false,
    val waveformPeaks: List<Float> = emptyList(),
    val rawPcm: ShortArray? = null,
    val accompanimentPcm: ShortArray? = null,
    val stems: TrackStems? = null,
    val sourceType: TrackSourceType = TrackSourceType.LOCAL_FILE,
    val sourceUrl: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KaraokeTrack) return false
        if (id != other.id) return false
        if (title != other.title) return false
        if (artist != other.artist) return false
        if (durationSec != other.durationSec) return false
        if (originalKey != other.originalKey) return false
        if (bpm != other.bpm) return false
        if (genre != other.genre) return false
        if (lyricsLines != other.lyricsLines) return false
        if (filePath != other.filePath) return false
        if (isUserUploaded != other.isUserUploaded) return false
        if (waveformPeaks != other.waveformPeaks) return false
        if (sourceType != other.sourceType) return false
        if (sourceUrl != other.sourceUrl) return false
        if (rawPcm != null) {
            if (other.rawPcm == null) return false
            if (!rawPcm.contentEquals(other.rawPcm)) return false
        } else if (other.rawPcm != null) return false
        if (accompanimentPcm != null) {
            if (other.accompanimentPcm == null) return false
            if (!accompanimentPcm.contentEquals(other.accompanimentPcm)) return false
        } else if (other.accompanimentPcm != null) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + artist.hashCode()
        result = 31 * result + durationSec
        result = 31 * result + originalKey.hashCode()
        result = 31 * result + bpm
        result = 31 * result + genre.hashCode()
        result = 31 * result + lyricsLines.hashCode()
        result = 31 * result + (filePath?.hashCode() ?: 0)
        result = 31 * result + isUserUploaded.hashCode()
        result = 31 * result + waveformPeaks.hashCode()
        result = 31 * result + sourceType.hashCode()
        result = 31 * result + (sourceUrl?.hashCode() ?: 0)
        result = 31 * result + (rawPcm?.contentHashCode() ?: 0)
        result = 31 * result + (accompanimentPcm?.contentHashCode() ?: 0)
        return result
    }
}

data class TracksState(
    val isPlaying: Boolean = false,
    val isPreparingPlayback: Boolean = false,
    val currentPositionSec: Float = 0.0f,
    val selectedTrack: KaraokeTrack? = null,
    val isVocalRemoverActive: Boolean = true,
    val vocalIsolationLevel: Float = 0.0f,     // 0.0 (Karaoke Instrumental) to 1.0 (Full Vocals)
    val instrumentalLevel: Float = 0.85f,
    val pitchShiftSemitones: Int = 0,          // -12 to +12 semitones
    val tempoMultiplier: Float = 1.0f,         // 0.50x to 1.50x
    val availableTracks: List<KaraokeTrack> = emptyList(),
    val isProcessingUpload: Boolean = false,
    val uploadProgressPercent: Int = 0,        // 0 to 100
    val uploadProcessingStage: String = "",    // "BUFFERING", "DECODING", "STEM_ISOLATION", "ACOUSTIC_ANALYSIS", "FINALIZING", "COMPLETED"
    val uploadProcessingMessage: String? = null,
    // StemDeck Multi-Stem Mixer Controls
    val stemControls: Map<StemType, StemControlState> = StemType.entries.associateWith {
        StemControlState(stemType = it, volume = if (it == StemType.VOCALS) 0.0f else 0.85f)
    },
    val activeStemPreset: String = "KARAOKE",
    // Karaoke Mode & Practice Controls
    val isKaraokeModeActive: Boolean = false,
    val isKaraokeRecording: Boolean = false,
    val karaokeQueue: List<KaraokeTrack> = emptyList(),
    val isMetronomeEnabled: Boolean = false,
    val loopStartSec: Float? = null,
    val loopEndSec: Float? = null,
    // YouTube & Spotify Import Dialog
    val showImportDialog: Boolean = false,
    val importSourceTab: TrackSourceType = TrackSourceType.YOUTUBE,
    val importUrlInput: String = "",
    val searchQueryInput: String = "",
    val isSearchingTracks: Boolean = false,
    val searchResults: List<TrackSearchResult> = emptyList(),
    // Studio Controls synchronization
    val isStudioRackExpanded: Boolean = false,
    val activeStudioTabName: String = "AUTOTUNE"
)

// =========================================================================
// 🎯 TRAINER STATE (Pitch Target Canvas, Vocal Range Analyzer, Guided Riyaaz)
// =========================================================================

data class TargetNoteBlock(
    val noteName: String,
    val frequencyHz: Float,
    val startTimeSec: Float,
    val durationSec: Float,
    val targetCentTolerance: Float = 25.0f,
    val sargamName: String = "",
    val midiNote: Float = 60.0f
)

data class PitchSamplePoint(
    val timeSec: Float,
    val pitchHz: Float,
    val midiNote: Float,
    val isVoiced: Boolean,
    val centsOff: Float = 0.0f
)

enum class VocalType(val label: String, val rangeNote: String) {
    SOPRANO("Soprano", "C4 - A5 (High Female)"),
    ALTO("Alto", "F3 - D5 (Low Female / High Male)"),
    TENOR("Tenor", "C3 - A4 (High Male)"),
    BARITONE("Baritone", "G2 - E4 (Mid Male)"),
    BASS("Bass", "E2 - C4 (Low Male)"),
    UNDETERMINED("Undetermined", "Sing lowest & highest notes to analyze")
}

data class TrainerRoutine(
    val id: String = "",
    val title: String,
    val subtitle: String,
    val durationMinutes: Int,
    val targetNotes: List<String>,
    val sargamNotes: List<String> = targetNotes,
    val description: String = "",
    val targetBlocks: List<TargetNoteBlock> = emptyList(),
    val totalDurationSec: Float = 18.0f,
    val tempoBpm: Int = 80
)

object SargamExerciseCatalog {
    private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    fun midiToNoteName(midi: Int): String {
        val octave = (midi / 12) - 1
        val note = NOTE_NAMES[(midi % 12 + 12) % 12]
        return "$note$octave"
    }

    fun noteNameToMidi(name: String): Int {
        return when (name.uppercase()) {
            "C3" -> 48
            "C#3", "DB3" -> 49
            "D3" -> 50
            "D#3", "EB3" -> 51
            "E3" -> 52
            "F3" -> 53
            "F#3", "GB3" -> 54
            "G3" -> 55
            "G#3", "AB3" -> 56
            "A3" -> 57
            "A#3", "BB3" -> 58
            "B3" -> 59
            "C4" -> 60
            "C#4", "DB4" -> 61
            "D4" -> 62
            "D#4", "EB4" -> 63
            "E4" -> 64
            "F4" -> 65
            "F#4", "GB4" -> 66
            "G4" -> 67
            "G#4", "AB4" -> 68
            "A4" -> 69
            "A#4", "BB4" -> 70
            "B4" -> 71
            "C5" -> 72
            else -> 60
        }
    }

    fun midiToHz(midi: Float): Float {
        return 440.0f * 2.0f.pow((midi - 69.0f) / 12.0f)
    }

    /**
     * Creates at least 5 authentic Indian classical Sargam training exercises
     * with exact mathematical frequencies and note blocks based on the selected root (Sa) pitch.
     */
    fun createExercises(rootSaHz: Float = 261.63f, rootKeyName: String = "C4"): List<TrainerRoutine> {
        val rootMidi = noteNameToMidi(rootKeyName)

        fun makeBlock(semitones: Int, sargam: String, start: Float, duration: Float): TargetNoteBlock {
            val midi = rootMidi + semitones
            val hz = midiToHz(midi.toFloat())
            val name = midiToNoteName(midi)
            return TargetNoteBlock(
                noteName = name,
                frequencyHz = hz,
                startTimeSec = start,
                durationSec = duration,
                targetCentTolerance = 25.0f,
                sargamName = sargam,
                midiNote = midi.toFloat()
            )
        }

        fun buildBlocks(
            pattern: List<Pair<Int, String>>,
            noteDuration: Float
        ): Pair<List<TargetNoteBlock>, Float> {
            val blocks = mutableListOf<TargetNoteBlock>()
            var time = 0.0f
            for ((semitone, sargam) in pattern) {
                blocks.add(makeBlock(semitone, sargam, time, noteDuration))
                time += noteDuration
            }
            return Pair(blocks, time)
        }

        // --- 1. Shuddha Swara Aroha & Avroha (Fundamental 16-Swara Scale) ---
        val ex1Pattern = listOf(
            0 to "Sa", 2 to "Re", 4 to "Ga", 5 to "Ma", 7 to "Pa", 9 to "Dha", 11 to "Ni", 12 to "Ṡ",
            12 to "Ṡ", 11 to "Ni", 9 to "Dha", 7 to "Pa", 5 to "Ma", 4 to "Ga", 2 to "Re", 0 to "Sa"
        )
        val (ex1Blocks, ex1Dur) = buildBlocks(ex1Pattern, noteDuration = 1.0f)

        // --- 2. Joda Swaras / Mandra-Tara Alankar (Double Note Staccato) ---
        val ex2Pattern = listOf(
            0 to "Sa", 0 to "Sa", 2 to "Re", 2 to "Re", 4 to "Ga", 4 to "Ga", 5 to "Ma", 5 to "Ma",
            7 to "Pa", 7 to "Pa", 9 to "Dha", 9 to "Dha", 11 to "Ni", 11 to "Ni", 12 to "Ṡ", 12 to "Ṡ",
            12 to "Ṡ", 12 to "Ṡ", 11 to "Ni", 11 to "Ni", 9 to "Dha", 9 to "Dha", 7 to "Pa", 7 to "Pa",
            5 to "Ma", 5 to "Ma", 4 to "Ga", 4 to "Ga", 2 to "Re", 2 to "Re", 0 to "Sa", 0 to "Sa"
        )
        val (ex2Blocks, ex2Dur) = buildBlocks(ex2Pattern, noteDuration = 0.50f)

        // --- 3. Teen Swara Alankar (3-Note Palta Cascades) ---
        val ex3Pattern = listOf(
            0 to "Sa", 2 to "Re", 4 to "Ga",
            2 to "Re", 4 to "Ga", 5 to "Ma",
            4 to "Ga", 5 to "Ma", 7 to "Pa",
            5 to "Ma", 7 to "Pa", 9 to "Dha",
            7 to "Pa", 9 to "Dha", 11 to "Ni",
            9 to "Dha", 11 to "Ni", 12 to "Ṡ",
            12 to "Ṡ", 11 to "Ni", 9 to "Dha",
            11 to "Ni", 9 to "Dha", 7 to "Pa",
            9 to "Dha", 7 to "Pa", 5 to "Ma",
            7 to "Pa", 5 to "Ma", 4 to "Ga",
            5 to "Ma", 4 to "Ga", 2 to "Re",
            4 to "Ga", 2 to "Re", 0 to "Sa"
        )
        val (ex3Blocks, ex3Dur) = buildBlocks(ex3Pattern, noteDuration = 0.45f)

        // --- 4. Chhand Alankar (Skipping Notes / 3rds Leap) ---
        val ex4Pattern = listOf(
            0 to "Sa", 4 to "Ga",
            2 to "Re", 5 to "Ma",
            4 to "Ga", 7 to "Pa",
            5 to "Ma", 9 to "Dha",
            7 to "Pa", 11 to "Ni",
            9 to "Dha", 12 to "Ṡ",
            12 to "Ṡ", 9 to "Dha",
            11 to "Ni", 7 to "Pa",
            9 to "Dha", 5 to "Ma",
            7 to "Pa", 4 to "Ga",
            5 to "Ma", 2 to "Re",
            4 to "Ga", 0 to "Sa"
        )
        val (ex4Blocks, ex4Dur) = buildBlocks(ex4Pattern, noteDuration = 0.70f)

        // --- 5. Kharaj & Pancham Riyaaz (Root & 5th Long Tone Resonance) ---
        val ex5Pattern = listOf(
            0 to "Sa", 7 to "Pa", 12 to "Ṡ", 7 to "Pa", 0 to "Sa",
            4 to "Ga", 7 to "Pa", 11 to "Ni", 12 to "Ṡ", 0 to "Sa"
        )
        val (ex5Blocks, ex5Dur) = buildBlocks(ex5Pattern, noteDuration = 1.80f)

        // --- 6. Char Swara Alankar (4-Note Tetrachord Runs) ---
        val ex6Pattern = listOf(
            0 to "Sa", 2 to "Re", 4 to "Ga", 5 to "Ma",
            2 to "Re", 4 to "Ga", 5 to "Ma", 7 to "Pa",
            4 to "Ga", 5 to "Ma", 7 to "Pa", 9 to "Dha",
            5 to "Ma", 7 to "Pa", 9 to "Dha", 11 to "Ni",
            7 to "Pa", 9 to "Dha", 11 to "Ni", 12 to "Ṡ",
            12 to "Ṡ", 11 to "Ni", 9 to "Dha", 7 to "Pa",
            11 to "Ni", 9 to "Dha", 7 to "Pa", 5 to "Ma",
            9 to "Dha", 7 to "Pa", 5 to "Ma", 4 to "Ga",
            7 to "Pa", 5 to "Ma", 4 to "Ga", 2 to "Re",
            5 to "Ma", 4 to "Ga", 2 to "Re", 0 to "Sa"
        )
        val (ex6Blocks, ex6Dur) = buildBlocks(ex6Pattern, noteDuration = 0.40f)

        return listOf(
            TrainerRoutine(
                id = "sargam_1",
                title = "1. Shuddha Swara Aroha & Avroha",
                subtitle = "16-Note Bilawal Thaat • Foundational Intonation",
                durationMinutes = 6,
                targetNotes = ex1Pattern.map { it.second },
                sargamNotes = ex1Pattern.map { it.second },
                description = "Master the natural 7 notes (Shuddha Swaras) ascending to high Sa (Ṡ) and descending smoothly back to root Sa.",
                targetBlocks = ex1Blocks,
                totalDurationSec = ex1Dur,
                tempoBpm = 65
            ),
            TrainerRoutine(
                id = "sargam_2",
                title = "2. Joda Swara Alankar (Twin Notes)",
                subtitle = "Double Swaras • Diaphragmatic Attack & Stability",
                durationMinutes = 8,
                targetNotes = listOf("Sa-Sa", "Re-Re", "Ga-Ga", "Ma-Ma", "Pa-Pa", "Dha-Dha", "Ni-Ni", "Ṡ-Ṡ", "Ṡ-Ṡ", "Ni-Ni", "Dha-Dha", "Pa-Pa", "Ma-Ma", "Ga-Ga", "Re-Re", "Sa-Sa"),
                sargamNotes = ex2Pattern.map { it.second },
                description = "Sing each note twice with crisp articulation to train vocal cord precision and steady breath support.",
                targetBlocks = ex2Blocks,
                totalDurationSec = ex2Dur,
                tempoBpm = 80
            ),
            TrainerRoutine(
                id = "sargam_3",
                title = "3. Teen Swara Alankar (3-Note Palta)",
                subtitle = "Triplets Cascade • Vocal Agility & Speed",
                durationMinutes = 10,
                targetNotes = listOf("Sa-Re-Ga", "Re-Ga-Ma", "Ga-Ma-Pa", "Ma-Pa-Dha", "Pa-Dha-Ni", "Dha-Ni-Ṡ", "Ṡ-Ni-Dha", "Ni-Dha-Pa", "Dha-Pa-Ma", "Pa-Ma-Ga", "Ma-Ga-Re", "Ga-Re-Sa"),
                sargamNotes = ex3Pattern.map { it.second },
                description = "Rapid 3-note melodic groupings moving consecutively across the octave to cultivate vocal flexibility.",
                targetBlocks = ex3Blocks,
                totalDurationSec = ex3Dur,
                tempoBpm = 90
            ),
            TrainerRoutine(
                id = "sargam_4",
                title = "4. Chhand Alankar (Skipping Thirds)",
                subtitle = "Vocal Leaps & Interval Ear Training",
                durationMinutes = 10,
                targetNotes = listOf("Sa-Ga", "Re-Ma", "Ga-Pa", "Ma-Dha", "Pa-Ni", "Dha-Ṡ", "Ṡ-Dha", "Ni-Pa", "Dha-Ma", "Pa-Ga", "Ma-Re", "Ga-Sa"),
                sargamNotes = ex4Pattern.map { it.second },
                description = "Skipping notes in intervals of thirds to build internal musical muscle memory and sharp ear coordination.",
                targetBlocks = ex4Blocks,
                totalDurationSec = ex4Dur,
                tempoBpm = 75
            ),
            TrainerRoutine(
                id = "sargam_5",
                title = "5. Kharaj & Pancham Resonance",
                subtitle = "Chest & Head Voice Long-Tone Endurance",
                durationMinutes = 12,
                targetNotes = listOf("Sa", "Pa", "Ṡ", "Pa", "Sa", "Ga", "Pa", "Ni", "Ṡ", "Sa"),
                sargamNotes = ex5Pattern.map { it.second },
                description = "Deep meditative sustain on root Sa, Pancham (Pa), and Taar Sa to expand vocal power and overtones.",
                targetBlocks = ex5Blocks,
                totalDurationSec = ex5Dur,
                tempoBpm = 50
            ),
            TrainerRoutine(
                id = "sargam_6",
                title = "6. Char Swara Alankar (4-Note Runs)",
                subtitle = "Tetrachord Agility • Classical Taankari Prep",
                durationMinutes = 12,
                targetNotes = listOf("Sa-Re-Ga-Ma", "Re-Ga-Ma-Pa", "Ga-Ma-Pa-Dha", "Ma-Pa-Dha-Ni", "Pa-Dha-Ni-Ṡ", "Ṡ-Ni-Dha-Pa", "Ni-Dha-Pa-Ma", "Dha-Pa-Ma-Ga", "Pa-Ma-Ga-Re", "Ma-Ga-Re-Sa"),
                sargamNotes = ex6Pattern.map { it.second },
                description = "Continuous 4-note cascading patterns across the scale to prepare for rapid classical vocal taans.",
                targetBlocks = ex6Blocks,
                totalDurationSec = ex6Dur,
                tempoBpm = 95
            )
        )
    }
}

data class TrainerState(
    val isTrainerRunning: Boolean = false,
    val selectedRoutineIndex: Int = 0,
    val userVocalType: VocalType = VocalType.TENOR,
    val lowestNoteDetected: String = "C3",
    val highestNoteDetected: String = "A4",
    val lowestHzDetected: Float = 130.81f,
    val highestHzDetected: Float = 440.0f,
    val isRangeTesting: Boolean = false,
    val rangeTestStep: String = "IDLE", // "IDLE", "SING_LOW", "SING_HIGH", "DONE"
    val rangeTestCountdownSec: Int = 0,
    val liveScorePercent: Int = 100,
    val pitchCentsOff: Float = 0.0f,
    val currentNoteTarget: String = "Sa (C4)",
    val currentTargetHz: Float = 261.63f,
    val timeInTargetSec: Float = 0.0f,
    val currentTimeSec: Float = 0.0f,
    val totalExerciseSec: Float = 18.0f,
    val isAudioGuideEnabled: Boolean = true,
    val isLooping: Boolean = false,
    val rootSaKey: String = "C4",
    val rootSaHz: Float = 261.63f,
    val liveDetectedPitchHz: Float = 0.0f,
    val liveDetectedNoteName: String = "--",
    val isUserVoiced: Boolean = false,
    val pitchTrail: List<PitchSamplePoint> = emptyList(),
    val routines: List<TrainerRoutine> = SargamExerciseCatalog.createExercises(261.63f, "C4"),
    val targetBlocks: List<TargetNoteBlock> = SargamExerciseCatalog.createExercises(261.63f, "C4").first().targetBlocks
)

// =========================================================================
// ⏺️ RECORDS STATE (Multi-Track Dry/Wet Recording & Post-Production Editor)
// =========================================================================

data class RecordingData(
    val durationSec: Int,
    val samplePoints: List<Float>,
    val wetAudioPcm: ShortArray? = null,
    val dryAudioPcm: ShortArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RecordingData) return false
        if (durationSec != other.durationSec) return false
        if (samplePoints != other.samplePoints) return false
        if (wetAudioPcm != null) {
            if (other.wetAudioPcm == null || !wetAudioPcm.contentEquals(other.wetAudioPcm)) return false
        } else if (other.wetAudioPcm != null) return false
        if (dryAudioPcm != null) {
            if (other.dryAudioPcm == null || !dryAudioPcm.contentEquals(other.dryAudioPcm)) return false
        } else if (other.dryAudioPcm != null) return false
        return true
    }

    override fun hashCode(): Int {
        var result = durationSec
        result = 31 * result + samplePoints.hashCode()
        result = 31 * result + (wetAudioPcm?.contentHashCode() ?: 0)
        result = 31 * result + (dryAudioPcm?.contentHashCode() ?: 0)
        return result
    }
}

data class RecordedTake(
    val id: String,
    val title: String,
    val dateLabel: String,
    val durationSec: Int,
    val hasDry: Boolean = true,
    val hasWet: Boolean = true,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val playbackProgress: Float = 0.0f,
    val samplePoints: List<Float> = listOf(0.1f, 0.3f, 0.6f, 0.8f, 0.9f, 0.7f, 0.4f, 0.6f, 0.95f, 0.5f, 0.3f, 0.1f),
    val wetAudioPcm: ShortArray? = null,
    val dryAudioPcm: ShortArray? = null,
    val savedFilePath: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RecordedTake) return false
        if (id != other.id) return false
        if (title != other.title) return false
        if (dateLabel != other.dateLabel) return false
        if (durationSec != other.durationSec) return false
        if (hasDry != other.hasDry) return false
        if (hasWet != other.hasWet) return false
        if (isPlaying != other.isPlaying) return false
        if (isPaused != other.isPaused) return false
        if (playbackProgress != other.playbackProgress) return false
        if (samplePoints != other.samplePoints) return false
        if (savedFilePath != other.savedFilePath) return false
        if (wetAudioPcm != null) {
            if (other.wetAudioPcm == null || !wetAudioPcm.contentEquals(other.wetAudioPcm)) return false
        } else if (other.wetAudioPcm != null) return false
        if (dryAudioPcm != null) {
            if (other.dryAudioPcm == null || !dryAudioPcm.contentEquals(other.dryAudioPcm)) return false
        } else if (other.dryAudioPcm != null) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + dateLabel.hashCode()
        result = 31 * result + durationSec
        result = 31 * result + hasDry.hashCode()
        result = 31 * result + hasWet.hashCode()
        result = 31 * result + isPlaying.hashCode()
        result = 31 * result + isPaused.hashCode()
        result = 31 * result + playbackProgress.hashCode()
        result = 31 * result + samplePoints.hashCode()
        result = 31 * result + (savedFilePath?.hashCode() ?: 0)
        result = 31 * result + (wetAudioPcm?.contentHashCode() ?: 0)
        result = 31 * result + (dryAudioPcm?.contentHashCode() ?: 0)
        return result
    }
}

data class RecordsState(
    val isRecording: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val recordingDurationSec: Int = 0,
    val recordDryTrack: Boolean = true,
    val recordWetTrack: Boolean = true,
    val isOverdubMode: Boolean = false,
    val postProductionDryWetMix: Float = 0.5f,
    val postProductionReverbMix: Float = 0.3f,
    val postProductionAutotuneAmount: Float = 0.85f,
    val pendingRecordingData: RecordingData? = null,
    val isSaveDialogVisible: Boolean = false,
    val suggestedRecordingName: String = "",
    val lastExportedFilePath: String? = null,
    val savedTakes: List<RecordedTake> = emptyList()
)

// =========================================================================
// ⚙️ SETTINGS STATE (Pro Audio Configuration, Buffer Size, Latency & Overrides)
// =========================================================================

data class SettingsState(
    val latencyMode: String = "Balanced (128 samples / 2.6ms)",
    val latencyModeIndex: Int = 1, // 0 = Ultra-Low (64), 1 = Balanced (128), 2 = Safe (256)
    val sampleRateHz: Int = 48000,
    val backgroundAudioEnabled: Boolean = true,
    val forceWiredMode: Boolean = false,
    val meterFps60: Boolean = true,
    val themeMode: String = "Dark Studio",
    val cloudSyncPresets: Boolean = true,
    val storageLocation: String = "",
    val recordingFormat: String = "WAV",
    val autoSaveWavToStorage: Boolean = true,
    val savedPresetNames: List<String> = listOf("Lead Pop Star", "Acoustic Warmth", "Club T-Pain AutoTune", "Radio Broadcast", "Ethereal Reverb Choir")
)

/**
 * Central state for the SingWithMe live session.
 */
data class SingSessionState(
    val currentNavTab: AppNavTab = AppNavTab.STUDIO,
    val isBluetoothConnected: Boolean = false,
    val isAudioJackConnected: Boolean = false,
    val connectedDeviceName: String? = null,
    val connectedDeviceType: String? = null,
    val availableInputDevices: List<AudioDeviceInfoModel> = emptyList(),
    val availableOutputDevices: List<AudioDeviceInfoModel> = emptyList(),
    val selectedInputDevice: AudioDeviceInfoModel? = null,
    val selectedOutputDevice: AudioDeviceInfoModel? = null,
    val isMicLive: Boolean = false,
    val isHardLocked: Boolean = true, // Locked when no Bluetooth / Audio Jack device is connected
    val inputGainDb: Float = 0.0f,   // -24.0dB to +12.0dB
    val inputGainLinear: Float = 1.0f,
    val isClipping: Boolean = false,
    val liveRmsLevel: Float = 0.0f,  // 0.0 to 1.0 normalized for visualizer
    val livePeakDb: Float = -100.0f,
    val noiseGateThresholdDb: Float = -40.0f, // -80.0dB to -10.0dB
    val isNoiseGateActive: Boolean = false, // True when audio is below threshold (silenced)
    val isLimiterEngaged: Boolean = false,
    val autoTuneState: AutoTuneState = AutoTuneState(),
    val eqState: EqState = EqState(),
    val fullEqState: FullEqState = FullEqState(),
    val compressorState: CompressorState = CompressorState(),
    val harmonizerState: HarmonizerState = HarmonizerState(),
    val voiceEffectsState: VoiceEffectsState = VoiceEffectsState(),
    val reverbState: ReverbState = ReverbState(),
    val delayState: DelayState = DelayState(),
    val isHardwareAecSupported: Boolean = false,
    val isHardwareAecActive: Boolean = true,
    val alertBanner: AlertBanner? = null,
    val hasMicPermission: Boolean = false,
    val isCallActive: Boolean = false,
    val tracksState: TracksState = TracksState(),
    val trainerState: TrainerState = TrainerState(),
    val recordsState: RecordsState = RecordsState(),
    val settingsState: SettingsState = SettingsState()
) {
    /**
     * True if any safe external output device (Bluetooth, Audio Jack, USB, or selected audio output) is connected,
     * or if the user has enabled Force Wired Mode in pro settings.
     */
    val isOutputDeviceConnected: Boolean
        get() = isBluetoothConnected || isAudioJackConnected || (selectedOutputDevice != null) || settingsState.forceWiredMode

    /**
     * Determines whether user is permitted to toggle the live microphone.
     * Hard-lock requires active external audio output (Bluetooth, Audio Jack, or System Output) and microphone permission.
     */
    val canEngageMic: Boolean
        get() = isOutputDeviceConnected && hasMicPermission && !isCallActive
}
