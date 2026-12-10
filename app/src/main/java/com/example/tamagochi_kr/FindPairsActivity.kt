package com.example.tamagochi_kr

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

class FindPairsActivity : AppCompatActivity() {
    private val store by lazy { PetStore(this) }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var cards: List<Button>
    private lateinit var symbols: IntArray
    private lateinit var matched: BooleanArray
    private lateinit var roundId: String
    private var first = NO_CARD
    private var second = NO_CARD
    private var moves = 0

    private val hideMismatch = Runnable {
        first = NO_CARD
        second = NO_CARD
        renderBoard()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_find_pairs)
        val root = findViewById<View>(R.id.pairScreen)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)

        cards = createCards(findViewById(R.id.pairBoard))
        findViewById<View>(R.id.pairBack).setOnClickListener { finish() }
        findViewById<View>(R.id.pairReplay).setOnClickListener { startRound() }

        if (savedInstanceState == null) {
            startRound()
        } else {
            symbols = checkNotNull(savedInstanceState.getIntArray("symbols"))
            matched = checkNotNull(savedInstanceState.getBooleanArray("matched"))
            roundId = checkNotNull(savedInstanceState.getString("roundId"))
            first = savedInstanceState.getInt("first", NO_CARD)
            second = savedInstanceState.getInt("second", NO_CARD)
            moves = savedInstanceState.getInt("moves")
            renderBoard()
            if (second != NO_CARD) handler.postDelayed(hideMismatch, MISMATCH_MS)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putIntArray("symbols", symbols)
        outState.putBooleanArray("matched", matched)
        outState.putString("roundId", roundId)
        outState.putInt("first", first)
        outState.putInt("second", second)
        outState.putInt("moves", moves)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun createCards(board: LinearLayout): List<Button> = buildList {
        repeat(CARD_COUNT / COLUMNS) { rowIndex ->
            val row = LinearLayout(this@FindPairsActivity)
            board.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            repeat(COLUMNS) { columnIndex ->
                val position = rowIndex * COLUMNS + columnIndex
                val card = Button(this@FindPairsActivity).apply {
                    textSize = 26f
                    setPadding(0, 0, 0, 0)
                    minimumWidth = 0
                    setOnClickListener { flip(position) }
                }
                val layout = LinearLayout.LayoutParams(0, dp(72), 1f)
                layout.setMargins(dp(4), dp(3), dp(4), dp(3))
                row.addView(card, layout)
                add(card)
            }
        }
    }

    private fun startRound() {
        symbols = (SYMBOLS.indices.toList() + SYMBOLS.indices.toList()).shuffled().toIntArray()
        matched = BooleanArray(symbols.size)
        roundId = store.startPairRound()
        first = NO_CARD
        second = NO_CARD
        moves = 0
        renderBoard()
    }

    private fun flip(position: Int) {
        if (matched[position] || position == first || second != NO_CARD) return
        if (first == NO_CARD) {
            first = position
        } else {
            moves++
            if (symbols[first] == symbols[position]) {
                matched[first] = true
                matched[position] = true
                first = NO_CARD
                if (matched.all { it }) store.rewardPairRound(roundId)
            } else {
                second = position
                handler.postDelayed(hideMismatch, MISMATCH_MS)
            }
        }
        renderBoard()
    }

    private fun renderBoard() {
        val pairs = matched.count { it } / 2
        findViewById<TextView>(R.id.pairScore).text =
            getString(R.string.pairs_score, moves, pairs, SYMBOLS.size)
        val won = pairs == SYMBOLS.size
        val status = findViewById<TextView>(R.id.pairResult)
        status.visibility = if (won) View.VISIBLE else View.GONE
        if (won) {
            val state = store.current()
            status.text = getString(R.string.pairs_win, PetStore.PAIR_REWARD, state.coins)
        }
        findViewById<View>(R.id.pairReplay).visibility = if (won) View.VISIBLE else View.GONE

        cards.forEachIndexed { index, card ->
            val face = SYMBOLS[symbols[index]]
            val description = when {
                matched[index] -> getString(R.string.pairs_card_matched, index + 1, face)
                index == first || index == second ->
                    getString(R.string.pairs_card_revealed, index + 1, face)
                else -> getString(R.string.pairs_card_hidden, index + 1)
            }
            val color = when {
                matched[index] -> 0xFF31574A.toInt()
                index == first || index == second -> 0xFF643A50.toInt()
                else -> 0xFF442334.toInt()
            }
            card.text = if (matched[index] || index == first || index == second) face else "?"
            card.contentDescription = description
            card.backgroundTintList = ColorStateList.valueOf(color)
            card.setTextColor(Color.WHITE)
            card.isClickable = !matched[index] && index != first && second == NO_CARD
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        val SYMBOLS = listOf("✦", "♥", "♪", "☾", "◆", "✿")
        const val CARD_COUNT = 12
        const val COLUMNS = 4
        const val NO_CARD = -1
        const val MISMATCH_MS = 850L
    }
}
