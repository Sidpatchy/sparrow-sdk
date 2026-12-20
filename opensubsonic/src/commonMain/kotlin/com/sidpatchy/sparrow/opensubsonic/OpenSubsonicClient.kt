package com.sidpatchy.sparrow.opensubsonic

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.*

sealed interface Credentials {
    class ApiKey(val key: String) : Credentials

    class Password(val username: String, val password: String) : Credentials

    class LegacyPassword(val username: String, val password: String) : Credentials

    class Bearer(val token: String) : Credentials

    /** Uses a session cookie supplied by the browser's same-origin transport. */
    class CookieSession(val username: String? = null) : Credentials
}

internal expect fun passwordToken(password: String): Pair<String, String>

class SubsonicException(val code: Int, message: String) : Exception(message)

class HttpFailure(val status: Int) : Exception("Server returned HTTP $status")

class TransportUnavailable(cause: Throwable) : Exception("Server unreachable", cause)

/** A null body means the server confirmed the supplied entity tag is still current. */
data class CoverArtResponse(val bytes: ByteArray?, val etag: String?)

/** Owns no transport resources. Close the supplied HttpClient when finished. */
class OpenSubsonicClient(
    server: String,
    val http: HttpClient,
    val credentials: Credentials,
    private val clientName: String = "Sparrow",
    private val apiVersion: String = "1.16.1",
    private val allowInsecureLan: Boolean = false,
) {
    val baseUrl = server.trimEnd('/')
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    init {
        require(baseUrl.startsWith("https://") || baseUrl.startsWith("http://")) {
            "Enter a complete server URL"
        }
        val url = Url(baseUrl)
        require(
            url.protocol == URLProtocol.HTTPS ||
                (url.protocol == URLProtocol.HTTP &&
                    (url.host in listOf("localhost", "127.0.0.1", "::1") ||
                        allowInsecureLan && isPrivateNetworkHost(url.host)))
        ) {
            "Use HTTPS for remote servers"
        }
        require(
            url.user == null &&
                url.password == null &&
                url.parameters.isEmpty() &&
                url.fragment.isEmpty()
        ) {
            "Enter a server base URL"
        }
    }

    private suspend fun authentication(): List<Pair<String, String>> =
        when (val auth = credentials) {
            is Credentials.ApiKey -> listOf("apiKey" to auth.key)
            is Credentials.Password -> {
                val (salt, token) = passwordToken(auth.password)
                listOf("u" to auth.username, "s" to salt, "t" to token)
            }
            is Credentials.LegacyPassword ->
                listOf(
                    "u" to auth.username,
                    "p" to "enc:" + auth.password.encodeToByteArray().toHexString(),
                )
            is Credentials.Bearer -> emptyList()
            is Credentials.CookieSession ->
                auth.username?.let { listOf("sessionUser" to it) }.orEmpty()
        }

    fun HttpRequestBuilder.authenticate() {
        if (credentials is Credentials.Bearer) bearerAuth(credentials.token)
    }

    private suspend fun parameters(args: List<Pair<String, String>>, authenticated: Boolean) =
        listOf("v" to apiVersion, "c" to clientName, "f" to "json") +
            args +
            if (authenticated) authentication() else emptyList()

    /** Escape hatch for any documented OpenSubsonic endpoint, including future extensions. */
    suspend fun call(
        method: String,
        args: List<Pair<String, String>> = emptyList(),
        write: Boolean = false,
        authenticated: Boolean = true,
    ): JsonObject {
        require(method.matches(Regex("[A-Za-z][A-Za-z0-9]*")))
        val params = parameters(args, authenticated)
        val response =
            if (write)
                http.submitForm(
                    "$baseUrl/rest/$method.view",
                    Parameters.build { params.forEach { (k, v) -> append(k, v) } },
                ) {
                    if (authenticated) authenticate()
                }
            else
                http.get("$baseUrl/rest/$method.view") {
                    url { params.forEach { (k, v) -> parameters.append(k, v) } }
                    if (authenticated) authenticate()
                }
        if (!response.status.isSuccess()) throw HttpFailure(response.status.value)
        val envelope =
            json
                .parseToJsonElement(response.bodyAsText())
                .jsonObject
                .getValue("subsonic-response")
                .jsonObject
        if (envelope["status"]?.jsonPrimitive?.content != "ok") {
            val error = envelope["error"]?.jsonObject
            throw SubsonicException(
                error?.get("code")?.jsonPrimitive?.intOrNull ?: 0,
                error?.get("message")?.jsonPrimitive?.content ?: "Subsonic request failed",
            )
        }
        return envelope
    }

    inline fun <reified T> decode(element: JsonElement): T = json.decodeFromJsonElement(element)

    inline fun <reified T> JsonObject.field(name: String): T = decode(getValue(name))

    inline fun <reified T> JsonObject.items(name: String): List<T> =
        get(name)?.let { decode<List<T>>(it) } ?: emptyList()

    suspend fun ping() {
        call("ping")
    }

    suspend fun tokenUsername(): String =
        call("tokenInfo")
            .getValue("tokenInfo")
            .jsonObject
            .getValue("username")
            .jsonPrimitive
            .content

    private var formPost = false

    suspend fun extensions(): List<Extension> =
        call("getOpenSubsonicExtensions", authenticated = false)
            .items<Extension>("openSubsonicExtensions")
            .also { formPost = it.any { extension -> extension.name == "formPost" } }

    private suspend fun mutate(method: String, args: List<Pair<String, String>> = emptyList()) =
        call(method, args, write = formPost)

    suspend fun artists(): List<Artist> =
        call("getArtists").getValue("artists").jsonObject.items<JsonObject>("index").flatMap {
            it.items<Artist>("artist")
        }

    suspend fun artist(id: String): Artist = call("getArtist", listOf("id" to id)).field("artist")

    suspend fun lyrics(id: String): LyricsList =
        call("getLyricsBySongId", listOf("id" to id)).field("lyricsList")

    /** Request songLyrics v2 cues. Source selection and explicit refresh are optional Sparrow extensions. */
    suspend fun lyrics(
        id: String,
        enhanced: Boolean,
        provider: String? = null,
        refresh: Boolean = false,
    ): LyricsList {
        val args = buildList {
            add("id" to id)
            if (enhanced) add("enhanced" to "true")
            if (provider != null) add("sparrowProvider" to provider)
            if (refresh) add("sparrowRefresh" to "true")
        }
        return try {
            call("getLyricsBySongId", args, write = refresh).field("lyricsList")
        } catch (e: SubsonicException) {
            // Some v1 servers reject unknown parameters instead of ignoring them.
            if (enhanced && provider == null && !refresh && e.code == 10) lyrics(id) else throw e
        }
    }

    suspend fun album(id: String): Album = call("getAlbum", listOf("id" to id)).field("album")

    suspend fun albums(type: String = "newest", size: Int = 50, offset: Int = 0): List<Album> =
        call("getAlbumList2", listOf("type" to type, "size" to "$size", "offset" to "$offset"))
            .getValue("albumList2")
            .jsonObject
            .items("album")

    suspend fun search(query: String): SearchResult =
        call("search3", listOf("query" to query)).field("searchResult3")

    suspend fun tracks(size: Int = 100, offset: Int = 0): List<Track> =
        call(
                "search3",
                listOf(
                    "query" to "",
                    "artistCount" to "0",
                    "albumCount" to "0",
                    "songCount" to "$size",
                    "songOffset" to "$offset",
                ),
            )
            .getValue("searchResult3")
            .jsonObject
            .items("song")

    suspend fun genres(): List<Genre> =
        call("getGenres").getValue("genres").jsonObject.items("genre")

    suspend fun genreTracks(genre: String): List<Track> =
        call("getSongsByGenre", listOf("genre" to genre, "count" to "100"))
            .getValue("songsByGenre")
            .jsonObject
            .items("song")

    suspend fun similarTracks(id: String, count: Int = 20): List<Track> =
        call("getSonicSimilarTracks", listOf("id" to id, "count" to "$count"))
            .items<JsonObject>("sonicMatch")
            .map { it.field("entry") }

    suspend fun rate(id: String, rating: Int) {
        mutate("setRating", listOf("id" to id, "rating" to "$rating"))
    }

    suspend fun starredTracks(): List<Track> =
        call("getStarred2").getValue("starred2").jsonObject.items("song")

    suspend fun user(username: String): User =
        call("getUser", listOf("username" to username)).field("user")

    suspend fun users(): List<User> = call("getUsers").getValue("users").jsonObject.items("user")

    suspend fun createUser(username: String, password: String, email: String) {
        mutate(
            "createUser",
            listOf(
                "username" to username,
                "password" to password,
                "email" to email,
                "streamRole" to "true",
            ),
        )
    }

    suspend fun updateUser(username: String, roles: Map<String, Boolean>) {
        updateUserPermissions(username, roles)
    }

    suspend fun updateUserPermissions(username: String, roles: Map<String, Boolean>, maxBitRate: Int? = null) {
        mutate(
            "updateUser",
            listOf("username" to username) + roles.map { it.key to it.value.toString() } +
                listOfNotNull(maxBitRate?.let { "maxBitRate" to it.toString() }),
        )
    }

    suspend fun deleteUser(username: String) {
        mutate("deleteUser", listOf("username" to username))
    }

    suspend fun scanStatus(): ScanStatus = call("getScanStatus").field("scanStatus")

    suspend fun startScan(): ScanStatus = mutate("startScan").field("scanStatus")

    suspend fun queue(indexed: Boolean = false): PlayQueue =
        call(if (indexed) "getPlayQueueByIndex" else "getPlayQueue")
            .field(if (indexed) "playQueueByIndex" else "playQueue")

    suspend fun saveQueue(
        tracks: List<Track>,
        index: Int,
        positionMs: Long,
        indexed: Boolean = false,
    ) {
        val current =
            tracks.getOrNull(index)?.let {
                listOf(if (indexed) "currentIndex" to "$index" else "current" to it.id)
            } ?: emptyList()
        mutate(
            if (indexed) "savePlayQueueByIndex" else "savePlayQueue",
            tracks.map { "id" to it.id } + current + ("position" to positionMs.toString()),
        )
    }

    suspend fun scrobble(id: String, timeMs: Long, submission: Boolean = true) {
        mutate("scrobble", listOf("id" to id, "time" to "$timeMs", "submission" to "$submission"))
    }

    suspend fun playlists(): List<Playlist> =
        call("getPlaylists").getValue("playlists").jsonObject.items("playlist")

    suspend fun playlist(id: String): Playlist =
        call("getPlaylist", listOf("id" to id)).field("playlist")

    suspend fun createPlaylist(name: String, tracks: List<Track>) {
        mutate("createPlaylist", listOf("name" to name) + tracks.map { "songId" to it.id })
    }

    suspend fun addToPlaylist(id: String, tracks: List<Track>) {
        mutate("updatePlaylist", listOf("playlistId" to id) + tracks.map { "songIdToAdd" to it.id })
    }

    suspend fun star(id: String, starred: Boolean) {
        mutate(if (starred) "star" else "unstar", listOf("id" to id))
    }

    suspend fun streamUrl(
        id: String,
        format: String = "raw",
        offsetSeconds: Long = 0,
        maxBitRate: Int = 0,
    ): String {
        return binaryUrl(
            "stream",
            listOf("id" to id, "format" to format) +
                (if (offsetSeconds > 0) listOf("timeOffset" to "$offsetSeconds") else emptyList()) +
                (if (maxBitRate > 0) listOf("maxBitRate" to "$maxBitRate") else emptyList()),
        )
    }

    suspend fun downloadUrl(id: String): String = binaryUrl("download", listOf("id" to id))

    /** URL for a binary endpoint. Bearer callers must also send the Authorization header. */
    suspend fun binaryUrl(method: String, args: List<Pair<String, String>>): String {
        require(method.matches(Regex("[A-Za-z][A-Za-z0-9]*")))
        val params = parameters(args, true)
        return URLBuilder("$baseUrl/rest/$method.view")
            .apply { params.forEach { (k, v) -> parameters.append(k, v) } }
            .buildString()
    }

    suspend fun coverArt(id: String, size: Int = 300): ByteArray {
        return requireNotNull(coverArtResponse(id, size).bytes)
    }

    suspend fun coverArtResponse(id: String, size: Int = 300, etag: String? = null): CoverArtResponse {
        val args = parameters(listOf("id" to id, "size" to "$size"), true)
        val response =
            http.get("$baseUrl/rest/getCoverArt.view") {
                url { args.forEach { (k, v) -> parameters.append(k, v) } }
                authenticate()
                if (etag != null) header(HttpHeaders.IfNoneMatch, etag)
            }
        if (etag != null && response.status == HttpStatusCode.NotModified)
            return CoverArtResponse(null, response.headers[HttpHeaders.ETag] ?: etag)
        if (!response.status.isSuccess()) throw HttpFailure(response.status.value)
        return CoverArtResponse(response.readRawBytes(), response.headers[HttpHeaders.ETag])
    }
}

/** Plain HTTP is permitted on explicitly opted-in private network addresses only. */
private fun isPrivateNetworkHost(host: String): Boolean {
    val name = host.lowercase().trim('[', ']')
    val labels = name.split('.')
    val parts = labels.mapNotNull { it.toIntOrNull() }
    return name.endsWith(".local") ||
        name == "::1" ||
        ':' in name &&
            (name.startsWith("fc") || name.startsWith("fd") || name.startsWith("fe80:")) ||
        labels.size == 4 &&
            parts.size == 4 &&
            parts.all { it in 0..255 } &&
            (parts[0] in listOf(10, 127) ||
                parts[0] == 100 && parts[1] in 64..127 ||
                parts[0] == 192 && parts[1] == 168 ||
                parts[0] == 172 && parts[1] in 16..31 ||
                parts[0] == 169 && parts[1] == 254)
}
