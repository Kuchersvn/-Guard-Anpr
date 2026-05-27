package com.example.guardanpr

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.guardanpr.db.PlateDatabase
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HistoryActivity : AppCompatActivity() {

    private lateinit var db: PlateDatabase
    private lateinit var adapter: HistoryAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var tvTotalChecks: TextView
    private lateinit var tvAllowed: TextView
    private lateinit var tvDenied: TextView
    private lateinit var btnClear: MaterialButton
    private lateinit var btnBack: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        db = PlateDatabase.getDatabase(this)

        btnBack = findViewById(R.id.btnBack)
        recyclerView = findViewById(R.id.recyclerView)
        tvEmpty = findViewById(R.id.tvEmpty)
        tvTotalChecks = findViewById(R.id.tvTotalChecks)
        tvAllowed = findViewById(R.id.tvAllowed)
        tvDenied = findViewById(R.id.tvDenied)
        btnClear = findViewById(R.id.btnClear)

        btnBack.setOnClickListener {
            finish()
        }

        btnClear.setOnClickListener {
            showClearDialog()
        }

        adapter = HistoryAdapter()
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(this)

        loadHistory()
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private fun loadHistory() {
        lifecycleScope.launch {
            val history = db.historyDao().getAll()

            // Подсчёт статистики
            val total = history.size
            val allowed = history.count { it.isAllowed }
            val denied = total - allowed

            withContext(Dispatchers.Main) {
                // Обновляем адаптер
                adapter.updateList(history)

                // Обновляем статистику
                tvTotalChecks.text = total.toString()
                tvAllowed.text = allowed.toString()
                tvDenied.text = denied.toString()

                // Показываем/скрываем пустое сообщение
                if (history.isEmpty()) {
                    tvEmpty.visibility = android.view.View.VISIBLE
                    recyclerView.visibility = android.view.View.GONE
                } else {
                    tvEmpty.visibility = android.view.View.GONE
                    recyclerView.visibility = android.view.View.VISIBLE
                }
            }
        }
    }

    private fun showClearDialog() {
        AlertDialog.Builder(this)
            .setTitle("Очистить историю")
            .setMessage("Вы уверены, что хотите удалить все записи?")
            .setPositiveButton("Очистить") { _, _ ->
                clearHistory()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun clearHistory() {
        lifecycleScope.launch {
            db.historyDao().clearAll()
            withContext(Dispatchers.Main) {
                Toast.makeText(this@HistoryActivity, "История очищена", Toast.LENGTH_SHORT).show()
                loadHistory()
            }
        }
    }
}