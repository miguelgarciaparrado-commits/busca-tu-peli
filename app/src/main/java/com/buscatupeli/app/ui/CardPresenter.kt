package com.buscatupeli.app.ui

import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.leanback.widget.ImageCardView
import androidx.leanback.widget.Presenter
import com.bumptech.glide.Glide
import com.buscatupeli.app.R
import com.buscatupeli.app.tmdb.MediaResult
import com.buscatupeli.app.tmdb.TmdbClient

class CardPresenter : Presenter() {

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val cardView = ImageCardView(parent.context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)
            setBackgroundColor(
                ContextCompat.getColor(parent.context, R.color.card_bg)
            )
        }
        return ViewHolder(cardView)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val media = item as MediaResult
        val card = viewHolder.view as ImageCardView
        card.titleText = media.displayTitle
        card.contentText = listOfNotNull(
            when (media.mediaType) {
                "movie" -> "Película"
                "tv" -> "Serie"
                else -> null
            },
            media.year
        ).joinToString(" · ")

        val url = TmdbClient.poster(media.posterPath)
        if (url != null) {
            Glide.with(card.context)
                .load(url)
                .centerCrop()
                .placeholder(R.drawable.default_background)
                .into(card.mainImageView)
        } else {
            card.mainImageView.setImageResource(R.drawable.default_background)
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val card = viewHolder.view as ImageCardView
        card.mainImage = null
    }

    companion object {
        private const val CARD_WIDTH = 313
        private const val CARD_HEIGHT = 176
    }
}
