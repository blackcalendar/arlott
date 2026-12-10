package com.example.tamagochi_kr // Проверьте пакет!

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowInsetsController
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class IntroActivity : AppCompatActivity() {

    private lateinit var teaser: ImageView
    private lateinit var dimOverlay: View
    private lateinit var envelope: ImageView
    private lateinit var letter: ImageView
    private lateinit var letterText: ImageView
    private lateinit var btnAccept: ImageView // Изменили на ImageView, так как кнопка теперь картинка

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (PetStore(this).current().name != null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_intro)

        // Цвета панелей
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.BLACK
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.BLACK

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(
                0,
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            )
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = window.decorView.systemUiVisibility and
                    View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv() and
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        }

        teaser = findViewById(R.id.introTeaser)
        dimOverlay = findViewById(R.id.dimOverlay)
        envelope = findViewById(R.id.introEnvelope)
        letter = findViewById(R.id.introLetter)
        letterText = findViewById(R.id.introLetterText)
        btnAccept = findViewById(R.id.btnAccept)

        // ШАГ 1: Плавное появление фона
        teaser.animate().alpha(1f).setDuration(1500).start()

        handler.postDelayed({ showDimAndEnvelope() }, 2500)
    }

    private fun showDimAndEnvelope() {
        // --- ИЗМЕНЕНИЕ: Фон не становится полностью черным, а лишь немного затемняется ---
        // Вместо alpha 1f (100% черный), ставим 0.6f (60% затемнения)
        val dimAnim = ObjectAnimator.ofFloat(dimOverlay, "alpha", 0f, 0.6f)
        dimAnim.duration = 1000
        dimAnim.interpolator = AccelerateDecelerateInterpolator()
        dimAnim.start()

        handler.postDelayed({
            // Мы НЕ убираем dimOverlay (View.GONE), оставляем его полупрозрачным на фоне!

            envelope.visibility = View.VISIBLE
            envelope.alpha = 0f
            envelope.animate().alpha(1f).setDuration(800).start()

            envelope.setOnClickListener {
                envelope.setOnClickListener(null)
                envelope.isClickable = false
                openEnvelope()
            }
        }, 1000)
    }

    private fun openEnvelope() {
        // Прячем конверт
        envelope.animate().alpha(0f).setDuration(400).withEndAction {
            envelope.visibility = View.GONE
        }.start()

        // Показываем письмо
        letter.visibility = View.VISIBLE
        letter.alpha = 0f
        letter.animate().alpha(1f).setDuration(600).start()

        // Кнопка (картинка) появляется
        btnAccept.visibility = View.VISIBLE
        btnAccept.alpha = 0f
        btnAccept.animate().alpha(1f).setDuration(600).start()

        letterText.visibility = View.VISIBLE
        letterText.alpha = 0f
        letterText.animate().alpha(1f).setDuration(600).start()

        // Нажатие на картинку-кнопку
        btnAccept.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
