@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlin.experimental.ExperimentalNativeApi::class)

package com.sidpatchy.sparrow.native

import com.sidpatchy.sparrow.extensions.SonicClient
import com.sidpatchy.sparrow.extensions.SonicListeningEvent
import com.sidpatchy.sparrow.extensions.SparrowClient
import com.sidpatchy.sparrow.opensubsonic.*
import kotlin.native.CName
import kotlinx.cinterop.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking

typealias Text = CPointer<ByteVar>
typealias TrackVisitor = CPointer<CFunction<(COpaquePointer?, Text, Text, Text, Text, Text, Text, Int, Int, Int) -> Unit>>
typealias PlaylistVisitor = CPointer<CFunction<(COpaquePointer?, Text, Text) -> Unit>>

private class Session(val client: OpenSubsonicClient) {
    val lifetime = SupervisorJob()
}

@CName("sparrow_open")
fun open(server: Text, user: Text?, secret: Text, allowLan: Int): COpaquePointer? =
    runCatching {
        val credentials = user?.let { Credentials.Password(it.toKString(), secret.toKString()) }
            ?: Credentials.ApiKey(secret.toKString())
        val http = linuxHttpClient()
        try {
            val client = OpenSubsonicClient(server.toKString(), http, credentials,
                clientName = "SparrowNative", allowInsecureLan = allowLan != 0)
            StableRef.create(Session(client)).asCPointer()
        } catch (e: Throwable) {
            http.close()
            throw e
        }
    }.getOrNull()

@CName("sparrow_cancel")
fun cancel(handle: COpaquePointer) {
    handle.asStableRef<Session>().get().lifetime.cancel()
}

@CName("sparrow_close")
fun close(handle: COpaquePointer) {
    val ref = handle.asStableRef<Session>()
    ref.get().lifetime.cancel()
    ref.get().client.http.close()
    ref.dispose()
}

// Never propagate Kotlin exceptions (or messages containing request credentials) to C.
private fun COpaquePointer.request(block: suspend OpenSubsonicClient.() -> Int): Int =
    try {
        val session = asStableRef<Session>().get()
        runBlocking(session.lifetime) { session.client.block() }
    } catch (_: CancellationException) {
        -4
    } catch (e: SubsonicException) {
        if (e.code in 40..50) -2 else -3
    } catch (e: HttpFailure) {
        if (e.status == 401 || e.status == 403) -2 else -1
    } catch (_: IllegalArgumentException) {
        -3
    } catch (_: Throwable) {
        -1
    }

@CName("sparrow_probe")
fun probe(handle: COpaquePointer): Int = handle.request {
    ping()
    val flags = mapOf("sparrowDownloadTranscoding" to 1, "sparrowTasteProfile" to 2,
        "sparrowSonicDiscovery" to 4, "transcodeOffset" to 8)
    extensions().filter { 1 in it.versions }.fold(0) { f, e -> f or (flags[e.name] ?: 0) }
}

private fun List<Track>.visit(visitor: TrackVisitor, context: COpaquePointer?): Int {
    for (track in this) memScoped {
        with(track) {
            visitor(context, id.cstr.ptr, title.cstr.ptr, artist.cstr.ptr, album.cstr.ptr,
                albumId.orEmpty().cstr.ptr, coverArt.orEmpty().cstr.ptr, duration, discNumber, this.track)
        }
    }
    return size
}

@CName("sparrow_tracks")
fun tracks(handle: COpaquePointer, offset: Int, count: Int, visitor: TrackVisitor, context: COpaquePointer?): Int =
    handle.request { tracks(count, offset).visit(visitor, context) }

@CName("sparrow_playlists")
fun playlists(handle: COpaquePointer, visitor: PlaylistVisitor, context: COpaquePointer?): Int =
    handle.request {
        val lists = playlists()
        for (list in lists) memScoped { visitor(context, list.id.cstr.ptr, list.name.cstr.ptr) }
        lists.size
    }

@CName("sparrow_playlist")
fun playlist(handle: COpaquePointer, id: Text, visitor: TrackVisitor, context: COpaquePointer?): Int =
    handle.request { playlist(id.toKString()).entry.visit(visitor, context) }

@CName("sparrow_radio")
fun radio(handle: COpaquePointer, requestId: Text, visitor: TrackVisitor, context: COpaquePointer?): Int =
    handle.request { SonicClient(this).startRadio(requestId.toKString()).entry.visit(visitor, context) }

@CName("sparrow_url")
fun url(handle: COpaquePointer, kind: Int, id: Text, kbps: Int, offset: Int): Text? {
    var result: Text? = null
    handle.request {
        val key = id.toKString()
        val url = when (kind) {
            0 -> streamUrl(key, if (kbps == 0) "raw" else "opus", offset.toLong(), kbps)
            1 -> if (kbps == 0) downloadUrl(key) else SparrowClient(this).downloadUrl(key, "opus", kbps)
            2 -> binaryUrl("getCoverArt", listOf("id" to key, "size" to "320"))
            else -> error("Unknown media kind")
        }
        result = nativeHeap.allocArrayOf(url.encodeToByteArray() + 0.toByte())
        0
    }
    return result
}

@CName("sparrow_free")
fun freeString(value: Text?) {
    if (value != null) nativeHeap.free(value)
}

@CName("sparrow_report")
fun report(handle: COpaquePointer, eventId: Text, id: Text, listened: Long, duration: Long,
           occurred: Long, action: Text, source: Text, sessionId: Text): Int = handle.request {
    SonicClient(this).reportListeningEvents(listOf(SonicListeningEvent(
        eventId.toKString(), id.toKString(), listened, duration, occurred, action.toKString(),
        source.toKString(), sessionId.toKString())))
    0
}

@CName("sparrow_scrobble")
fun scrobble(handle: COpaquePointer, id: Text, occurred: Long): Int = handle.request {
    scrobble(id.toKString(), occurred)
    0
}
