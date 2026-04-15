package com.buscatupeli.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt ASC")
    suspend fun all(): List<Profile>

    @Query("SELECT * FROM profiles ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Profile>>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): Profile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: Profile): Long

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface InteractionDao {

    @Insert
    suspend fun insert(interaction: Interaction)

    @Query(
        """
        SELECT * FROM interactions
        WHERE profileId = :profileId AND timestamp >= :sinceMillis
        ORDER BY timestamp DESC
        """
    )
    suspend fun recent(profileId: Long, sinceMillis: Long): List<Interaction>

    @Query(
        """
        SELECT * FROM interactions
        WHERE profileId = :profileId
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    suspend fun latest(profileId: Long, limit: Int): List<Interaction>

    @Query(
        """
        SELECT DISTINCT tmdbId FROM interactions
        WHERE profileId = :profileId AND mediaType = :mediaType
        """
    )
    suspend fun interactedIds(profileId: Long, mediaType: String): List<Int>

    @Query("DELETE FROM interactions WHERE profileId = :profileId")
    suspend fun clear(profileId: Long)

    @Query(
        """
        SELECT COUNT(*) FROM interactions
        WHERE profileId = :profileId
          AND tmdbId = :tmdbId
          AND mediaType = :mediaType
          AND signal = :signal
        """
    )
    suspend fun count(
        profileId: Long,
        tmdbId: Int,
        mediaType: String,
        signal: Signal
    ): Int
}

@Dao
interface OwnedPlatformDao {
    @Query("SELECT platformKey FROM owned_platforms WHERE profileId = :profileId")
    suspend fun keys(profileId: Long): List<String>

    @Query("SELECT platformKey FROM owned_platforms WHERE profileId = :profileId")
    fun observeKeys(profileId: Long): Flow<List<String>>

    @Query("DELETE FROM owned_platforms WHERE profileId = :profileId")
    suspend fun clear(profileId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<OwnedPlatform>)
}

@Dao
interface MediaCacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MediaCacheEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MediaCacheEntry>)

    @Query(
        """
        SELECT * FROM media_cache
        WHERE tmdbId = :tmdbId AND mediaType = :mediaType
        LIMIT 1
        """
    )
    suspend fun get(tmdbId: Int, mediaType: String): MediaCacheEntry?

    @Query(
        """
        SELECT * FROM media_cache
        WHERE (tmdbId || '|' || mediaType) IN (:keys)
        """
    )
    suspend fun byKeys(keys: List<String>): List<MediaCacheEntry>
}
