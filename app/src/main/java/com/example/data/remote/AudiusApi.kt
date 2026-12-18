package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

@JsonClass(generateAdapter = false)
data class AudiusHostsResponse(
    val data: List<String>? = null
)

@JsonClass(generateAdapter = false)
data class AudiusTracksResponse(
    val data: List<AudiusTrackDto>? = null
)

@JsonClass(generateAdapter = false)
data class AudiusTrackDto(
    val id: String? = null,
    val title: String? = null,
    val duration: Int? = null,
    val genre: String? = null,
    val mood: String? = null,
    val permalink: String? = null,
    @Json(name = "is_streamable") val isStreamable: Boolean? = null,
    @Json(name = "is_stream_gated") val isStreamGated: Boolean? = null,
    @Json(name = "play_count") val playCount: Long? = null,
    @Json(name = "favorite_count") val favoriteCount: Long? = null,
    val artwork: AudiusArtworkDto? = null,
    val user: AudiusUserDto? = null
)

@JsonClass(generateAdapter = false)
data class AudiusArtworkDto(
    @Json(name = "150x150") val small: String? = null,
    @Json(name = "480x480") val medium: String? = null,
    @Json(name = "1000x1000") val large: String? = null
)

@JsonClass(generateAdapter = false)
data class AudiusUserDto(
    val id: String? = null,
    val name: String? = null,
    val handle: String? = null,
    @Json(name = "is_verified") val isVerified: Boolean? = null
)

interface AudiusApiService {
    @GET("https://api.audius.co")
    suspend fun getDiscoveryHosts(): AudiusHostsResponse

    @GET
    suspend fun getTrendingTracks(
        @Url fullUrl: String,
        @Query("app_name") appName: String = "Cadence",
        @Query("limit") limit: Int = 25,
        @Query("genre") genre: String? = null,
        @Query("time") time: String = "week"
    ): AudiusTracksResponse

    @GET
    suspend fun searchTracks(
        @Url fullUrl: String,
        @Query("app_name") appName: String = "Cadence",
        @Query("query") query: String,
        @Query("limit") limit: Int = 25
    ): AudiusTracksResponse
}
