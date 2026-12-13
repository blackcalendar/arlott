package com.example.tamagochi_kr

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrixColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources

enum class PetOutfit(
    val storageId: String,
    @StringRes val title: Int,
    colorMatrix: FloatArray?,
    private val sprite: Int = R.drawable.chibi_clothes
) {
    ORIGINAL("original", R.string.outfit_original, null),
    MOONLIGHT(
        "moonlight", R.string.outfit_moonlight,
        floatArrayOf(
            0.30f, 0.45f, 0.10f, 0f, 4f,
            0.35f, 0.65f, 0.10f, 0f, 9f,
            0.50f, 0.60f, 0.20f, 0f, 21f,
            0f,    0f,    0f,    1f, 0f
        )
    ),
    ROSE(
        "rose", R.string.outfit_rose,
        floatArrayOf(
            1.08f, 0.15f, 0.08f, 0f, 14f,
            0.12f, 0.70f, 0.10f, 0f, 3f,
            0.26f, 0.18f, 0.72f, 0f, 10f,
            0f,    0f,    0f,    1f, 0f
        )
    ),
    MARKET_RED("market_red", R.string.outfit_market_red, null, R.drawable.costume_chibi1),
    MARKET_BLACK("market_black", R.string.outfit_market_black, null, R.drawable.costume_chibi2);

    private val colorFilter by lazy { colorMatrix?.let(::ColorMatrixColorFilter) }

    fun renderOn(clothes: ImageView) {
        if (sprite == R.drawable.chibi_clothes) {
            clothes.setImageResource(sprite)
        } else {
            val drawable = checkNotNull(AppCompatResources.getDrawable(clothes.context, sprite))
            clothes.setImageDrawable(AlignedCostume(drawable))
        }
        clothes.colorFilter = colorFilter
        clothes.contentDescription = clothes.context.getString(title)
    }

    companion object {
        fun fromStorage(id: String?): PetOutfit = entries.firstOrNull { it.storageId == id } ?: ORIGINAL
    }
}

private class AlignedCostume(private val art: Drawable) : Drawable() {
    init {
        // The shop export ends at 1675px. Match its neckline and heels to the 1920px body.
        art.setBounds(0, -45, 1080, 1781)
    }

    override fun getIntrinsicWidth() = 1080
    override fun getIntrinsicHeight() = 1920

    override fun draw(canvas: Canvas) {
        val checkpoint = canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(bounds.width() / 1080f, bounds.height() / 1920f)
        art.draw(canvas)
        canvas.restoreToCount(checkpoint)
    }

    override fun setAlpha(alpha: Int) { art.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { art.colorFilter = filter }
    @Deprecated("Required by Drawable")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
