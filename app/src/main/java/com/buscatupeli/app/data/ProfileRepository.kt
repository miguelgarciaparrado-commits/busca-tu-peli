package com.buscatupeli.app.data

import kotlinx.coroutines.flow.Flow

class ProfileRepository(
    private val profileDao: ProfileDao,
    private val ownedPlatformDao: OwnedPlatformDao,
    private val activeProfileStore: ActiveProfileStore
) {

    val observeAll: Flow<List<Profile>> = profileDao.observeAll()

    suspend fun all(): List<Profile> = profileDao.all()

    suspend fun byId(id: Long): Profile? = profileDao.byId(id)

    suspend fun create(name: String, avatarColor: Int, avatarIcon: String): Long =
        profileDao.upsert(
            Profile(
                name = name,
                avatarColor = avatarColor,
                avatarIcon = avatarIcon
            )
        )

    suspend fun delete(id: Long) {
        profileDao.delete(id)
        ownedPlatformDao.clear(id)
        if (activeProfileStore.current() == id) activeProfileStore.clear()
    }

    suspend fun activate(id: Long) = activeProfileStore.set(id)

    suspend fun activeProfile(): Profile? {
        val id = activeProfileStore.current()
        return if (id == ActiveProfileStore.NONE) null else profileDao.byId(id)
    }

    fun observeOwnedPlatforms(profileId: Long): Flow<List<String>> =
        ownedPlatformDao.observeKeys(profileId)

    suspend fun ownedPlatforms(profileId: Long): List<String> =
        ownedPlatformDao.keys(profileId)

    suspend fun setOwnedPlatforms(profileId: Long, keys: List<String>) {
        ownedPlatformDao.clear(profileId)
        if (keys.isNotEmpty()) {
            ownedPlatformDao.insertAll(
                keys.map { OwnedPlatform(profileId, it) }
            )
        }
    }
}
