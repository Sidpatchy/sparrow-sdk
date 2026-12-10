package com.sidpatchy.sparrow.extensions

import com.sidpatchy.sparrow.opensubsonic.OpenSubsonicClient
import com.sidpatchy.sparrow.opensubsonic.Track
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
)

/**
 * Optional Sparrow Sonic API over the same authenticated OpenSubsonic connection.
 * Discover the sparrowSonicManagement, sparrowSonicAnalysis and
 * sparrowSonicDiscovery extensions independently before using their operations.
 */
class SonicClient(private val subsonic: OpenSubsonicClient) {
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
}
