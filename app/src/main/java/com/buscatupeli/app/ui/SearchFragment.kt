package com.buscatupeli.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.leanback.app.SearchSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.ObjectAdapter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.DetailsActivity
import com.buscatupeli.app.R
import com.buscatupeli.app.data.Signal
import com.buscatupeli.app.tmdb.MediaResult
import com.buscatupeli.app.tmdb.TmdbClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchFragment :
    SearchSupportFragment(),
    SearchSupportFragment.SearchResultProvider {

    private val rowsAdapter = ArrayObjectAdapter(ListRowPresenter())
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setSearchResultProvider(this)
        setOnItemViewClickedListener(OnItemViewClickedListener { _, item, _, _ ->
            val media = item as? MediaResult ?: return@OnItemViewClickedListener
            val type = media.resolvedType()
            if (type != "movie" && type != "tv") return@OnItemViewClickedListener

            // Señal: OPENED + cache de metadatos.
            lifecycleScope.launch {
                val container = App.container()
                val profile = container.profileRepository.activeProfile() ?: return@launch
                container.interactionRepository.log(
                    profileId = profile.id,
                    tmdbId = media.id,
                    mediaType = type,
                    signal = Signal.OPENED,
                    media = media
                )
            }

            val intent = Intent(requireContext(), DetailsActivity::class.java).apply {
                putExtra(DetailsActivity.EXTRA_ID, media.id)
                putExtra(DetailsActivity.EXTRA_MEDIA_TYPE, type)
                putExtra(DetailsActivity.EXTRA_TITLE, media.displayTitle)
                putExtra(DetailsActivity.EXTRA_OVERVIEW, media.overview)
                putExtra(DetailsActivity.EXTRA_POSTER, TmdbClient.poster(media.posterPath))
                putExtra(DetailsActivity.EXTRA_BACKDROP, TmdbClient.backdrop(media.backdropPath))
                putExtra(DetailsActivity.EXTRA_GENRE_IDS, media.genreIds?.toIntArray())
                putExtra(DetailsActivity.EXTRA_ORIG_LANG, media.originalLanguage)
            }
            startActivity(intent)
        })
    }

    override fun getResultsAdapter(): ObjectAdapter = rowsAdapter

    override fun onQueryTextChange(newQuery: String?): Boolean {
        scheduleSearch(newQuery)
        return true
    }

    override fun onQueryTextSubmit(query: String?): Boolean {
        scheduleSearch(query, immediate = true)
        return true
    }

    private fun scheduleSearch(query: String?, immediate: Boolean = false) {
        searchJob?.cancel()
        val q = query?.trim().orEmpty()
        if (q.length < 2) {
            rowsAdapter.clear()
            return
        }
        searchJob = lifecycleScope.launch {
            if (!immediate) delay(350)
            runCatching { TmdbClient.api.multiSearch(q) }
                .onSuccess { resp ->
                    rowsAdapter.clear()
                    val filtered = resp.results.filter {
                        it.mediaType == "movie" || it.mediaType == "tv"
                    }
                    if (filtered.isNotEmpty()) {
                        // Cacheamos los metadatos de todos los resultados
                        // (barato, keyed upsert) para alimentar el perfil de
                        // géneros sin necesidad de red extra. El log de señal
                        // SEARCHED se hace sólo para los 3 primeros, que es
                        // lo que de verdad pesa en "qué le interesa".
                        val container = App.container()
                        container.profileRepository.activeProfile()?.let { profile ->
                            filtered.forEachIndexed { idx, media ->
                                if (idx < 3) {
                                    container.interactionRepository.log(
                                        profileId = profile.id,
                                        tmdbId = media.id,
                                        mediaType = media.resolvedType(),
                                        signal = Signal.SEARCHED,
                                        media = media
                                    )
                                } else {
                                    container.interactionRepository.cache(
                                        media,
                                        media.resolvedType()
                                    )
                                }
                            }
                        }

                        val items = ArrayObjectAdapter(CardPresenter()).apply {
                            filtered.forEach { add(it) }
                        }
                        rowsAdapter.add(
                            ListRow(
                                HeaderItem(0, getString(R.string.search_results, q)),
                                items
                            )
                        )
                    }
                }
        }
    }
}
