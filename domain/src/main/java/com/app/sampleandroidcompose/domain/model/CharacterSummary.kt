package com.app.sampleandroidcompose.domain.model

/**
 * Domain model for one row of the character list: only what the list screen shows.
 * It's independent of the network JSON (ComicVineCharacter) and the database row (CharacterEntity);
 * the data layer converts between them. See CharacterDetails for why it's a data class with
 * nullable, defaulted fields.
 */
data class CharacterSummary(
    val id: Int,
    val name: String? = null,
    val bio: String? = null,
    val imageUrl: String? = null
)
