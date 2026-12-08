package com.sidpatchy.sparrow.opensubsonic

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.content.OutgoingContent
import io.ktor.http.parseQueryString
import java.security.MessageDigest
import kotlin.test.*
import kotlinx.coroutines.runBlocking

class ClientTest {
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
}
