package com.sidpatchy.sparrow.examples

import com.sidpatchy.sparrow.opensubsonic.*

suspend fun main() {
    val server = requireNotNull(System.getenv("SPARROW_URL")) { "Set SPARROW_URL" }
    val key = requireNotNull(System.getenv("SPARROW_API_KEY")) { "Set SPARROW_API_KEY" }
    desktopHttpClient().use { transport ->
        val client = OpenSubsonicClient(server, transport, Credentials.ApiKey(key))
        client.artists().forEach { artist ->
            println(artist.name)
            client.artist(artist.id).album.forEach { println("  ${it.name}") }
        }
    }
}
