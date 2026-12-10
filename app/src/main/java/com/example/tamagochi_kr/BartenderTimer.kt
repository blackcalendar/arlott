package com.example.tamagochi_kr

internal object BartenderTimer {
    const val ROUND_MS = 10_000L

    fun remainingMs(deadline: Long, now: Long): Long = (deadline - now).coerceAtLeast(0L)

    fun displaySeconds(remainingMs: Long): Int = ((remainingMs + 999L) / 1_000L).toInt()
}
