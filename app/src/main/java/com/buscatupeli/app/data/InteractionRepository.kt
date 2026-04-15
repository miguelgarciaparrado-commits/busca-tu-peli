package com.buscatupeli.app.data

import com.buscatupeli.app.tmdb.MediaResult

class InteractionRepository(
    private val interactionDao: InteractionDao,
    private val mediaCacheDao: MediaCacheDao
) {

    /**
     * Registra una interacción. Si se pasa el MediaResult, también cacheamos
     * los metadatos del título (géneros, póster, idioma original…) para que
     * el recomendador pueda construir el perfil sin volver a red.
     */
    suspend fun log(
        profileId: Long,
        tmdbId: Int,
        mediaType: String,
        signal: Signal,
        media: MediaResult? = null
    ) {
        interactionDao.insert(
            Interaction(
                profileId = profileId,
                tmdbId = tmdbId,
                mediaType = mediaType,
                signal = signal
            )
        )
        media?.let { cache(it, mediaType) }
    }

    suspend fun cache(media: MediaResult, mediaType: String) {
        mediaCacheDao.upsert(
            MediaCacheEntry(
                tmdbId = media.id,
                mediaType = mediaType,
                title = media.displayTitle,
                overview = media.overview,
                posterPath = media.posterPath,
                backdropPath = media.backdropPath,
                genreIdsCsv = media.genreIds.orEmpty().joinToString(","),
                originalLanguage = media.originalLanguage,
                releaseYear = media.year
            )
        )
    }

    suspend fun recent(profileId: Long, sinceMillis: Long): List<Interaction> =
        interactionDao.recent(profileId, sinceMillis)

    suspend fun latest(profileId: Long, limit: Int): List<Interaction> =
        interactionDao.latest(profileId, limit)

    suspend fun interactedIds(profileId: Long, mediaType: String): Set<Int> =
        interactionDao.interactedIds(profileId, mediaType).toSet()

    suspend fun clear(profileId: Long) = interactionDao.clear(profileId)

    suspend fun mediaCache(tmdbId: Int, mediaType: String): MediaCacheEntry? =
        mediaCacheDao.get(tmdbId, mediaType)

    suspend fun hasSignal(
        profileId: Long,
        tmdbId: Int,
        mediaType: String,
        signal: Signal
    ): Boolean = interactionDao.count(profileId, tmdbId, mediaType, signal) > 0
}
