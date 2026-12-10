package com.example.tamagochi_kr

import android.graphics.ColorMatrixColorFilter
import android.widget.ImageView
import androidx.annotation.StringRes

enum class PetOutfit(
    val storageId: String,
    @StringRes val title: Int,
    colorMatrix: FloatArray?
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
    );

    private val colorFilter by lazy { colorMatrix?.let(::ColorMatrixColorFilter) }

    fun renderOn(clothes: ImageView) {
        clothes.colorFilter = colorFilter
        clothes.contentDescription = clothes.context.getString(title)
    }

    companion object {
        fun fromStorage(id: String?): PetOutfit = entries.firstOrNull { it.storageId == id } ?: ORIGINAL
    }
}
