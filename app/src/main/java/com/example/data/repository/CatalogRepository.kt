package com.example.data.repository

import com.example.data.remote.AudiusApiService
import com.example.data.remote.AudiusTrackDto
import com.example.data.remote.NetworkModule
import com.example.data.remote.RadioBrowserApiService
import com.example.data.remote.RadioStationDto
import com.example.model.MediaKind
import com.example.model.MediaTrack
import com.example.model.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CatalogRepository(
    private val audiusApi: AudiusApiService = NetworkModule.audiusApi,
    private val radioApi: RadioBrowserApiService = NetworkModule.radioBrowserApi
) {
    private val fallbackAudiusHosts = listOf(
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
        "https://discoveryprovider3.audius.co"
    )

    private val radioMirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://fr1.api.radio-browser.info"
    )

    @Volatile
    private var cachedAudiusHosts: List<String> = emptyList()

    private suspend fun resolveAudiusHosts(): List<String> {
        if (cachedAudiusHosts.isNotEmpty()) return cachedAudiusHosts
        val discovered = runCatching {
            audiusApi.getDiscoveryHosts().data
                .orEmpty()
                .map { it.trimEnd('/') }
                .filter { it.startsWith("https://") }
                .take(4)
        }.getOrDefault(emptyList())

        val combined = (discovered + fallbackAudiusHosts).distinct()
        cachedAudiusHosts = combined
        return combined
    }

    suspend fun getTrendingTracks(genre: String? = null, limit: Int = 25): Result<List<MediaTrack>> =
        withContext(Dispatchers.IO) {
            val normalizedGenre = genre?.takeIf { it.isNotBlank() && !it.equals("All", ignoreCase = true) }
            val hosts = resolveAudiusHosts()
            var lastError: Throwable? = null

            for (host in hosts) {
                try {
                    val response = audiusApi.getTrendingTracks(
                        fullUrl = "$host/v1/tracks/trending",
                        genre = normalizedGenre,
                        limit = limit
                    )
                    val mapped = response.data.orEmpty().mapNotNull { it.toMediaTrack(host) }
                    if (mapped.isNotEmpty()) {
                        return@withContext Result.success(mapped)
                    }
                } catch (e: Throwable) {
                    lastError = e
                }
            }
            Result.failure(lastError ?: IllegalStateException("Unable to reach Audius open catalog"))
        }

    suspend fun searchTracks(query: String, limit: Int = 25): Result<List<MediaTrack>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
            val hosts = resolveAudiusHosts()
            var lastError: Throwable? = null

            for (host in hosts) {
                try {
                    val response = audiusApi.searchTracks(
                        fullUrl = "$host/v1/tracks/search",
                        query = trimmed,
                        limit = limit
                    )
                    val mapped = response.data.orEmpty().mapNotNull { it.toMediaTrack(host) }
                    return@withContext Result.success(mapped)
                } catch (e: Throwable) {
                    lastError = e
                }
            }
            Result.failure(lastError ?: IllegalStateException("Unable to search Audius catalog"))
        }

    suspend fun getRadioStations(
        tag: String? = null,
        query: String? = null,
        limit: Int = 25
    ): Result<List<MediaTrack>> = withContext(Dispatchers.IO) {
        val cleanTag = tag?.trim()?.takeIf { it.isNotEmpty() && !it.equals("All", ignoreCase = true) }
        val cleanQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        var lastError: Throwable? = null

        for (mirror in radioMirrors) {
            try {
                val stations = radioApi.searchStations(
                    fullUrl = "$mirror/json/stations/search",
                    name = cleanQuery,
                    tag = cleanTag,
                    limit = limit + 10
                )
                val mapped = stations
                    .mapNotNull { it.toMediaTrack() }
                    .distinctBy { it.streamUrl }
                    .take(limit)
                if (mapped.isNotEmpty() || cleanQuery != null) {
                    return@withContext Result.success(mapped)
                }
            } catch (e: Throwable) {
                lastError = e
            }
        }
        Result.failure(lastError ?: IllegalStateException("Unable to reach Radio Browser directory"))
    }

    private fun AudiusTrackDto.toMediaTrack(host: String): MediaTrack? {
        val trackId = id?.takeIf { it.isNotBlank() } ?: return null
        val trackTitle = title?.trim()?.takeIf { it.isNotBlank() } ?: return null
        if (isStreamable == false || isStreamGated == true) return null

        val artistName = user?.name?.trim()?.takeIf { it.isNotBlank() }
            ?: user?.handle?.trim()?.takeIf { it.isNotBlank() }
            ?: "Independent Artist"

        val art = artwork?.large?.takeIf { it.startsWith("https://") }
            ?: artwork?.medium?.takeIf { it.startsWith("https://") }
            ?: artwork?.small?.takeIf { it.startsWith("https://") }

        val homepage = permalink?.let { path ->
            if (path.startsWith("http")) path else "https://audius.co$path"
        }.orEmpty()

        return MediaTrack(
            id = "audius_$trackId",
            title = trackTitle,
            artist = artistName,
            artistHandle = user?.handle?.let { "@$it" }.orEmpty(),
            artworkUrl = art,
            streamUrl = "$host/v1/tracks/$trackId/stream?app_name=Cadence",
            durationSeconds = (duration ?: 0).coerceAtLeast(0),
            genre = genre.orEmpty(),
            source = StreamSource.AUDIUS,
            kind = MediaKind.TRACK,
            playCount = playCount ?: 0L,
            favoriteCount = favoriteCount ?: 0L,
            codec = "MP3",
            homepageUrl = homepage
        )
    }

    private fun RadioStationDto.toMediaTrack(): MediaTrack? {
        val uuid = stationuuid?.takeIf { it.isNotBlank() } ?: return null
        val stationName = name?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotBlank() } ?: return null
        if (lastcheckok == 0) return null

        val resolved = urlResolved?.trim()?.takeIf { it.startsWith("https://") }
            ?: url?.trim()?.takeIf { it.startsWith("https://") }
            ?: return null

        val firstTag = tags?.split(",")?.firstOrNull()?.trim()
            ?.replaceFirstChar { it.uppercase() }
            .orEmpty()

        val iconUrl = favicon?.trim()?.takeIf { it.startsWith("https://") }

        return MediaTrack(
            id = "radio_$uuid",
            title = stationName,
            artist = listOfNotNull(
                country?.trim()?.takeIf { it.isNotEmpty() },
                firstTag.takeIf { it.isNotEmpty() }
            ).joinToString(" · ").ifBlank { "Live Public Broadcast" },
            artworkUrl = iconUrl,
            streamUrl = resolved,
            durationSeconds = 0,
            genre = firstTag.ifBlank { "Live Radio" },
            source = StreamSource.RADIO_BROWSER,
            kind = MediaKind.LIVE_RADIO,
            playCount = clickcount ?: 0L,
            favoriteCount = votes ?: 0L,
            bitrateKbps = (bitrate ?: 0).coerceAtLeast(0),
            codec = codec?.uppercase()?.ifBlank { "HTTPS" } ?: "HTTPS",
            country = country.orEmpty(),
            homepageUrl = homepage?.takeIf { it.startsWith("https://") }.orEmpty()
        )
    }
}
