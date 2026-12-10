package com.example.tamagochi_kr

import org.junit.Assert.assertEquals
import org.junit.Test

class ConcertStateTest {
    @Test
    fun elapsedTimeAccruesBothCurrencies() {
        val concert = ConcertState(startedAt = 1_000L)
        assertEquals(0, concert.at(180_999L).pendingGrants)
        val reward = concert.at(181_000L)
        assertEquals(5, reward.pendingCoins)
        assertEquals(1, reward.pendingGrants)
    }

    @Test
    fun collectingKeepsFractionalProgressWithoutPayingTwice() {
        val earned = ConcertState(startedAt = 1_000L).at(191_000L)
        val after = earned.afterCollecting(earned.pendingCoins, earned.pendingGrants)
        assertEquals(0, after.at(191_000L).pendingCoins)
        assertEquals(0, after.at(191_000L).pendingGrants)
        assertEquals(1, after.at(217_000L).pendingCoins)
        assertEquals(1, after.at(361_000L).pendingGrants)
    }

    @Test
    fun pausedConcertAndBackwardClockDoNotAccrueRewards() {
        val concert = ConcertState(startedAt = 1_000L)
        assertEquals(concert, concert.at(999L))
        val paused = concert.at(181_000L).copy(startedAt = null)
        assertEquals(paused, paused.at(1_000_000L))
    }
}
