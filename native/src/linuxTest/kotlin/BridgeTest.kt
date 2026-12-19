@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.sidpatchy.sparrow.native

import io.ktor.http.Url
import kotlin.test.*
import kotlinx.cinterop.*

class BridgeTest {
    @Test
    fun mediaUrlsPreserveIdsAndUseTheRequestedFormat() = memScoped {
        val handle = assertNotNull(open("https://music.example/prefix".cstr.ptr, null, "a&b".cstr.ptr, 0))
        try {
            fun media(kind: Int, rate: Int, offset: Int = 0): Url {
                val result = assertNotNull(url(handle, kind, "track/#1".cstr.ptr, rate, offset))
                return try {
                    Url(result.toKString())
                } finally {
                    freeString(result)
                }
            }
            val stream = media(0, 128, 37)
            assertEquals("/prefix/rest/stream.view", stream.encodedPath)
            assertEquals("track/#1", stream.parameters["id"])
            assertEquals("a&b", stream.parameters["apiKey"])
            assertEquals("opus", stream.parameters["format"])
            assertEquals("37", stream.parameters["timeOffset"])
            assertEquals("/prefix/rest/download.view", media(1, 0).encodedPath)
            assertEquals("/prefix/rest/downloadSparrowAudio.view", media(1, 192).encodedPath)
            assertEquals("320", media(2, 0).parameters["size"])
            assertNull(url(handle, 1, "x".cstr.ptr, 15, 0))
            cancel(handle)
            assertNull(url(handle, 0, "x".cstr.ptr, 128, 0))
        } finally {
            close(handle)
        }
    }

    @Test
    fun insecurePublicServersAreRejectedAndPasswordsAreTokenized() = memScoped {
        val user = "example".cstr.ptr
        val password = "test-password".cstr.ptr
        assertNull(open("http://music.example".cstr.ptr, user, password, 1))
        val handle = assertNotNull(open("http://127.0.0.1:4040".cstr.ptr, user, password, 0))
        try {
            val result = assertNotNull(url(handle, 1, "x".cstr.ptr, 0, 0))
            try {
                val args = Url(result.toKString()).parameters
                assertEquals("example", args["u"])
                assertEquals(32, args["s"]?.length)
                assertEquals(32, args["t"]?.length)
                assertNull(args["p"])
            } finally {
                freeString(result)
            }
        } finally {
            close(handle)
        }
    }
}
