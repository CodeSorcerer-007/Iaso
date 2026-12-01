package com.iaso.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.iaso.app.core.database.entity.DoseActionRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseActionRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: DoseActionRecordEntity)

    @Query("SELECT * FROM dose_action_records WHERE doseInstanceId = :doseInstanceId ORDER BY actionTime ASC")
    suspend fun getRecordsForDose(doseInstanceId: String): List<DoseActionRecordEntity>

    @Query("SELECT * FROM dose_action_records WHERE doseInstanceId = :doseInstanceId ORDER BY actionTime ASC")
    fun getRecordsForDoseFlow(doseInstanceId: String): Flow<List<DoseActionRecordEntity>>

    @Query("SELECT * FROM dose_action_records ORDER BY actionTime DESC")
    fun getAllRecordsFlow(): Flow<List<DoseActionRecordEntity>>

    @Query("SELECT * FROM dose_action_records")
    suspend fun getAllSnapshot(): List<DoseActionRecordEntity>
}
