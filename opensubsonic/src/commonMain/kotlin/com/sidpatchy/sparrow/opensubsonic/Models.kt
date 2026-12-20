package com.sidpatchy.sparrow.opensubsonic

import kotlinx.serialization.Serializable

@Serializable
data class Artist(
    val id: String,
    val name: String,
    val coverArt: String? = null,
    val albumCount: Int = 0,
    val genre: String? = null,
    val album: List<Album> = emptyList(),
    val sparrowRomanizedName: String? = null,
)

@Serializable
data class Album(
    val id: String,
    val name: String,
    val artist: String = "",
    val artistId: String? = null,
    val coverArt: String? = null,
    val year: Int? = null,
    val version: String? = null,
    val sparrowAlbumGroupId: String? = null,
    val genre: String? = null,
    val songCount: Int = 0,
    val duration: Int = 0,
    val song: List<Track> = emptyList(),
    val originalReleaseDate: ReleaseDate? = null,
    val releaseTypes: List<String> = emptyList(),
    val sparrowArtistCoverArt: String? = null,
    val sparrowRomanizedArtist: String? = null,
    val userRating: Int? = null,
    val starred: String? = null,
)

@Serializable
data class ReleaseDate(val year: Int? = null, val month: Int? = null, val day: Int? = null)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val albumId: String? = null,
    val coverArt: String? = null,
    val duration: Int = 0,
    val track: Int = 0,
    val discNumber: Int = 0,
    val starred: String? = null,
    val suffix: String? = null,
    val contentType: String? = null,
    val year: Int? = null,
    val userRating: Int? = null,
    val bitRate: Int? = null,
    val samplingRate: Int? = null,
    val bitDepth: Int? = null,
    val size: Long? = null,
    val artistId: String? = null,
    val sparrowWaveform: String? = null,
    val sparrowSkipCount: Long? = null,
    val sparrowResumeOffset: Long? = null,
    val sparrowRomanizedArtist: String? = null,
)

@Serializable data class Genre(val value: String, val songCount: Int = 0, val albumCount: Int = 0)

@Serializable
data class SearchResult(
    val artist: List<Artist> = emptyList(),
    val album: List<Album> = emptyList(),
    val song: List<Track> = emptyList(),
)

@Serializable data class Extension(val name: String, val versions: List<Int>)

@Serializable
data class LyricsList(
    val structuredLyrics: List<StructuredLyrics> = emptyList(),
    val sparrowSource: String? = null,
    val sparrowInstrumental: Boolean = false,
    val sparrowProvider: String? = null,
    val sparrowProviders: List<LyricProvider> = emptyList(),
    val sparrowCredits: List<LyricCredit> = emptyList(),
    val sparrowNoStore: Boolean = false,
)

@Serializable data class LyricProvider(val id: String, val name: String, val cached: Boolean = false)

@Serializable data class LyricCredit(val name: String, val url: String? = null)

@Serializable
data class StructuredLyrics(
    val lang: String,
    val synced: Boolean,
    val line: List<LyricLine> = emptyList(),
    val displayArtist: String? = null,
    val displayTitle: String? = null,
    val offset: Long = 0,
    val kind: String = "main",
    val cueLine: List<LyricCueLine> = emptyList(),
    val agents: List<LyricAgent> = emptyList(),
)

/** Song-local vocal attribution. Roles are main, voice, group or bg. */
@Serializable data class LyricAgent(val id: String, val role: String, val name: String? = null)

@Serializable
data class LyricLine(
    val value: String,
    val start: Long? = null,
    val end: Long? = null,
    val sparrowBackground: Boolean = false,
)

/** Index refers to the original line array, before filtering blank lines or sorting by time. */
@Serializable
data class LyricCueLine(
    val index: Int,
    val value: String? = null,
    val cue: List<LyricCue> = emptyList(),
    val start: Long? = null,
    val end: Long? = null,
    val agentId: String? = null,
)

/** Times are absolute milliseconds; byteStart and byteEnd are inclusive offsets in UTF-8. */
@Serializable
data class LyricCue(
    val start: Long,
    val byteStart: Int,
    val byteEnd: Int,
    val value: String,
    val end: Long? = null,
)

@Serializable
data class User(
    val username: String,
    val email: String? = null,
    val adminRole: Boolean = false,
    val streamRole: Boolean = false,
    val downloadRole: Boolean = false,
    val maxBitRate: Int = 0,
    val settingsRole: Boolean = false,
    val commentRole: Boolean = false,
    val shareRole: Boolean = false,
    val jukeboxRole: Boolean = false,
    val podcastRole: Boolean = false,
)

@Serializable
data class ScanStatus(
    val scanning: Boolean,
    val count: Long = 0,
    val error: String? = null,
    val phase: String? = null,
    val startedAt: Long = 0,
    val finishedAt: Long = 0,
    val updatedAt: Long = 0,
    val discovered: Int = 0,
    val completed: Int = 0,
    val unchanged: Int = 0,
    val failed: Int = 0,
    val phaseCompleted: Int = 0,
    val phaseTotal: Int = 0,
    val issueCount: Int = 0,
    val currentPath: String? = null,
    val issues: List<ScanIssue> = emptyList(),
    val operation: String? = null,
    val metadataChecked: Int? = null,
    val artworkSummary: ArtworkSummary? = null,
    val artworkLinks: List<ArtworkSourceLink> = emptyList(),
)

@Serializable data class ScanIssue(val phase: String, val path: String, val reason: String)

@Serializable data class ArtworkSummary(val found: Int, val needsChoice: Int, val noImage: Int, val unavailable: Int)

@Serializable data class ArtworkSourceLink(val label: String, val url: String)

@Serializable
data class PlayQueue(
    val entry: List<Track> = emptyList(),
    val current: String? = null,
    val currentIndex: Int? = null,
    val position: Long = 0,
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val songCount: Int = 0,
    val duration: Int = 0,
    val entry: List<Track> = emptyList(),
    val owner: String? = null,
    val readonly: Boolean = false,
    val sparrowCovers: List<String> = emptyList(),
)
