package com.example.tamagochi_kr

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding

class ShopActivity : AppCompatActivity() {
    private val store by lazy { PetStore(this) }
    private lateinit var scene: FrameLayout
    private var spinning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)
        val root = findViewById<View>(R.id.shopScreen)
        scene = findViewById(R.id.shopScene)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)

        val costumes = intent.getBooleanExtra(EXTRA_COSTUMES, false)
        if (costumes) {
            root.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
                val width = right - left - root.paddingLeft - root.paddingRight
                val height = bottom - top - root.paddingTop - root.paddingBottom
                val sceneWidth = minOf(width, height * 1080 / 1920)
                val sceneHeight = sceneWidth * 1920 / 1080
                if (scene.layoutParams.width != sceneWidth || scene.layoutParams.height != sceneHeight) {
                    scene.updateLayoutParams<FrameLayout.LayoutParams> {
                        this.width = sceneWidth
                        this.height = sceneHeight
                    }
                }
            }
        }
        val title = if (costumes) R.string.costume_shop_title else R.string.food_shop_title
        setTitle(title)
        findViewById<TextView>(R.id.shopTitle).setText(title)
        findViewById<ImageView>(R.id.shopBackground).setImageResource(
            if (costumes) R.drawable.background_for_shop_costume else R.drawable.shop_meat
        )
        findViewById<View>(R.id.shopBack).setOnClickListener { goToLivingRoom() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goToLivingRoom()
        })
        if (costumes) setupCostumeShop() else setupFoodShop()
        renderWallet()
    }

    private fun setupFoodShop() {
        for ((index, food) in MarketFood.entries.withIndex()) {
            val row = index / 3
            val column = index % 3
            val buy = ImageView(this).apply {
                setImageResource(R.drawable.buy_for__two_shop)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = getString(R.string.shop_buy_item, getString(food.title))
                isFocusable = true
                setOnClickListener {
                    message(if (store.buyFood(food)) R.string.shop_food_bought else R.string.shop_insufficient)
                    renderWallet()
                }
            }
            place(buy, 0.175f + column * 0.264f, if (row == 0) 0.586f else 0.81f, 0.145f, 0.058f)
        }
    }

    private fun setupCostumeShop() {
        val wheel = findViewById<ImageView>(R.id.shopWheel)
        val spin = findViewById<Button>(R.id.shopSpin)
        val catalog = findViewById<Button>(R.id.shopCatalog)
        val pointer = findViewById<TextView>(R.id.shopPointer)
        val prizeLabel = findViewById<TextView>(R.id.shopPrize)
        for (control in listOf(wheel, spin, catalog, pointer, prizeLabel)) control.visibility = View.VISIBLE
        place(wheel, 0.155f, 0.062f, 0.69f, 0.388f)
        place(pointer, 0.45f, 0.063f, 0.10f, 0.045f)
        place(spin, 0.04f, 0.68f, 0.48f, 0.095f)
        place(catalog, 0.55f, 0.68f, 0.41f, 0.095f)
        place(prizeLabel, 0.08f, 0.79f, 0.84f, 0.085f)
        for (button in listOf(spin, catalog)) {
            button.backgroundTintList = null
            ViewCompat.setBackgroundTintList(button, null)
            button.setBackgroundResource(R.drawable.button_twist)
            button.setTextColor(0xFF401124.toInt())
            button.setPadding(0, 0, 0, 0)
        }
        spin.text = getString(R.string.shop_spin, Market.SPIN_PRICE)
        catalog.setOnClickListener { openCatalog() }
        spin.setOnClickListener {
            if (spinning) return@setOnClickListener
            val spinResult = store.spinWheel()
            if (spinResult == null) {
                message(R.string.shop_insufficient)
                return@setOnClickListener
            }
            spinning = true
            spin.isEnabled = false
            prizeLabel.text = ""
            val angle = (360f - spinResult.prize.angle) % 360f
            val current = wheel.rotation % 360f
            val target = wheel.rotation + 1_080f + (angle - current + 360f) % 360f
            wheel.animate().rotation(target).setDuration(1_250L).withEndAction {
                spinning = false
                spin.isEnabled = true
                prizeLabel.text = when {
                    spinResult.outfit != null -> getString(R.string.shop_legendary, getString(spinResult.outfit.title))
                    spinResult.prize == Market.Prize.GRANTS -> getString(R.string.shop_prize_grants)
                    else -> getString(R.string.shop_prize_coins)
                }
                renderWallet()
            }.start()
        }
    }

    private fun openCatalog() {
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (16 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
        }
        val catalog = AlertDialog.Builder(this).setTitle(R.string.shop_catalog)
            .setView(list).setPositiveButton(android.R.string.ok, null).create()
        for ((outfit, price) in Market.costumePrices) {
            val owned = outfit.storageId in store.current().purchasedOutfits
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            val icon = ImageView(this).apply {
                setImageResource(if (outfit == PetOutfit.MARKET_RED) R.drawable.icon_costume2 else R.drawable.icon_costume3)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            val iconSize = (50 * resources.displayMetrics.density).toInt()
            row.addView(icon, LinearLayout.LayoutParams(iconSize, iconSize))
            row.addView(Button(this).apply {
                isAllCaps = false
                text = if (owned) getString(R.string.shop_owned, getString(outfit.title))
                    else getString(R.string.shop_fixed_price, getString(outfit.title), price)
                isEnabled = !owned
                if (!owned) {
                    val plus = getDrawable(R.drawable.buy_for__two_shop)
                    plus?.setBounds(0, 0, iconSize / 2, iconSize / 2)
                    setCompoundDrawablesRelative(null, null, plus, null)
                }
                setOnClickListener {
                    if (store.buyOutfit(outfit)) {
                        isEnabled = false
                        setCompoundDrawablesRelative(null, null, null, null)
                        text = getString(R.string.shop_owned, getString(outfit.title))
                        renderWallet()
                    } else message(R.string.shop_insufficient)
                }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            list.addView(row)
        }
        catalog.show()
    }

    private fun place(view: View, x: Float, y: Float, width: Float, height: Float) {
        if (view.parent == null) scene.addView(view, FrameLayout.LayoutParams(0, 0))
        scene.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val w = right - left
            val h = bottom - top
            if (w != oldRight - oldLeft || h != oldBottom - oldTop) {
                view.updateLayoutParams<FrameLayout.LayoutParams> {
                    this.width = (w * width).toInt()
                    this.height = (h * height).toInt()
                    leftMargin = (w * x).toInt()
                    topMargin = (h * y).toInt()
                }
            }
        }
    }

    private fun renderWallet() {
        val state = store.current()
        findViewById<TextView>(R.id.shopWallet).text =
            getString(R.string.shop_wallet, state.coins, state.grants)
    }

    private fun message(text: Int) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun goToLivingRoom() {
        startActivity(Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }

    companion object {
        const val EXTRA_COSTUMES = "costumes"
    }
}
