package com.example.singwithme.storage

import com.example.singwithme.audio.AudioStorageManager
import com.example.singwithme.model.KaraokeTrack
import com.example.singwithme.model.RecordedTake
import com.example.singwithme.model.SettingsState

/**
 * Multiplatform persistent local storage manager for SingWithMe.
 * Ensures recorded songs, uploaded karaoke tracks, and settings survive app restarts and reboots.
 */
object AppLocalStorage {

    private const val TRACKS_MANIFEST_FILE = "singwithme_tracks_manifest.json"
    private const val TAKES_MANIFEST_FILE = "singwithme_takes_manifest.json"
    private const val SETTINGS_MANIFEST_FILE = "singwithme_settings_manifest.json"

    // =========================================================================
    // 🎵 KARAOKE TRACKS PERSISTENCE
    // =========================================================================

    fun saveTracks(tracks: List<KaraokeTrack>): Boolean {
        return try {
            val sb = StringBuilder()
            sb.append("[\n")
            tracks.forEachIndexed { index, track ->
                sb.append("  {\n")
                sb.append("    \"id\": \"").append(escape(track.id)).append("\",\n")
                sb.append("    \"title\": \"").append(escape(track.title)).append("\",\n")
                sb.append("    \"artist\": \"").append(escape(track.artist)).append("\",\n")
                sb.append("    \"durationSec\": ").append(track.durationSec).append(",\n")
                sb.append("    \"originalKey\": \"").append(escape(track.originalKey)).append("\",\n")
                sb.append("    \"bpm\": ").append(track.bpm).append(",\n")
                sb.append("    \"genre\": \"").append(escape(track.genre)).append("\",\n")
                sb.append("    \"isUserUploaded\": ").append(track.isUserUploaded).append(",\n")
                sb.append("    \"filePath\": ").append(if (track.filePath != null) "\"${escape(track.filePath)}\"" else "null").append(",\n")

                sb.append("    \"sourceType\": \"").append(escape(track.sourceType.name)).append("\",\n")
                sb.append("    \"sourceUrl\": ").append(if (track.sourceUrl != null) "\"${escape(track.sourceUrl)}\"" else "null").append(",\n")

                // Waveform peaks
                sb.append("    \"waveformPeaks\": [")
                sb.append(track.waveformPeaks.joinToString(","))
                sb.append("],\n")

                // Lyrics lines
                sb.append("    \"lyrics\": [\n")
                track.lyricsLines.forEachIndexed { lIdx, (sec, text) ->
                    sb.append("      {\"t\": ").append(sec).append(", \"s\": \"").append(escape(text)).append("\"}")
                    if (lIdx < track.lyricsLines.size - 1) sb.append(",")
                    sb.append("\n")
                }
                sb.append("    ]\n")

                sb.append("  }")
                if (index < tracks.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("]")
            AudioStorageManager.saveString(TRACKS_MANIFEST_FILE, sb.toString())
        } catch (_: Exception) {
            false
        }
    }

    fun loadTracks(): List<KaraokeTrack> {
        return try {
            val json = AudioStorageManager.readString(TRACKS_MANIFEST_FILE) ?: return emptyList()
            val rawItems = splitJsonArray(json)
            val result = mutableListOf<KaraokeTrack>()

            for (item in rawItems) {
                val id = extractString(item, "id") ?: continue
                // Drop legacy hardcoded starter IDs from pre-StemDeck builds so fresh catalog tracks show
                if (id.startsWith("cat_")) continue
                val title = extractString(item, "title") ?: "Uploaded Song"
                val rawArtist = extractString(item, "artist") ?: "Uploaded from Device"
                val artist = if (rawArtist.equals("Matching Web Audio", ignoreCase = true)) "" else rawArtist
                val durationSec = extractInt(item, "durationSec", 180)
                val originalKey = extractString(item, "originalKey") ?: "C"
                val bpm = extractInt(item, "bpm", 120)
                val genre = extractString(item, "genre") ?: "Custom Audio"
                val isUserUploaded = extractBoolean(item, "isUserUploaded", true)
                val filePath = extractString(item, "filePath")
                val waveformPeaks = extractFloatList(item, "waveformPeaks")
                val rawLyrics = parseLyrics(item)
                val hasPlaceholderLyrics = rawLyrics.any {
                    it.second.contains("Karaoke Instrumental Ready", ignoreCase = true) ||
                        it.second.contains("Adjust faders to customize your mix", ignoreCase = true) ||
                        it.second.contains("Stems Isolated", ignoreCase = true)
                }
                val lyrics = if (hasPlaceholderLyrics) emptyList() else rawLyrics
                val sourceTypeStr = extractString(item, "sourceType")
                val sourceType = try {
                    if (sourceTypeStr != null) com.example.singwithme.model.TrackSourceType.valueOf(sourceTypeStr) else com.example.singwithme.model.TrackSourceType.LOCAL_FILE
                } catch (_: Exception) {
                    com.example.singwithme.model.TrackSourceType.LOCAL_FILE
                }
                val sourceUrl = extractString(item, "sourceUrl")

                result.add(
                    KaraokeTrack(
                        id = id,
                        title = title,
                        artist = artist,
                        durationSec = durationSec,
                        originalKey = originalKey,
                        bpm = bpm,
                        genre = genre,
                        lyricsLines = lyrics,
                        filePath = filePath,
                        isUserUploaded = isUserUploaded,
                        waveformPeaks = waveformPeaks,
                        rawPcm = null,
                        accompanimentPcm = null,
                        stems = null,
                        sourceType = sourceType,
                        sourceUrl = sourceUrl
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    // =========================================================================
    // ⏺️ RECORDED TAKES PERSISTENCE
    // =========================================================================

    fun saveRecordedTakes(takes: List<RecordedTake>): Boolean {
        return try {
            val sb = StringBuilder()
            sb.append("[\n")
            takes.forEachIndexed { index, take ->
                sb.append("  {\n")
                sb.append("    \"id\": \"").append(escape(take.id)).append("\",\n")
                sb.append("    \"title\": \"").append(escape(take.title)).append("\",\n")
                sb.append("    \"dateLabel\": \"").append(escape(take.dateLabel)).append("\",\n")
                sb.append("    \"durationSec\": ").append(take.durationSec).append(",\n")
                sb.append("    \"hasDry\": ").append(take.hasDry).append(",\n")
                sb.append("    \"hasWet\": ").append(take.hasWet).append(",\n")
                sb.append("    \"savedFilePath\": ").append(if (take.savedFilePath != null) "\"${escape(take.savedFilePath)}\"" else "null").append(",\n")
                sb.append("    \"samplePoints\": [")
                sb.append(take.samplePoints.joinToString(","))
                sb.append("]\n")
                sb.append("  }")
                if (index < takes.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("]")
            AudioStorageManager.saveString(TAKES_MANIFEST_FILE, sb.toString())
        } catch (_: Exception) {
            false
        }
    }

    fun loadRecordedTakes(): List<RecordedTake> {
        return try {
            val json = AudioStorageManager.readString(TAKES_MANIFEST_FILE) ?: return emptyList()
            val rawItems = splitJsonArray(json)
            val result = mutableListOf<RecordedTake>()

            for (item in rawItems) {
                val id = extractString(item, "id") ?: continue
                val title = extractString(item, "title") ?: "Live Take"
                val dateLabel = extractString(item, "dateLabel") ?: "Saved Take"
                val durationSec = extractInt(item, "durationSec", 30)
                val hasDry = extractBoolean(item, "hasDry", true)
                val hasWet = extractBoolean(item, "hasWet", true)
                val savedFilePath = extractString(item, "savedFilePath")
                val samplePoints = extractFloatList(item, "samplePoints").ifEmpty {
                    listOf(0.2f, 0.45f, 0.75f, 0.85f, 0.65f, 0.9f, 0.7f, 0.5f, 0.8f, 0.6f, 0.35f, 0.15f)
                }

                result.add(
                    RecordedTake(
                        id = id,
                        title = title,
                        dateLabel = dateLabel,
                        durationSec = durationSec,
                        hasDry = hasDry,
                        hasWet = hasWet,
                        isPlaying = false,
                        isPaused = false,
                        playbackProgress = 0f,
                        samplePoints = samplePoints,
                        wetAudioPcm = null,
                        dryAudioPcm = null,
                        savedFilePath = savedFilePath
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    // =========================================================================
    // ⚙️ SETTINGS PERSISTENCE
    // =========================================================================

    fun saveSettings(settings: SettingsState): Boolean {
        return try {
            val sb = StringBuilder()
            sb.append("{\n")
            sb.append("  \"storageLocation\": \"").append(escape(settings.storageLocation)).append("\",\n")
            sb.append("  \"recordingFormat\": \"").append(escape(settings.recordingFormat)).append("\",\n")
            sb.append("  \"autoSaveWavToStorage\": ").append(settings.autoSaveWavToStorage).append(",\n")
            sb.append("  \"themeMode\": \"").append(escape(settings.themeMode)).append("\",\n")
            sb.append("  \"latencyMode\": \"").append(escape(settings.latencyMode)).append("\",\n")
            sb.append("  \"latencyModeIndex\": ").append(settings.latencyModeIndex).append(",\n")
            sb.append("  \"sampleRateHz\": ").append(settings.sampleRateHz).append("\n")
            sb.append("}")
            AudioStorageManager.saveString(SETTINGS_MANIFEST_FILE, sb.toString())
        } catch (_: Exception) {
            false
        }
    }

    fun loadSettings(): SettingsState? {
        return try {
            val json = AudioStorageManager.readString(SETTINGS_MANIFEST_FILE) ?: return null
            SettingsState(
                storageLocation = extractString(json, "storageLocation") ?: "",
                recordingFormat = extractString(json, "recordingFormat") ?: "WAV",
                autoSaveWavToStorage = extractBoolean(json, "autoSaveWavToStorage", true),
                themeMode = extractString(json, "themeMode") ?: "Dark Studio",
                latencyMode = extractString(json, "latencyMode") ?: "Balanced (128 samples / 2.6ms)",
                latencyModeIndex = extractInt(json, "latencyModeIndex", 1),
                sampleRateHz = extractInt(json, "sampleRateHz", 48000)
            )
        } catch (_: Exception) {
            null
        }
    }

    // =========================================================================
    // 🛠️ ROBUST JSON UTILITIES
    // =========================================================================

    private fun escape(s: String): String {
        return s.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    private fun unescape(s: String): String {
        return s.replace("\\\"", "\"")
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\\\", "\\")
    }

    private fun splitJsonArray(json: String): List<String> {
        val trimmed = json.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
        val inner = trimmed.substring(1, trimmed.length - 1).trim()
        if (inner.isEmpty()) return emptyList()

        val items = mutableListOf<String>()
        var depth = 0
        var inQuotes = false
        var escapeNext = false
        var startIdx = -1

        for (i in inner.indices) {
            val c = inner[i]
            if (escapeNext) {
                escapeNext = false
                continue
            }
            if (c == '\\') {
                escapeNext = true
                continue
            }
            if (c == '"') {
                inQuotes = !inQuotes
                continue
            }
            if (!inQuotes) {
                if (c == '{') {
                    if (depth == 0) startIdx = i
                    depth++
                } else if (c == '}') {
                    depth--
                    if (depth == 0 && startIdx != -1) {
                        items.add(inner.substring(startIdx, i + 1).trim())
                        startIdx = -1
                    }
                }
            }
        }
        return items
    }

    private fun extractString(json: String, key: String): String? {
        val pattern = Regex("\"$key\"\\s*:\\s*(\"[^\"]*\"|null)")
        val match = pattern.find(json) ?: return null
        val raw = match.groupValues[1]
        if (raw == "null") return null
        return unescape(raw.substring(1, raw.length - 1))
    }

    private fun extractInt(json: String, key: String, default: Int): Int {
        val pattern = Regex("\"$key\"\\s*:\\s*(-?\\d+)")
        val match = pattern.find(json) ?: return default
        return match.groupValues[1].toIntOrNull() ?: default
    }

    private fun extractBoolean(json: String, key: String, default: Boolean): Boolean {
        val pattern = Regex("\"$key\"\\s*:\\s*(true|false)")
        val match = pattern.find(json) ?: return default
        return match.groupValues[1].toBooleanStrictOrNull() ?: default
    }

    private fun extractFloatList(json: String, key: String): List<Float> {
        val pattern = Regex("\"$key\"\\s*:\\s*\\[([^\\]]*)\\]")
        val match = pattern.find(json) ?: return emptyList()
        val numbers = match.groupValues[1].trim()
        if (numbers.isEmpty()) return emptyList()
        return numbers.split(",").mapNotNull { it.trim().toFloatOrNull() }
    }

    private fun parseLyrics(itemJson: String): List<Pair<Int, String>> {
        val pattern = Regex("\"lyrics\"\\s*:\\s*\\[([^\\]]*)\\]")
        val match = pattern.find(itemJson) ?: return emptyList()
        val inner = match.groupValues[1].trim()
        if (inner.isEmpty()) return emptyList()

        val linePattern = Regex("\\{\\s*\"t\"\\s*:\\s*(\\d+)\\s*,\\s*\"s\"\\s*:\\s*\"([^\"]*)\"\\s*\\}")
        return linePattern.findAll(inner).map { m ->
            val sec = m.groupValues[1].toIntOrNull() ?: 0
            val text = unescape(m.groupValues[2])
            sec to text
        }.toList()
    }
}
