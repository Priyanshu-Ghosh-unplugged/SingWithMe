package com.example.singwithme.audio

import com.example.singwithme.net.MiniJson
import com.example.singwithme.net.PlatformHttpClient
import kotlin.math.abs

/**
 * SingWithMe — StemDeck-Matched LRCLIB Synchronized Lyrics Provider
 *
 * Mirrors `app/pipeline/lyrics_lookup.py` and `app/pipeline/title_parse.py` from stemdeckapp/stemdeck:
 * (a) GET https://lrclib.net/api/get with artist, track, and duration
 * (b) GET https://lrclib.net/api/search with artist_name & track_name
 * (c) GET https://lrclib.net/api/search with q (cleaned track + artist, then track alone)
 * Ranks matches by duration proximity (LYRICS_SAME_RECORDING_SEC = 10s), preferring synced LRC over plain.
 */
object LrclibLyricsProvider {

    private const val LRCLIB_API = "https://lrclib.net/api"
    private const val USER_AGENT = "SingWithMe/1.0 (https://github.com/stemdeckapp/stemdeck)"
    private const val LYRICS_SAME_RECORDING_SEC = 10.0

    data class LrclibMatch(
        val id: Long,
        val trackName: String,
        val artistName: String,
        val albumName: String,
        val durationSec: Double,
        val syncedLyrics: String,
        val plainLyrics: String,
        val instrumental: Boolean
    )

    data class CleanedQuery(
        val track: String,
        val artist: String
    )

    private val NOISE_PARENS = Regex(
        """\s*[(\[](?:official\s*(?:music\s*)?(?:video|audio|lyric\s*video|visualizer)|lyrics?|hd|4k|hq|remastered(?:\s*\d{4})?|audio|mv|live|explicit|clean|kbps|\d{4})[^)\]]*[)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val FEAT_SUFFIX = Regex("""\s*(?:\(|\[)?(?:feat\.?|ft\.?|featuring)\s+[^)\]]*(?:\)|\])?""", RegexOption.IGNORE_CASE)
    private val CHANNEL_NOISE = Regex("""\s*(?:-\s*(?:Topic|VEVO|Official)|\s+Official(?:\s+Channel)?|\s*VEVO)$""", RegexOption.IGNORE_CASE)

    /**
     * Cleans noisy YouTube/Spotify video titles into clean artist + track pairs
     * (mirrors `title_parse.py`).
     */
    fun cleanTitleAndArtist(rawTitle: String, rawArtist: String): CleanedQuery {
        var title = rawTitle.replace(NOISE_PARENS, "").replace(FEAT_SUFFIX, "").trim()
        var artist = rawArtist.replace(CHANNEL_NOISE, "").trim()

        val genericArtists = setOf(
            "", "unknown", "youtube", "youtube creator", "youtube audio",
            "web audio", "matching web audio", "uploaded from device", "spotify artist"
        )

        // Split "Artist - Song" if title has a separator
        val dashIdx = title.indexOf(" - ")
        if (dashIdx > 0 && dashIdx < title.length - 3) {
            val left = title.substring(0, dashIdx).trim()
            val right = title.substring(dashIdx + 3).trim()
            if (artist.lowercase() in genericArtists ||
                left.equals(artist, ignoreCase = true) ||
                artist.contains(left, ignoreCase = true)
            ) {
                artist = left
                title = right
            }
        }

        if (artist.lowercase() in genericArtists) {
            artist = ""
        }

        return CleanedQuery(
            track = title.replace(Regex("""\s+"""), " ").trim(),
            artist = artist.replace(Regex("""\s+"""), " ").trim()
        )
    }

    /**
     * Parses standard LRCLIB synced lyrics text into timestamp-text pairs.
     */
    fun parseLrcLyrics(lrcText: String, durationSec: Int): List<Pair<Int, String>> {
        val parsed = LrcLyricsParser.parseLrc(lrcText, durationSec)
        return parsed.map { it.timestampSec to it.text }
    }

    /**
     * Queries LRCLIB (`https://lrclib.net/api/get` and `/api/search`) using StemDeck's exact cascade.
     * Note: Performs network I/O; call off the main UI thread.
     */
    fun resolveSyncedLyrics(title: String, artist: String, durationSec: Int): List<Pair<Int, String>> {
        val cleaned = cleanTitleAndArtist(title, artist)
        if (cleaned.track.isBlank()) return emptyList()

        val headers = mapOf("User-Agent" to USER_AGENT, "Accept" to "application/json")
        val candidates = mutableListOf<LrclibMatch>()

        // (a) Exact /api/get when artist & track are available
        if (cleaned.artist.isNotBlank()) {
            val getUrl = buildString {
                append("$LRCLIB_API/get?artist_name=${PlatformHttpClient.urlEncode(cleaned.artist)}")
                append("&track_name=${PlatformHttpClient.urlEncode(cleaned.track)}")
                if (durationSec > 0) append("&duration=$durationSec")
            }
            val resp = PlatformHttpClient.get(getUrl, headers, timeoutMs = 8000)
            if (resp != null && resp.statusCode == 200) {
                parseRow(MiniJson.parse(resp.body))?.let { candidates.add(it) }
            }
        }

        // If (a) returned a same-recording synced match, use it immediately
        val exactMatch = rankMatches(candidates, durationSec.toDouble()).firstOrNull {
            it.syncedLyrics.isNotBlank() &&
                (durationSec <= 0 || it.durationSec <= 0.0 || abs(it.durationSec - durationSec) <= LYRICS_SAME_RECORDING_SEC)
        }
        if (exactMatch != null) {
            return convertMatchToLines(exactMatch, durationSec)
        }

        // (b) /api/search by artist_name + track_name
        if (cleaned.artist.isNotBlank()) {
            val searchUrl = "$LRCLIB_API/search?artist_name=${PlatformHttpClient.urlEncode(cleaned.artist)}" +
                "&track_name=${PlatformHttpClient.urlEncode(cleaned.track)}"
            val resp = PlatformHttpClient.get(searchUrl, headers, timeoutMs = 8000)
            if (resp != null && resp.statusCode == 200) {
                candidates.addAll(parseRowList(MiniJson.parse(resp.body)))
            }
        }

        // (c) /api/search?q=artist+track and fallback /api/search?q=track
        val rankedAfterB = rankMatches(candidates, durationSec.toDouble())
        if (rankedAfterB.none { it.syncedLyrics.isNotBlank() }) {
            val queryStr = if (cleaned.artist.isNotBlank()) "${cleaned.artist} ${cleaned.track}" else cleaned.track
            val qUrl = "$LRCLIB_API/search?q=${PlatformHttpClient.urlEncode(queryStr)}"
            val resp = PlatformHttpClient.get(qUrl, headers, timeoutMs = 8000)
            if (resp != null && resp.statusCode == 200) {
                candidates.addAll(parseRowList(MiniJson.parse(resp.body)))
            }

            if (candidates.isEmpty() && cleaned.artist.isNotBlank()) {
                val titleOnlyUrl = "$LRCLIB_API/search?q=${PlatformHttpClient.urlEncode(cleaned.track)}"
                val resp2 = PlatformHttpClient.get(titleOnlyUrl, headers, timeoutMs = 8000)
                if (resp2 != null && resp2.statusCode == 200) {
                    candidates.addAll(parseRowList(MiniJson.parse(resp2.body)))
                }
            }
        }

        val best = rankMatches(candidates, durationSec.toDouble()).firstOrNull() ?: return emptyList()
        return convertMatchToLines(best, durationSec)
    }

    private fun convertMatchToLines(match: LrclibMatch, fallbackDurationSec: Int): List<Pair<Int, String>> {
        val effectiveDuration = if (fallbackDurationSec > 0) fallbackDurationSec else match.durationSec.toInt().coerceAtLeast(60)
        if (match.syncedLyrics.isNotBlank()) {
            val parsed = parseLrcLyrics(match.syncedLyrics, effectiveDuration)
            if (parsed.isNotEmpty()) return parsed
        }
        if (match.plainLyrics.isNotBlank()) {
            return parseLrcLyrics(match.plainLyrics, effectiveDuration)
        }
        if (match.instrumental) {
            return listOf(0 to "♪ [Instrumental Track]")
        }
        return emptyList()
    }

    /**
     * Exact StemDeck `rank_matches` algorithm from `app/pipeline/lyrics_lookup.py`:
     * - Drops rows with no id or no lyrics/instrumental flag
     * - Sorts by distance from track duration (if > 10s difference)
     * - Prefers syncedLyrics over plainLyrics within 10s recording window
     */
    fun rankMatches(rows: List<LrclibMatch>, durationSec: Double): List<LrclibMatch> {
        val valid = rows.filter {
            it.id > 0 && (it.syncedLyrics.isNotBlank() || it.plainLyrics.isNotBlank() || it.instrumental)
        }.distinctBy { it.id }

        fun off(m: LrclibMatch): Double {
            return if (durationSec > 0.0 && m.durationSec > 0.0) abs(m.durationSec - durationSec) else 0.0
        }

        return valid.sortedWith { a, b ->
            val da = off(a)
            val db = off(b)
            if (abs(da - db) > LYRICS_SAME_RECORDING_SEC) {
                da.compareTo(db)
            } else {
                val aSynced = a.syncedLyrics.isNotBlank()
                val bSynced = b.syncedLyrics.isNotBlank()
                if (aSynced != bSynced) {
                    if (aSynced) -1 else 1
                } else {
                    da.compareTo(db)
                }
            }
        }
    }

    private fun parseRowList(parsed: Any?): List<LrclibMatch> {
        val list = MiniJson.asList(parsed) ?: return emptyList()
        return list.mapNotNull { parseRow(it) }
    }

    private fun parseRow(item: Any?): LrclibMatch? {
        val map = MiniJson.asMap(item) ?: return null
        val id = MiniJson.asLong(map["id"]) ?: 0L
        if (id <= 0L) return null
        return LrclibMatch(
            id = id,
            trackName = MiniJson.asString(map["trackName"]) ?: "",
            artistName = MiniJson.asString(map["artistName"]) ?: "",
            albumName = MiniJson.asString(map["albumName"]) ?: "",
            durationSec = MiniJson.asDouble(map["duration"]) ?: 0.0,
            syncedLyrics = (MiniJson.asString(map["syncedLyrics"]) ?: "").replace("\r\n", "\n"),
            plainLyrics = (MiniJson.asString(map["plainLyrics"]) ?: "").replace("\r\n", "\n"),
            instrumental = MiniJson.asBoolean(map["instrumental"]) ?: false
        )
    }
}
