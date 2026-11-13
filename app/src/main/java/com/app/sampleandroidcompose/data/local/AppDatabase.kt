package com.app.sampleandroidcompose.data.local

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * The Room database: the entry point that ties the tables (entities) and DAOs together.
 * KSP generates AppDatabase_Impl, which creates the tables and implements characterDao().
 *
 * The instance is created once, in DatabaseModule (Hilt), with Room.databaseBuilder.
 * Opening a database is expensive, so the app should share a single instance.
 */
@Database(
    // Every table in this database
    entities = [CharacterEntity::class, CharacterDetailsEntity::class],
    // The schema version. Whenever an entity changes (a column or table is added, removed or
    // renamed), increase this number and provide a migration (or an AutoMigration) so
    // existing users' data is converted instead of the app crashing on startup.
    // The Room Gradle plugin exports each version's schema to app/schemas/ for this purpose
    version = 1
)
// Converters available to every entity in this database
@ColumnTypeConverters(StringListConverter::class)
abstract class AppDatabase : RoomDatabase() {

    // One abstract function per DAO; Room provides the implementation
    abstract fun characterDao(): CharacterDao
}
