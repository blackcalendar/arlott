package com.example.virtualpet.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.virtualpet.data.PetRepository
import com.example.virtualpet.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PetViewModel(private val repository: PetRepository) : ViewModel() {

    private val _petState = MutableStateFlow(PetState())
    val petState: StateFlow<PetState> = _petState.asStateFlow()

    private val _foodInventory = MutableStateFlow<List<FoodItem»(emptyList())
    val foodInventory: StateFlow<List<FoodItem» = _foodInventory.asStateFlow()

    private val _wardrobe = MutableStateFlow<List<WardrobeItem»(emptyList())
    val wardrobe: StateFlow<List<WardrobeItem» = _wardrobe.asStateFlow()

    fun feedPet(foodId: Int) {
        viewModelScope.launch {
            val food = _foodInventory.value.find { it.foodId == foodId } ?: return@launch
            if (food.quantity > 0) {
                val updatedHunger = (_petState.value.hunger + food.satietyBonus).coerceIn(0, 100)
                val newState = _petState.value.copy(hunger = updatedHunger)
                _petState.value = newState
                repository.updatePetState(newState)
                repository.updateFoodQuantity(foodId, food.quantity - 1)
            }
        }
    }

    fun startSleeping() {
        viewModelScope.launch {
            val updatedEnergy = (_petState.value.energy + 30).coerceIn(0, 100)
            val newState = _petState.value.copy(energy = updatedEnergy)
            _petState.value = newState
            repository.updatePetState(newState)
        }
    }

    fun processChatReply(leisureBonus: Int = 5) {
        viewModelScope.launch {
            val updatedLeisure = (_petState.value.leisure + leisureBonus).coerceIn(0, 100)
            val newState = _petState.value.copy(leisure = updatedLeisure)
            _petState.value = newState
            repository.updatePetState(newState)
        }
    }

    fun completeMiniGame(earnedCoins: Int, earnedGrants: Int = 0, leisureBonus: Int = 15) {
        viewModelScope.launch {
            val state = _petState.value
            val newState = state.copy(
                coins = state.coins + earnedCoins,
                grants = state.grants + earnedGrants,
                leisure = (state.leisure + leisureBonus).coerceIn(0, 100)
            )
            _petState.value = newState
            repository.updatePetState(newState)
        }
    }

    fun collectConcertIncome(hoursPassed: Int) {
        viewModelScope.launch {
            val state = _petState.value
            val newState = state.copy(
                coins = state.coins + (hoursPassed * 24),
                grants = state.grants + (hoursPassed * 2)
            )
            _petState.value = newState
            repository.updatePetState(newState)
        }
    }

    fun rollGachaClothing(spinCost: Int = 150): WardrobeItem? {
        val state = _petState.value
        val availableClothes = _wardrobe.value
        if (state.coins < spinCost || availableClothes.isEmpty()) return null

        val wonItem = availableClothes.random()
        val newState = state.copy(
            coins = state.coins - spinCost,
            grants = state.grants + 1
        )
        _petState.value = newState
        viewModelScope.launch {
            repository.updatePetState(newState)
            repository.unlockClothes(wonItem.clothesId)
        }
        return wonItem
    }

    fun exchangeGrantsForClothes(clothesId: Int): Boolean {
        val state = _petState.value
        val targetItem = _wardrobe.value.find { it.clothesId == clothesId } ?: return false
        if (state.grants < targetItem.grantCost || targetItem.isUnlocked) return false

        val newState = state.copy(grants = state.grants - targetItem.grantCost)
        _petState.value = newStat


e
        viewModelScope.launch {
            repository.updatePetState(newState)
            repository.unlockClothes(clothesId)
        }
        return true
    }
}
