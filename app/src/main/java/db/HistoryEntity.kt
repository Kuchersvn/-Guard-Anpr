package com.example.guardanpr.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val plateNumber: String,
    val ownerName: String = "",
    val isAllowed: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)