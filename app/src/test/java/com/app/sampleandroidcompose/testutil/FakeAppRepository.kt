package com.app.sampleandroidcompose.testutil

import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.model.ListResponse
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.repostory.AppRepository

class FakeAppRepository : AppRepository {
    var listResult: NetworkOperation<List<ListResponse>> = NetworkOperation.Success(emptyList())
    var detailsResult: NetworkOperation<CharacterDetails> = NetworkOperation.Failure("not set")

    var listCalls = 0
        private set
    val requestedDetailIds = mutableListOf<Int>()

    override suspend fun getList() = listResult.also { listCalls++ }

    override suspend fun getCharacterDetails(id: Int) =
        detailsResult.also { requestedDetailIds += id }
}
