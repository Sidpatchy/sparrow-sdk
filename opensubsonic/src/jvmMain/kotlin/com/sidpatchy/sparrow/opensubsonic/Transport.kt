package com.sidpatchy.sparrow.opensubsonic

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout

fun desktopHttpClient(): HttpClient =
    HttpClient(CIO) {
        followRedirects = false
        HttpResponseValidator {
            handleResponseExceptionWithRequest { failure, _ ->
                if (failure is java.io.IOException) throw TransportUnavailable(failure)
            }
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 10_000
        }
    }

private val random = java.security.SecureRandom()

internal actual fun passwordToken(password: String): Pair<String, String> {
    val bytes = ByteArray(16).also(random::nextBytes)
    val salt = java.util.HexFormat.of().formatHex(bytes)
    val digest =
        java.security.MessageDigest.getInstance("MD5").digest((password + salt).encodeToByteArray())
    return salt to java.util.HexFormat.of().formatHex(digest)
}
