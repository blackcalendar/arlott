package com.example.tamagochi_kr

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

class ConcertActivity : AppCompatActivity() {
    private val store by lazy { PetStore(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            render(store.current())
            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_concert)
        val root = findViewById<View>(R.id.concertScreen)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)

        findViewById<TextView>(R.id.concertRate).text = getString(
            R.string.concert_rate, ConcertState.COINS_PER_HOUR, ConcertState.GRANTS_PER_HOUR
        )
        findViewById<View>(R.id.concertToggle).setOnClickListener {
            render(store.toggleConcert())
        }
        findViewById<View>(R.id.concertCollect).setOnClickListener {
            render(store.collectConcert())
        }
        findViewById<View>(R.id.concertBack).setOnClickListener { finish() }
    }

    override fun onStart() {
        super.onStart()
        refresh.run()
    }

    override fun onStop() {
        handler.removeCallbacks(refresh)
        super.onStop()
    }

    private fun render(state: PetState) {
        val progress = state.concert.at(System.currentTimeMillis())
        val playing = progress.startedAt != null
        findViewById<TextView>(R.id.concertStatus).setText(
            if (playing) R.string.concert_playing else R.string.concert_paused
        )
        findViewById<TextView>(R.id.concertPending).text = getString(
            R.string.concert_pending, progress.pendingCoins, progress.pendingGrants
        )
        findViewById<TextView>(R.id.concertBalance).text = getString(
            R.string.concert_balance, state.coins, state.grants
        )
        findViewById<Button>(R.id.concertToggle).setText(
            if (playing) R.string.concert_pause else R.string.concert_start
        )
        findViewById<View>(R.id.concertCollect).isEnabled =
            (progress.pendingCoins > 0 && state.coins < Int.MAX_VALUE) ||
                (progress.pendingGrants > 0 && state.grants < Int.MAX_VALUE)
    }
}
