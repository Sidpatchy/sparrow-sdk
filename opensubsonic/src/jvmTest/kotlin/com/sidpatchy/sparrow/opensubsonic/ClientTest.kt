package com.sidpatchy.sparrow.opensubsonic

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.content.OutgoingContent
import io.ktor.http.parseQueryString
import java.security.MessageDigest
import kotlin.test.*
import kotlinx.coroutines.runBlocking

class ClientTest {
    @Test
    fun artworkRevalidationKeepsTheExistingBinaryApi() = runBlocking {
        val tag = "\"cover-revision\""
        val bytes = byteArrayOf(1, 2, 3)
        val engine = MockEngine { request ->
            assertEquals("cover", request.url.parameters["id"])
            assertEquals("128", request.url.parameters["size"])
            val headers = headersOf(HttpHeaders.ETag, tag)
            if (request.headers[HttpHeaders.IfNoneMatch] == tag)
                respond("", HttpStatusCode.NotModified, headers)
            else respond(bytes, HttpStatusCode.OK, headers)
        }
        HttpClient(engine).use { http ->
            val client = OpenSubsonicClient("https://example.test", http, Credentials.ApiKey("test"))
            assertContentEquals(bytes, client.coverArt("cover", 128))
            val response = client.coverArtResponse("cover", 128)
            assertContentEquals(bytes, response.bytes)
            assertEquals(tag, response.etag)
            val unchanged = client.coverArtResponse("cover", 128, tag)
            assertNull(unchanged.bytes)
            assertEquals(tag, unchanged.etag)
        }
    }

    @Test
    fun signedPasswordsAndProtocolErrors() = runBlocking {
        val engine = MockEngine { request ->
            assertEquals("/music/rest/ping.view", request.url.encodedPath)
            assertEquals("a+b", request.url.parameters["u"])
            assertNull(request.url.parameters["p"])
            val salt = assertNotNull(request.url.parameters["s"])
            val token =
                MessageDigest.getInstance("MD5")
                    .digest(("test & password" + salt).encodeToByteArray())
                    .toHexString()
            assertEquals(token, request.url.parameters["t"])
            respond(
                """{"subsonic-response":{"status":"failed","error":{"code":40,"message":"Denied"}}}"""
            )
        }
        HttpClient(engine).use { http ->
            val client =
                OpenSubsonicClient(
                    "https://example.test/music",
                    http,
                    Credentials.Password("a+b", "test & password"),
                )
            val failure = assertFailsWith<SubsonicException> { client.ping() }
            assertEquals(40, failure.code)
        }
    }

    @Test
    fun discoveryEnablesFormPostWithoutLosingRepeatedQueueEntries() = runBlocking {
        val engine = MockEngine { request ->
            if (request.url.encodedPath.endsWith("getOpenSubsonicExtensions.view")) {
                assertNull(request.url.parameters["apiKey"])
                respond(
                    """{"subsonic-response":{"status":"ok","openSubsonicExtensions":[{"name":"formPost","versions":[1]}]}}"""
                )
            } else {
                assertEquals(HttpMethod.Post, request.method)
                val form =
                    parseQueryString(
                        (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    )
                assertEquals("key+&value", form["apiKey"])
                assertEquals(listOf("one", "one", "two"), form.getAll("id"))
                assertEquals("1", form["currentIndex"])
                assertEquals("2000", form["position"])
                respond("""{"subsonic-response":{"status":"ok"}}""")
            }
        }
        HttpClient(engine).use { http ->
            val client =
                OpenSubsonicClient("https://example.test", http, Credentials.ApiKey("key+&value"))
            client.extensions()
            val one = Track("one", "One")
            client.saveQueue(listOf(one, one, Track("two", "Two")), 1, 2000, indexed = true)
        }
    }

    @Test
    fun explicitLanOptInAndStreamingBitrate() = runBlocking {
        HttpClient(MockEngine { respond("""{"subsonic-response":{"status":"ok"}}""") }).use { http
            ->
            val credential = Credentials.ApiKey("test")
            assertFailsWith<IllegalArgumentException> {
                OpenSubsonicClient("http://192.168.0.100:4040", http, credential)
            }
            assertFailsWith<IllegalArgumentException> {
                OpenSubsonicClient("http://100.100.1.2:4040", http, credential)
            }
            OpenSubsonicClient(
                "http://100.100.1.2:4040",
                http,
                credential,
                allowInsecureLan = true,
            )
            assertFailsWith<IllegalArgumentException> {
                OpenSubsonicClient(
                    "http://100.128.0.1:4040",
                    http,
                    credential,
                    allowInsecureLan = true,
                )
            }
            assertFailsWith<IllegalArgumentException> {
                OpenSubsonicClient(
                    "http://music.example.com",
                    http,
                    credential,
                    allowInsecureLan = true,
                )
            }
            val local =
                OpenSubsonicClient(
                    "http://192.168.0.100:4040",
                    http,
                    credential,
                    allowInsecureLan = true,
                )
            val stream = io.ktor.http.Url(local.streamUrl("song", "opus", 42, 192))
            assertEquals("opus", stream.parameters["format"])
            assertEquals("192", stream.parameters["maxBitRate"])
            assertEquals("42", stream.parameters["timeOffset"])
        }
    }
}
