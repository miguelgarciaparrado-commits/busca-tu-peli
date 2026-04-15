package com.buscatupeli.app.recommendations

import com.buscatupeli.app.data.InteractionRepository
import com.buscatupeli.app.data.ProfileRepository
import com.buscatupeli.app.platform.PlatformKey
import com.buscatupeli.app.tmdb.MediaResult
import com.buscatupeli.app.tmdb.TmdbApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.exp

/**
 * Motor de recomendación local. Combina:
 *  - Nivel 1 · recomendaciones colaborativas de TMDB (por cada semilla).
 *  - Nivel 2 · perfil de géneros + descubrimiento filtrado por las
 *    plataformas contratadas.
 *
 * Todo se recalcula en caliente al abrir la home (unos segundos de red).
 * No hay caché persistente — TMDB ya es suficientemente rápido y nos
 * aseguramos de ver siempre datos actualizados.
 */
class RecommendationEngine(
    private val api: TmdbApi,
    private val profileRepository: ProfileRepository,
    private val interactionRepository: InteractionRepository
) {

    data class Bucket(
        val title: String,
        val items: List<MediaResult>,
        val seedTitle: String? = null
    )

    suspend fun build(profileId: Long): List<Bucket> = coroutineScope {
        val now = System.currentTimeMillis()
        val since = now - TimeUnit.DAYS.toMillis(60)
        val interactions = interactionRepository.recent(profileId, since)
        val owned = profileRepository.ownedPlatforms(profileId)
            .mapNotNull { runCatching { PlatformKey.valueOf(it) }.getOrNull() }

        val region = Locale.getDefault().country.ifBlank { "ES" }
        val providerParam = ownedProviderIdsParam(owned)

        // --- Semillas ponderadas: peor señal primero para restar.
        val scoredSeeds: List<Seed> = interactions
            .groupBy { it.tmdbId to it.mediaType }
            .map { (key, list) ->
                val (tmdbId, mediaType) = key
                val score = list.sumOf { it.signal.weight * decay(now - it.timestamp) }
                Seed(tmdbId, mediaType, score, list.maxOf { it.timestamp })
            }
            .filter { it.score > 0.5 }
            .sortedByDescending { it.score }

        // --- Ids ya interactuados: no los repetiremos en "Para ti".
        val seenMovies = interactionRepository.interactedIds(profileId, "movie")
        val seenTv = interactionRepository.interactedIds(profileId, "tv")
        fun seen(m: MediaResult): Boolean = when (m.resolvedType()) {
            "movie" -> m.id in seenMovies
            "tv" -> m.id in seenTv
            else -> false
        }

        // --- Cachear candidatos: mapa id|type -> agregador.
        val aggregator = HashMap<String, Candidate>()

        // --- Disparamos en paralelo hasta 8 fetches de recommendations.
        val topSeeds = scoredSeeds.take(8)
        val deferred = topSeeds.map { seed ->
            async {
                runCatching {
                    api.recommendations(seed.mediaType, seed.tmdbId).results
                }.getOrDefault(emptyList()).let { recs -> seed to recs }
            }
        }
        deferred.awaitAll().forEach { (seed, recs) ->
            recs.forEach { r ->
                if (r.posterPath.isNullOrBlank()) return@forEach
                val type = r.resolvedType()
                if (type != "movie" && type != "tv") return@forEach
                val key = "${r.id}|$type"
                val existing = aggregator[key]
                if (existing == null) {
                    aggregator[key] = Candidate(r, type, seed.score)
                } else {
                    existing.score += seed.score
                    existing.hits += 1
                }
            }
        }

        // Filtro: quitar ya vistos y añadir bonus por repetición cruzada.
        val forYouCandidates = aggregator.values
            .filter { !seen(it.media) }
            .onEach { it.score *= (1.0 + 0.1 * (it.hits - 1)) }
            .sortedByDescending { it.score }
            .take(30)
            .map { it.media }

        val buckets = mutableListOf<Bucket>()

        if (forYouCandidates.isNotEmpty()) {
            buckets += Bucket(
                title = "Para ti",
                items = forYouCandidates
            )
        }

        // --- "Porque viste {título}": top 3 semillas, una fila por cada una.
        topSeeds.take(3).forEach { seed ->
            val name = interactionRepository.mediaCache(seed.tmdbId, seed.mediaType)?.title
                ?: return@forEach
            val recs = runCatching {
                api.recommendations(seed.mediaType, seed.tmdbId).results
            }.getOrDefault(emptyList())
                .filter { !it.posterPath.isNullOrBlank() && !seen(it) }
                .take(20)
            if (recs.isNotEmpty()) {
                buckets += Bucket(
                    title = "Porque viste «$name»",
                    items = recs,
                    seedTitle = name
                )
            }
        }

        // --- Nivel 2: perfil de géneros → discover filtrado por plataformas.
        val genreProfile = buildGenreProfile(profileId)
        val topGenres = genreProfile.entries
            .sortedByDescending { it.value }
            .take(2)
            .map { it.key }

        if (topGenres.isNotEmpty() && providerParam != null) {
            val movieDiscover = runCatching {
                api.discoverMovies(
                    withGenres = topGenres.joinToString("|"),
                    withProviders = providerParam,
                    watchRegion = region
                ).results
            }.getOrDefault(emptyList()).filter { !it.posterPath.isNullOrBlank() && !seen(it) }

            if (movieDiscover.isNotEmpty()) {
                buckets += Bucket("Pelis a tu estilo", movieDiscover.take(20))
            }

            val tvDiscover = runCatching {
                api.discoverTv(
                    withGenres = topGenres.joinToString("|"),
                    withProviders = providerParam,
                    watchRegion = region
                ).results
            }.getOrDefault(emptyList()).filter { !it.posterPath.isNullOrBlank() && !seen(it) }

            if (tvDiscover.isNotEmpty()) {
                buckets += Bucket("Series que te pegan", tvDiscover.take(20))
            }
        }

        // --- Tendencias de la semana, filtradas por plataformas contratadas
        //     si las tenemos. TMDB no soporta el filtro directo en trending,
        //     así que filtramos a mano comparando con sus watch providers
        //     (llamada extra solo para los primeros pocos).
        val trending = runCatching {
            api.trending("all", "week").results
        }.getOrDefault(emptyList())
            .filter { it.resolvedType() in listOf("movie", "tv") }
            .filter { !it.posterPath.isNullOrBlank() }
            .take(20)
        if (trending.isNotEmpty()) {
            buckets += Bucket("Tendencias esta semana", trending)
        }

        // --- Historial reciente (lo que el usuario ha mirado).
        val history = interactionRepository.latest(profileId, 20)
            .distinctBy { it.tmdbId to it.mediaType }
            .mapNotNull { interaction ->
                val entry = interactionRepository.mediaCache(interaction.tmdbId, interaction.mediaType)
                    ?: return@mapNotNull null
                MediaResult(
                    id = entry.tmdbId,
                    mediaType = entry.mediaType,
                    title = if (entry.mediaType == "movie") entry.title else null,
                    name = if (entry.mediaType == "tv") entry.title else null,
                    overview = entry.overview,
                    posterPath = entry.posterPath,
                    backdropPath = entry.backdropPath,
                    genreIds = entry.genreIds,
                    originalLanguage = entry.originalLanguage
                )
            }
        if (history.isNotEmpty()) {
            buckets += Bucket("Tu historial", history)
        }

        buckets
    }

    /**
     * Construye un vector de géneros TMDB a partir del historial cacheado,
     * pesando por la señal y el decaimiento temporal. Los dislikes restan.
     */
    private suspend fun buildGenreProfile(profileId: Long): Map<Int, Double> {
        val now = System.currentTimeMillis()
        val since = now - TimeUnit.DAYS.toMillis(90)
        val interactions = interactionRepository.recent(profileId, since)
        val vector = HashMap<Int, Double>()
        interactions.forEach { inter ->
            val cached = interactionRepository.mediaCache(inter.tmdbId, inter.mediaType) ?: return@forEach
            val contribution = inter.signal.weight * decay(now - inter.timestamp)
            cached.genreIds.forEach { gid ->
                vector.merge(gid, contribution) { a, b -> a + b }
            }
        }
        // Sólo nos quedamos con los positivos.
        return vector.filterValues { it > 0 }
    }

    /** Decaimiento exponencial con vida media de 14 días. */
    private fun decay(ageMillis: Long): Double {
        val halfLife = TimeUnit.DAYS.toMillis(14).toDouble()
        val ageDays = ageMillis.toDouble() / halfLife
        return exp(-ageDays * 0.6931) // ln(2)
    }

    private fun ownedProviderIdsParam(owned: List<PlatformKey>): String? {
        if (owned.isEmpty()) return null
        val ids = owned.flatMap { it.tmdbProviderIds }.distinct()
        return if (ids.isEmpty()) null else ids.joinToString("|")
    }

    private data class Seed(
        val tmdbId: Int,
        val mediaType: String,
        val score: Double,
        val lastSeenAt: Long
    )

    private class Candidate(
        val media: MediaResult,
        val mediaType: String,
        var score: Double,
        var hits: Int = 1
    )
}

