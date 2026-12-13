package com.example.tamagochi_kr

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast

class MainActivity : PetActivity() {
    private var bedroom = false
    private var wardrobeDialog: AlertDialog? = null
    private var previewOutfit = PetOutfit.ORIGINAL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        positionBottomControls(R.id.bedroomActions)
        bedroom = savedInstanceState?.getBoolean("bedroom")
            ?: (intent.getBooleanExtra("bedroom", false) || petStore.current().sleeping)

        findViewById<View>(R.id.btnTab1).setOnClickListener {
            startActivity(Intent(this, KitchenActivity::class.java))
        }
        findViewById<View>(R.id.btnTab3).setOnClickListener { showRoom(true) }
        findViewById<View>(R.id.btnTab2).setOnClickListener { showRoom(false) }
        findViewById<View>(R.id.btnTab4).setOnClickListener { openLeisure() }
        findViewById<View>(R.id.btnSleep).setOnClickListener {
            renderPet(petStore.toggleSleep())
        }
        findViewById<View>(R.id.btnWardrobe).setOnClickListener { showWardrobe(petStore.current().outfit) }
        findViewById<TextView>(R.id.tvChibiName).setOnClickListener {
            Toast.makeText(this, "Имя питомца: ${petStore.current().name}", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnCoinsArea).setOnClickListener {
            Toast.makeText(this, "У вас ${petStore.current().coins} монет", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnCrystalsArea).setOnClickListener {
            Toast.makeText(this, "У вас ${petStore.current().grants} грантов", Toast.LENGTH_SHORT).show()
        }

        showRoom(bedroom)
        if (petStore.current().name == null) showNameDialog()
        else if (bedroom && savedInstanceState?.getBoolean("wardrobeOpen") == true) {
            showWardrobe(PetOutfit.fromStorage(savedInstanceState.getString("previewOutfit")))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        showRoom(intent.getBooleanExtra("bedroom", false))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("bedroom", bedroom)
        outState.putBoolean("wardrobeOpen", wardrobeDialog?.isShowing == true)
        outState.putString("previewOutfit", previewOutfit.storageId)
        super.onSaveInstanceState(outState)
    }

    override fun renderPet(state: PetState) {
        super.renderPet(state)
        findViewById<View>(R.id.sleepShade).visibility =
            if (bedroom && state.sleeping) View.VISIBLE else View.GONE
        findViewById<View>(R.id.bedroomActions).visibility = if (bedroom) View.VISIBLE else View.GONE
        val sleepLabel = if (state.sleeping) R.string.wake_pet else R.string.put_pet_to_sleep
        findViewById<TextView>(R.id.sleepActionLabel).setText(sleepLabel)
        findViewById<View>(R.id.btnSleep).contentDescription = getString(sleepLabel)
    }

    private fun showRoom(isBedroom: Boolean) {
        bedroom = isBedroom || petStore.current().sleeping
        markCurrentRoom(if (bedroom) R.id.btnTab3 else R.id.btnTab2)
        findViewById<ImageView>(R.id.bgRoom).setImageResource(
            if (bedroom) R.drawable.bedroom else R.drawable.living_room
        )
        renderPet(petStore.current())
    }

    private fun showWardrobe(initialOutfit: PetOutfit) {
        if (wardrobeDialog?.isShowing == true) return
        val content = layoutInflater.inflate(R.layout.dialog_wardrobe, null)
        val clothes = content.findViewById<ImageView>(R.id.wardrobeClothes)
        val title = content.findViewById<TextView>(R.id.wardrobeOutfitName)
        val equipped = content.findViewById<TextView>(R.id.wardrobeEquipped)
        val wornOutfit = petStore.current().outfit
        val outfits = petStore.availableOutfits(petStore.current())
        val dialog = AlertDialog.Builder(this).setView(content).create()
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        wardrobeDialog = dialog
        val equip = content.findViewById<Button>(R.id.wardrobeEquip)
        equip.setOnClickListener {
            renderPet(petStore.equipOutfit(previewOutfit))
            dialog.dismiss()
        }
        content.findViewById<View>(R.id.wardrobeClose).setOnClickListener { dialog.dismiss() }

        fun showPreview(outfit: PetOutfit) {
            previewOutfit = outfit
            outfit.renderOn(clothes)
            title.setText(outfit.title)
            equipped.visibility = if (outfit == wornOutfit) View.VISIBLE else View.INVISIBLE
            equip.isEnabled = outfit != wornOutfit
        }

        content.findViewById<View>(R.id.wardrobePrevious).setOnClickListener {
            showPreview(outfits[(outfits.indexOf(previewOutfit) + outfits.size - 1) % outfits.size])
        }
        content.findViewById<View>(R.id.wardrobeNext).setOnClickListener {
            showPreview(outfits[(outfits.indexOf(previewOutfit) + 1) % outfits.size])
        }
        showPreview(initialOutfit)
    }

    private fun showNameDialog() {
        val input = EditText(this).apply {
            setText("Арллотт")
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle("Назовите вашего чибика")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                renderPet(petStore.namePet(input.text.toString().trim().ifEmpty { "Арллотт" }))
            }
            .setCancelable(false)
            .show()
    }
}
