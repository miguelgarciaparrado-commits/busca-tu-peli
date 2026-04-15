package com.buscatupeli.app.ui

import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.leanback.widget.ImageCardView
import androidx.leanback.widget.Presenter
import com.buscatupeli.app.R

/**
 * Tarjeta ligera para las acciones de ajustes que se muestran como última
 * fila de la home ("Cambiar de perfil", "Editar plataformas", "Borrar
 * historial"). Reutiliza ImageCardView con el área de imagen en blanco.
 */
class SettingsCardPresenter : Presenter() {

    enum class Entry(val title: String, val subtitle: String) {
        CHANGE_PROFILE("Cambiar de perfil", "Elige otro usuario de esta tele"),
        EDIT_PLATFORMS("Editar plataformas", "Marca a qué servicios estás suscrito"),
        CLEAR_HISTORY("Borrar historial", "Olvida todas mis búsquedas y gustos")
    }

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val card = ImageCardView(parent.context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)
            setBackgroundColor(ContextCompat.getColor(parent.context, R.color.details_bg))
            mainImageView?.setBackgroundColor(
                ContextCompat.getColor(parent.context, R.color.brand)
            )
        }
        return ViewHolder(card)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val entry = item as Entry
        val card = viewHolder.view as ImageCardView
        card.titleText = entry.title
        card.contentText = entry.subtitle
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) = Unit

    companion object {
        private const val CARD_WIDTH = 313
        private const val CARD_HEIGHT = 176
    }
}
