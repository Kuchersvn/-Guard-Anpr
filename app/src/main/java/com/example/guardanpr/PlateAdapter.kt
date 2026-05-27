package com.example.guardanpr

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.guardanpr.db.PlateEntity

class PlateAdapter : RecyclerView.Adapter<PlateAdapter.ViewHolder>() {

    private var plates = listOf<PlateEntity>()

    fun updateList(newPlates: List<PlateEntity>) {
        plates = newPlates
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val plate = plates[position]
        holder.text1.text = plate.number

        // Отображение ФИО во второй строке
        holder.text2.text = if (plate.ownerName.isNotBlank()) {
            plate.ownerName
        } else {
            "Владелец не указан"
        }
    }

    override fun getItemCount() = plates.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val text1 = view.findViewById<TextView>(android.R.id.text1)  // Номер
        val text2 = view.findViewById<TextView>(android.R.id.text2)  // ФИО
    }
}