package com.buscatupeli.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.leanback.app.BrowseSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.DetailsActivity
import com.buscatupeli.app.R
import com.buscatupeli.app.SearchActivity
import com.buscatupeli.app.recommendations.RecommendationEngine
import com.buscatupeli.app.tmdb.MediaResult
import com.buscatupeli.app.tmdb.TmdbClient
import com.buscatupeli.app.ui.settings.SettingsActivity
import kotlinx.coroutines.launch

class MainFragment : BrowseSupportFragment() {

    private lateinit var rowsAdapter: ArrayObjectAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        title = getString(R.string.app_name)
        headersState = HEADERS_ENABLED
        isHeadersTransitionOnBackEnabled = true

        brandColor = ContextCompat.getColor(requireContext(), R.color.brand)
        searchAffordanceColor = ContextCompat.getColor(requireContext(), R.color.brand_accent)

        rowsAdapter = ArrayObjectAdapter(ListRowPresenter())
        adapter = rowsAdapter

        setOnSearchClickedListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }

        onItemViewClickedListener = OnItemViewClickedListener { _, item, _, _ ->
            when (item) {
                is SettingsCardPresenter.Entry -> {
                    startActivity(
                        Intent(requireContext(), SettingsActivity::class.java)
                            .putExtra(SettingsActivity.EXTRA_ACTION, item.name)
                    )
                }
                is MediaResult -> openDetails(item)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadRows()
    }

    private fun loadRows() {
        val container = App.container()
        viewLifecycleOwner.lifecycleScope.launch {
            val active = container.profileRepository.activeProfile() ?: return@launch
            title = getString(R.string.home_title_for, active.name)

            val engine = RecommendationEngine(
                container.tmdbApi,
                container.profileRepository,
                container.interactionRepository
            )
            val buckets = runCatching { engine.build(active.id) }.getOrDefault(emptyList())

            rowsAdapter.clear()
            if (buckets.isEmpty()) {
                rowsAdapter.add(
                    ListRow(
                        HeaderItem(0, getString(R.string.empty_home_header)),
                        ArrayObjectAdapter(CardPresenter())
                    )
                )
            } else {
                buckets.forEachIndexed { index, bucket ->
                    val items = ArrayObjectAdapter(CardPresenter()).apply {
                        bucket.items.forEach { add(it) }
                    }
                    rowsAdapter.add(
                        ListRow(
                            HeaderItem(index.toLong(), bucket.title),
                            items
                        )
                    )
                }
            }

            val settingsAdapter = ArrayObjectAdapter(SettingsCardPresenter()).apply {
                add(SettingsCardPresenter.Entry.CHANGE_PROFILE)
                add(SettingsCardPresenter.Entry.EDIT_PLATFORMS)
                add(SettingsCardPresenter.Entry.CLEAR_HISTORY)
            }
            rowsAdapter.add(
                ListRow(
                    HeaderItem(1_000, getString(R.string.row_settings)),
                    settingsAdapter
                )
            )
        }
    }

    private fun openDetails(media: MediaResult) {
        val type = media.resolvedType()
        if (type != "movie" && type != "tv") return
        startActivity(
            Intent(requireContext(), DetailsActivity::class.java).apply {
                putExtra(DetailsActivity.EXTRA_ID, media.id)
                putExtra(DetailsActivity.EXTRA_MEDIA_TYPE, type)
                putExtra(DetailsActivity.EXTRA_TITLE, media.displayTitle)
                putExtra(DetailsActivity.EXTRA_OVERVIEW, media.overview)
                putExtra(DetailsActivity.EXTRA_POSTER, TmdbClient.poster(media.posterPath))
                putExtra(DetailsActivity.EXTRA_BACKDROP, TmdbClient.backdrop(media.backdropPath))
                putExtra(DetailsActivity.EXTRA_GENRE_IDS, media.genreIds?.toIntArray())
                putExtra(DetailsActivity.EXTRA_ORIG_LANG, media.originalLanguage)
            }
        )
    }
}
