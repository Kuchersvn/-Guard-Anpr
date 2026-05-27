package com.example.guardanpr.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plates")
data class PlateEntity(
    @PrimaryKey val number: String,
    val ownerName: String = ""
)