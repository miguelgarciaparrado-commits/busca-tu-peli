package com.buscatupeli.app.ui

import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.leanback.app.DetailsSupportFragment
import androidx.leanback.widget.Action
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.ClassPresenterSelector
import androidx.leanback.widget.DetailsOverviewRow
import androidx.leanback.widget.DetailsOverviewRowPresenter
import androidx.leanback.widget.OnActionClickedListener
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.buscatupeli.app.DetailsActivity
import com.buscatupeli.app.R
import com.buscatupeli.app.platform.PlatformLauncher
import com.buscatupeli.app.tmdb.CountryProviders
import com.buscatupeli.app.tmdb.Provider
import com.buscatupeli.app.tmdb.TmdbClient
import kotlinx.coroutines.launch
import java.util.Locale

class DetailsFragment : DetailsSupportFragment() {

    private val rowsAdapter by lazy { ArrayObjectAdapter(buildPresenterSelector()) }
    private lateinit var overview: DetailsOverviewRow

    private var mediaId: Int = 0
    private var mediaType: String = "movie"
    private var title: String = ""
    private var justWatchLink: String? = null
    private val resolved = mutableListOf<PlatformLauncher.ResolvedPlatform>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val args = requireArguments()
        mediaId = args.getInt(DetailsActivity.EXTRA_ID)
        mediaType = args.getString(DetailsActivity.EXTRA_MEDIA_TYPE) ?: "movie"
        title = args.getString(DetailsActivity.EXTRA_TITLE).orEmpty()

        overview = DetailsOverviewRow(
            DetailItem(
                title = title,
                subtitle = getString(R.string.loading_providers),
                description = args.getString(DetailsActivity.EXTRA_OVERVIEW).orEmpty()
            )
        )

        // Carga diferida del póster en el overview.
        args.getString(DetailsActivity.EXTRA_POSTER)?.let { url ->
            Glide.with(this)
                .asDrawable()
                .load(url)
                .into(object : CustomTarget<Drawable>(274, 411) {
                    override fun onResourceReady(
                        resource: Drawable,
                        transition: Transition<in Drawable>?
                    ) {
                        overview.imageDrawable = resource
                        rowsAdapter.notifyArrayItemRangeChanged(0, rowsAdapter.size())
                    }

                    override fun onLoadCleared(placeholder: Drawable?) = Unit
                })
        }

        rowsAdapter.add(overview)
        adapter = rowsAdapter

        loadProviders()
    }

    private fun loadProviders() {
        lifecycleScope.launch {
            runCatching { TmdbClient.api.watchProviders(mediaType, mediaId) }
                .onSuccess { resp ->
                        val region = Locale.getDefault().country.ifBlank { "ES" }
                        val country: CountryProviders? =
                            resp.results[region] ?: resp.results["ES"] ?: resp.results["US"]

                        justWatchLink = country?.link
                        val providers = mutableListOf<Provider>().apply {
                            country?.flatrate?.let(::addAll)
                            country?.ads?.let(::addAll)
                            country?.free?.let(::addAll)
                            country?.rent?.let(::addAll)
                            country?.buy?.let(::addAll)
                        }.distinctBy { it.providerId }

                        resolved.clear()
                        resolved.addAll(PlatformLauncher.resolve(providers))

                        val item = overview.item as DetailItem
                        overview.item = item.copy(
                            subtitle = if (resolved.isEmpty())
                                getString(R.string.not_available_any)
                            else
                                getString(R.string.available_on, resolved.joinToString { it.displayName })
                        )

                        populateActions()
                        rowsAdapter.notifyArrayItemRangeChanged(0, 1)
                    }
                .onFailure {
                    val item = overview.item as DetailItem
                    overview.item = item.copy(subtitle = getString(R.string.error_loading))
                    rowsAdapter.notifyArrayItemRangeChanged(0, 1)
                }
        }
    }

    private fun populateActions() {
        val actions = ArrayObjectAdapter()
        resolved.forEachIndexed { index, platform ->
            actions.add(
                Action(
                    index.toLong(),
                    getString(R.string.open_in, platform.displayName)
                )
            )
        }
        if (resolved.isEmpty() && justWatchLink != null) {
            actions.add(
                Action(
                    ACTION_OPEN_FALLBACK,
                    getString(R.string.see_providers)
                )
            )
        }
        overview.actionsAdapter = actions
    }

    private fun buildPresenterSelector(): ClassPresenterSelector {
        val detailsPresenter = DetailsOverviewRowPresenter(DetailsDescriptionPresenter())
        detailsPresenter.backgroundColor =
            ContextCompat.getColor(requireContext(), R.color.details_bg)
        detailsPresenter.isParticipatingEntranceTransition = false

        detailsPresenter.onActionClickedListener = OnActionClickedListener { action ->
            when (val id = action.id) {
                ACTION_OPEN_FALLBACK -> {
                    justWatchLink?.let { link ->
                        startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(link)
                            )
                        )
                    }
                }
                else -> {
                    val platform = resolved.getOrNull(id.toInt()) ?: return@OnActionClickedListener
                    PlatformLauncher.launch(
                        requireContext(),
                        platform.key,
                        title,
                        fallbackWebUrl = justWatchLink
                    )
                }
            }
        }

        val selector = ClassPresenterSelector()
        selector.addClassPresenter(DetailsOverviewRow::class.java, detailsPresenter)
        return selector
    }

    companion object {
        private const val ACTION_OPEN_FALLBACK = 1_000L
    }
}

data class DetailItem(
    val title: String,
    val subtitle: String,
    val description: String
)
