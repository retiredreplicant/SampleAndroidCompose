package com.app.sampleandroidcompose.testutil

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory stand-in for the offline-first repository. The "cache" is a pair of StateFlows:
 * observe… functions return them, and a successful refresh… writes into them, so observers get
 * the new data the same way they would from Room.
 */
class FakeAppRepository : AppRepository {

    // ---- The cache. Tests can also fill these directly to simulate data saved earlier ----
    val characters = MutableStateFlow<List<CharacterSummary>>(emptyList())
    val details = MutableStateFlow<Map<Int, CharacterDetails>>(emptyMap())

    // ---- What the next refresh "downloads". On Success, the data is saved into the cache ----
    var refreshCharactersResult: NetworkOperation<List<CharacterSummary>> = NetworkOperation.Success(emptyList())
    var refreshDetailsResult: NetworkOperation<CharacterDetails> = NetworkOperation.Failure(DataError.NotFound)

    /**
     * When set, refreshCharacters() suspends until the test completes this deferred,
     * simulating a request that is still in flight. When null, refreshCharactersResult is used immediately.
     */
    var pendingCharacters: CompletableDeferred<NetworkOperation<List<CharacterSummary>>>? = null

    // ---- Records of what was called, for assertions ----
    var refreshCharactersCalls = 0
        private set
    val refreshedDetailIds = mutableListOf<Int>()

    override fun observeCharacters(): Flow<List<CharacterSummary>> = characters

    override suspend fun refreshCharacters(): NetworkOperation<Unit> {
        refreshCharactersCalls++
        val result = pendingCharacters?.await() ?: refreshCharactersResult
        // Like the real repository: on success, save to the cache (observers then get the new list)
        // and report success without the data; on failure, leave the cache alone and pass the error on
        return when (result) {
            is NetworkOperation.Success -> {
                characters.value = result.data
                NetworkOperation.Success(Unit)
            }
            is NetworkOperation.Failure -> NetworkOperation.Failure(result.error)
        }
    }

    // map: from the whole details map, emit only this character's entry (null if not cached)
    override fun observeCharacterDetails(id: Int): Flow<CharacterDetails?> = details.map { it[id] }

    override suspend fun refreshCharacterDetails(id: Int): NetworkOperation<Unit> {
        refreshedDetailIds += id
        // Same pattern as refreshCharacters. `val result =` copies the var into a local val,
        // which Kotlin can smart-cast (a var property could change between the check and the use)
        return when (val result = refreshDetailsResult) {
            is NetworkOperation.Success -> {
                // `+` on a Map returns a new map with this entry added or replaced
                details.update { it + (id to result.data) }
                NetworkOperation.Success(Unit)
            }
            is NetworkOperation.Failure -> NetworkOperation.Failure(result.error)
        }
    }
}
