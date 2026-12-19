@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.sidpatchy.sparrow.opensubsonic

import com.appmattus.crypto.Algorithm
import io.ktor.client.HttpClient
import io.ktor.client.engine.curl.Curl
import io.ktor.client.plugins.HttpTimeout
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread

fun linuxHttpClient(): HttpClient =
    HttpClient(Curl) {
        followRedirects = false
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 5_000
        }
    }

internal actual fun passwordToken(password: String): Pair<String, String> {
    val bytes = ByteArray(16)
    val random = checkNotNull(fopen("/dev/urandom", "rb"))
    try {
        bytes.usePinned {
            check(fread(it.addressOf(0), 1uL, bytes.size.toULong(), random) == bytes.size.toULong())
        }
    } finally {
        fclose(random)
    }
    val salt = bytes.toHexString()
    return salt to
        Algorithm.MD5.createDigest().digest((password + salt).encodeToByteArray()).toHexString()
}
