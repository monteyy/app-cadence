package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

@JsonClass(generateAdapter = false)
data class RadioStationDto(
    val stationuuid: String? = null,
    val name: String? = null,
    val url: String? = null,
    @Json(name = "url_resolved") val urlResolved: String? = null,
    val homepage: String? = null,
    val favicon: String? = null,
    val tags: String? = null,
    val country: String? = null,
    val countrycode: String? = null,
    val codec: String? = null,
    val bitrate: Int? = null,
    val votes: Long? = null,
    val clickcount: Long? = null,
    val lastcheckok: Int? = null
)

interface RadioBrowserApiService {
    @GET
    suspend fun searchStations(
        @Url fullUrl: String,
        @Query("name") name: String? = null,
        @Query("tag") tag: String? = null,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("is_https") isHttps: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 25
    ): List<RadioStationDto>
}
