package com.example.tamagochi_kr

import android.app.AlertDialog
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ScrollView
import java.util.Calendar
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
        findViewById<View>(R.id.btnChatArea).setOnClickListener { showChat() }
        ViewCompat.setOnApplyWindowInsetsListener(panel) { _, insets ->
            val navigation = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val offset = navigation.bottom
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
        val content = layoutInflater.inflate(R.layout.dialog_shop_map, null)
        val dialog = AlertDialog.Builder(this)
            .setView(content)
            .show()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        for ((target, costumes) in listOf(R.id.openCostumeShop to true, R.id.openFoodShop to false)) {
            content.findViewById<View>(target).setOnClickListener {
                dialog.dismiss()
                startActivity(Intent(this, ShopActivity::class.java)
                    .putExtra(ShopActivity.EXTRA_COSTUMES, costumes))
            }
        }
    }

    private fun showChat() {
        val content = layoutInflater.inflate(R.layout.dialog_pet_chat, null)
        val history = content.findViewById<TextView>(R.id.chatHistory)
        val scroll = content.findViewById<ScrollView>(R.id.chatScroll)
        val status = content.findViewById<TextView>(R.id.chatStatus)
        val buttons = listOf(
            content.findViewById<Button>(R.id.chatReplyFirst),
            content.findViewById<Button>(R.id.chatReplySecond)
        )
        val initial = petStore.current()
        val pet = initial.name ?: "Арллотт"
        fun line(speaker: String, message: Int) = getString(R.string.chat_line, speaker, getString(message))

        val now = Calendar.getInstance()
        val greeting = when (now.get(Calendar.HOUR_OF_DAY)) {
            in 5..10 -> R.string.chat_morning
            in 11..16 -> R.string.chat_day
            in 17..22 -> R.string.chat_evening
            else -> R.string.chat_night
        }
        val period = when (greeting) {
            R.string.chat_morning -> "morning"
            R.string.chat_day -> "day"
            R.string.chat_evening -> "evening"
            else -> "night"
        }
        val key = "${now.get(Calendar.YEAR)}-${now.get(Calendar.DAY_OF_YEAR)}-$period"
        val player = getString(R.string.chat_player)
        val legacy = PetChat.turns.mapIndexedNotNull { index, turn ->
            val reply = turn.replies.firstOrNull { it.id == initial.chatReplies.getOrNull(index) }
                ?: return@mapIndexedNotNull null
            listOf(line(pet, turn.prompt), line(player, reply.text), line(pet, reply.reaction))
                .joinToString("\n\n")
        }.joinToString("\n\n")

        lateinit var render: (PetState) -> Unit
        render = { state ->
            history.text = state.chatHistory
            status.text = getString(R.string.chat_leisure, state.leisure)
            val turn = PetChat.question(state.chatTurn)
            buttons.zip(turn.replies).forEach { (button, reply) ->
                button.setText(reply.text)
                button.setOnClickListener {
                    val updated = petStore.answerChat(
                        state.chatTurn,
                        listOf(
                            line(player, reply.text), line(pet, reply.reaction),
                            line(pet, PetChat.question(state.chatTurn + 1).prompt)
                        ),
                        reply.leisureBonus
                    )
                    renderPet(updated)
                    render(updated)
                }
            }
            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.pet_chat)
            .setView(content)
            .setPositiveButton(android.R.string.ok, null)
            .show()
        render(petStore.openChat(key, legacy, line(pet, greeting), line(pet, PetChat.question(initial.chatTurn).prompt)))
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
        for (control in listOf(R.id.btnTab1, R.id.btnTab2, R.id.btnTab3, R.id.btnTab4, R.id.btnMap)) {
            findViewById<View>(control).apply {
                isEnabled = !sleeping
                alpha = if (sleeping) 0.60f else 1f
            }
        }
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
