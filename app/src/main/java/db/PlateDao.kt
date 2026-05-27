package com.example.guardanpr.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface PlateDao {
    @Query("SELECT * FROM plates")
    suspend fun getAll(): List<PlateEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(plate: PlateEntity)

    @Query("DELETE FROM plates WHERE number = :number")
    suspend fun delete(number: String)

    @Query("SELECT EXISTS(SELECT 1 FROM plates WHERE number = :number)")
    suspend fun exists(number: String): Boolean

    // === НОВЫЕ МЕТОДЫ ДЛЯ РАБОТЫ С ФИО ===

    @Query("SELECT * FROM plates WHERE ownerName LIKE '%' || :query || '%'")
    suspend fun searchByOwner(query: String): List<PlateEntity>

    @Query("UPDATE plates SET ownerName = :ownerName WHERE number = :number")
    suspend fun updateOwnerName(number: String, ownerName: String)

    @Update
    suspend fun update(plate: PlateEntity)

    @Query("SELECT * FROM plates WHERE number = :number")
    suspend fun getByNumber(number: String): PlateEntity?
}