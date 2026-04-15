package com.buscatupeli.app.data

import android.content.Context
import com.buscatupeli.app.tmdb.TmdbClient

/**
 * Contenedor manual de dependencias. La app es pequeña y no justifica usar
 * Hilt: con un singleton basta.
 */
class AppContainer(context: Context) {
    private val db = AppDatabase.get(context)

    val profileDao: ProfileDao = db.profileDao()
    val interactionDao: InteractionDao = db.interactionDao()
    val ownedPlatformDao: OwnedPlatformDao = db.ownedPlatformDao()
    val mediaCacheDao: MediaCacheDao = db.mediaCacheDao()

    val activeProfileStore = ActiveProfileStore(context)

    val profileRepository = ProfileRepository(profileDao, ownedPlatformDao, activeProfileStore)
    val interactionRepository = InteractionRepository(interactionDao, mediaCacheDao)

    val tmdbApi = TmdbClient.api
}
