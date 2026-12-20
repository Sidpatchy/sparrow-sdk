@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.sidpatchy.sparrow.opensubsonic

import com.appmattus.crypto.Algorithm
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault

fun iosHttpClient(): HttpClient = appleHttpClient()

fun appleHttpClient(): HttpClient =
    HttpClient(Darwin) {
        followRedirects = false
        HttpResponseValidator {
            handleResponseExceptionWithRequest { failure, _ ->
                if (failure is DarwinHttpRequestException) throw TransportUnavailable(failure)
            }
        }
        install(HttpTimeout) { requestTimeoutMillis = 30_000 }
    }

internal actual fun passwordToken(password: String): Pair<String, String> {
    val bytes = ByteArray(16)
    bytes.usePinned {
        check(SecRandomCopyBytes(kSecRandomDefault, bytes.size.toULong(), it.addressOf(0)) == 0)
    }
    val salt = bytes.toHexString()
    return salt to
        Algorithm.MD5.createDigest().digest((password + salt).encodeToByteArray()).toHexString()
}
