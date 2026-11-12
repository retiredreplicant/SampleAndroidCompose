package com.app.sampleandroidcompose.testutil

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.CompletableDeferred

class FakeAppRepository : AppRepository {
    var charactersResult: NetworkOperation<List<CharacterSummary>> = NetworkOperation.Success(emptyList())
    var detailsResult: NetworkOperation<CharacterDetails> = NetworkOperation.Failure(DataError.NotFound)

    /**
     * When set, getCharacters() suspends until the test completes this deferred,
     * simulating a request that is still in flight. When null, charactersResult is returned immediately.
     */
    var pendingCharacters: CompletableDeferred<NetworkOperation<List<CharacterSummary>>>? = null

    var charactersCalls = 0
        private set
    val requestedDetailIds = mutableListOf<Int>()

    override suspend fun getCharacters(): NetworkOperation<List<CharacterSummary>> {
        charactersCalls++
        return pendingCharacters?.await() ?: charactersResult
    }

    override suspend fun getCharacterDetails(id: Int) =
        detailsResult.also { requestedDetailIds += id }
}
