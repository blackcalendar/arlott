package com.example.tamagochi_kr

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

class FindPairsActivity : AppCompatActivity() {
    private val store by lazy { PetStore(this) }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var cards: List<FrameLayout>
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

        if (savedInstanceState?.getIntArray("symbols")?.size != CARD_COUNT) {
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

    private fun createCards(board: LinearLayout): List<FrameLayout> = buildList {
        repeat(CARD_COUNT / COLUMNS) { rowIndex ->
            val row = LinearLayout(this@FindPairsActivity)
            board.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
            repeat(COLUMNS) { columnIndex ->
                val position = rowIndex * COLUMNS + columnIndex
                val card = FrameLayout(this@FindPairsActivity).apply {
                    isFocusable = true
                    repeat(2) {
                        addView(ImageView(context).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        }, FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
                        ))
                    }
                    setOnClickListener { flip(position) }
                }
                val layout = LinearLayout.LayoutParams(0, dp(112), 1f)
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
            val revealed = matched[index] || index == first || index == second
            (card.getChildAt(0) as ImageView).setImageResource(
                if (revealed) R.drawable.open_card else R.drawable.close_card
            )
            (card.getChildAt(1) as ImageView).apply {
                setImageResource(FACES[symbols[index]])
                visibility = if (revealed) View.VISIBLE else View.INVISIBLE
            }
            card.contentDescription = description
            card.alpha = if (matched[index]) 0.75f else 1f
            card.isClickable = !matched[index] && index != first && second == NO_CARD
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        val SYMBOLS = listOf("✦", "♥", "♪")
        val FACES = listOf(R.drawable.pair_of_card1, R.drawable.pair_of_card2, R.drawable.pair_of_card3)
        const val CARD_COUNT = 6
        const val COLUMNS = 3
        const val NO_CARD = -1
        const val MISMATCH_MS = 850L
    }
}
