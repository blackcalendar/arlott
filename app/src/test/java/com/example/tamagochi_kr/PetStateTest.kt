package com.example.tamagochi_kr

import org.junit.Assert.assertEquals
import org.junit.Test

class PetStateTest {
    @Test
    fun needsCountOnlyFullMinutesAndKeepTheRemainder() {
        val after = pet().at(91_000L)
        assertEquals(49, after.satiety)
        assertEquals(79, after.energy)
        assertEquals(69, after.leisure)
        assertEquals(61_000L, after.updatedAt)
        assertEquals(48, after.at(121_000L).satiety)
    }

    @Test
    fun sleepRecoveryCountsFromTheSleepAction() {
        val sleeping = pet().copy(sleeping = true, energyUpdatedAt = 60_000L)
        val beforeFirstMinute = sleeping.at(61_000L)
        assertEquals(49, beforeFirstMinute.satiety)
        assertEquals(80, beforeFirstMinute.energy)
        assertEquals(80, beforeFirstMinute.at(119_999L).energy)
        assertEquals(85, beforeFirstMinute.at(120_000L).energy)
    }

    @Test
    fun longAbsenceKeepsNeedsWithinRange() {
        val sleeping = pet().copy(sleeping = true).at(10_000_000L)
        assertEquals(0, sleeping.satiety)
        assertEquals(0, sleeping.leisure)
        assertEquals(100, sleeping.energy)
        assertEquals(0, pet().at(10_000_000L).energy)
    }

    private fun pet() = PetState(
        name = "Питомец",
        satiety = 50,
        energy = 80,
        leisure = 70,
        coins = 258,
        grants = 35,
        meals = 3,
        sleeping = false,
        chatReplies = emptyList(),
        outfit = PetOutfit.ORIGINAL,
        pairRoundId = null,
        pairRoundWon = false,
        bartenderRoundId = null,
        bartenderServed = 0,
        concert = ConcertState(),
        updatedAt = 1_000L
    )
}
