# Sparrow SDK

Kotlin Multiplatform libraries for music server integrations. Targets include desktop JVM (JDK 25), native Linux (x86-64 and ARM64), browser WebAssembly (`wasmJs`), Android (API 26+), iOS and tvOS (ARM64 devices and simulators). `linuxHttpClient()`, `androidHttpClient()` and `appleHttpClient()` supply the platform Ktor engines. `iosHttpClient()` remains available for existing apps.

- `com.sidpatchy.sparrow:opensubsonic` — standard OpenSubsonic authentication,
  extension discovery, music browsing, searching, artwork, stream URLs, playlists,
  playback queues, scrobbling, users and scan controls.
- `com.sidpatchy.sparrow:sparrow-extensions` — adds Sparrow's album groups and
  edition preferences, listening statistics, Guest DJ, Authentik device flow and
  library settings, library overview, recent plays and audio waveform. Uses the same underlying OpenSubsonic connection.

The browser target provides `browserHttpClient()` and uses Web Crypto randomness with the multiplatform cryptohash library for OpenSubsonic salted-token authentication. Both use Ktor and `kotlinx.serialization`; no player/UI dependencies. The
caller owns the supplied `HttpClient`. `call()` exposes JSON-envelope endpoints
using query arguments or form POST when they don't yet have typed convenience methods; pass repeated parameters
as repeated pairs. Protocol errors throw `SubsonicException` with the server
error code. Discover extensions before selecting optional API features or form POST.

`OpenSubsonicClient.downloadUrl(trackId)` requests the original file. On a server
advertising `sparrowDownloadTranscoding`, `SparrowClient(client).downloadUrl(trackId,
"opus", 128)` requests a seekable Opus download at up to 128 kbps; `"mp3"` is
also supported. Both require the download role. Treat the URLs as credentials:
fetch them at transfer time and persist the audio, rather than saving the URL.

## Synchronized lyrics

On servers advertising `songLyrics`, `client.lyrics(trackId)` requests the
original line format. `client.lyrics(trackId, enhanced = true)` adds v2 timing,
layers and vocal agents when available. If a v1 server rejects `enhanced` with
error 10, the client retries the original request once.

Times are milliseconds. Add `StructuredLyrics.offset` to playback time before
comparing it with line or cue starts. `LyricCueLine.index` references the
original line order. Several vocal parts may share one index. Resolve `agentId`
against `agents` and apply inclusive UTF-8 `byteStart`/`byteEnd` offsets to that
part's `value`. A missing `end` means the exact end is unknown.

Sparrow servers list source IDs in `sparrowProviders`. To choose one, pass
`provider = id` with `enhanced = true`. `refresh = true` sends a form POST and
should be reserved for an explicit user request. Display `sparrowCredits` with
the lyrics, link each supplied URL and skip persistence when `sparrowNoStore`
is true.

## Use from another project

Build locally with JDK 25:

```sh
./gradlew build publishToMavenLocal
```

For a desktop JVM project (including the JVM source set of a Multiplatform
project), add `mavenLocal()` to the repositories and include either artifact
(the extension module includes OpenSubsonic):

```kotlin
implementation("com.sidpatchy.sparrow:opensubsonic:0.1.0-SNAPSHOT")
// or
implementation("com.sidpatchy.sparrow:sparrow-extensions:0.1.0-SNAPSHOT")
```

```kotlin
import com.sidpatchy.sparrow.opensubsonic.*

suspend fun main() {
    desktopHttpClient().use { http ->
        val client = OpenSubsonicClient(
            "https://music.example.com", http,
            Credentials.ApiKey(System.getenv("SPARROW_API_KEY"))
        )
        client.ping()
        client.extensions()
        client.artists().forEach { artist ->
            println(artist.name)
            client.artist(artist.id).album.forEach { println("  ${it.name}") }
        }
    }
}
```

`Credentials.Password` uses standard salted-token authentication;
`Credentials.LegacyPassword` is available for older servers. `Credentials.Bearer`
supports Sparrow's Authentik tokens. Remote connections require HTTPS; loopback
HTTP is supported. Set `allowInsecureLan = true` explicitly to connect to private
network addresses over HTTP. Public HTTP endpoints are still rejected.
`streamUrl()` accepts an optional `maxBitRate` in kbps and returns an authenticated URL; treat it as a
secret, and use the Authorization header for bearer authentication. The supplied
`desktopHttpClient()` disables redirects to avoid forwarding credentials to
another origin.

Servers advertising `sparrowPlayerSettings` expose `SparrowClient.sourceSettings()`,
`serverIdentity()` (public, for checking alternate endpoints), and
`playerPreferences()`/`setPlayerPreferences()` for account preference sync.

Servers advertising `sparrowDiagnostics` v1 accept opted-in `DiagnosticSubmission`
reports through `DiagnosticsClient.submit()`. Use the same ID and contents on
retry, honor the receipt's retry delay, and send only operation-only diagnostics
after explicit listener consent. `reports()` and `report(id)` require administrator
access and provide the private diagnostic inbox.

On servers advertising `sparrowTasteProfile` v1, use `SonicClient.reportListeningEvents()`
to report observed playback to the signed-in listener's own server. Reuse event IDs on
retry. `listenedMs` is actual play time, `durationMs` is the track duration (zero if
unknown), and `occurredAt` is Unix time in milliseconds. Report `complete`, `skip` or
`stop` and the selection source (`manual`, `queue`, `radio`, `shuffle` or `replay`).
Keep one `sessionId` for a listening session and include `stationId` when known.
Don't report queued-but-unheard entries. `tasteProfile()` summarizes the listener's
evidence; `resetTasteProfile()` clears it independently of scrobbles and ratings.

`Album.releaseTypes`, `originalReleaseDate` and `sparrowArtistCoverArt` carry
release classification, original date and artist portrait metadata. Servers
advertising `sparrowMetadata` additionally expose `metadata()` and
`setMetadata()` for administrator-only scoped catalog overrides and portrait
updates. Each `metadata().artworkOptions` entry can include `width` and `height`
for the source image, and `cachedWidth` and `cachedHeight` for the stored copy,
all in pixels. `current` identifies the option used in the library, whether
selected manually or automatically. Earlier artwork may have only the cached
size. Older servers can omit all five fields. On servers advertising
`sparrowPortraitScan`, `findMissingArtistPortraits()` checks missing portraits
without changing covers or release metadata. Use `findArtwork("artist", id)`
to collect choices for a single artist without selecting one.
`metadataSettings()`, `tagPreview()` and `writeTags()` support
explicit, opt-in track file tag editing independently of catalog saves.

The standalone `examples` module can be run using a server-issued API key:

```sh
SPARROW_URL=http://127.0.0.1:4040 SPARROW_API_KEY=your-key ./gradlew :examples:run
```

The player uses an included Gradle build of this repository while both projects
are being developed, so SDK changes flow directly into the desktop app.

## Native Linux and C/C++

Build the shared library on an x86-64 Linux host with JDK 25:

```sh
./gradlew :native:linkReleaseSharedLinuxX64 :native:linuxX64Test
./gradlew :native:linkReleaseSharedLinuxArm64
```

The C interface is in [`native/include/sparrow.h`](native/include/sparrow.h).
Link `native/build/bin/linuxX64/releaseShared/libsparrow.so` or its `linuxArm64`
counterpart. The library includes the Kotlin/Native runtime and Ktor curl engine.
Running a client requires glibc and no JVM.

Open a session with an API key (null username) or a username and password.
Call `sparrow_probe` to authenticate and discover optional features. Zero
indicates a successful connection with no recognized extensions. List functions
pass borrowed UTF-8 strings to a callback on the calling thread. Copy the
strings before returning. Calls block: use worker threads and keep the
interface off the real-time audio thread.

`sparrow_url` generates authenticated URLs for playback, artwork and downloads.
Treat them as credentials, disable redirects in the media transport and call
`sparrow_free` after use. Never persist these URLs. On shutdown call
`sparrow_cancel`, join all users of the session and then `sparrow_close`.
The [native tests](native/src/linuxTest/kotlin/BridgeTest.kt) show how to
open a session, generate media URLs and release the associated resources.

## License

`opensubsonic`, `sparrow-extensions` and the native bridge are licensed under the
[GNU Lesser General Public License, version 3 only](LICENSE) (`LGPL-3.0-only`).
LGPLv3 incorporates the terms of the [GNU GPL, version 3](docs/gpl-3.0.txt).

Applications using the SDK can use a different license. If you distribute an
application with the SDK, see [LGPLv3 section 4](LICENSE#L79-L127)
for the notice and relinking requirements.
