package com.app.sampleandroidcompose.testutil

import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.model.CharacterSummary
import com.app.sampleandroidcompose.data.network.DataError
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.repostory.AppRepository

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
