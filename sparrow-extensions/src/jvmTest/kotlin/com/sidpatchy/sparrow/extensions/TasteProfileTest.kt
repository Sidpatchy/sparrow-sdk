package com.sidpatchy.sparrow.extensions

import com.sidpatchy.sparrow.opensubsonic.Credentials
import com.sidpatchy.sparrow.opensubsonic.OpenSubsonicClient
import com.sidpatchy.sparrow.opensubsonic.SubsonicException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.content.OutgoingContent
import io.ktor.http.parseQueryString
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TasteProfileTest {
    private val replay = SonicListeningEvent(
        eventId = "🎵".repeat(128), trackId = "recording&edition", listenedMs = 9_000,
        durationMs = 180_000, occurredAt = 1_800_000_000_000L, action = "skip",
        source = "replay", sessionId = "session-1", stationId = "station-3",
    )

    @Test
    fun reportAndRetryKeepTheOriginalObservations() = runBlocking {
        val bodies = mutableListOf<String>()
        HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/rest/reportSparrowListeningEvents.view", request.url.encodedPath)
            val form = parseQueryString((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
            assertEquals("key", form["apiKey"])
            bodies += requireNotNull(form["events"])
            if (bodies.size == 1) respond("""{"subsonic-response":{"status":"failed","error":{"code":0,"message":"try again"}}}""")
            else respond("""{"subsonic-response":{"status":"ok"}}""")
        }).use { http ->
            val api = SonicClient(OpenSubsonicClient("https://example.test", http, Credentials.ApiKey("key")))
            assertFailsWith<SubsonicException> { api.reportListeningEvents(listOf(replay)) }
            api.reportListeningEvents(listOf(replay))
        }
        assertEquals(2, bodies.size)
        assertEquals(bodies[0], bodies[1])
        assertEquals(listOf(replay), Json.decodeFromString<List<SonicListeningEvent>>(bodies[0]))
    }

    @Test
    fun readAndResetUseOnlyTheAuthenticatedListenersProfile() = runBlocking {
        val summary = SonicTasteProfile(11, 9, 2, 123_000, 11_000)
        val detailed = summary.copy(visualization = SonicTasteVisualization(
            tracks = listOf(SonicTasteTrack("1", "A song", "An artist", .7)),
            genres = listOf(SonicTasteGenre("Soul", 1.0))))
        val empty = SonicTasteProfile(0, 0, 0, 0, 0)
        HttpClient(MockEngine { request ->
            val result = when (request.url.encodedPath) {
                "/rest/getSparrowTasteProfile.view" -> {
                    assertEquals(HttpMethod.Get, request.method)
                    if (request.url.parameters["includeVisualization"] == "true") detailed else summary
                }
                "/rest/resetSparrowTasteProfile.view" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    empty
                }
                else -> error("Unexpected operation")
            }
            respond("""{"subsonic-response":{"status":"ok","tasteProfile":${Json.encodeToString(result)}}}""")
        }).use { http ->
            val api = SonicClient(OpenSubsonicClient("https://example.test", http, Credentials.ApiKey("key")))
            assertEquals(summary, api.tasteProfile())
            assertEquals(detailed, api.tasteProfileWithVisualization())
            assertEquals(empty, api.resetTasteProfile())
            assertFailsWith<IllegalArgumentException> { api.reportListeningEvents(listOf(replay.copy(action = "queued"))) }
            assertFailsWith<IllegalArgumentException> { api.reportListeningEvents(listOf(replay.copy(eventId = "a\nb"))) }
            assertFailsWith<IllegalArgumentException> { api.reportListeningEvents(List(129) { replay }) }
        }
        Unit
    }
}
