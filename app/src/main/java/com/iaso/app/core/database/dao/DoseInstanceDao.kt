package com.iaso.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.iaso.app.core.database.entity.DoseInstanceEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface DoseInstanceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(instances: List<DoseInstanceEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(instance: DoseInstanceEntity)

    @Update
    suspend fun update(instance: DoseInstanceEntity)

    @Query("SELECT * FROM dose_instances WHERE id = :id")
    suspend fun getById(id: String): DoseInstanceEntity?

    @Query("SELECT * FROM dose_instances WHERE scheduledDateTime BETWEEN :startDateTime AND :endDateTime ORDER BY scheduledDateTime ASC")
    fun getInstancesBetweenFlow(startDateTime: LocalDateTime, endDateTime: LocalDateTime): Flow<List<DoseInstanceEntity>>

    @Query("SELECT * FROM dose_instances WHERE scheduledDateTime BETWEEN :startDateTime AND :endDateTime ORDER BY scheduledDateTime ASC")
    suspend fun getInstancesBetween(startDateTime: LocalDateTime, endDateTime: LocalDateTime): List<DoseInstanceEntity>

    @Query("SELECT * FROM dose_instances WHERE medicineId = :medicineId AND (state != 'UPCOMING' OR scheduledDateTime <= :upTo) ORDER BY scheduledDateTime DESC")
    fun getHistoryForMedicineFlow(medicineId: String, upTo: LocalDateTime): Flow<List<DoseInstanceEntity>>

    @Query("SELECT * FROM dose_instances WHERE state IN ('UPCOMING', 'DUE', 'SNOOZED') AND ((snoozeUntil IS NOT NULL AND snoozeUntil <= :until) OR (snoozeUntil IS NULL AND scheduledDateTime <= :until)) ORDER BY COALESCE(snoozeUntil, scheduledDateTime) ASC")
    suspend fun getDueOrUpcomingBefore(until: LocalDateTime): List<DoseInstanceEntity>

    @Query("SELECT * FROM dose_instances WHERE state IN ('UPCOMING', 'DUE', 'SNOOZED') AND COALESCE(snoozeUntil, scheduledDateTime) > :from ORDER BY COALESCE(snoozeUntil, scheduledDateTime) ASC LIMIT 1")
    suspend fun getNextScheduledDose(from: LocalDateTime): DoseInstanceEntity?

    @Query("SELECT * FROM dose_instances WHERE (state IN ('UPCOMING', 'DUE') AND scheduledDateTime < :cutoff) OR (state = 'SNOOZED' AND snoozeUntil IS NOT NULL AND snoozeUntil < :cutoff)")
    suspend fun getOverdueUnresolved(cutoff: LocalDateTime): List<DoseInstanceEntity>

    @Query("SELECT id FROM dose_instances WHERE medicineId = :medicineId AND state IN ('UPCOMING', 'DUE', 'SNOOZED') AND scheduledDateTime > :after")
    suspend fun getFutureActiveIdsForMedicine(medicineId: String, after: LocalDateTime): List<String>

    @Query("SELECT id FROM dose_instances WHERE medicineId = :medicineId AND state IN ('UPCOMING', 'DUE', 'SNOOZED')")
    suspend fun getActiveIdsForMedicine(medicineId: String): List<String>

    @Query("SELECT id FROM dose_instances WHERE state IN ('UPCOMING', 'DUE', 'SNOOZED')")
    suspend fun getAllActiveIds(): List<String>

    @Query("DELETE FROM dose_instances WHERE medicineId = :medicineId AND state IN ('UPCOMING', 'SNOOZED') AND scheduledDateTime > :after")
    suspend fun deleteFutureUpcomingForMedicine(medicineId: String, after: LocalDateTime)

    @Query("DELETE FROM dose_instances WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM dose_instances WHERE state != 'UPCOMING' OR scheduledDateTime <= :upTo ORDER BY COALESCE(snoozeUntil, scheduledDateTime) DESC")
    fun getAllHistoryFlow(upTo: LocalDateTime): Flow<List<DoseInstanceEntity>>

    @Query("SELECT * FROM dose_instances")
    suspend fun getAllSnapshot(): List<DoseInstanceEntity>
}
