package com.example.tamagochi_kr

import android.content.Context
import java.util.UUID

data class PetState(
    val name: String?,
    val satiety: Int,
    val energy: Int,
    val leisure: Int,
    val coins: Int,
    val grants: Int,
    val meals: Int,
    val sleeping: Boolean,
    val chatReplies: List<String>,
    val outfit: PetOutfit,
    val pairRoundId: String?,
    val pairRoundWon: Boolean,
    val bartenderRoundId: String?,
    val bartenderServed: Int,
    val concert: ConcertState,
    val updatedAt: Long,
    val energyUpdatedAt: Long = updatedAt
) {
    fun at(now: Long): PetState {
        val needsStart = minOf(now, updatedAt)
        val energyStart = minOf(now, energyUpdatedAt)
        val needsMinutes = (now - needsStart) / MINUTE_MS
        val energyMinutes = (now - energyStart) / MINUTE_MS
        if (needsMinutes == 0L && energyMinutes == 0L &&
            needsStart == updatedAt && energyStart == energyUpdatedAt
        ) return this

        val needsTicks = needsMinutes.coerceAtMost(100).toInt()
        val energyTicks = energyMinutes.coerceAtMost(100).toInt()
        return copy(
            satiety = (satiety - needsTicks).coerceAtLeast(0),
            energy = (energy + if (sleeping) energyTicks * 5 else -energyTicks).coerceIn(0, 100),
            leisure = (leisure - needsTicks).coerceAtLeast(0),
            updatedAt = needsStart + needsMinutes * MINUTE_MS,
            energyUpdatedAt = energyStart + energyMinutes * MINUTE_MS
        )
    }

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}

class PetStore(context: Context) {
    private val saved = context.getSharedPreferences("pet_state", Context.MODE_PRIVATE)
    private val legacyStats = context.getSharedPreferences("game_stats", Context.MODE_PRIVATE)
    private val legacyProfile = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)

    // All callers are Android UI callbacks on the main thread.
    fun current(): PetState = update { it }

    fun namePet(name: String): PetState = update { it.copy(name = name) }

    fun equipOutfit(outfit: PetOutfit): PetState = update { it.copy(outfit = outfit) }

    fun feed(): PetState = update {
        if (it.meals == 0 || it.satiety == 100 || it.sleeping) it
        else it.copy(satiety = (it.satiety + 20).coerceAtMost(100), meals = it.meals - 1)
    }

    fun toggleSleep(): PetState {
        val now = System.currentTimeMillis()
        return update(now) { it.copy(sleeping = !it.sleeping, energyUpdatedAt = now) }
    }

    fun replyToChat(turn: Int, replyId: String): PetState = update { state ->
        val reply = PetChat.turns.getOrNull(turn)?.replies?.find { it.id == replyId }
        if (state.chatReplies.size == turn && reply != null) {
            state.copy(
                chatReplies = state.chatReplies + reply.id,
                leisure = (state.leisure + reply.leisureBonus).coerceAtMost(100)
            )
        } else {
            state
        }
    }

    fun startPairRound(): String {
        val id = UUID.randomUUID().toString()
        update { it.copy(pairRoundId = id, pairRoundWon = false) }
        return id
    }

    fun rewardPairRound(id: String): PetState = update { state ->
        if (state.pairRoundId == id && !state.pairRoundWon) {
            state.copy(
                coins = (state.coins.toLong() + PAIR_REWARD).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                pairRoundWon = true
            )
        } else {
            state
        }
    }

    fun startBartenderRound(): String {
        val id = UUID.randomUUID().toString()
        update { it.copy(bartenderRoundId = id, bartenderServed = 0) }
        return id
    }

    fun rewardBartenderOrder(id: String, orderNumber: Int): PetState = update { state ->
        if (state.bartenderRoundId == id && orderNumber == state.bartenderServed + 1) {
            state.copy(
                coins = (state.coins.toLong() + BARTENDER_ORDER_REWARD)
                    .coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                bartenderServed = orderNumber
            )
        } else {
            state
        }
    }

    fun toggleConcert(): PetState {
        val now = System.currentTimeMillis()
        return update(now) { state ->
            val concert = state.concert
            val progress = if (concert.startedAt == null) concert.copy(startedAt = now)
                else concert.at(now).copy(startedAt = null)
            state.copy(concert = progress)
        }
    }

    fun collectConcert(): PetState {
        val now = System.currentTimeMillis()
        return update(now) { state ->
            val progress = state.concert.at(now)
            val coins = progress.pendingCoins.coerceAtMost(Int.MAX_VALUE - state.coins)
            val grants = progress.pendingGrants.coerceAtMost(Int.MAX_VALUE - state.grants)
            if (coins == 0 && grants == 0) state
            else state.copy(
                coins = state.coins + coins,
                grants = state.grants + grants,
                concert = progress.afterCollecting(coins, grants)
            )
        }
    }

    companion object {
        const val PAIR_REWARD = 30
        const val BARTENDER_ORDER_REWARD = 5
    }

    private fun update(
        now: Long = System.currentTimeMillis(),
        change: (PetState) -> PetState
    ): PetState {
        val updatedAt = saved.getLong("updatedAt", now)
        val state = PetState(
            name = if (saved.contains("updatedAt")) saved.getString("name", null)
                else legacyProfile.getString("chibi_name", null),
            satiety = saved.getInt("satiety", legacyStats.getInt("hunger", 50)),
            energy = saved.getInt("energy", legacyStats.getInt("sleep", 80)),
            leisure = saved.getInt("leisure", legacyStats.getInt("fun", 70)),
            coins = saved.getInt("coins", 258),
            grants = saved.getInt("grants", 35),
            meals = saved.getInt("meals", 3),
            sleeping = saved.getBoolean("sleeping", false),
            chatReplies = saved.getString("chatReplies", null)
                ?.takeIf { it.isNotEmpty() }?.split(",").orEmpty(),
            outfit = PetOutfit.fromStorage(saved.getString("outfit", null)),
            pairRoundId = saved.getString("pairRoundId", null),
            pairRoundWon = saved.getBoolean("pairRoundWon", false),
            bartenderRoundId = saved.getString("bartenderRoundId", null),
            bartenderServed = saved.getInt("bartenderServed", 0),
            concert = ConcertState(
                startedAt = saved.getLong("concertStartedAt", 0L).takeIf { it > 0L },
                coinProgressMs = saved.getLong("concertCoinProgressMs", 0L),
                grantProgressMs = saved.getLong("concertGrantProgressMs", 0L)
            ),
            updatedAt = updatedAt,
            energyUpdatedAt = saved.getLong("energyUpdatedAt", updatedAt)
        )
        val updated = change(state.at(now))
        if (updated != state || !saved.contains("updatedAt")) {
            saved.edit()
                .putString("name", updated.name)
                .putInt("satiety", updated.satiety)
                .putInt("energy", updated.energy)
                .putInt("leisure", updated.leisure)
                .putInt("coins", updated.coins)
                .putInt("grants", updated.grants)
                .putInt("meals", updated.meals)
                .putBoolean("sleeping", updated.sleeping)
                .putString("chatReplies", updated.chatReplies.joinToString(","))
                .putString("outfit", updated.outfit.storageId)
                .putString("pairRoundId", updated.pairRoundId)
                .putBoolean("pairRoundWon", updated.pairRoundWon)
                .putString("bartenderRoundId", updated.bartenderRoundId)
                .putInt("bartenderServed", updated.bartenderServed)
                .putLong("concertStartedAt", updated.concert.startedAt ?: 0L)
                .putLong("concertCoinProgressMs", updated.concert.coinProgressMs)
                .putLong("concertGrantProgressMs", updated.concert.grantProgressMs)
                .putLong("updatedAt", updated.updatedAt)
                .putLong("energyUpdatedAt", updated.energyUpdatedAt)
                .apply()
        }
        return updated
    }
}
