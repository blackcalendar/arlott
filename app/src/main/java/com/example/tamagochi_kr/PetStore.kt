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
    val energyUpdatedAt: Long = updatedAt,
    val foodStock: List<Int> = MarketFood.entries.map { 0 },
    val purchasedOutfits: Set<String> = emptySet(),
    val chatHistory: String = "",
    val chatGreetingKey: String = "",
    val chatTurn: Int = 0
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

    fun availableOutfits(state: PetState): List<PetOutfit> = PetOutfit.entries.filter {
        it !in Market.costumePrices || it.storageId in state.purchasedOutfits
    }

    fun equipOutfit(outfit: PetOutfit): PetState = update {
        if (outfit in availableOutfits(it)) it.copy(outfit = outfit) else it
    }

    fun buyFood(food: MarketFood): Boolean {
        var purchased = false
        update { state ->
            val balance = if (food.costsGrants) state.grants else state.coins
            if (balance < food.price || state.meals == Int.MAX_VALUE) return@update state
            purchased = true
            val stock = state.foodStock.toMutableList()
            stock[food.ordinal]++
            state.copy(
                coins = state.coins - if (food.costsGrants) 0 else food.price,
                grants = state.grants - if (food.costsGrants) food.price else 0,
                meals = state.meals + 1,
                foodStock = stock
            )
        }
        return purchased
    }

    fun buyOutfit(outfit: PetOutfit): Boolean {
        val price = Market.costumePrices[outfit] ?: return false
        var purchased = false
        update { state ->
            if (outfit.storageId in state.purchasedOutfits || state.grants < price) return@update state
            purchased = true
            state.copy(grants = state.grants - price, purchasedOutfits = state.purchasedOutfits + outfit.storageId)
        }
        return purchased
    }

    data class Spin(val prize: Market.Prize, val outfit: PetOutfit? = null)

    fun spinWheel(): Spin? {
        var result: Spin? = null
        update { state ->
            if (state.grants < Market.SPIN_PRICE) return@update state
            val prize = Market.drawPrize()
            val outfit = if (prize == Market.Prize.COSTUME) {
                Market.costumePrices.keys.filter { it.storageId !in state.purchasedOutfits }.randomOrNull()
            } else null
            result = Spin(prize, outfit)
            val coinsReward = if (prize == Market.Prize.COINS || (prize == Market.Prize.COSTUME && outfit == null)) 50 else 0
            val grantReward = if (prize == Market.Prize.GRANTS) 100 else 0
            state.copy(
                coins = (state.coins.toLong() + coinsReward).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                grants = (state.grants.toLong() - Market.SPIN_PRICE + grantReward).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                purchasedOutfits = if (outfit == null) state.purchasedOutfits else state.purchasedOutfits + outfit.storageId
            )
        }
        return result
    }

    fun feed(): PetState = update { state ->
        if (state.meals == 0 || state.satiety == 100 || state.sleeping) return@update state
        val food = MarketFood.entries.firstOrNull { state.foodStock[it.ordinal] > 0 }
        val stock = state.foodStock.toMutableList()
        if (food != null) stock[food.ordinal]--
        state.copy(
            satiety = (state.satiety + (food?.satiety ?: 20)).coerceAtMost(100),
            meals = state.meals - 1,
            foodStock = stock
        )
    }

    fun toggleSleep(): PetState {
        val now = System.currentTimeMillis()
        return update(now) { it.copy(sleeping = !it.sleeping, energyUpdatedAt = now) }
    }

    fun openChat(key: String, legacyHistory: String, greeting: String, prompt: String): PetState = update { state ->
        if (state.chatGreetingKey == key) state
        else state.copy(
            chatHistory = listOf(state.chatHistory.ifEmpty { legacyHistory }, greeting, prompt)
                .filter { it.isNotBlank() }.joinToString("\n\n"),
            chatGreetingKey = key
        )
    }

    fun answerChat(turn: Int, lines: List<String>, bonus: Int): PetState = update { state ->
        if (state.chatTurn != turn) state
        else state.copy(
            chatHistory = (listOf(state.chatHistory) + lines).joinToString("\n\n"),
            chatTurn = state.chatTurn + 1,
            leisure = (state.leisure + bonus).coerceAtMost(100)
        )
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
            energyUpdatedAt = saved.getLong("energyUpdatedAt", updatedAt),
            foodStock = MarketFood.entries.map { saved.getInt("food_" + it.name, 0) },
            purchasedOutfits = saved.getStringSet("purchasedOutfits", emptySet()).orEmpty(),
            chatHistory = saved.getString("chatHistory", "").orEmpty(),
            chatGreetingKey = saved.getString("chatGreetingKey", "").orEmpty(),
            chatTurn = saved.getInt("chatTurn", 0)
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
                .putStringSet("purchasedOutfits", updated.purchasedOutfits)
                .putString("chatHistory", updated.chatHistory)
                .putString("chatGreetingKey", updated.chatGreetingKey)
                .putInt("chatTurn", updated.chatTurn)
                .also { editor ->
                    for (food in MarketFood.entries) {
                        editor.putInt("food_" + food.name, updated.foodStock[food.ordinal])
                    }
                }
                .apply()
        }
        return updated
    }
}
