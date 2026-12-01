package com.iaso.app.core.database.migrations

import androidx.room.migration.Migration

/**
 * Versioned Room database migrations.
 * Never solve schema evolution by destructively wiping user medical records.
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        // Future migrations (e.g. MIGRATION_1_2) are registered here and tested.
    )
}
