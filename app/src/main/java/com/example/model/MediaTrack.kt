package com.example.model

enum class StreamSource(val displayName: String, val licenseNote: String) {
    AUDIUS(
        displayName = "Audius Open Stream",
        licenseNote = "Authorized direct artist stream via Audius Open Protocol"
    ),
    RADIO_BROWSER(
        displayName = "Live Public Radio",
        licenseNote = "Verified HTTPS broadcast via Radio Browser public directory"
    )
}

enum class MediaKind {
    TRACK,
    LIVE_RADIO
}

data class MediaTrack(
    val id: String,
    val title: String,
    val artist: String,
    val artistHandle: String = "",
    val artworkUrl: String? = null,
    val streamUrl: String,
    val durationSeconds: Int = 0,
    val genre: String = "",
    val source: StreamSource,
    val kind: MediaKind,
    val playCount: Long = 0,
    val favoriteCount: Long = 0,
    val bitrateKbps: Int = 0,
    val codec: String = "",
    val country: String = "",
    val homepageUrl: String = ""
) {
    val isLive: Boolean get() = kind == MediaKind.LIVE_RADIO

    val legalBadgeLabel: String
        get() = when (source) {
            StreamSource.AUDIUS -> "Audius · Open Stream"
            StreamSource.RADIO_BROWSER -> if (bitrateKbps > 0) {
                "Live Radio · ${codec.ifBlank { "HTTPS" }} ${bitrateKbps}k"
            } else {
                "Live Radio · HTTPS"
            }
        }
}

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val coverUrl: String?,
    val createdAt: Long
)

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class ThemePreference(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class SurfaceStyle(val label: String) {
    SOLID("Solid"),
    FROSTED("Frosted"),
    LIQUID("Liquid")
}

object GenreCatalog {
    val discoverGenres = listOf(
        "All",
        "Electronic",
        "Lo-Fi",
        "Hip-Hop/Rap",
        "Ambient",
        "Jazz",
        "Indie",
        "Rock",
        "Classical",
        "Alternative"
    )

    val radioTags = listOf(
        "chill",
        "jazz",
        "lofi",
        "electronic",
        "classical",
        "indie",
        "ambient",
        "rock",
        "world",
        "news"
    )

    fun displayGenreLabel(raw: String): String = when (raw) {
        "Hip-Hop/Rap" -> "Hip-Hop"
        else -> raw.replaceFirstChar { it.uppercase() }
    }
}
