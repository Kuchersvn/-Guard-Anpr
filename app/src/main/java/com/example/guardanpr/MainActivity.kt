package com.example.guardanpr

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.guardanpr.db.PlateDatabase
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var db: PlateDatabase
    private lateinit var tvStats: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = PlateDatabase.getDatabase(this)
        tvStats = findViewById(R.id.tvStats)

        val cardCamera = findViewById<CardView>(R.id.cardCamera)
        val cardWhiteList = findViewById<CardView>(R.id.cardWhiteList)
        val cardHistory = findViewById<CardView>(R.id.cardHistory)

        cardCamera.setOnClickListener {
            startActivity(Intent(this, CameraActivity::class.java))
        }

        cardWhiteList.setOnClickListener {
            startActivity(Intent(this, WhiteListActivity::class.java))
        }

        cardHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        updateStats()
    }

    override fun onResume() {
        super.onResume()
        updateStats()
    }

    private fun updateStats() {
        lifecycleScope.launch {
            val count = db.plateDao().getAll().size
            runOnUiThread {
                tvStats.text = count.toString()
                // Обновляем текст под числом с правильным склонением
                updateStatsLabel(count)
            }
        }
    }

    private fun updateStatsLabel(count: Int) {
        val label = findViewById<TextView>(R.id.tvStatsLabel)
        val word = when {
            count % 100 in 11..14 -> "номеров"
            count % 10 == 1 -> "номер"
            count % 10 in 2..4 -> "номера"
            else -> "номеров"
        }
        label.text = word
    }
}