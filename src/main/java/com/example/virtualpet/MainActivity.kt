package com.example.virtualpet

import android.os.Bundle
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.virtualpet.viewmodel.PetViewModel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: PetViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewModel = ViewModelProvider(this)[PetViewModel::class.java]

        observePetState()
        setupBottomNavigation()
        setupTopActions()
    }

    private fun observePetState() {
        val progressHunger = findViewById<ProgressBar>(R.id.progressHunger)
        val progressEnergy = findViewById<ProgressBar>(R.id.progressEnergy)
        val progressLeisure = findViewById<ProgressBar>(R.id.progressLeisure)
        val tvCoins = findViewById<TextView>(R.id.tvCoinsCount)
        val tvGrants = findViewById<TextView>(R.id.tvGrantsCount)

        lifecycleScope.launch {
            viewModel.petState.collect { state ->
                progressHunger.progress = state.hunger
                progressEnergy.progress = state.energy
                progressLeisure.progress = state.leisure
                tvCoins.text = state.coins.toString()
                tvGrants.text = state.grants.toString()
            }
        }
    }

    private fun setupBottomNavigation() {
        findViewById<ImageButton>(R.id.btnNavKitchen).setOnClickListener {
            openLocationScreen("kitchen")
        }

        findViewById<ImageButton>(R.id.btnNavLivingRoom).setOnClickListener {
            openLocationScreen("living_room")
        }

        findViewById<ImageButton>(R.id.btnNavBedroom).setOnClickListener {
            openLocationScreen("bedroom")
        }

        findViewById<ImageButton>(R.id.btnNavLeisure).setOnClickListener {
            openLocationScreen("leisure")
        }
    }

    private fun setupTopActions() {
        findViewById<ImageButton>(R.id.btnOpenMap).setOnClickListener {
            openLocationScreen("map")
        }

        findViewById<ImageButton>(R.id.btnOpenChat).setOnClickListener {
            openLocationScreen("chat")
        }

        findViewById<ImageButton>(R.id.btnOpenWardrobe).setOnClickListener {
            openLocationScreen("wardrobe")
        }
    }

    private fun openLocationScreen(screenTag: String) {
        val fragment = when (screenTag) {
            "kitchen" -> KitchenFragment()
            "bedroom" -> BedroomFragment()
            "leisure" -> LeisureFragment()
            "chat" -> ChatFragment()
            else -> LivingRoomFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.locationContainer, fragment)
            .commit()
    }
}
