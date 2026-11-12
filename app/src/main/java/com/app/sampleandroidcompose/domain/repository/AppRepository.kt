package com.app.sampleandroidcompose.domain.repository

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import kotlinx.coroutines.flow.Flow

/**
 * The app's single source of truth for character data.
 *
 * Offline-first: callers read data by OBSERVING the local cache (observe… functions), and ask
 * for fresh data with refresh… functions, which download it and save it to the cache.
 * Saving updates every observer automatically, so callers never use network results directly.
 */
interface AppRepository {

    /** The cached characters. Emits again whenever the cache changes; empty until the first refresh. */
    fun observeCharacters(): Flow<List<CharacterSummary>>

    /** Downloads the character list into the cache. Only reports success or why it failed. */
    suspend fun refreshCharacters(): NetworkOperation<Unit>

    /** The cached details for one character, or null if they haven't been downloaded yet. */
    fun observeCharacterDetails(id: Int): Flow<CharacterDetails?>

    /** Downloads one character's details into the cache. */
    suspend fun refreshCharacterDetails(id: Int): NetworkOperation<Unit>

}
