package com.buscatupeli.app.tmdb

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {

    @GET("search/multi")
    suspend fun multiSearch(
        @Query("query") query: String,
        @Query("language") language: String = "es-ES",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): MultiSearchResponse

    @GET("{mediaType}/{id}/watch/providers")
    suspend fun watchProviders(
        @Path("mediaType") mediaType: String, // "movie" o "tv"
        @Path("id") id: Int
    ): WatchProvidersResponse

    @GET("{mediaType}/{id}/recommendations")
    suspend fun recommendations(
        @Path("mediaType") mediaType: String,
        @Path("id") id: Int,
        @Query("language") language: String = "es-ES",
        @Query("page") page: Int = 1
    ): PagedMediaResponse

    @GET("{mediaType}/{id}/similar")
    suspend fun similar(
        @Path("mediaType") mediaType: String,
        @Path("id") id: Int,
        @Query("language") language: String = "es-ES",
        @Query("page") page: Int = 1
    ): PagedMediaResponse

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("language") language: String = "es-ES",
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("with_genres") withGenres: String? = null,
        @Query("with_original_language") withLang: String? = null,
        @Query("with_watch_providers") withProviders: String? = null,
        @Query("watch_region") watchRegion: String? = null,
        @Query("page") page: Int = 1
    ): PagedMediaResponse

    @GET("discover/tv")
    suspend fun discoverTv(
        @Query("language") language: String = "es-ES",
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("with_genres") withGenres: String? = null,
        @Query("with_original_language") withLang: String? = null,
        @Query("with_watch_providers") withProviders: String? = null,
        @Query("watch_region") watchRegion: String? = null,
        @Query("page") page: Int = 1
    ): PagedMediaResponse

    @GET("trending/{mediaType}/{window}")
    suspend fun trending(
        @Path("mediaType") mediaType: String, // all | movie | tv
        @Path("window") window: String = "week",
        @Query("language") language: String = "es-ES"
    ): PagedMediaResponse

    @GET("genre/{mediaType}/list")
    suspend fun genres(
        @Path("mediaType") mediaType: String, // movie | tv
        @Query("language") language: String = "es-ES"
    ): GenreListResponse
}
