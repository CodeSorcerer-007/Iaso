package com.iaso.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.iaso.app.core.database.entity.InventoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(inventory: InventoryEntity)

    @Update
    suspend fun update(inventory: InventoryEntity)

    @Query("SELECT * FROM inventory WHERE medicineId = :medicineId")
    suspend fun getByMedicineId(medicineId: String): InventoryEntity?

    @Query("SELECT * FROM inventory WHERE medicineId = :medicineId")
    fun getByMedicineIdFlow(medicineId: String): Flow<InventoryEntity?>

    @Query("SELECT * FROM inventory")
    fun getAllFlow(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory WHERE currentStock <= lowStockThreshold AND refillReminderEnabled = 1")
    fun getLowStockFlow(): Flow<List<InventoryEntity>>

    @Query("DELETE FROM inventory WHERE medicineId = :medicineId")
    suspend fun deleteByMedicineId(medicineId: String)

    @Query("SELECT * FROM inventory")
    suspend fun getAllSnapshot(): List<InventoryEntity>
}
