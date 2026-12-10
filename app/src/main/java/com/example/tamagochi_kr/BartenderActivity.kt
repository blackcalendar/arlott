package com.example.tamagochi_kr

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

class BartenderActivity : AppCompatActivity() {
    private val store by lazy { PetStore(this) }
    private val handler = Handler(Looper.getMainLooper())
    private var roundId: String? = null
    private var deadline = 0L
    private var order = Drink.TEA
    private var served = 0
    private var feedback = 0

    private val tick = Runnable { updateClock() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bartender)
        val root = findViewById<View>(R.id.bartenderScreen)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)

        roundId = savedInstanceState?.getString("roundId")
        deadline = savedInstanceState?.getLong("deadline") ?: 0L
        order = Drink.entries[savedInstanceState?.getInt("order") ?: 0]
        feedback = savedInstanceState?.getInt("feedback") ?: 0
        val state = store.current()
        if (roundId != null && state.bartenderRoundId == roundId) {
            served = state.bartenderServed
        } else {
            roundId = null
        }

        for (drink in Drink.entries) {
            findViewById<Button>(drink.button).setOnClickListener { serve(drink) }
        }
        findViewById<View>(R.id.bartenderStart).setOnClickListener { startRound() }
        findViewById<View>(R.id.bartenderBack).setOnClickListener { finish() }
    }

    override fun onStart() {
        super.onStart()
        renderRound()
    }

    override fun onStop() {
        handler.removeCallbacks(tick)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("roundId", roundId)
        outState.putLong("deadline", deadline)
        outState.putInt("order", order.ordinal)
        outState.putInt("feedback", feedback)
        super.onSaveInstanceState(outState)
    }

    private fun startRound() {
        roundId = store.startBartenderRound()
        deadline = SystemClock.elapsedRealtime() + BartenderTimer.ROUND_MS
        order = Drink.entries.random()
        served = 0
        feedback = 0
        renderRound()
    }

    private fun serve(drink: Drink) {
        val id = roundId ?: return
        if (BartenderTimer.remainingMs(deadline, SystemClock.elapsedRealtime()) == 0L) {
            renderRound()
            return
        }

        if (order == drink) {
            val state = store.rewardBartenderOrder(id, served + 1)
            served = state.bartenderServed
            order = Drink.entries.filter { it != drink }.random()
            feedback = R.string.bartender_correct
        } else {
            feedback = R.string.bartender_wrong
        }
        renderRound()
    }

    private fun renderRound() {
        val started = roundId != null
        val playing = started && BartenderTimer.remainingMs(deadline, SystemClock.elapsedRealtime()) > 0L
        val finished = started && !playing

        findViewById<TextView>(R.id.bartenderOrder).apply {
            if (playing) text = getString(R.string.bartender_order, getString(order.nameRes))
            else setText(if (finished) R.string.bartender_time_up else R.string.bartender_ready)
        }
        findViewById<TextView>(R.id.bartenderScore).text = getString(
            R.string.bartender_score, served, served * PetStore.BARTENDER_ORDER_REWARD
        )
        findViewById<TextView>(R.id.bartenderFeedback).apply {
            text = if (playing && feedback != 0) getString(feedback) else ""
        }
        findViewById<Button>(R.id.bartenderStart).apply {
            visibility = if (playing) View.GONE else View.VISIBLE
            setText(if (finished) R.string.bartender_replay else R.string.bartender_start)
        }
        for (drink in Drink.entries) {
            findViewById<Button>(drink.button).isEnabled = playing
        }
        updateClock()
    }

    private fun updateClock() {
        handler.removeCallbacks(tick)
        val remaining = if (roundId == null) BartenderTimer.ROUND_MS
            else BartenderTimer.remainingMs(deadline, SystemClock.elapsedRealtime())
        val seconds = BartenderTimer.displaySeconds(remaining)
        findViewById<TextView>(R.id.bartenderTimer).text = getString(R.string.bartender_timer, seconds)

        if (roundId != null && remaining > 0) {
            handler.postDelayed(tick, remaining - (seconds - 1) * 1_000L)
        } else if (roundId != null && !findViewById<View>(R.id.bartenderStart).isShown) {
            renderRound()
        }
    }

    private enum class Drink(val nameRes: Int, val button: Int) {
        TEA(R.string.bartender_tea, R.id.bartenderTea),
        LEMONADE(R.string.bartender_lemonade, R.id.bartenderLemonade),
        COCOA(R.string.bartender_cocoa, R.id.bartenderCocoa)
    }
}
