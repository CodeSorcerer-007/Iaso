package com.iaso.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.iaso.app.core.database.entity.MedicineEntity
import com.iaso.app.core.model.MedicineStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(medicine: MedicineEntity)

    @Update
    suspend fun update(medicine: MedicineEntity)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun getById(id: String): MedicineEntity?

    @Query("SELECT * FROM medicines ORDER BY name ASC")
    fun getAllFlow(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE status = :status ORDER BY name ASC")
    fun getByStatusFlow(status: MedicineStatus): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE name LIKE '%' || :query || '%' OR genericName LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchMedicinesFlow(query: String): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines")
    suspend fun getAllSnapshot(): List<MedicineEntity>
}
