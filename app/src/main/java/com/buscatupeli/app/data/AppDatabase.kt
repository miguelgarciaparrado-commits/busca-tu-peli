package com.buscatupeli.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        Profile::class,
        Interaction::class,
        OwnedPlatform::class,
        MediaCacheEntry::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun interactionDao(): InteractionDao
    abstract fun ownedPlatformDao(): OwnedPlatformDao
    abstract fun mediaCacheDao(): MediaCacheDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "busca-tu-peli.db"
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
