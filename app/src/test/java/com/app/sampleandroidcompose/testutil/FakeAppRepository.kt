package com.app.sampleandroidcompose.testutil

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository

class FakeAppRepository : AppRepository {
    var charactersResult: NetworkOperation<List<CharacterSummary>> = NetworkOperation.Success(emptyList())
    var detailsResult: NetworkOperation<CharacterDetails> = NetworkOperation.Failure(DataError.NotFound)

    var charactersCalls = 0
        private set
    val requestedDetailIds = mutableListOf<Int>()

    override suspend fun getCharacters() = charactersResult.also { charactersCalls++ }

    override suspend fun getCharacterDetails(id: Int) =
        detailsResult.also { requestedDetailIds += id }
}
