package com.sidpatchy.sparrow.extensions

import com.sidpatchy.sparrow.opensubsonic.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable
data class AlbumGroupSummary(val id: String, val name: String, val album: Album? = null)

@Serializable
data class AlbumGroup(
    val id: String,
    val name: String,
    val artistId: String,
    val edition: List<Album> = emptyList(),
    val preferredEditionId: String? = null,
    val resolvedEditionId: String? = null,
    val album: Album? = null,
)

@Serializable data class LibrarySettings(val roots: List<String>, val operatorManaged: Boolean)

@Serializable data class ScanSettings(val scanOnStart: Boolean, val onlineMetadata: Boolean, val workers: Int = 1)

@Serializable
data class ProviderSettings(
    val musicBrainzUrl: String,
    val acoustIdUrl: String,
    val userAgent: String,
    val publicUrl: String,
    val acoustIdKeyConfigured: Boolean = false,
    val fanartKeyConfigured: Boolean = false,
    val jukeboxEnabled: Boolean = false,
)

@Serializable
data class OidcSettings(
    val enabled: Boolean,
    val issuer: String,
    val clientId: String,
    val clientSecretConfigured: Boolean,
    val redirectUri: String,
    val allowedGroup: String,
    val adminGroup: String,
    val credentialLifetimeDays: Int,
)

@Serializable
data class SourceSettings(val id: String, val local: String = "", val remote: String = "")

@Serializable data class ServerIdentity(val id: String)

@Serializable
data class MetadataField(val detected: String? = null, val override: String? = null) {
    val effective: String?
        get() = override ?: detected
}

@Serializable
data class CatalogMetadata(
    val scope: String,
    val id: String,
    val fields: Map<String, MetadataField>,
    val detectedPortrait: Boolean = false,
    val overridePortrait: Boolean = false,
    val artworkOptions: List<ArtworkOption> = emptyList(),
    val selectedArtwork: String? = null,
    val coverArt: String? = null,
    val uploadedArtwork: Boolean = false,
    val groupId: String? = null,
    val albumId: String? = null,
    val versions: Int = 0,
    val matchId: String? = null,
    val matchStatus: String = "unknown",
)

@Serializable
data class MetadataEdit(
    val scope: String,
    val id: String,
    val fields: Map<String, String> = emptyMap(),
    val revert: Set<String> = emptySet(),
)

@Serializable
data class MetadataMatchCandidate(
    val id: String,
    val title: String,
    val artist: String = "",
    val date: String = "",
    val country: String = "",
    val disambiguation: String = "",
    val label: String = "",
    val format: String = "",
    val discs: Int = 0,
    val trackCount: Int = 0,
    val duration: Int = 0,
)

@Serializable
data class MetadataMatchTrack(val title: String, val disc: Int, val position: Int, val duration: Int)

@Serializable
data class MetadataMatchChange(
    val id: String,
    val before: String,
    val after: String,
    val disc: Int,
    val position: Int,
)

@Serializable
data class MetadataMatchPreview(
    val candidate: MetadataMatchCandidate,
    val tracks: List<MetadataMatchTrack> = emptyList(),
    val changes: List<MetadataMatchChange> = emptyList(),
    val unmatched: Int = 0,
    val pinned: Int = 0,
    val versions: Int = 0,
    val token: String,
)

@Serializable
data class ArtworkOption(
    val id: String,
    val label: String,
    val source: String,
    val coverArt: String,
    val width: Int? = null,
    val height: Int? = null,
    val cachedWidth: Int? = null,
    val cachedHeight: Int? = null,
    val current: Boolean = false,
)

@Serializable
data class ArtistMerge(val artist: Artist, val mergedArtists: List<Artist> = emptyList())

@Serializable data class MetadataSettings(val writeback: Boolean = false)

@Serializable
data class RankedMusic(
    val name: String,
    val artist: String = "",
    val plays: Long,
    val releaseYear: Int? = null,
    val artistItem: Artist? = null,
    val albumItem: Album? = null,
    val trackItem: Track? = null,
    val sparrowRomanizedArtist: String? = null,
)

@Serializable
data class ListeningChart(val items: List<RankedMusic>, val period: String, val kind: String)

@Serializable
data class PlexActivityBucket(
    val source: String,
    val deviceId: String? = null,
    val timespan: Int? = null,
    val at: Long? = null,
    val plays: Long? = null,
    val duration: Long? = null,
)

@Serializable data class PlexActivity(val buckets: List<PlexActivityBucket> = emptyList())

@Serializable
data class PlexLibrary(val id: Long, val name: String, val tracks: Long, val plays: Long)

@Serializable
data class PlexAccount(
    val accountId: String,
    val name: String? = null,
    val musicPlays: Long = 0,
    val ownedPlaylists: Long = 0,
    val mappedUsername: String? = null,
)

@Serializable data class PlexProfile(val username: String, val status: String)

@Serializable
data class PlexTableCoverage(val table: String, val coverage: String, val rows: Long? = null)

@Serializable data class PlexLibraryRoot(val libraryId: Long, val path: String)

@Serializable
data class PlexInventory(
    val source: String,
    val plexAccounts: List<PlexAccount>,
    val sparrowProfiles: List<PlexProfile>,
    val savedMappings: Map<String, String> = emptyMap(),
    val libraries: List<PlexLibrary>,
    val unassignedPlays: Long = 0,
    val tables: List<PlexTableCoverage>,
    val integrity: String = "",
    val roots: List<PlexLibraryRoot> = emptyList(),
)

@Serializable
data class PlexImportMapping(
    val source: String,
    val users: Map<String, String>,
    val paths: Map<String, String>,
    val sections: Set<Long>,
    val includeUnassigned: Boolean,
)

@Serializable
data class PlexImportStatus(
    val id: String,
    val state: String,
    val checksum: String,
    val bytes: Long,
    val filename: String,
    val inventory: PlexInventory,
    val report: Map<String, Map<String, Long>> = emptyMap(),
    val error: String? = null,
)

@Serializable
data class TagPreview(
    val path: String,
    val fields: Map<String, String>,
    val before: Map<String, String>,
    val token: String,
)

@Serializable
data class LibraryOverview(
    val artists: Int,
    val albums: Int,
    val tracks: Int,
    val genres: Int,
    val playlists: Int,
    val favourites: Int? = null,
) {
    // Keep the original constructor and copy signatures for already compiled SDK clients.
    constructor(artists: Int, albums: Int, tracks: Int, genres: Int, playlists: Int) :
        this(artists, albums, tracks, genres, playlists, null)

    @Deprecated("Binary compatibility", level = DeprecationLevel.HIDDEN)
    fun copy(artists: Int = this.artists, albums: Int = this.albums, tracks: Int = this.tracks,
             genres: Int = this.genres, playlists: Int = this.playlists): LibraryOverview =
        LibraryOverview(artists, albums, tracks, genres, playlists, favourites)
}

@Serializable
data class RecentPlay(
    val playedAt: Long,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val track: Track? = null,
    val sparrowRomanizedArtist: String? = null,
)

@Serializable
data class Waveform(
    val peak: List<Float>,
    val samplingRate: Int? = null,
    val bitDepth: Int? = null,
    val loudness: List<Float> = emptyList(),
)

@Serializable
data class ListeningStats(
    val serverPlays: Long,
    val plexPlays: Long,
    val datedPlexPlays: Long,
    val plexSkips: Long = 0,
    val plexRatedItems: Long = 0,
    val plexResumeItems: Long = 0,
)

@Serializable
data class AlbumPlays(val groupId: String? = null, val album: String? = null, val plays: Long)

@Serializable data class ArtistPlays(val artist: String? = null, val plays: Long)

@Serializable
data class TrackPlays(
    val trackId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val plays: Long,
)

@Serializable
data class YearInReview(
    val year: Int,
    val album: List<AlbumPlays>,
    val artist: List<ArtistPlays>,
    val track: List<TrackPlays>,
)

@Serializable data class GuestDJ(val seedId: String, val album: Album)

@Serializable data class OidcStatus(val enabled: Boolean, val issuer: String? = null)

@Serializable
data class DeviceChallenge(
    val deviceId: String,
    val userCode: String,
    val verificationUri: String,
    val verificationUriComplete: String,
    val expiresIn: Int,
    val interval: Int,
)

@Serializable
data class DeviceCredential(
    val username: String,
    val apiKey: String? = null,
    val password: String? = null,
)

sealed interface DeviceResult {
    data class Pending(val interval: Int) : DeviceResult

    data class Approved(val credential: DeviceCredential) : DeviceResult
}

class SparrowClient(val subsonic: OpenSubsonicClient) {
    suspend fun setupRequired(): Boolean =
        subsonic
            .call("getSparrowSetup", authenticated = false)
            .getValue("setup")
            .jsonObject
            .getValue("required")
            .jsonPrimitive
            .boolean

    suspend fun completeSetup(code: String, username: String, password: String) {
        subsonic.call(
            "completeSparrowSetup",
            listOf("code" to code, "username" to username, "password" to password),
            write = true,
            authenticated = false,
        )
    }

    /**
     * POST the standalone database as application/octet-stream; include the filename query
     * parameter.
     */
    suspend fun plexUploadUrl(source: String): String =
        subsonic.binaryUrl("uploadSparrowPlexImport", listOf("source" to source))

    fun decodePlexUpload(response: String): PlexImportStatus =
        subsonic.decode(uploadEnvelope(response, "Plex upload failed").getValue("plexImport"))

    private fun uploadEnvelope(response: String, fallback: String): JsonObject {
        val envelope =
            subsonic.json
                .parseToJsonElement(response)
                .jsonObject
                .getValue("subsonic-response")
                .jsonObject
        if (envelope["status"]?.jsonPrimitive?.content != "ok") {
            val error = envelope["error"]?.jsonObject
            throw SubsonicException(
                error?.get("code")?.jsonPrimitive?.intOrNull ?: 0,
                error?.get("message")?.jsonPrimitive?.content ?: fallback,
            )
        }
        return envelope
    }

    suspend fun listeningChart(
        kind: String,
        period: String = "all",
        releaseFrom: Int? = null,
        releaseTo: Int? = null,
    ): ListeningChart =
        with(subsonic) {
            call(
                    "getSparrowListeningChart",
                    listOf("kind" to kind, "period" to period) +
                        listOfNotNull(
                            releaseFrom?.let { "releaseFrom" to it.toString() },
                            releaseTo?.let { "releaseTo" to it.toString() },
                        ),
                )
                .field("listeningChart")
        }

    suspend fun listeningActivity(): PlexActivity =
        with(subsonic) { call("getSparrowListeningActivity").field("listeningActivity") }

    suspend fun inspectPlexImport(path: String, source: String): PlexImportStatus =
        with(subsonic) {
            call(
                    "inspectSparrowPlexImport",
                    listOf("path" to path, "source" to source),
                    write = true,
                )
                .field("plexImport")
        }

    suspend fun previewPlexImport(id: String, mapping: PlexImportMapping): PlexImportStatus =
        with(subsonic) {
            call(
                    "previewSparrowPlexImport",
                    listOf(
                        "id" to id,
                        "mapping" to Json.encodeToString(PlexImportMapping.serializer(), mapping),
                    ),
                    write = true,
                )
                .field("plexImport")
        }

    suspend fun commitPlexImport(id: String): PlexImportStatus =
        with(subsonic) {
            call("commitSparrowPlexImport", listOf("id" to id), write = true).field("plexImport")
        }

    suspend fun plexImportStatus(id: String): PlexImportStatus =
        with(subsonic) { call("getSparrowPlexImport", listOf("id" to id)).field("plexImport") }

    suspend fun cancelPlexImport(id: String) {
        subsonic.call("cancelSparrowPlexImport", listOf("id" to id), write = true)
    }

    suspend fun artistMerge(id: String): ArtistMerge =
        with(subsonic) { call("getSparrowArtistMerge", listOf("id" to id)).field("artistMerge") }

    suspend fun mergeArtist(primaryId: String, artistId: String): ArtistMerge =
        with(subsonic) {
            call(
                    "setSparrowArtistMerge",
                    listOf("id" to primaryId, "mergeId" to artistId),
                    write = true,
                )
                .field("artistMerge")
        }

    suspend fun separateArtist(primaryId: String, artistId: String): ArtistMerge =
        with(subsonic) {
            call(
                    "setSparrowArtistMerge",
                    listOf("id" to primaryId, "separateId" to artistId),
                    write = true,
                )
                .field("artistMerge")
        }

    suspend fun metadata(scope: String, id: String): CatalogMetadata =
        with(subsonic) {
            call("getSparrowMetadata", listOf("scope" to scope, "id" to id)).field("metadata")
        }

    suspend fun setMetadata(
        scope: String,
        id: String,
        fields: Map<String, String> = emptyMap(),
        revert: Set<String> = emptySet(),
        portrait: String? = null,
        revertPortrait: Boolean = false,
        artworkOption: String? = null,
        revertArtwork: Boolean = false,
    ): CatalogMetadata =
        with(subsonic) {
            call(
                    "setSparrowMetadata",
                    listOf("scope" to scope, "id" to id) +
                        fields.map { "field" to "${it.key}=${it.value}" } +
                        revert.map { "revert" to it } +
                        listOfNotNull(
                            portrait?.let { "portrait" to it },
                            "revertPortrait" to revertPortrait.toString(),
                            artworkOption?.let { "artworkOption" to it },
                            "revertArtwork" to revertArtwork.toString(),
                        ),
                    write = true,
                )
                .field("metadata")
        }

    suspend fun saveMetadata(edits: List<MetadataEdit>): List<CatalogMetadata> =
        with(subsonic) {
            call(
                "setSparrowMetadataBatch",
                listOf("edits" to json.encodeToString(edits)),
                write = true,
            ).field("metadataBatch")
        }

    suspend fun uploadArtwork(scope: String, id: String, image: ByteArray): CatalogMetadata =
        with(subsonic) {
            val response = http.post(binaryUrl("uploadSparrowArtwork", listOf("scope" to scope, "id" to id))) {
                authenticate()
                contentType(ContentType.Application.OctetStream)
                setBody(image)
            }
            if (!response.status.isSuccess()) throw HttpFailure(response.status.value)
            decode(uploadEnvelope(response.bodyAsText(), "Artwork upload failed").getValue("metadata"))
        }

    suspend fun searchMetadataMatches(
        scope: String,
        id: String,
        title: String,
        artist: String,
    ): List<MetadataMatchCandidate> = with(subsonic) {
        call(
            "searchSparrowMetadataMatches",
            listOf("scope" to scope, "id" to id, "title" to title, "artist" to artist),
        ).field("metadataMatches")
    }

    suspend fun metadataMatch(scope: String, id: String, matchId: String): MetadataMatchPreview =
        with(subsonic) {
            call("getSparrowMetadataMatch", listOf("scope" to scope, "id" to id, "matchId" to matchId))
                .field("metadataMatchPreview")
        }

    suspend fun setMetadataMatch(
        scope: String,
        id: String,
        preview: MetadataMatchPreview? = null,
    ): CatalogMetadata = with(subsonic) {
        val action = if (preview == null) listOf("remove" to "true")
            else listOf("matchId" to preview.candidate.id, "token" to preview.token)
        call("setSparrowMetadataMatch", listOf("scope" to scope, "id" to id) + action, write = true)
            .field("metadata")
    }

    suspend fun refreshMetadata(scope: String? = null, id: String? = null): ScanStatus =
        requestMetadataRefresh(scope, id, false, null)

    suspend fun findArtwork(scope: String? = null, id: String? = null, bandcampUrl: String? = null): ScanStatus =
        requestMetadataRefresh(scope, id, true, bandcampUrl)

    /** Requires sparrowPortraitScan. Leaves album covers and release metadata alone. */
    suspend fun findMissingArtistPortraits(): ScanStatus =
        requestMetadataRefresh("portraits", null, true, null)

    private suspend fun requestMetadataRefresh(
        scope: String?,
        id: String?,
        artworkOnly: Boolean,
        bandcampUrl: String?,
    ): ScanStatus =
        with(subsonic) {
            call(
                    "refreshSparrowMetadata",
                     listOfNotNull(scope?.let { "scope" to it }, id?.let { "id" to it },
                         ("artworkOnly" to "true").takeIf { artworkOnly }, bandcampUrl?.let { "bandcampUrl" to it }),
                    write = true,
                )
                .field("scanStatus")
        }

    suspend fun metadataSettings(): MetadataSettings =
        with(subsonic) { call("getSparrowMetadataSettings").field("metadataSettings") }

    suspend fun setMetadataSettings(writeback: Boolean): MetadataSettings =
        with(subsonic) {
            call(
                    "setSparrowMetadataSettings",
                    listOf("writeback" to writeback.toString()),
                    write = true,
                )
                .field("metadataSettings")
        }

    suspend fun tagPreview(id: String): TagPreview =
        with(subsonic) { call("getSparrowTagPreview", listOf("id" to id)).field("tagPreview") }

    suspend fun writeTags(id: String, token: String) {
        subsonic.call("writeSparrowTags", listOf("id" to id, "token" to token), write = true)
    }

    suspend fun sourceSettings(): SourceSettings =
        with(subsonic) { call("getSparrowSource").field("source") }

    suspend fun setSource(local: String, remote: String): SourceSettings =
        with(subsonic) {
            call("setSparrowSource", listOf("local" to local, "remote" to remote), write = true)
                .field("source")
        }

    suspend fun serverIdentity(): ServerIdentity =
        with(subsonic) {
            call("getSparrowServerIdentity", authenticated = false).field("serverIdentity")
        }

    suspend fun playerPreferences(
        username: String? = null,
        defaults: Boolean = false,
    ): Map<String, String> =
        with(subsonic) {
            call(
                    "getSparrowPlayerPreferences",
                    listOfNotNull(
                        username?.let { "username" to it },
                        "defaults" to defaults.toString(),
                    ),
                )
                .field("preferences")
        }

    suspend fun setPlayerPreferences(
        values: Map<String, String>,
        username: String? = null,
        defaults: Boolean = false,
    ): Map<String, String> =
        with(subsonic) {
            call(
                    "setSparrowPlayerPreferences",
                    listOfNotNull(
                        username?.let { "username" to it },
                        "defaults" to defaults.toString(),
                    ) + values.map { "preference" to "${it.key}=${it.value}" },
                    write = true,
                )
                .field("preferences")
        }

    suspend fun downloadUrl(id: String, format: String, kbps: Int): String {
        require(format in setOf("opus", "mp3") && kbps in 32..320)
        return subsonic.binaryUrl(
            "downloadSparrowAudio",
            listOf("id" to id, "format" to format, "maxBitRate" to "$kbps"),
        )
    }

    /** A queue-cache transfer is background work, distinct from live playback. */
    suspend fun cacheUrl(id: String, format: String, kbps: Int): String {
        require(format == "raw" || format in setOf("opus", "mp3") && kbps in 32..320)
        return subsonic.binaryUrl(
            "cacheSparrowAudio",
            listOf("id" to id, "format" to format) +
                if (format == "raw") emptyList() else listOf("maxBitRate" to "$kbps"),
        )
    }

    suspend fun createBrowserSession(): String =
        subsonic
            .call("createSparrowSession", write = true)
            .getValue("session")
            .jsonObject
            .getValue("username")
            .jsonPrimitive
            .content

    suspend fun browserSession(): String =
        subsonic
            .call("getSparrowSession")
            .getValue("session")
            .jsonObject
            .getValue("username")
            .jsonPrimitive
            .content

    suspend fun endBrowserSession() {
        subsonic.call("deleteSparrowSession", write = true)
    }

    suspend fun libraryOverview(): LibraryOverview =
        with(subsonic) { call("getSparrowLibraryOverview").field("libraryOverview") }

    suspend fun recentPlays(size: Int = 20): List<RecentPlay> =
        with(subsonic) {
            call("getSparrowRecentPlays", listOf("size" to "$size"))
                .getValue("recentPlays")
                .jsonObject
                .items("play")
        }

    suspend fun waveform(trackId: String): Waveform =
        with(subsonic) { call("getSparrowWaveform", listOf("id" to trackId)).field("waveform") }

    suspend fun albumGroups(artistId: String): List<AlbumGroupSummary> =
        albumGroups(artistId, includeAlbums = false)

    suspend fun albumGroups(artistId: String, includeAlbums: Boolean): List<AlbumGroupSummary> =
        albumGroups(artistId, includeAlbums, includeTracks = false)

    suspend fun albumGroups(artistId: String, includeAlbums: Boolean, includeTracks: Boolean): List<AlbumGroupSummary> =
        albumGroups(artistId, includeAlbums, includeTracks, includeWaveforms = true)

    suspend fun albumGroups(artistId: String, includeAlbums: Boolean, includeTracks: Boolean, includeWaveforms: Boolean): List<AlbumGroupSummary> =
        with(subsonic) {
            val parameters = listOf("artistId" to artistId) +
                (if (includeAlbums) listOf("includeAlbums" to "true") else emptyList()) +
                (if (includeTracks) listOf("includeTracks" to "true") else emptyList()) +
                (if (!includeWaveforms) listOf("includeWaveforms" to "false") else emptyList())
            call("getSparrowAlbumGroups", parameters)
                .getValue("albumGroups")
                .jsonObject
                .items("group")
        }

    suspend fun albumGroup(id: String): AlbumGroup =
        with(subsonic) { call("getSparrowAlbumGroup", listOf("id" to id)).field("albumGroup") }

    suspend fun preferEdition(groupId: String, editionId: String) {
        subsonic.call(
            "setSparrowPreferredEdition",
            listOf("id" to groupId, "editionId" to editionId),
            write = true,
        )
    }

    suspend fun librarySettings(): LibrarySettings =
        with(subsonic) { call("getSparrowLibrarySettings").field("librarySettings") }

    suspend fun scanReport(): ScanStatus =
        with(subsonic) { call("getSparrowScanReport").field("scanStatus") }

    suspend fun scanSettings(): ScanSettings =
        with(subsonic) { call("getSparrowScanSettings").field("scanSettings") }

    suspend fun setScanSettings(settings: ScanSettings): ScanSettings =
        with(subsonic) {
            call("setSparrowScanSettings",
                listOf("scanOnStart" to settings.scanOnStart.toString(),
                    "onlineMetadata" to settings.onlineMetadata.toString(),
                    "workers" to settings.workers.toString()), write = true).field("scanSettings")
        }

    suspend fun providerSettings(): ProviderSettings =
        with(subsonic) { call("getSparrowProviderSettings").field("providerSettings") }

    suspend fun setProviderSettings(values: Map<String, String>): ProviderSettings =
        with(subsonic) {
            call("setSparrowProviderSettings", values.toList(), write = true).field("providerSettings")
        }

    suspend fun podcastDirectory(): String =
        with(subsonic) { call("getSparrowPodcastStorage").getValue("podcastStorage").jsonObject.getValue("directory").jsonPrimitive.content }

    suspend fun setPodcastDirectory(directory: String): String =
        with(subsonic) { call("setSparrowPodcastStorage", listOf("directory" to directory), write = true)
            .getValue("podcastStorage").jsonObject.getValue("directory").jsonPrimitive.content }

    suspend fun oidcSettings(): OidcSettings =
        with(subsonic) { call("getSparrowOidcSettings").field("oidcSettings") }

    suspend fun setOidcSettings(values: Map<String, String>): OidcSettings =
        with(subsonic) { call("setSparrowOidcSettings", values.toList(), write = true).field("oidcSettings") }

    suspend fun fullScan(): ScanStatus =
        with(subsonic) { call("startScan", listOf("full" to "true"), write = true).field("scanStatus") }

    suspend fun setLibraryRoots(roots: List<String>): LibrarySettings =
        with(subsonic) {
            call("setSparrowLibrarySettings", roots.map { "root" to it }, write = true)
                .field("librarySettings")
        }

    suspend fun listeningStats(): ListeningStats =
        with(subsonic) { call("getSparrowListeningStats").field("listeningStats") }

    suspend fun yearInReview(year: Int): YearInReview =
        with(subsonic) {
            call("getSparrowYearInReview", listOf("year" to "$year")).field("yearInReview")
        }

    suspend fun guestDj(id: String): GuestDJ =
        with(subsonic) { call("getSparrowGuestDJ", listOf("id" to id)).field("guestDJ") }

    suspend fun oidcStatus(): OidcStatus {
        val response = subsonic.http.get("${subsonic.baseUrl}/auth/oidc/status")
        if (!response.status.isSuccess()) throw HttpFailure(response.status.value)
        return subsonic.decode(subsonic.json.parseToJsonElement(response.bodyAsText()))
    }

    private suspend fun devicePost(path: String, body: JsonObject): HttpResponse =
        subsonic.http.post("${subsonic.baseUrl}/auth/oidc/$path") {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }

    suspend fun startDevice(label: String = "Sparrow Desktop"): DeviceChallenge {
        val response =
            devicePost(
                "device",
                buildJsonObject {
                    put("kind", "apiKey")
                    put("label", label)
                },
            )
        if (!response.status.isSuccess()) throw HttpFailure(response.status.value)
        return subsonic.decode(subsonic.json.parseToJsonElement(response.bodyAsText()))
    }

    suspend fun pollDevice(deviceId: String): DeviceResult {
        val response = devicePost("device/token", buildJsonObject { put("deviceId", deviceId) })
        if (response.status.value in listOf(202, 429))
            return DeviceResult.Pending(response.headers["Retry-After"]?.toIntOrNull() ?: 5)
        if (!response.status.isSuccess()) throw HttpFailure(response.status.value)
        return DeviceResult.Approved(
            subsonic.decode(subsonic.json.parseToJsonElement(response.bodyAsText()))
        )
    }
}
