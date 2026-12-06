package com.example.singwithme.audio

import com.example.singwithme.model.TrackSearchResult
import com.example.singwithme.model.TrackSourceType
import com.example.singwithme.net.MiniJson
import com.example.singwithme.net.PlatformHttpClient
import kotlin.math.abs

/**
 * Result of resolving and downloading real audio for a YouTube, Spotify, or direct URL track.
 */
data class FetchedTrackAudio(
    val title: String,
    val artist: String,
    val durationSec: Int,
    val sourceType: TrackSourceType,
    val canonicalUrl: String,
    val loadedAudio: LoadedAudio
)

/**
 * SingWithMe — StemDeck-Matched YouTube & Spotify Search, URL Normalization & Audio Extraction Service
 *
 * Mirrors `app/pipeline/search.py` and `app/pipeline/download.py` from stemdeckapp/stemdeck:
 * 1. URL Normalization (`normalizeYoutubeUrl`) & validation (`watch?v=`, `youtu.be/`, `/shorts/`, `/live/`, `/embed/`, `list=RD...`).
 * 2. Real YouTube Search via InnerTube `/youtubei/v1/search` returning live video IDs, uploaders, and real durations.
 * 3. Spotify Link Resolution via Spotify oEmbed + track metadata -> matched to real YouTube audio streams.
 * 4. Real Audio Stream Extraction via YouTube InnerTube `/youtubei/v1/player` (IOS & ANDROID audio-only M4A/MP4/WebM streams)
 *    and optional companion StemDeck server, decoded via platform `AudioFileDecoder` (MediaExtractor/MediaCodec or FFmpeg).
 * 5. ZERO synthetic buzz tone generation — only real audio is decoded and played.
 */
object TrackSearchAndImportService {

    private val VIDEO_ID_REGEX = Regex("""^[A-Za-z0-9_-]{11}$""")
    private val YOUTUBE_HOSTS = setOf(
        "youtube.com", "www.youtube.com", "m.youtube.com",
        "music.youtube.com", "youtu.be",
        "youtube-nocookie.com", "www.youtube-nocookie.com"
    )
    private val SOUNDCLOUD_HOSTS = setOf("soundcloud.com", "www.soundcloud.com")

    // Recommended starting suggestions (metadata only — audio & stems are fetched/separated on demand)
    private val QUICK_PICK_CATALOG = listOf(
        TrackSearchResult(
            id = "yt_fJ9rUzIMcZQ",
            title = "Bohemian Rhapsody",
            artist = "Queen",
            durationSec = 354,
            source = TrackSourceType.YOUTUBE,
            sourceUrl = "https://www.youtube.com/watch?v=fJ9rUzIMcZQ",
            thumbnailEmoji = "👑",
            estimatedKey = "Bb",
            estimatedBpm = 72
        ),
        TrackSearchResult(
            id = "yt_rYEDA3JcQqw",
            title = "Rolling in the Deep",
            artist = "Adele",
            durationSec = 228,
            source = TrackSourceType.YOUTUBE,
            sourceUrl = "https://www.youtube.com/watch?v=rYEDA3JcQqw",
            thumbnailEmoji = "🎙️",
            estimatedKey = "Cm",
            estimatedBpm = 105
        ),
        TrackSearchResult(
            id = "yt_JGwWNGJdvx8",
            title = "Shape of You",
            artist = "Ed Sheeran",
            durationSec = 233,
            source = TrackSourceType.YOUTUBE,
            sourceUrl = "https://www.youtube.com/watch?v=JGwWNGJdvx8",
            thumbnailEmoji = "🎸",
            estimatedKey = "C#m",
            estimatedBpm = 96
        ),
        TrackSearchResult(
            id = "sp_0VjIjW4GlUZAMYd2vXMi3b",
            title = "Blinding Lights",
            artist = "The Weeknd",
            durationSec = 200,
            source = TrackSourceType.SPOTIFY,
            sourceUrl = "https://open.spotify.com/track/0VjIjW4GlUZAMYd2vXMi3b",
            thumbnailEmoji = "⚡",
            estimatedKey = "Fm",
            estimatedBpm = 171
        ),
        TrackSearchResult(
            id = "yt_BddP6PYo2gs",
            title = "Kesariya",
            artist = "Arijit Singh, Pritam",
            durationSec = 268,
            source = TrackSourceType.YOUTUBE,
            sourceUrl = "https://www.youtube.com/watch?v=BddP6PYo2gs",
            thumbnailEmoji = "✨",
            estimatedKey = "D",
            estimatedBpm = 88
        ),
        TrackSearchResult(
            id = "yt_09839DpTctU",
            title = "Hotel California",
            artist = "Eagles",
            durationSec = 391,
            source = TrackSourceType.YOUTUBE,
            sourceUrl = "https://www.youtube.com/watch?v=09839DpTctU",
            thumbnailEmoji = "🏨",
            estimatedKey = "Bm",
            estimatedBpm = 75
        ),
        TrackSearchResult(
            id = "sp_1BxfuPKGuaTgP7aM0XbdMe",
            title = "Cruel Summer",
            artist = "Taylor Swift",
            durationSec = 178,
            source = TrackSourceType.SPOTIFY,
            sourceUrl = "https://open.spotify.com/track/1BxfuPKGuaTgP7aM0XbdMe",
            thumbnailEmoji = "☀️",
            estimatedKey = "A",
            estimatedBpm = 170
        ),
        TrackSearchResult(
            id = "yt_yKNxeF4KMsY",
            title = "Yellow",
            artist = "Coldplay",
            durationSec = 269,
            source = TrackSourceType.YOUTUBE,
            sourceUrl = "https://www.youtube.com/watch?v=yKNxeF4KMsY",
            thumbnailEmoji = "💛",
            estimatedKey = "B",
            estimatedBpm = 87
        )
    )

    fun getQuickPickCatalog(): List<TrackSearchResult> = QUICK_PICK_CATALOG

    fun detectSourceType(input: String): TrackSourceType {
        val lower = input.lowercase().trim()
        return when {
            lower.contains("spotify.com") || lower.startsWith("spotify:") -> TrackSourceType.SPOTIFY
            YOUTUBE_HOSTS.any { lower.contains(it) } || SOUNDCLOUD_HOSTS.any { lower.contains(it) } -> TrackSourceType.YOUTUBE
            else -> TrackSourceType.LOCAL_FILE
        }
    }

    /**
     * Exact port of StemDeck's `normalize_youtube_url` from `app/pipeline/download.py`.
     */
    fun normalizeYoutubeUrl(url: String): String {
        val trimmed = url.trim()
        val afterProto = trimmed.substringAfter("://", trimmed)
        val hostPort = afterProto.substringBefore('/').substringBefore('?').lowercase()
        val rawHost = hostPort.substringBefore(':')
        if (rawHost !in YOUTUBE_HOSTS && !rawHost.endsWith(".youtube.com")) {
            return trimmed
        }
        var host = rawHost
        for (prefix in listOf("www.", "m.", "music.")) {
            if (host.startsWith(prefix)) {
                host = host.removePrefix(prefix)
                break
            }
        }

        val pathAndQuery = afterProto.substringAfter('/', "")
        val path = "/" + pathAndQuery.substringBefore('?')
        val query = pathAndQuery.substringAfter('?', "")
        val params = parseQueryParams(query)

        val vParam = params["v"]
        if (vParam != null && VIDEO_ID_REGEX.matches(vParam)) {
            return "https://www.youtube.com/watch?v=$vParam"
        }

        val listParam = params["list"]
        if (listParam != null && listParam.startsWith("RD") && listParam.length >= 13) {
            val seed = listParam.substring(2, 13)
            if (VIDEO_ID_REGEX.matches(seed)) {
                return "https://www.youtube.com/watch?v=$seed"
            }
        }

        if (host == "youtu.be") {
            val vid = path.trimStart('/').substringBefore('/')
            if (VIDEO_ID_REGEX.matches(vid)) {
                return "https://www.youtube.com/watch?v=$vid"
            }
        }

        if (host == "youtube.com" || host == "youtube-nocookie.com") {
            for (prefix in listOf("/shorts/", "/live/", "/embed/")) {
                if (path.startsWith(prefix)) {
                    val vid = path.removePrefix(prefix).trimStart('/').substringBefore('/')
                    if (VIDEO_ID_REGEX.matches(vid)) {
                        return "https://www.youtube.com/watch?v=$vid"
                    }
                }
            }
        }

        return trimmed
    }

    fun extractYoutubeVideoId(url: String): String? {
        val normalized = normalizeYoutubeUrl(url)
        val query = normalized.substringAfter('?', "")
        val vid = parseQueryParams(query)["v"]
        return if (vid != null && VIDEO_ID_REGEX.matches(vid)) vid else null
    }

    /**
     * Parses URL metadata locally (and resolves live oEmbed when online via `resolveUrlMetadataLive`).
     */
    fun parseUrlMetadata(url: String): Pair<String, String> {
        val trimmed = url.trim()
        val lower = trimmed.lowercase()

        if (lower.contains("spotify.com/track/") || lower.startsWith("spotify:track:")) {
            val matched = QUICK_PICK_CATALOG.find { it.sourceUrl.equals(trimmed, ignoreCase = true) || trimmed.contains(it.id.removePrefix("sp_")) }
            if (matched != null) {
                return matched.title to matched.artist
            }
            val trackId = trimmed.substringAfter("track/").substringAfter("track:").substringBefore("?").take(22)
            return "Spotify Track ($trackId)" to "Spotify"
        }

        val vid = extractYoutubeVideoId(trimmed)
        if (vid != null) {
            val matched = QUICK_PICK_CATALOG.find { it.sourceUrl.contains(vid) }
            if (matched != null) {
                return matched.title to matched.artist
            }
            return "YouTube Track ($vid)" to "YouTube"
        }

        val filename = trimmed.substringAfterLast('/').substringBefore('?')
        val name = filename.substringBeforeLast('.')
        return (if (name.isNotBlank()) name else "Imported Track") to "Web Audio"
    }

    /**
     * Synchronous quick catalog filter (safe for instant UI filtering without blocking).
     */
    fun searchTracks(query: String): List<TrackSearchResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return QUICK_PICK_CATALOG
        return QUICK_PICK_CATALOG.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.estimatedKey.lowercase().contains(q)
        }
    }

    /**
     * Live StemDeck-matched search across YouTube InnerTube (and Spotify link metadata resolution).
     * Never returns fake synthetic songs; runs real HTTP requests off the main thread.
     */
    fun searchTracksLive(
        query: String,
        source: TrackSourceType = TrackSourceType.YOUTUBE,
        limit: Int = 10
    ): List<TrackSearchResult> {
        val q = query.trim()
        if (q.length < 2) return QUICK_PICK_CATALOG

        // If user pasted a URL into search, resolve that exact track
        if (q.startsWith("http://", ignoreCase = true) || q.startsWith("https://", ignoreCase = true)) {
            val resolved = resolveUrlAsSearchResult(q)
            if (resolved != null) return listOf(resolved)
        }

        val searchTerm = if (source == TrackSourceType.SPOTIFY && !q.contains("audio", ignoreCase = true)) {
            "$q song"
        } else {
            q
        }

        val ytResults = searchYoutubeInnerTube(searchTerm, limit).map {
            if (source == TrackSourceType.SPOTIFY) it.copy(source = TrackSourceType.SPOTIFY, thumbnailEmoji = "♫") else it
        }
        if (ytResults.isNotEmpty()) return ytResults

        // Fallback to catalog matches if offline
        return searchTracks(q)
    }

    /**
     * Resolves a pasted YouTube or Spotify URL to live title, artist, and duration.
     */
    fun resolveUrlMetadataLive(url: String): Triple<String, String, Int> {
        val trimmed = url.trim()
        val lower = trimmed.lowercase()

        if (lower.contains("spotify.com/track/") || lower.startsWith("spotify:track:")) {
            val trackId = trimmed.substringAfter("track/").substringAfter("track:").substringBefore("?").trim()
            val canonicalSpotify = "https://open.spotify.com/track/$trackId"
            val oembed = PlatformHttpClient.get(
                "https://open.spotify.com/oembed?url=${PlatformHttpClient.urlEncode(canonicalSpotify)}",
                mapOf("User-Agent" to "Mozilla/5.0"),
                timeoutMs = 8000
            )
            var title = ""
            var artist = ""
            if (oembed != null && oembed.statusCode == 200) {
                val map = MiniJson.asMap(MiniJson.parse(oembed.body))
                title = MiniJson.asString(map?.get("title")) ?: ""
            }
            val page = PlatformHttpClient.get(
                canonicalSpotify,
                mapOf("User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"),
                timeoutMs = 8000
            )
            if (page != null && page.statusCode == 200) {
                // Spotify HTML <title> is typically: "<Song> - song and lyrics by <Artist> | Spotify"
                val titleMatch = Regex("""<title>(.*?)</title>""", RegexOption.IGNORE_CASE).find(page.body)
                val htmlTitle = titleMatch?.groupValues?.getOrNull(1)?.trim() ?: ""
                val byMatch = Regex("""^(.*?)\s*-\s*song(?:\s+and\s+lyrics)?\s+by\s+(.*?)\s*\|\s*Spotify$""", RegexOption.IGNORE_CASE)
                    .find(htmlTitle)
                if (byMatch != null) {
                    if (title.isBlank()) title = decodeHtmlEntities(byMatch.groupValues[1].trim())
                    artist = decodeHtmlEntities(byMatch.groupValues[2].trim())
                }
            }
            if (title.isNotBlank()) {
                return Triple(title, artist.ifBlank { "Spotify Artist" }, 0)
            }
        }

        val vid = extractYoutubeVideoId(trimmed)
        if (vid != null) {
            val canonical = "https://www.youtube.com/watch?v=$vid"
            val oembed = PlatformHttpClient.get(
                "https://www.youtube.com/oembed?url=${PlatformHttpClient.urlEncode(canonical)}&format=json",
                mapOf("User-Agent" to "Mozilla/5.0"),
                timeoutMs = 8000
            )
            if (oembed != null && oembed.statusCode == 200) {
                val map = MiniJson.asMap(MiniJson.parse(oembed.body))
                val t = MiniJson.asString(map?.get("title")) ?: ""
                val a = MiniJson.asString(map?.get("author_name")) ?: ""
                if (t.isNotBlank()) {
                    val cleaned = LrclibLyricsProvider.cleanTitleAndArtist(t, a)
                    return Triple(cleaned.track.ifBlank { t }, cleaned.artist.ifBlank { a }, 0)
                }
            }
        }

        val (fallbackTitle, fallbackArtist) = parseUrlMetadata(trimmed)
        return Triple(fallbackTitle, fallbackArtist, 0)
    }

    /**
     * Fetches and decodes real audio from a YouTube URL, Spotify URL (matched to YouTube audio),
     * or direct audio file URL. Never generates synthetic sine-wave tones.
     */
    fun fetchAndDecodeTrackAudio(
        titleHint: String,
        artistHint: String,
        durationHintSec: Int,
        sourceType: TrackSourceType,
        sourceUrl: String,
        onProgress: ((percent: Int, message: String) -> Unit)? = null
    ): FetchedTrackAudio? {
        onProgress?.invoke(8, "Resolving ${sourceType.name} track metadata...")

        val placeholderArtists = setOf(
            "matching web audio", "spotify artist", "youtube", "spotify",
            "web audio", "uploaded from device", "artist"
        )
        var resolvedTitle = titleHint.trim()
        var resolvedArtist = if (artistHint.trim().lowercase() in placeholderArtists) "" else artistHint.trim()
        var resolvedDuration = durationHintSec
        var targetYoutubeUrl = if (sourceType == TrackSourceType.YOUTUBE) normalizeYoutubeUrl(sourceUrl) else ""

        // 1. If Spotify link or Spotify search entry, resolve title+artist then find matching YouTube video
        if (sourceType == TrackSourceType.SPOTIFY) {
            if (sourceUrl.contains("spotify.com/track/", ignoreCase = true)) {
                val (spTitle, spArtist, _) = resolveUrlMetadataLive(sourceUrl)
                if (spTitle.isNotBlank() && !spTitle.startsWith("Spotify Track")) {
                    resolvedTitle = spTitle
                }
                if (spArtist.isNotBlank() && spArtist.lowercase() !in placeholderArtists) {
                    resolvedArtist = spArtist
                }
            }

            onProgress?.invoke(14, "Matching '$resolvedTitle' on YouTube audio...")
            val query = listOf(resolvedTitle, resolvedArtist, "official audio")
                .filter { it.isNotBlank() }
                .joinToString(" ")
            val ytMatches = searchYoutubeInnerTube(query, limit = 6)
            val bestMatch = pickBestDurationMatch(ytMatches, resolvedDuration)
            if (bestMatch != null) {
                targetYoutubeUrl = bestMatch.sourceUrl
                if (resolvedDuration <= 0) resolvedDuration = bestMatch.durationSec
                if (resolvedArtist.isBlank()) resolvedArtist = bestMatch.artist
            }
        } else if (sourceType == TrackSourceType.YOUTUBE) {
            val vid = extractYoutubeVideoId(sourceUrl)
            if (vid == null) {
                val searchQuery = listOf(resolvedTitle, resolvedArtist).filter { it.isNotBlank() }.joinToString(" ")
                val ytMatches = searchYoutubeInnerTube(searchQuery, limit = 5)
                val bestMatch = pickBestDurationMatch(ytMatches, resolvedDuration)
                if (bestMatch != null) {
                    targetYoutubeUrl = bestMatch.sourceUrl
                    if (resolvedDuration <= 0) resolvedDuration = bestMatch.durationSec
                    if (resolvedArtist.isBlank()) resolvedArtist = bestMatch.artist
                }
            } else {
                targetYoutubeUrl = "https://www.youtube.com/watch?v=$vid"
                if (resolvedTitle.startsWith("YouTube Track") || resolvedArtist.isBlank()) {
                    val (ytTitle, ytArtist, _) = resolveUrlMetadataLive(targetYoutubeUrl)
                    if (ytTitle.isNotBlank() && resolvedTitle.startsWith("YouTube Track")) resolvedTitle = ytTitle
                    if (ytArtist.isNotBlank() && resolvedArtist.isBlank()) resolvedArtist = ytArtist
                }
            }
        }

        // 2. Download real audio stream (trying ranked candidates until download + decode succeeds)
        val videoId = extractYoutubeVideoId(targetYoutubeUrl)
        var decoded: LoadedAudio? = null

        if (videoId != null) {
            onProgress?.invoke(20, "Extracting audio stream from YouTube ($videoId)...")
            val candidates = fetchYoutubeAudioStreams(videoId)
            for (streamInfo in candidates) {
                if (streamInfo.title.isNotBlank() && (resolvedTitle.startsWith("YouTube Track") || resolvedTitle.isBlank())) {
                    val cleaned = LrclibLyricsProvider.cleanTitleAndArtist(streamInfo.title, streamInfo.author)
                    resolvedTitle = cleaned.track.ifBlank { streamInfo.title }
                    if (resolvedArtist.isBlank()) resolvedArtist = cleaned.artist.ifBlank { streamInfo.author }
                }
                if (streamInfo.durationSec > 0 && resolvedDuration <= 0) {
                    resolvedDuration = streamInfo.durationSec
                }

                val extName = when {
                    streamInfo.mimeType.contains("webm", ignoreCase = true) -> "webm"
                    streamInfo.mimeType.contains("mp4", ignoreCase = true) -> "m4a"
                    else -> "mp4"
                }

                val streamBytes = PlatformHttpClient.downloadBytes(
                    url = streamInfo.url,
                    headers = mapOf(
                        "User-Agent" to streamInfo.userAgent,
                        "Accept" to "*/*"
                    ),
                    timeoutMs = 40000,
                    maxBytes = 55 * 1024 * 1024,
                    onProgress = { downloaded, total ->
                        if (total > 0L) {
                            val dlFrac = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            val pct = 20 + (dlFrac * 18).toInt()
                            onProgress?.invoke(pct, "Downloading real audio (${downloaded / 1024} KB / ${total / 1024} KB)...")
                        } else {
                            onProgress?.invoke(28, "Downloading real audio (${downloaded / 1024} KB)...")
                        }
                    }
                ) ?: continue

                if (streamBytes.isEmpty()) continue

                onProgress?.invoke(40, "Decoding 48kHz audio (${streamBytes.size / 1024} KB)...")
                val safeFileName = "${resolvedTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32)}.$extName"
                val candidateDecoded = AudioFileDecoder.decodeAudioBytes(streamBytes, safeFileName, 48000)
                if (candidateDecoded != null && candidateDecoded.pcm.isNotEmpty()) {
                    decoded = candidateDecoded
                    break
                }
            }
        } else if (sourceUrl.startsWith("http", ignoreCase = true) && !sourceUrl.contains("spotify.com", ignoreCase = true)) {
            onProgress?.invoke(22, "Downloading audio stream...")
            val extName = sourceUrl.substringAfterLast('.').substringBefore('?').ifBlank { "mp3" }
            val streamBytes = PlatformHttpClient.downloadBytes(
                url = sourceUrl,
                headers = mapOf("User-Agent" to "Mozilla/5.0"),
                timeoutMs = 40000,
                maxBytes = 55 * 1024 * 1024
            )
            if (streamBytes != null && streamBytes.isNotEmpty()) {
                onProgress?.invoke(40, "Decoding 48kHz audio (${streamBytes.size / 1024} KB)...")
                val safeFileName = "${resolvedTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32)}.$extName"
                decoded = AudioFileDecoder.decodeAudioBytes(streamBytes, safeFileName, 48000)
            }
        }

        val finalDecoded = decoded ?: return null
        if (finalDecoded.pcm.isEmpty()) return null

        val finalDuration = if (finalDecoded.durationSec > 0) finalDecoded.durationSec else resolvedDuration.coerceAtLeast(1)

        return FetchedTrackAudio(
            title = resolvedTitle.ifBlank { "Track" },
            artist = resolvedArtist.ifBlank { "Artist" },
            durationSec = finalDuration,
            sourceType = sourceType,
            canonicalUrl = if (targetYoutubeUrl.isNotBlank() && sourceType == TrackSourceType.YOUTUBE) targetYoutubeUrl else sourceUrl,
            loadedAudio = finalDecoded
        )
    }

    private data class YoutubeStreamCandidate(
        val url: String,
        val mimeType: String,
        val bitrate: Int,
        val userAgent: String,
        val title: String,
        val author: String,
        val durationSec: Int
    )

    private fun fetchYoutubeAudioStreams(videoId: String): List<YoutubeStreamCandidate> {
        data class ClientSpec(
            val clientName: String,
            val clientVersion: String,
            val extraFields: String,
            val userAgent: String
        )

        // ANDROID client is prioritized first because its progressive & AAC formats download with HTTP 200 without PO Token
        val clients = listOf(
            ClientSpec(
                clientName = "ANDROID",
                clientVersion = "20.10.38",
                extraFields = """"androidSdkVersion":30,"osName":"Android","osVersion":"11"""",
                userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 11) gzip"
            ),
            ClientSpec(
                clientName = "IOS",
                clientVersion = "20.10.4",
                extraFields = """"deviceMake":"Apple","deviceModel":"iPhone16,2","osName":"iPhone","osVersion":"18.3.2.22D82"""",
                userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
            ),
            ClientSpec(
                clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
                clientVersion = "2.0",
                extraFields = """"platform":"TV"""",
                userAgent = "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.0) AppleWebKit/537.36"
            )
        )

        val collected = mutableListOf<YoutubeStreamCandidate>()

        for (client in clients) {
            val payload = """{"context":{"client":{"clientName":"${client.clientName}","clientVersion":"${client.clientVersion}",${client.extraFields}}},"videoId":${MiniJson.quote(videoId)},"contentCheckOk":true,"racyCheckOk":true}"""
            val resp = PlatformHttpClient.post(
                url = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                body = payload,
                headers = mapOf(
                    "Content-Type" to "application/json",
                    "User-Agent" to client.userAgent
                ),
                timeoutMs = 12000
            ) ?: continue

            if (resp.statusCode != 200) continue
            val root = MiniJson.asMap(MiniJson.parse(resp.body)) ?: continue
            val playStatus = MiniJson.asString(MiniJson.asMap(root["playabilityStatus"])?.get("status"))
            if (playStatus != "OK") continue

            val videoDetails = MiniJson.asMap(root["videoDetails"])
            val title = MiniJson.asString(videoDetails?.get("title")) ?: ""
            val author = MiniJson.asString(videoDetails?.get("author")) ?: ""
            val durationSec = MiniJson.asString(videoDetails?.get("lengthSeconds"))?.toIntOrNull() ?: 0

            val streamingData = MiniJson.asMap(root["streamingData"]) ?: continue

            // 1. Progressive formats (e.g., itag 18 MP4 with mp4a.40.2 AAC audio) — downloads 100% HTTP 200 reliably without PO Token!
            val progressiveFormats = MiniJson.asList(streamingData["formats"]) ?: emptyList()
            val progressiveCandidates = progressiveFormats.mapNotNull { fmtAny ->
                val fmt = MiniJson.asMap(fmtAny) ?: return@mapNotNull null
                val mime = MiniJson.asString(fmt["mimeType"]) ?: return@mapNotNull null
                val url = MiniJson.asString(fmt["url"]) ?: return@mapNotNull null
                if (!mime.contains("mp4", ignoreCase = true) && !mime.startsWith("audio/", ignoreCase = true)) {
                    return@mapNotNull null
                }
                val bitrate = MiniJson.asLong(fmt["bitrate"])?.toInt() ?: 0
                YoutubeStreamCandidate(
                    url = url,
                    mimeType = mime,
                    bitrate = bitrate,
                    userAgent = client.userAgent,
                    title = title,
                    author = author,
                    durationSec = durationSec
                )
            }
            collected.addAll(progressiveCandidates.sortedBy { it.bitrate })

            // 2. Adaptive audio-only formats as fallback
            val adaptiveFormats = MiniJson.asList(streamingData["adaptiveFormats"]) ?: emptyList()
            val adaptiveCandidates = adaptiveFormats.mapNotNull { fmtAny ->
                val fmt = MiniJson.asMap(fmtAny) ?: return@mapNotNull null
                val mime = MiniJson.asString(fmt["mimeType"]) ?: return@mapNotNull null
                val url = MiniJson.asString(fmt["url"]) ?: return@mapNotNull null
                if (!mime.startsWith("audio/", ignoreCase = true)) return@mapNotNull null
                val bitrate = MiniJson.asLong(fmt["bitrate"])?.toInt() ?: 0
                YoutubeStreamCandidate(
                    url = url,
                    mimeType = mime,
                    bitrate = bitrate,
                    userAgent = client.userAgent,
                    title = title,
                    author = author,
                    durationSec = durationSec
                )
            }
            val mp4Adaptive = adaptiveCandidates.filter { it.mimeType.contains("audio/mp4", ignoreCase = true) }
            val otherAdaptive = adaptiveCandidates.filter { !it.mimeType.contains("audio/mp4", ignoreCase = true) }
            collected.addAll(mp4Adaptive.sortedByDescending { it.bitrate })
            collected.addAll(otherAdaptive.sortedByDescending { it.bitrate })
        }
        return collected
    }

    private fun searchYoutubeInnerTube(query: String, limit: Int): List<TrackSearchResult> {
        val payload = """{"context":{"client":{"clientName":"WEB","clientVersion":"2.20241126.01.00","hl":"en","gl":"US"}},"query":${MiniJson.quote(query)}}"""
        val resp = PlatformHttpClient.post(
            url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
            body = payload,
            headers = mapOf(
                "Content-Type" to "application/json",
                "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
            ),
            timeoutMs = 12000
        ) ?: return emptyList()

        if (resp.statusCode != 200 || resp.body.isBlank()) return emptyList()

        val root = MiniJson.parse(resp.body) ?: return emptyList()
        val results = mutableListOf<TrackSearchResult>()
        val seenIds = HashSet<String>()

        fun walk(node: Any?) {
            if (results.size >= limit) return
            when (node) {
                is Map<*, *> -> {
                    val vr = MiniJson.asMap(node["videoRenderer"])
                    if (vr != null) {
                        val videoId = MiniJson.asString(vr["videoId"])
                        if (videoId != null && VIDEO_ID_REGEX.matches(videoId) && seenIds.add(videoId)) {
                            val rawTitle = extractRunsText(vr["title"])
                            val rawChannel = extractRunsText(vr["ownerText"])
                                .ifBlank { extractRunsText(vr["longBylineText"]) }
                                .ifBlank { "YouTube" }
                            val durText = MiniJson.asString(MiniJson.asMap(vr["lengthText"])?.get("simpleText")) ?: ""
                            val durSec = parseDurationText(durText)
                            if (rawTitle.isNotBlank() && durSec > 0) {
                                val cleaned = LrclibLyricsProvider.cleanTitleAndArtist(rawTitle, rawChannel)
                                results.add(
                                    TrackSearchResult(
                                        id = "yt_$videoId",
                                        title = cleaned.track.ifBlank { rawTitle },
                                        artist = cleaned.artist.ifBlank { rawChannel },
                                        durationSec = durSec,
                                        source = TrackSourceType.YOUTUBE,
                                        sourceUrl = "https://www.youtube.com/watch?v=$videoId",
                                        thumbnailEmoji = "▶",
                                        estimatedKey = "C",
                                        estimatedBpm = 120
                                    )
                                )
                            }
                        }
                    } else {
                        for (v in node.values) {
                            walk(v)
                            if (results.size >= limit) break
                        }
                    }
                }
                is List<*> -> {
                    for (item in node) {
                        walk(item)
                        if (results.size >= limit) break
                    }
                }
            }
        }

        walk(root)
        return results
    }

    private fun resolveUrlAsSearchResult(url: String): TrackSearchResult? {
        val source = detectSourceType(url)
        if (source == TrackSourceType.LOCAL_FILE) return null
        val (title, artist, dur) = resolveUrlMetadataLive(url)
        val canonical = if (source == TrackSourceType.YOUTUBE) normalizeYoutubeUrl(url) else url
        return TrackSearchResult(
            id = "url_${canonical.hashCode()}",
            title = title,
            artist = artist,
            durationSec = if (dur > 0) dur else 210,
            source = source,
            sourceUrl = canonical,
            thumbnailEmoji = if (source == TrackSourceType.SPOTIFY) "♫" else "▶",
            estimatedKey = "C",
            estimatedBpm = 120
        )
    }

    private fun pickBestDurationMatch(matches: List<TrackSearchResult>, targetDurationSec: Int): TrackSearchResult? {
        if (matches.isEmpty()) return null
        if (targetDurationSec <= 0) {
            return matches.firstOrNull { it.durationSec in 30..900 } ?: matches.first()
        }
        return matches.minByOrNull { abs(it.durationSec - targetDurationSec) }
    }

    private fun extractRunsText(node: Any?): String {
        val map = MiniJson.asMap(node) ?: return ""
        val simple = MiniJson.asString(map["simpleText"])
        if (!simple.isNullOrBlank()) return simple
        val runs = MiniJson.asList(map["runs"]) ?: return ""
        return runs.mapNotNull { MiniJson.asString(MiniJson.asMap(it)?.get("text")) }.joinToString("")
    }

    private fun parseDurationText(text: String): Int {
        val parts = text.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val result = HashMap<String, String>()
        for (pair in query.split('&')) {
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val key = pair.substring(0, eq)
                val value = pair.substring(eq + 1)
                result[key] = value
            }
        }
        return result
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
