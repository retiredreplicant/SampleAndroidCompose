package com.app.sampleandroidcompose.data.local

import androidx.room3.ColumnTypeConverter
import kotlinx.serialization.json.Json

/*
 * Column type converter: teaches Room how to store a type that SQLite doesn't support.
 *
 * SQLite columns can only hold simple values (numbers, text, blobs). For List<String>, Room calls
 * these functions to convert the list to TEXT when writing, and back to a List when reading.
 * Room picks a converter by matching types: (List<String>) -> String is used for writes,
 * (String) -> List<String> for reads.
 *
 * The converter is registered on AppDatabase with @ColumnTypeConverters, so it applies
 * to every List<String> property in every entity.
 * (In Room 2.x these annotations were called @TypeConverter / @TypeConverters.)
 */
class StringListConverter {

    // Stored as JSON, e.g. ["Flight","Super Strength"]. Uses kotlinx.serialization,
    // which the app already uses for network responses
    @ColumnTypeConverter
    fun fromList(value: List<String>): String = Json.encodeToString(value)

    @ColumnTypeConverter
    fun toList(value: String): List<String> = Json.decodeFromString(value)
}
