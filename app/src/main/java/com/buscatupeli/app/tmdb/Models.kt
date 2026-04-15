package com.buscatupeli.app.tmdb

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MultiSearchResponse(
    val page: Int = 1,
    val results: List<MediaResult> = emptyList(),
    @Json(name = "total_results") val totalResults: Int = 0
)

@JsonClass(generateAdapter = true)
data class MediaResult(
    val id: Int,
    @Json(name = "media_type") val mediaType: String? = null,
    val title: String? = null,          // movie
    val name: String? = null,           // tv / person
    val overview: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    @Json(name = "vote_average") val voteAverage: Double? = null
) {
    val displayTitle: String get() = title ?: name ?: "(sin título)"
    val year: String? get() = (releaseDate ?: firstAirDate)?.take(4)?.takeIf { it.isNotBlank() }
}

@JsonClass(generateAdapter = true)
data class WatchProvidersResponse(
    val id: Int = 0,
    val results: Map<String, CountryProviders> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class CountryProviders(
    val link: String? = null,
    val flatrate: List<Provider>? = null,
    val rent: List<Provider>? = null,
    val buy: List<Provider>? = null,
    val ads: List<Provider>? = null,
    val free: List<Provider>? = null
)

@JsonClass(generateAdapter = true)
data class Provider(
    @Json(name = "provider_id") val providerId: Int,
    @Json(name = "provider_name") val providerName: String,
    @Json(name = "logo_path") val logoPath: String? = null,
    @Json(name = "display_priority") val displayPriority: Int = 0
)
