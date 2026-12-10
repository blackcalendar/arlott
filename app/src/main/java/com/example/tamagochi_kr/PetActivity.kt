package com.example.tamagochi_kr

import android.app.AlertDialog
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams

abstract class PetActivity : AppCompatActivity() {
    protected val petStore by lazy { PetStore(this) }
    private val handler = Handler(Looper.getMainLooper())
    private var blinking = false

    private val refresh = object : Runnable {
        override fun run() {
            renderPet(petStore.current())
            handler.postDelayed(this, 1_000)
        }
    }

    private val blink = object : Runnable {
        override fun run() {
            blinking = true
            renderEyes()
            handler.postDelayed({
                blinking = false
                renderEyes()
            }, 200)
            handler.postDelayed(this, (2_000L..5_000L).random())
        }
    }

    private var sleeping = false
    private var renderedOutfit: PetOutfit? = null

    protected fun positionBottomControls(actionId: Int) {
        val panel = findViewById<View>(R.id.bottomPanel)
        val top = findViewById<View>(R.id.topPanel)
        findViewById<View>(R.id.btnMap).setOnClickListener { openMap() }
        val action = findViewById<View>(actionId)
        val actionMargin = (action.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin
        val spacing = (12 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(panel) { _, insets ->
            val navigation = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val offset = navigation.bottom + spacing
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            top.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = statusBar.top }
            panel.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = offset }
            action.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = actionMargin + offset
            }
            insets
        }
        ViewCompat.requestApplyInsets(panel)
    }

    protected fun markCurrentRoom(currentId: Int) {
        for (room in listOf(R.id.btnTab1, R.id.btnTab2, R.id.btnTab3)) {
            findViewById<View>(room).isSelected = room == currentId
        }
    }

    private fun openMap() {
        val rooms = listOf(
            R.string.kitchen_tab to R.id.btnTab1,
            R.string.living_tab to R.id.btnTab2,
            R.string.bedroom_tab to R.id.btnTab3
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.map_title)
            .setItems(rooms.map { getString(it.first) }.toTypedArray()) { _, index ->
                findViewById<View>(rooms[index].second).performClick()
            }
            .show()
    }

    protected fun openLeisure() {
        val games = listOf(
            R.string.pairs_title to FindPairsActivity::class.java,
            R.string.bartender_title to BartenderActivity::class.java,
            R.string.concert_title to ConcertActivity::class.java
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.games_tab)
            .setItems(games.map { getString(it.first) }.toTypedArray()) { _, index ->
                startActivity(Intent(this, games[index].second))
            }
            .show()
    }

    override fun onStart() {
        super.onStart()
        refresh.run()
        handler.postDelayed(blink, 2_000)
    }

    override fun onStop() {
        handler.removeCallbacksAndMessages(null)
        blinking = false
        super.onStop()
    }

    protected open fun renderPet(state: PetState) {
        if (renderedOutfit != state.outfit) {
            state.outfit.renderOn(findViewById<ImageView>(R.id.chibiClothes))
            renderedOutfit = state.outfit
        }
        sleeping = state.sleeping
        renderEyes()
        findViewById<TextView>(R.id.tvChibiName).text = state.name ?: "Арллотт"
        findViewById<TextView>(R.id.tvCoinsCount).text = state.coins.toString()
        findViewById<TextView>(R.id.tvCrystalsCount).text = state.grants.toString()
        findViewById<ProgressBar>(R.id.pbHunger).progress = state.satiety
        findViewById<ProgressBar>(R.id.pbSleep).progress = state.energy
        findViewById<ProgressBar>(R.id.pbFun).progress = state.leisure
    }

    private fun renderEyes() {
        val closed = blinking || sleeping
        findViewById<View>(R.id.chibiEyesOpen).visibility = if (closed) View.GONE else View.VISIBLE
        findViewById<View>(R.id.chibiEyesClosed).visibility = if (closed) View.VISIBLE else View.GONE
    }
}
