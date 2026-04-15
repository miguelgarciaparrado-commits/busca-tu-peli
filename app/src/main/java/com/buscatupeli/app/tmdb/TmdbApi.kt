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
}
