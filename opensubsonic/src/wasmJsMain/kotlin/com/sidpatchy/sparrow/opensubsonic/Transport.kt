package com.sidpatchy.sparrow.opensubsonic

import com.appmattus.crypto.Algorithm
import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.HttpTimeout

fun browserHttpClient(): HttpClient =
    HttpClient(Js) {
        followRedirects = false
        install(HttpTimeout) { requestTimeoutMillis = 30_000 }
    }

@JsFun(
    "() => Array.from(crypto.getRandomValues(new Uint8Array(16)), n => n.toString(16).padStart(2, '0')).join('')"
)
private external fun randomSalt(): String

internal actual fun passwordToken(password: String): Pair<String, String> {
    val salt = randomSalt()
    return salt to
        Algorithm.MD5.createDigest().digest((password + salt).encodeToByteArray()).toHexString()
}
