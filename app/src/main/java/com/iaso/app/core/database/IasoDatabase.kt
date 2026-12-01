package com.iaso.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.iaso.app.core.database.converter.Converters
import com.iaso.app.core.database.dao.DoseActionRecordDao
import com.iaso.app.core.database.dao.DoseInstanceDao
import com.iaso.app.core.database.dao.InventoryDao
import com.iaso.app.core.database.dao.MedicineDao
import com.iaso.app.core.database.dao.ScheduleRuleDao
import com.iaso.app.core.database.entity.DoseActionRecordEntity
import com.iaso.app.core.database.entity.DoseInstanceEntity
import com.iaso.app.core.database.entity.InventoryEntity
import com.iaso.app.core.database.entity.MedicineEntity
import com.iaso.app.core.database.entity.ScheduleRuleEntity
import com.iaso.app.core.database.migrations.DatabaseMigrations

@Database(
    entities = [
        MedicineEntity::class,
        ScheduleRuleEntity::class,
        DoseInstanceEntity::class,
        DoseActionRecordEntity::class,
        InventoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class IasoDatabase : RoomDatabase() {
    abstract fun medicineDao(): MedicineDao
    abstract fun scheduleRuleDao(): ScheduleRuleDao
    abstract fun doseInstanceDao(): DoseInstanceDao
    abstract fun doseActionRecordDao(): DoseActionRecordDao
    abstract fun inventoryDao(): InventoryDao

    companion object {
        const val DATABASE_NAME = "iaso_health.db"

        @Volatile
        private var INSTANCE: IasoDatabase? = null

        fun getInstance(context: Context): IasoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    IasoDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
