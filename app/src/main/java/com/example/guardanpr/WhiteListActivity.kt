package com.example.guardanpr

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.guardanpr.db.PlateDatabase
import com.example.guardanpr.db.PlateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WhiteListActivity : AppCompatActivity() {

    private lateinit var etPlate: EditText
    private lateinit var etOwnerName: EditText
    private lateinit var btnAdd: Button
    private lateinit var btnRemove: Button
    private lateinit var btnBack: TextView
    private lateinit var tvCount: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var db: PlateDatabase
    private lateinit var adapter: PlateAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_white_list)

        etPlate = findViewById(R.id.etPlate)
        etOwnerName = findViewById(R.id.etOwnerName)
        btnAdd = findViewById(R.id.btnAdd)
        btnRemove = findViewById(R.id.btnRemove)
        btnBack = findViewById(R.id.btnBack)
        tvCount = findViewById(R.id.tvCount)
        recyclerView = findViewById(R.id.recyclerView)
        db = PlateDatabase.getDatabase(this)

        // Кнопка назад
        btnBack.setOnClickListener {
            finish()
        }

        adapter = PlateAdapter()
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Добавление номера с ФИО
        btnAdd.setOnClickListener {
            val number = etPlate.text.toString().trim().uppercase()
            val ownerName = etOwnerName.text.toString().trim()

            if (number.isNotEmpty()) {
                lifecycleScope.launch {
                    val existing = db.plateDao().getByNumber(number)

                    if (existing != null) {
                        db.plateDao().updateOwnerName(number, ownerName)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@WhiteListActivity,
                                "ФИО для $number обновлено",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        db.plateDao().insert(PlateEntity(number, ownerName))
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@WhiteListActivity,
                                "Номер $number добавлен",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    withContext(Dispatchers.Main) {
                        etPlate.text.clear()
                        etOwnerName.text.clear()
                        loadPlates()
                    }
                }
            } else {
                Toast.makeText(this, "Введите номер", Toast.LENGTH_SHORT).show()
            }
        }

        // Удаление
        btnRemove.setOnClickListener {
            val number = etPlate.text.toString().trim().uppercase()
            if (number.isNotEmpty()) {
                lifecycleScope.launch {
                    val exists = db.plateDao().exists(number)
                    if (exists) {
                        db.plateDao().delete(number)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@WhiteListActivity, "Номер удалён", Toast.LENGTH_SHORT).show()
                            etPlate.text.clear()
                            etOwnerName.text.clear()
                            loadPlates()
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@WhiteListActivity, "Номер не найден", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } else {
                Toast.makeText(this, "Введите номер для удаления", Toast.LENGTH_SHORT).show()
            }
        }

        loadPlates()
    }

    override fun onResume() {
        super.onResume()
        loadPlates()
    }

    private fun loadPlates() {
        lifecycleScope.launch {
            val plates = db.plateDao().getAll()
            plates.forEach { plate ->
                Log.d("WhiteListActivity", "Загружено: ${plate.number} | ФИО: '${plate.ownerName}'")
            }
            withContext(Dispatchers.Main) {
                adapter.updateList(plates)
                tvCount.text = plates.size.toString()
            }
        }
    }
}