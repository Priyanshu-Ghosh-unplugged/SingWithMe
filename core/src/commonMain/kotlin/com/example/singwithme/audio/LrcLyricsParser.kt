package com.example.singwithme.audio

import kotlin.math.max

/**
 * SingWithMe — Synchronized Lyrics (LRC) & Whisper Transcription Parser
 *
 * Implements:
 * 1. Industry Standard LRC Regex Parsing:
 *    - Parses standard LRC format: `[mm:ss.xx] lyric text` or `[mm:ss.xxx] lyric text`
 *    - Computes exact millisecond timestamp: (Minutes * 60000) + (Seconds * 1000) + Milliseconds
 *    - Sorts lines chronologically
 *
 * 2. Whisper.cpp Segment Output Parsing:
 *    - Parses timestamps like `[00:05.000 --> 00:07.000] Word or lyric`
 *    - Maps directly to LyricLine data structure
 *
 * 3. Text export to canonical .LRC file format
 */
data class LyricLine(
    val timestampMs: Long,
    val text: String
) {
    val timestampSec: Int
        get() = (timestampMs / 1000L).toInt()
}

object LrcLyricsParser {

    private val LRC_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\](.*)""")
    private val WHISPER_REGEX = Regex("""\[(\d{1,2}):(\d{2})\.(\d{3})\s*-->\s*(\d{1,2}):(\d{2})\.(\d{3})\](.*)""")

    /**
     * Parses raw LRC string content or Whisper segment output into sorted LyricLine items.
     */
    fun parseLrc(rawContent: String, durationSec: Int = 180): List<LyricLine> {
        val lines = rawContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        val parsed = mutableListOf<LyricLine>()

        for (line in lines) {
            // Check Whisper segment first: [00:05.000 --> 00:07.000] lyric
            val whisperMatch = WHISPER_REGEX.matchEntire(line)
            if (whisperMatch != null) {
                val min = whisperMatch.groupValues[1].toLongOrNull() ?: 0L
                val sec = whisperMatch.groupValues[2].toLongOrNull() ?: 0L
                val ms = whisperMatch.groupValues[3].toLongOrNull() ?: 0L
                val text = whisperMatch.groupValues[7].trim()
                if (text.isNotEmpty()) {
                    val totalMs = (min * 60_000L) + (sec * 1000L) + ms
                    parsed.add(LyricLine(totalMs, text))
                }
                continue
            }

            // Check standard LRC format: [01:15.45] lyric text
            val lrcMatch = LRC_REGEX.matchEntire(line)
            if (lrcMatch != null) {
                val min = lrcMatch.groupValues[1].toLongOrNull() ?: 0L
                val sec = lrcMatch.groupValues[2].toLongOrNull() ?: 0L
                val msRaw = lrcMatch.groupValues[3]
                val ms = when (msRaw.length) {
                    1 -> (msRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (msRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> msRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = lrcMatch.groupValues[4].trim()
                if (text.isNotEmpty()) {
                    val totalMs = (min * 60_000L) + (sec * 1000L) + ms
                    parsed.add(LyricLine(totalMs, text))
                }
            }
        }

        if (parsed.isNotEmpty()) {
            return parsed.sortedBy { it.timestampMs }
        }

        // Fallback for plain lines without timestamps: distribute evenly
        val plainLines = lines.filter { !it.startsWith("[") && it.length > 1 }
        if (plainLines.isEmpty()) return emptyList()

        val startOffsetMs = 8_000L // 8s intro
        val availableMs = max(10_000L, (durationSec * 1000L) - startOffsetMs - 5000L)
        val intervalMs = max(3000L, availableMs / plainLines.size)

        return plainLines.mapIndexed { idx, text ->
            LyricLine(startOffsetMs + (idx * intervalMs), text)
        }
    }

    /**
     * Converts a list of timestampSec to text pairs into formatted .LRC text.
     */
    fun exportToLrcString(lines: List<Pair<Int, String>>, title: String, artist: String): String {
        val sb = StringBuilder()
        sb.appendLine("[ti:$title]")
        sb.appendLine("[ar:$artist]")
        sb.appendLine("[al:SingWithMe Karaoke]")
        for ((sec, text) in lines) {
            val m = sec / 60
            val s = sec % 60
            val mStr = if (m < 10) "0$m" else "$m"
            val sStr = if (s < 10) "0$s" else "$s"
            sb.appendLine("[$mStr:$sStr.00]$text")
        }
        return sb.toString()
    }
}
