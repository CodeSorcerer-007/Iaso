package com.iaso.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.iaso.app.core.database.entity.ScheduleRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleRuleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ScheduleRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<ScheduleRuleEntity>)

    @Update
    suspend fun update(rule: ScheduleRuleEntity)

    @Query("DELETE FROM schedule_rules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM schedule_rules WHERE medicineId = :medicineId")
    suspend fun deleteByMedicineId(medicineId: String)

    @Query("SELECT * FROM schedule_rules WHERE medicineId = :medicineId")
    fun getRulesForMedicineFlow(medicineId: String): Flow<List<ScheduleRuleEntity>>

    @Query("SELECT * FROM schedule_rules WHERE medicineId = :medicineId")
    suspend fun getRulesForMedicine(medicineId: String): List<ScheduleRuleEntity>

    @Query("SELECT * FROM schedule_rules WHERE isActive = 1")
    suspend fun getAllActiveRules(): List<ScheduleRuleEntity>

    @Query("SELECT * FROM schedule_rules")
    fun getAllFlow(): Flow<List<ScheduleRuleEntity>>

    @Query("SELECT * FROM schedule_rules")
    suspend fun getAllSnapshot(): List<ScheduleRuleEntity>
}
