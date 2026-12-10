package com.example.tamagochi_kr

data class ConcertState(
    val startedAt: Long? = null,
    val coinProgressMs: Long = 0L,
    val grantProgressMs: Long = 0L
) {
    val pendingCoins: Int get() = (coinProgressMs / COIN_INTERVAL_MS).toInt()
    val pendingGrants: Int get() = (grantProgressMs / GRANT_INTERVAL_MS).toInt()

    fun at(now: Long): ConcertState {
        val start = startedAt ?: return this
        if (now <= start) return this
        val elapsed = now - start
        return copy(
            startedAt = now,
            coinProgressMs = coinProgressMs + elapsed.coerceAtMost(
                MAX_COINS_PROGRESS_MS - coinProgressMs
            ),
            grantProgressMs = grantProgressMs + elapsed.coerceAtMost(
                MAX_GRANTS_PROGRESS_MS - grantProgressMs
            )
        )
    }

    fun afterCollecting(coins: Int, grants: Int): ConcertState = copy(
        coinProgressMs = coinProgressMs - coins * COIN_INTERVAL_MS,
        grantProgressMs = grantProgressMs - grants * GRANT_INTERVAL_MS
    )

    companion object {
        const val COINS_PER_HOUR = 100
        const val GRANTS_PER_HOUR = 20
        private const val HOUR_MS = 3_600_000L
        private const val COIN_INTERVAL_MS = HOUR_MS / COINS_PER_HOUR
        private const val GRANT_INTERVAL_MS = HOUR_MS / GRANTS_PER_HOUR
        private const val MAX_COINS_PROGRESS_MS = Int.MAX_VALUE * COIN_INTERVAL_MS
        private const val MAX_GRANTS_PROGRESS_MS = Int.MAX_VALUE * GRANT_INTERVAL_MS
    }
}
