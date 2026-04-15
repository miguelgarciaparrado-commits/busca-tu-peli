package com.buscatupeli.app.ui.profile

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.buscatupeli.app.data.Profile
import com.buscatupeli.app.data.ProfileAvatar

/**
 * Compone un avatar: círculo del color del perfil + icono vectorial temático
 * centrado encima. Se usa como icono en las GuidedAction del picker.
 */
object AvatarDrawables {

    private const val SIZE_PX = 96

    fun forProfile(context: Context, profile: Profile): Drawable {
        val avatar = ProfileAvatar.fromNameOrDefault(profile.avatarIcon)
        val icon = ContextCompat.getDrawable(context, avatar.drawableRes)
        return CircleAvatarDrawable(profile.avatarColor, icon)
    }

    /** Drawable compuesto: círculo + icono centrado al 60 % del tamaño. */
    private class CircleAvatarDrawable(
        private val bgColor: Int,
        private val icon: Drawable?
    ) : Drawable() {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }

        override fun draw(canvas: Canvas) {
            val bounds = bounds
            val cx = bounds.exactCenterX()
            val cy = bounds.exactCenterY()
            val radius = (minOf(bounds.width(), bounds.height()) / 2f)
            canvas.drawCircle(cx, cy, radius, paint)

            if (icon != null) {
                val iconSize = (radius * 1.1f).toInt()
                val left = (cx - iconSize / 2f).toInt()
                val top = (cy - iconSize / 2f).toInt()
                icon.setBounds(left, top, left + iconSize, top + iconSize)
                icon.draw(canvas)
            }
        }

        override fun getIntrinsicWidth(): Int = SIZE_PX
        override fun getIntrinsicHeight(): Int = SIZE_PX

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            icon?.alpha = alpha
        }

        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
            paint.colorFilter = colorFilter
            icon?.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }
}
