package com.example.guardanpr

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.InputType
import android.view.animation.CycleInterpolator
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.android.material.button.MaterialButton

class PinActivity : AppCompatActivity() {

    private lateinit var etPin: EditText
    private lateinit var btnSubmit: MaterialButton
    private lateinit var tvAttempts: TextView
    private lateinit var cardPin: CardView
    private var attemptsLeft = 3
    private var isBlocked = false
    private var blockCount = 0 // Счётчик блокировок
    private var countDownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin)

        etPin = findViewById(R.id.etPin)
        btnSubmit = findViewById(R.id.btnSubmit)
        tvAttempts = findViewById(R.id.tvAttempts)
        cardPin = findViewById(R.id.cardPin)

        etPin.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD

        updateAttemptsText()

        btnSubmit.setOnClickListener {
            if (isBlocked) {
                Toast.makeText(this, "Дождитесь окончания блокировки", Toast.LENGTH_SHORT).show()
                shakeCard()
                return@setOnClickListener
            }

            val pin = etPin.text.toString()
            if (pin.isEmpty()) {
                Toast.makeText(this, "Введите PIN", Toast.LENGTH_SHORT).show()
                shakeCard()
                return@setOnClickListener
            }

            if (AppLockManager.isPinCorrect(this, pin)) {
                AppLockManager.resetLock(this)
                countDownTimer?.cancel()
                blockCount = 0 // Сбрасываем счётчик блокировок при успешном входе

                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            } else {
                attemptsLeft--
                updateAttemptsText()
                etPin.text.clear()
                shakeCard()

                if (attemptsLeft <= 0) {
                    blockCount++ // Увеличиваем счётчик блокировок
                    startBlockTimer()
                } else {
                    Toast.makeText(this, "Неверный PIN. Осталось попыток: $attemptsLeft", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun shakeCard() {
        val animator = ObjectAnimator.ofFloat(cardPin, "translationX", 0f, 25f, -25f, 25f, -25f, 15f, -15f, 6f, -6f, 0f)
        animator.duration = 500
        animator.interpolator = CycleInterpolator(1f)
        animator.start()
    }

    private fun updateAttemptsText() {
        tvAttempts.text = "Осталось попыток: $attemptsLeft"
        when (attemptsLeft) {
            3 -> tvAttempts.setTextColor(0xFF8A92A6.toInt())
            2 -> tvAttempts.setTextColor(0xFFFFA500.toInt())
            1 -> tvAttempts.setTextColor(0xFFFF3B30.toInt())
        }
    }

    private fun getBlockDuration(): Long {
        return when (blockCount) {
            1 -> 30000L      // 30 секунд
            2 -> 60000L      // 1 минута
            3 -> 120000L     // 2 минуты
            4 -> 300000L     // 5 минут
            else -> 600000L  // 10 минут (максимум)
        }
    }

    private fun getBlockDurationText(): String {
        return when (blockCount) {
            1 -> "30 секунд"
            2 -> "1 минута"
            3 -> "2 минуты"
            4 -> "5 минут"
            else -> "10 минут"
        }
    }

    private fun startBlockTimer() {
        isBlocked = true
        attemptsLeft = 0
        etPin.isEnabled = false
        btnSubmit.isEnabled = false
        btnSubmit.alpha = 0.5f
        tvAttempts.text = "🔒 Заблокировано на ${getBlockDurationText()}"
        tvAttempts.setTextColor(0xFFFF3B30.toInt())

        val blockDuration = getBlockDuration()

        countDownTimer = object : CountDownTimer(blockDuration, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsRemaining = millisUntilFinished / 1000
                val minutes = secondsRemaining / 60
                val seconds = secondsRemaining % 60

                btnSubmit.text = if (minutes > 0) {
                    "ПОДОЖДИТЕ ${minutes}м ${seconds}с"
                } else {
                    "ПОДОЖДИТЕ ${seconds}с"
                }
            }

            override fun onFinish() {
                isBlocked = false
                attemptsLeft = 3
                etPin.isEnabled = true
                btnSubmit.isEnabled = true
                btnSubmit.alpha = 1f
                btnSubmit.text = "ВОЙТИ"
                updateAttemptsText()
                Toast.makeText(this@PinActivity, "Можете попробовать снова", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    override fun onBackPressed() {
        moveTaskToBack(true)
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}