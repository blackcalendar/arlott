package com.example.virtualpet.model

import androidx.room.Entity
import androidx.room.PrimaryKey

tableName = "pet_state"
data class PetState(
    @PrimaryKey val id: Int = 1,
    val name: String = "Арлотт",
    val hunger: Int = 80,
    val energy: Int = 70,
    val leisure: Int = 75,
    val coins: Int = 258,
    val grants: Int = 35,
    val equippedClothesId: Int? = null,
    val lastUpdateTimestamp: Long = System.currentTimeMillis()
)

tableName = "food_inventory"
data class FoodItem(
    @PrimaryKey val foodId: Int,
    val title: String,
    val satietyBonus: Int,
    val price: Int,
    val quantity: Int
)

tableName = "wardrobe_items"
data class WardrobeItem(
    @PrimaryKey val clothesId: Int,
    val title: String,
    val rarity: String,
    val grantCost: Int,
    val isUnlocked: Boolean
)

tableName = "chat_history"
data class ChatMessage(
    autoGenerate = true val messageId: Int = 0,
    val senderType: String,
    val messageText: String
)
