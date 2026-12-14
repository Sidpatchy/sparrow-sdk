package com.sidpatchy.sparrow.extensions

import com.sidpatchy.sparrow.opensubsonic.OpenSubsonicClient
import com.sidpatchy.sparrow.opensubsonic.Track
import com.sidpatchy.sparrow.opensubsonic.Album
import kotlin.jvm.JvmOverloads
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
data class SonicAnalysisStatus(
    val enabled: Boolean,
    val paused: Boolean,
    val active: Boolean,
    val analysisVersion: Int,
    val total: Long,
    val baseline: Long,
    val completed: Long,
    val running: Long,
    val pending: Long,
    val failed: Long,
    val unhashedTracks: Long,
    val currentPath: String? = null,
    val currentAudioHash: String? = null,
    val workerError: String? = null,
)

@Serializable
data class SonicAnalysisFailure(
    val audioHash: String,
    val version: Int,
    val attempts: Int,
    val error: String,
    val updated: Long,
    val path: String? = null,
)

@Serializable
data class SonicAnalysis(
    val audioHash: String,
    val version: Int,
    val complete: Boolean,
    val features: List<Double>,
    val opening: List<Double>,
    val closing: List<Double>,
    val durationSeconds: Double,
    val waveform: String? = null,
)

/** Actual playback evidence, oldest to newest; exclude unheard queue entries. */
@Serializable data class SonicPlayedTrack(val id: String, val fraction: Double = 1.0)

@Serializable
data class SonicRadioBatch(
    val stationId: String,
    val revision: Long,
    val entry: List<Track> = emptyList(),
    val reason: List<SonicRadioReason> = emptyList(),
)

@Serializable
data class SonicRadioReason(val trackId: String, val kind: String)

@Serializable
data class HomeAlbums(val shelves: Map<String, List<Album>> = emptyMap(), val anchor: Album? = null)

/** A finished playback observation, not an impression or a queued suggestion. */
@Serializable
data class SonicListeningEvent(
    val eventId: String,
    val trackId: String,
    val listenedMs: Long,
    val durationMs: Long,
    val occurredAt: Long,
    val action: String,
    val source: String,
    val sessionId: String,
    val stationId: String? = null,
)

@Serializable
data class SonicTasteProfile @JvmOverloads constructor(
    val events: Long,
    val tracks: Long,
    val sessions: Long,
    val listenedMs: Long,
    val radioMs: Long,
    val visualization: SonicTasteVisualization? = null,
)

@Serializable
data class SonicTasteVisualization(val tracks: List<SonicTasteTrack>, val genres: List<SonicTasteGenre>)

@Serializable
data class SonicTasteTrack(val id: String, val title: String, val artist: String, val strength: Double)

@Serializable
data class SonicTasteGenre(val name: String, val share: Double)

/**
 * Optional Sparrow Sonic API over the same authenticated OpenSubsonic connection.
 * Discover sparrowSonicManagement, sparrowSonicAnalysis, sparrowSonicDiscovery
 * and sparrowTasteProfile independently before using their operations.
 */
class SonicClient(private val subsonic: OpenSubsonicClient) {
    /**
     * Requires sparrowTasteProfile v1. Retry using the same immutable events and IDs.
     * listenedMs measures audible play time; seeking forward or waiting never adds time.
     * Use a stable sessionId across consecutive listening, and a new ID for each event.
     */
    suspend fun reportListeningEvents(events: List<SonicListeningEvent>) {
        require(events.size in 1..128)
        require(events.all {
            validId(it.eventId) && validId(it.trackId) && validId(it.sessionId) &&
                (it.stationId == null || validId(it.stationId)) &&
                it.listenedMs >= 0 && it.durationMs >= 0 && it.occurredAt >= 0 &&
                it.action in listeningActions && it.source in listeningSources
        }) { "Invalid listening event" }
        subsonic.call("reportSparrowListeningEvents",
            listOf("events" to subsonic.json.encodeToString(events)), write = true)
    }

    suspend fun tasteProfile(): SonicTasteProfile =
        with(subsonic) { call("getSparrowTasteProfile").field("tasteProfile") }

    /** Older v1 servers return totals and omit the visualization. */
    suspend fun tasteProfileWithVisualization(): SonicTasteProfile =
        with(subsonic) {
            call("getSparrowTasteProfile", listOf("includeVisualization" to "true")).field("tasteProfile")
        }

    /** Removes learned evidence for the authenticated listener. Play history and ratings are retained. */
    suspend fun resetTasteProfile(): SonicTasteProfile =
        with(subsonic) { call("resetSparrowTasteProfile", write = true).field("tasteProfile") }

    suspend fun analysisStatus(): SonicAnalysisStatus =
        with(subsonic) { call("getSparrowSonicAnalysisStatus").field("sonicAnalysisStatus") }

    suspend fun setEnabled(enabled: Boolean): SonicAnalysisStatus =
        with(subsonic) {
            call("setSparrowSonicEnabled", listOf("enabled" to enabled.toString()), write = true)
                .field("sonicAnalysisStatus")
        }

    suspend fun setAnalysisPaused(paused: Boolean): SonicAnalysisStatus =
        with(subsonic) {
            call("setSparrowSonicAnalysisPaused", listOf("paused" to paused.toString()), write = true)
                .field("sonicAnalysisStatus")
        }

    suspend fun retryAnalysis(): SonicAnalysisStatus =
        with(subsonic) { call("retrySparrowSonicAnalysis", write = true).field("sonicAnalysisStatus") }

    @Serializable
    private data class Failures(val failure: List<SonicAnalysisFailure> = emptyList())

    suspend fun analysisFailures(size: Int = 100, offset: Int = 0): List<SonicAnalysisFailure> =
        with(subsonic) {
            call("getSparrowSonicAnalysisFailures", listOf("size" to "$size", "offset" to "$offset"))
                .field<Failures>("sonicAnalysisFailures").failure
        }

    suspend fun analysis(trackId: String): SonicAnalysis =
        with(subsonic) {
            call("getSparrowSonicAnalysis", listOf("id" to trackId)).field("sonicAnalysis")
        }

    /**
     * Omit seedId for seedless radio. The seed, when supplied, is already playing.
     * Retain the caller-generated requestId and arguments if a network retry is needed.
     */
    suspend fun startRadio(
        requestId: String,
        seedId: String? = null,
        played: List<SonicPlayedTrack> = emptyList(),
        count: Int = 25,
    ): SonicRadioBatch =
        with(subsonic) {
            call("startSparrowRadio",
                radioArguments(requestId, played, count) + listOfNotNull(seedId?.let { "seedId" to it }),
                write = true).field("sonicRadio")
        }

    /** Requires sparrowCustomRadio. Variety: 0 = close to seed, 1 = balanced, 2 = explore. */
    suspend fun startCustomRadio(
        requestId: String, seedId: String? = null, artistSeedId: String? = null,
        variety: Int = 1, artistGap: Int = 0, played: List<SonicPlayedTrack> = emptyList(), count: Int = 25,
    ): SonicRadioBatch = with(subsonic) {
        require(variety in 0..2 && artistGap in 0..8 && (seedId == null || artistSeedId == null))
        val args = radioArguments(requestId, played, count) + listOfNotNull(
            seedId?.let { "seedId" to it }, artistSeedId?.let { "artistSeedId" to it },
            "variety" to "$variety", "artistGap" to "$artistGap")
        call("startSparrowRadio", args, write = true).field("sonicRadio")
    }

    suspend fun homeAlbums(): HomeAlbums = with(subsonic) {
        call("getSparrowHomeAlbums").field("homeAlbums")
    }

    /** Requires sparrowRadioPresets. prepare and exclusions require sparrowPersonalMixes.
     * Prepared batches have no live station ID and must not be continued. */
    suspend fun startTunedRadio(
        requestId: String, seedId: String? = null, artistSeedId: String? = null,
        variety: Int = 1, artistGap: Int = 0, played: List<SonicPlayedTrack> = emptyList(), count: Int = 25,
        preset: String? = null, feedbackTrackId: String? = null, feedbackDirection: Int? = null,
        referenceTrackIds: List<String> = emptyList(),
        excludedTrackIds: List<String> = emptyList(), prepare: Boolean = false,
    ): SonicRadioBatch = with(subsonic) {
        require(variety in 0..2 && artistGap in 0..8 && (seedId == null || artistSeedId == null))
        require((feedbackTrackId == null) == (feedbackDirection == null))
        require(feedbackDirection == null || feedbackDirection == -1 || feedbackDirection == 1)
        require(referenceTrackIds.size <= 12 && referenceTrackIds.all(::validId))
        require(excludedTrackIds.size <= 128 && excludedTrackIds.all(::validId))
        val args = radioArguments(requestId, played, count) + listOfNotNull(
            seedId?.let { "seedId" to it }, artistSeedId?.let { "artistSeedId" to it },
            "variety" to "$variety", "artistGap" to "$artistGap",
            preset?.let { "preset" to it }, feedbackTrackId?.let { "feedbackTrackId" to it },
            feedbackDirection?.let { "feedbackDirection" to "$it" },
            referenceTrackIds.takeIf { it.isNotEmpty() }?.let { "referenceTrackIds" to json.encodeToString(it) },
            excludedTrackIds.takeIf { it.isNotEmpty() }?.let { "excludedTrackIds" to json.encodeToString(it) },
            if (prepare) "prepare" to "true" else null,
        )
        call("startSparrowRadio", args, write = true).field("sonicRadio")
    }

    /** Continue using the last batch's revision and only playback observed since that batch. */
    suspend fun continueRadio(
        stationId: String,
        revision: Long,
        requestId: String,
        played: List<SonicPlayedTrack> = emptyList(),
        count: Int = 25,
    ): SonicRadioBatch =
        with(subsonic) {
            call("continueSparrowRadio",
                radioArguments(requestId, played, count) + listOf("stationId" to stationId, "revision" to "$revision"),
                write = true).field("sonicRadio")
        }

    private fun radioArguments(requestId: String, played: List<SonicPlayedTrack>, count: Int): List<Pair<String, String>> {
        require(requestId.isNotBlank() && requestId.length <= 128)
        require(count in 1..500)
        require(played.size <= 128 && played.all { it.id.isNotBlank() && it.fraction in 0.0..1.0 })
        return listOf("requestId" to requestId, "count" to "$count", "played" to subsonic.json.encodeToString(played))
    }

    private companion object {
        // The wire limit is in Unicode code points; a valid UTF-16 pair counts once.
        fun validId(id: String) = id.length <= 256 && id.isNotBlank() && id.none(Char::isISOControl) &&
            id.indices.count { i -> i == 0 || !id[i].isLowSurrogate() || !id[i - 1].isHighSurrogate() } <= 128

        val listeningActions = setOf("complete", "skip", "stop")
        val listeningSources = setOf("manual", "queue", "radio", "shuffle", "replay")
    }
}
