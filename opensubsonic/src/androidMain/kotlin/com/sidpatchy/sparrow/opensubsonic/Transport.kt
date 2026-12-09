package com.sidpatchy.sparrow.opensubsonic

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom

fun androidHttpClient(): HttpClient =
    HttpClient(Android) {
        followRedirects = false
        HttpResponseValidator {
            handleResponseExceptionWithRequest { failure, _ ->
                if (failure is IOException) throw TransportUnavailable(failure)
            }
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 10_000
        }
    }

private val random = SecureRandom()

internal actual fun passwordToken(password: String): Pair<String, String> {
    val salt = ByteArray(16).also(random::nextBytes).toHexString()
    return salt to
        MessageDigest.getInstance("MD5").digest((password + salt).encodeToByteArray()).toHexString()
}
