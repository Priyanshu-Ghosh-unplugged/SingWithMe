package com.example.singwithme

import com.example.singwithme.audio.LrclibLyricsProvider
import com.example.singwithme.audio.TrackSearchAndImportService
import com.example.singwithme.model.TrackSourceType
import com.example.singwithme.net.MiniJson
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * Entry point for the companion SingWithMe StemDeck Ktor Netty server on port 8080.
 */
fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

/**
 * Configures Ktor HTTP routes for health diagnostics, live YouTube/Spotify track search,
 * and synchronized LRCLIB lyric lookups backed by shared `:core` multiplatform services.
 */
fun Application.module() {
    routing {
        get("/") {
            call.respondText(sayHello("SingWithMe StemDeck Server"))
        }

        get("/api/health") {
            call.respondText(
                """{"status":"ok","engine":"demucs-6stem-hpss","lyrics":"lrclib"}""",
                ContentType.Application.Json
            )
        }

        get("/api/search") {
            val q = call.request.queryParameters["q"] ?: ""
            val src = when (call.request.queryParameters["source"]?.uppercase()) {
                "SPOTIFY" -> TrackSourceType.SPOTIFY
                else -> TrackSourceType.YOUTUBE
            }
            val limit = call.request.queryParameters["limit"]?.toIntOrNull()?.coerceIn(1, 20) ?: 10
            val results = TrackSearchAndImportService.searchTracksLive(q, src, limit)
            val jsonItems = results.joinToString(",") { r ->
                """{"id":${MiniJson.quote(r.id)},"title":${MiniJson.quote(r.title)},"artist":${MiniJson.quote(r.artist)},"durationSec":${r.durationSec},"source":${MiniJson.quote(r.source.name)},"url":${MiniJson.quote(r.sourceUrl)}}"""
            }
            call.respondText("[$jsonItems]", ContentType.Application.Json)
        }

        get("/api/lyrics") {
            val title = call.request.queryParameters["title"] ?: ""
            val artist = call.request.queryParameters["artist"] ?: ""
            val duration = call.request.queryParameters["duration"]?.toIntOrNull() ?: 0
            val lines = LrclibLyricsProvider.resolveSyncedLyrics(title, artist, duration)
            val jsonLines = lines.joinToString(",") { (sec, text) ->
                """{"t":$sec,"line":${MiniJson.quote(text)}}"""
            }
            call.respondText("[$jsonLines]", ContentType.Application.Json)
        }
    }
}
