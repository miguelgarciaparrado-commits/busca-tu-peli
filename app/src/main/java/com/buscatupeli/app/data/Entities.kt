package com.buscatupeli.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Perfil local (no hay cuenta en la nube). Cada tele puede tener varios
 * perfiles y cada uno mantiene su propio historial y sus plataformas
 * contratadas.
 */
@Entity(tableName = "profiles")
data class Profile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Color ARGB del fondo del avatar. */
    val avatarColor: Int,
    /** Nombre del enum ProfileAvatar con el icono temático. */
    val avatarIcon: String = "CLAPPERBOARD",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Tipos de señal que recogemos del usuario. El peso crece con el compromiso
 * explícito: lanzar la app es más fuerte que solo abrir la ficha, que a su
 * vez es más fuerte que buscar.
 */
enum class Signal(val weight: Double) {
    SEARCHED(0.5),
    OPENED(1.0),
    LAUNCHED(2.5),
    LIKED(4.0),
    DISLIKED(-5.0)
}

@Entity(
    tableName = "interactions",
    indices = [
        Index(value = ["profileId", "timestamp"]),
        Index(value = ["profileId", "tmdbId", "mediaType"])
    ]
)
data class Interaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val tmdbId: Int,
    val mediaType: String,       // "movie" | "tv"
    val signal: Signal,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Plataformas que el usuario declara tener contratadas. El recomendador sólo
 * sugiere contenido disponible en alguna de ellas.
 */
@Entity(tableName = "owned_platforms", primaryKeys = ["profileId", "platformKey"])
data class OwnedPlatform(
    val profileId: Long,
    val platformKey: String // nombre del enum PlatformKey
)

/**
 * Cache de metadatos de un título para no re-consultar TMDB cada vez y para
 * alimentar el perfil de géneros sin depender de red.
 */
@Entity(
    tableName = "media_cache",
    primaryKeys = ["tmdbId", "mediaType"]
)
data class MediaCacheEntry(
    val tmdbId: Int,
    val mediaType: String,
    val title: String,
    val overview: String?,
    val posterPath: String?,
    val backdropPath: String?,
    /** Ids de género TMDB serializados como CSV. */
    val genreIdsCsv: String,
    val originalLanguage: String?,
    val releaseYear: String?,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val genreIds: List<Int>
        get() = if (genreIdsCsv.isBlank()) emptyList()
        else genreIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
}
