package com.buscatupeli.app.data

import androidx.annotation.DrawableRes
import com.buscatupeli.app.R

/**
 * Conjunto fijo de avatares temáticos (cine/streaming). Se persiste en la
 * tabla `profiles` como el nombre del enum; el drawable se resuelve en
 * tiempo de ejecución por si mañana renombramos los recursos.
 */
enum class ProfileAvatar(@DrawableRes val drawableRes: Int) {
    CLAPPERBOARD(R.drawable.avatar_clapperboard),
    FILM_REEL(R.drawable.avatar_film_reel),
    POPCORN(R.drawable.avatar_popcorn),
    TV(R.drawable.avatar_tv),
    TICKET(R.drawable.avatar_ticket),
    PLAY(R.drawable.avatar_play);

    companion object {
        fun fromNameOrDefault(name: String?): ProfileAvatar =
            name?.let { runCatching { valueOf(it) }.getOrNull() } ?: CLAPPERBOARD

        fun random(): ProfileAvatar = entries.random()
    }
}
