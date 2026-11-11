package com.app.sampleandroidcompose.testutil

import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import com.app.sampleandroidcompose.data.services.AppService
import retrofit2.Response

class FakeAppService : AppService {
    var charactersResponse: suspend () -> Response<ComicVineResponse<List<ComicVineCharacter>>> =
        { error("charactersResponse not set") }
    var characterResponse: suspend (Int) -> Response<ComicVineResponse<ComicVineCharacter>> =
        { error("characterResponse not set") }

    override suspend fun getCharacters(fieldList: String, limit: Int, offset: Int) = charactersResponse()

    override suspend fun getCharacter(id: Int, fieldList: String) = characterResponse(id)
}
