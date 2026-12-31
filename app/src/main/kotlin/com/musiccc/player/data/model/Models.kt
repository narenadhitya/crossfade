package com.musiccc.player.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: String,
    val uri: String,
    val fileName: String,
    val folderPath: String,
    val title: String,
    val artist: String,
    val album: String,
    val trackNumber: Int,
    val year: Int,
    val durationMs: Long,
    val dateAdded: Long,
    val fileSize: Long,
    val mimeType: String,
    val artworkPath: String?,
    val isLiked: Boolean,
    val likedAt: Long,
    val playCount: Int,
    val lastPlayedAt: Long,
) {
    val displayArtist: String get() = artist.ifBlank { "Unknown Artist" }
    val artistNames: List<String> get() = splitArtists(artist)
    val primaryArtist: String get() = artistNames.firstOrNull() ?: "Unknown Artist"
    val displayAlbum: String get() = album.ifBlank { "Unknown Album" }
    val displayTitle: String get() = title.ifBlank { fileName.substringBeforeLast('.') }
}

private val PROTECTED_ARTIST_NAMES = listOf(
    "Tyler, The Creator",
    "Earth, Wind & Fire",
    "Simon & Garfunkel",
    "Florence + The Machine",
    "Florence + the Machine",
    "Above & Beyond",
    "Mumford & Sons",
    "Brooks & Dunn",
    "Daryl Hall & John Oates",
    "Hall & Oates",
    "Hootie & the Blowfish",
    "Hootie & The Blowfish",
    "She & Him",
    "Tegan & Sara",
    "AC/DC",
    "K/DA",
    "M/A/R/R/S",
    "B/B",
    "Crosby, Stills, Nash & Young",
    "Crosby, Stills & Nash",
    "Emerson, Lake & Palmer",
    "Peter, Paul & Mary",
    "Portugal. The Man",
    "Bob Marley & The Wailers",
    "Tom Petty & The Heartbreakers",
    "Huey Lewis & The News",
    "Kool & The Gang",
    "Bell Biv DeVoe",
    "Blood, Sweat & Tears",
    "Gnarls Barkley",
    "Chase & Status",
    "Angus & Julia Stone",
    "Tones & I",
    "Foster The People",
    "Black Eyed Peas",
    "Dan + Shay",
    "twenty one pilots",
)

private val ARTIST_SIMPLE_SLASH_REGEX = Regex("""(?<=[^\s/])/(?=[^\s/])""")

/**
 * Splits collaboration artist tags (e.g. "Artist A, Artist B", "A feat. B", "A & B", "A / B", "A; B", "A x B")
 * into distinct individual artist names while preserving well-known group names (e.g. "AC/DC", "Tyler, The Creator").
 */
fun splitArtists(raw: String): List<String> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return listOf("Unknown Artist")

    // Temporarily shield known single-artist names that contain delimiters like ',', '&', '+', or '/'.
    val placeholders = LinkedHashMap<String, String>()
    var working = trimmed
    PROTECTED_ARTIST_NAMES.sortedByDescending { it.length }.forEachIndexed { idx, name ->
        val regex = Regex("""(?i)(?<![\p{L}\p{N}])${Regex.escape(name)}(?![\p{L}\p{N}])""")
        if (regex.containsMatchIn(working)) {
            val match = regex.find(working)!!.value
            val token = "__ARTIST_TOKEN_${idx}__"
            placeholders[token] = match
            working = regex.replace(working, token)
        }
    }

    // Extract parenthetical/bracketed feat credits first so we don't drop or mis-nest them.
    val extras = mutableListOf<String>()
    val parenFeatRegex = Regex("""[\[(]\s*(?:feat\.?|ft\.?|featuring)\s+([^\]\)]+)[\])]""", RegexOption.IGNORE_CASE)
    working = parenFeatRegex.replace(working) { m ->
        extras.add(m.groupValues[1])
        " "
    }

    val parts = mutableListOf<String>()
    val mainSplitRegex = Regex(
        """\u0000|\s*;\s*|\s*,\s+|\s+(?:feat\.?|ft\.?|featuring|vs\.?|with|x|×|\+|&)\s+|\s*/\s*""",
        RegexOption.IGNORE_CASE,
    )

    fun addSplitSegments(text: String) {
        text.split(mainSplitRegex).forEach { seg ->
            // Also split unspaced slashes (e.g., "Arijit Singh/Shreya Ghoshal") after shielded names like AC/DC are protected.
            seg.split(ARTIST_SIMPLE_SLASH_REGEX).forEach { leaf ->
                var restored = leaf.trim()
                placeholders.forEach { (token, original) ->
                    restored = restored.replace(token, original)
                }
                restored = restored.trim(' ', ',', ';', '/', '-', '(', ')', '[', ']')
                if (restored.isNotEmpty()) {
                    parts.add(restored)
                }
            }
        }
    }

    addSplitSegments(working)
    extras.forEach { addSplitSegments(it) }

    // Deduplicate case-insensitively while preserving first-seen display casing.
    val seen = LinkedHashSet<String>()
    val result = mutableListOf<String>()
    for (name in parts) {
        val key = name.lowercase()
        if (seen.add(key)) {
            result.add(name)
        }
    }
    return result.ifEmpty { listOf(trimmed) }
}

enum class PlaylistKind {
    LIKED,
    FOLDER,
    CUSTOM,
    ALL_SONGS,
}

data class PlaylistSummary(
    val key: String, // e.g., "liked", "all", "folder:Chill/90s", "custom:<uuid>"
    val id: String, // raw folderPath or custom UUID
    val kind: PlaylistKind,
    val name: String,
    val subtitle: String,
    val folderPath: String? = null,
    val parentFolderPath: String? = null,
    val coverArtPath: String? = null,
    val fallbackArtPaths: List<String> = emptyList(),
    val trackCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val sortOrder: Int = 0,
    val lastOpenedAt: Long = 0L,
    val dateAdded: Long = 0L,
    val hasSubfolders: Boolean = false,
    val hasCustomCover: Boolean = false,
    val description: String = "",
)

data class ArtistSummary(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val totalDurationMs: Long,
    val artworkPath: String?,
    val totalPlays: Int,
)

data class AlbumSummary(
    val name: String,
    val artist: String,
    val year: Int,
    val trackCount: Int,
    val totalDurationMs: Long,
    val artworkPath: String?,
)

enum class TrackSortOption(val label: String) {
    CUSTOM("Custom order"),
    TITLE_ASC("Title (A–Z)"),
    TITLE_DESC("Title (Z–A)"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION_ASC("Shortest first"),
    DURATION_DESC("Longest first"),
    DATE_ADDED_NEW("Recently added"),
    FILENAME("Filename"),
}

enum class LibrarySortOption(val label: String) {
    RECENT("Recents"),
    PINNED_CUSTOM("Custom order"),
    NAME_ASC("Alphabetical"),
    MOST_SONGS("Most songs"),
    RECENTLY_ADDED("Recently added"),
}

enum class HomeFilter(val label: String) {
    ALL("All"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    RECENT("Recent"),
    ALBUMS("Albums"),
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE,
}

data class SleepTimerState(
    val active: Boolean = false,
    val endOfTrack: Boolean = false,
    val remainingMs: Long = 0L,
    val label: String = "",
)

data class ScanProgress(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val statusText: String = "",
    val lastScanError: String? = null,
)

data class TagEditRequest(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val trackNumber: Int,
    val year: Int,
    val newCoverBytes: ByteArray? = null,
    val newCoverMimeType: String? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TagEditRequest) return false
        return trackId == other.trackId &&
            title == other.title &&
            artist == other.artist &&
            album == other.album &&
            trackNumber == other.trackNumber &&
            year == other.year &&
            newCoverBytes.contentEquals(other.newCoverBytes) &&
            newCoverMimeType == other.newCoverMimeType
    }

    override fun hashCode(): Int {
        var result = trackId.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + artist.hashCode()
        result = 31 * result + album.hashCode()
        result = 31 * result + trackNumber
        result = 31 * result + year
        result = 31 * result + (newCoverBytes?.contentHashCode() ?: 0)
        result = 31 * result + (newCoverMimeType?.hashCode() ?: 0)
        return result
    }
}

@Serializable
data class SavedQueueItem(
    val trackId: String,
    val uri: String,
)

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long,
    val settings: BackupSettings,
    val likedTracks: List<BackupLikedTrack>,
    val playStats: List<BackupPlayStat>,
    val folderMetadata: List<BackupFolderMeta>,
    val customPlaylists: List<BackupCustomPlaylist>,
    val recentSearches: List<String>,
)

@Serializable
data class BackupSettings(
    val autoRescanOnLaunch: Boolean = true,
    val hideShortClips: Boolean = true,
    val minDurationSec: Int = 30,
    val crossfadeSeconds: Int = 0,
    val dynamicTintEnabled: Boolean = true,
    val libraryGridView: Boolean = false,
)

@Serializable
data class BackupLikedTrack(
    val trackId: String,
    val relativePath: String,
    val likedAt: Long,
)

@Serializable
data class BackupPlayStat(
    val trackId: String,
    val relativePath: String,
    val playCount: Int,
    val lastPlayedAt: Long,
)

@Serializable
data class BackupFolderMeta(
    val folderPath: String,
    val displayName: String,
    val isPinned: Boolean,
    val pinOrder: Int,
    val sortOrder: Int,
    val lastOpenedAt: Long,
)

@Serializable
data class BackupCustomPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val isPinned: Boolean,
    val pinOrder: Int,
    val sortOrder: Int,
    val lastOpenedAt: Long,
    val createdAt: Long,
    val trackIds: List<String>,
)

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatTotalDurationHuman(ms: Long): String {
    if (ms <= 0L) return "0 min"
    val totalMinutes = (ms / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "$minutes min"
    }
}

fun folderPlaylistKey(folderPath: String): String = "folder:$folderPath"
fun customPlaylistKey(id: String): String = "custom:$id"
const val LIKED_PLAYLIST_KEY = "liked"
const val ALL_SONGS_PLAYLIST_KEY = "all"
