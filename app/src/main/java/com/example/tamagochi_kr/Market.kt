package com.example.tamagochi_kr

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import kotlin.random.Random

enum class MarketFood(
    @StringRes val title: Int,
    @DrawableRes val image: Int,
    val price: Int,
    val costsGrants: Boolean = false,
    val satiety: Int
) {
    STEAK(R.string.food_steak, R.drawable.icon_food_for_kitchen1, 120, satiety = 30),
    HAM(R.string.food_ham, R.drawable.icon_food_for_kitchen2, 180, satiety = 45),
    FISH(R.string.food_fish, R.drawable.icon_food_for_kitchen3, 145, satiety = 35),
    SPECIAL(R.string.food_special, R.drawable.icon_food_for_kitchen4, 5, costsGrants = true, satiety = 55),
    RIBS(R.string.food_ribs, R.drawable.icon_food_for_kitchen5, 150, satiety = 40),
    BACON(R.string.food_bacon, R.drawable.icon_food_for_kitchen6, 220, satiety = 50)
}

object Market {
    const val SPIN_PRICE = 60
    val costumePrices = linkedMapOf(PetOutfit.MARKET_RED to 1_200, PetOutfit.MARKET_BLACK to 1_000)

    enum class Prize(val angle: Float) {
        COSTUME(17f), COINS(66f), GRANTS(125f)
    }

    fun drawPrize(): Prize = when (Random.nextInt(100)) {
        in 0..11 -> Prize.COSTUME
        in 12..55 -> Prize.COINS
        else -> Prize.GRANTS
    }
}
