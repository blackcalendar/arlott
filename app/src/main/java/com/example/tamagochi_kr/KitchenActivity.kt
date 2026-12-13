package com.example.tamagochi_kr

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView

class KitchenActivity : PetActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kitchen)
        positionBottomControls(R.id.btnFeed)
        markCurrentRoom(R.id.btnTab1)

        findViewById<View>(R.id.btnTab3).setOnClickListener { goToRoom(true) }
        findViewById<View>(R.id.btnTab2).setOnClickListener { goToRoom(false) }
        findViewById<View>(R.id.btnTab4).setOnClickListener { openLeisure() }

        findViewById<View>(R.id.btnFeed).setOnClickListener { renderPet(petStore.feed()) }
        findViewById<View>(R.id.plates).setOnClickListener {
            findViewById<View>(R.id.btnFeed).performClick()
        }
    }

    override fun renderPet(state: PetState) {
        super.renderPet(state)
        val food = MarketFood.entries.firstOrNull { state.foodStock[it.ordinal] > 0 }
        val icon = findViewById<ImageView>(R.id.nextFood)
        icon.visibility = if (food == null) View.GONE else View.VISIBLE
        if (food != null) {
            icon.setImageResource(food.image)
            icon.contentDescription = getString(food.title)
        }
        val label = when {
            state.sleeping -> getString(R.string.pet_is_sleeping)
            state.meals == 0 -> getString(R.string.no_meals)
            state.satiety == 100 -> getString(R.string.pet_is_full, state.meals)
            food != null -> getString(R.string.feed_bought_food, getString(food.title), state.meals)
            else -> getString(R.string.feed_pet, state.meals)
        }
        val canFeed = !state.sleeping && state.meals > 0 && state.satiety < 100
        findViewById<Button>(R.id.btnFeed).apply {
            text = label
            isEnabled = canFeed
        }
        findViewById<View>(R.id.plates).isEnabled = canFeed
    }

    private fun goToRoom(bedroom: Boolean) {
        startActivity(Intent(this, MainActivity::class.java)
            .putExtra("bedroom", bedroom)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }
}
