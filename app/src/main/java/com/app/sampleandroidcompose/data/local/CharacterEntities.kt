package com.app.sampleandroidcompose.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary

/*
 * Room entities: each @Entity class describes one database TABLE.
 * Each property becomes a column, and each instance is one row.
 *
 * Entities are kept separate from the domain models (CharacterSummary, CharacterDetails) on purpose:
 * the database layout can change (which requires a migration) without affecting the UI, and the UI
 * models can change without changing the database.
 */

/** One row per character shown on the list screen. */
@Entity(tableName = "characters")
data class CharacterEntity(
    // Every table needs a primary key: the column that uniquely identifies a row.
    // Using the Comic Vine id means saving the same character again UPDATES its row
    // instead of adding a duplicate (see @Upsert in CharacterDao)
    @PrimaryKey val id: Int,
    val name: String?,
    val bio: String?,
    // A column's name defaults to the property name. @ColumnInfo sets it explicitly, using the
    // usual SQL snake_case style. It also means renaming the Kotlin property later won't
    // rename the column, which would require a database migration
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    // The character's position in the API response, so the list keeps the server's order.
    // SQL tables have no built-in row order, so queries must ORDER BY a column
    val position: Int
)

/** Full details for one character, cached separately because they come from a different API request. */
@Entity(tableName = "character_details")
data class CharacterDetailsEntity(
    @PrimaryKey val id: Int,
    val name: String?,
    @ColumnInfo(name = "real_name") val realName: String?,
    val deck: String?,
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    @ColumnInfo(name = "issue_appearances") val issueAppearances: Int?,
    // SQLite has no list type. AppDatabase registers a converter (StringListConverter) that
    // stores this as a JSON string, like ["Flight","Super Strength"], and turns it back into
    // a List when reading
    val powers: List<String>
)

// Entity → domain model mapping. Only the data layer knows about entities;
// the rest of the app only sees domain models.

fun CharacterEntity.toDomain() = CharacterSummary(
    id = id,
    name = name,
    bio = bio,
    imageUrl = imageUrl
)

fun CharacterDetailsEntity.toDomain() = CharacterDetails(
    id = id,
    name = name,
    realName = realName,
    deck = deck,
    imageUrl = imageUrl,
    issueAppearances = issueAppearances,
    powers = powers
)
