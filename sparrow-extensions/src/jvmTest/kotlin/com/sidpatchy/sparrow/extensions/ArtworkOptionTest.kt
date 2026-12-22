package com.sidpatchy.sparrow.extensions

import com.sidpatchy.sparrow.opensubsonic.Credentials
import com.sidpatchy.sparrow.opensubsonic.OpenSubsonicClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.content.OutgoingContent
import io.ktor.http.parseQueryString
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArtworkOptionTest {
    @Test
    fun portraitScanRequestsOnlyArtistArtworkAndOmitsTheItemId() = runBlocking {
        HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/rest/refreshSparrowMetadata.view", request.url.encodedPath)
            val form = parseQueryString((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
            assertEquals("portraits", form["scope"])
            assertEquals("true", form["artworkOnly"])
            assertNull(form["id"])
            assertNull(form["bandcampUrl"])
            respond("""{"subsonic-response":{"status":"ok","scanStatus":{"scanning":true,"operation":"metadata"}}}""")
        }).use { http ->
            val api = SparrowClient(OpenSubsonicClient("https://example.test", http, Credentials.ApiKey("key")))
            assertTrue(api.findMissingArtistPortraits().scanning)
        }
    }

    @Test
    fun metadataReadsSourcePixelsAndOlderChoicesWithoutDimensions() = runBlocking {
        HttpClient(MockEngine { request ->
            assertEquals("/rest/getSparrowMetadata.view", request.url.encodedPath)
            respond("""{"subsonic-response":{"status":"ok","metadata":{
                "scope":"artist","id":"a","fields":{},"artworkOptions":[
                    {"id":"1","label":"Photo","source":"web","coverArt":"option:1","width":2400,"height":1600,
                     "cachedWidth":1000,"cachedHeight":666,"current":true},
                    {"id":"2","label":"Legacy","source":"web","coverArt":"option:2"},
                    {"id":"3","label":"Cached","source":"web","coverArt":"option:3","cachedWidth":320,"cachedHeight":320}
                ]}}}""")
        }).use { http ->
            val api = SparrowClient(OpenSubsonicClient("https://example.test", http, Credentials.ApiKey("key")))
            assertEquals(
                listOf(
                    ArtworkOption("1", "Photo", "web", "option:1", 2400, 1600, 1000, 666, current = true),
                    ArtworkOption("2", "Legacy", "web", "option:2"),
                    ArtworkOption("3", "Cached", "web", "option:3", cachedWidth = 320, cachedHeight = 320),
                ),
                api.metadata("artist", "a").artworkOptions,
            )
        }
    }
}
