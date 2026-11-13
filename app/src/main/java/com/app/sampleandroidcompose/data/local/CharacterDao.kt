package com.app.sampleandroidcompose.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object): the interface for reading and writing the character tables.
 * We only declare the functions and their SQL. At build time, KSP generates
 * CharacterDao_Impl, which actually runs the queries, and checks the SQL against
 * the entities (a misspelled table or column name fails the build).
 *
 * The return type decides how a query runs:
 * - `fun …(): Flow<…>`     → observable: Room runs the query, then runs it again and emits
 *                            whenever a table it reads from changes
 * - `suspend fun …`        → one-time operation, run off the main thread by Room
 */
@Dao
interface CharacterDao {

    // ---- Character list ----

    /** Emits the cached list now, and again every time the characters table changes. */
    @Query("SELECT * FROM characters ORDER BY position")
    fun observeCharacters(): Flow<List<CharacterEntity>>

    /**
     * Replaces the cached list with a freshly downloaded one.
     *
     * `@Transaction` runs both steps as one unit: either both happen or neither does, and
     * observers only see the end result (never an empty list between the two steps).
     * Deleting first means characters that disappeared from the API also leave the cache.
     */
    @Transaction
    suspend fun replaceCharacters(characters: List<CharacterEntity>) {
        deleteAllCharacters()
        upsertCharacters(characters)
    }

    // "Upsert" = UPdate or inSERT: rows whose primary key already exists are updated,
    // the rest are inserted
    @Upsert
    suspend fun upsertCharacters(characters: List<CharacterEntity>)

    // :id-style parameters, like below, are bound safely by Room (no SQL injection).
    // This query has none, so it deletes every row
    @Query("DELETE FROM characters")
    suspend fun deleteAllCharacters()

    // ---- Character details ----

    /** Emits the cached details, or null if this character hasn't been cached yet. */
    @Query("SELECT * FROM character_details WHERE id = :id")
    fun observeCharacterDetails(id: Int): Flow<CharacterDetailsEntity?>

    @Upsert
    suspend fun upsertCharacterDetails(details: CharacterDetailsEntity)
}
