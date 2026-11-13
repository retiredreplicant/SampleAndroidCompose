package com.app.sampleandroidcompose.testutil

import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import com.app.sampleandroidcompose.data.services.AppService
import retrofit2.Response

/**
 * Stand-in for the Retrofit API in AppRepositoryImpl's tests: no network, and each test decides
 * the response by setting these lambdas, e.g. a Response.success(…) or Response.error(401, …).
 *
 * The properties are `suspend` lambdas (functions stored in variables), so a test can also make a
 * call suspend or throw, for example an IOException to simulate being offline.
 * The defaults fail loudly, so a test that forgets to set one gets a clear message.
 */
class FakeAppService : AppService {
    var charactersResponse: suspend () -> Response<ComicVineResponse<List<ComicVineCharacter>>> =
        { error("charactersResponse not set") }
    var characterResponse: suspend (Int) -> Response<ComicVineResponse<ComicVineCharacter>> =
        { error("characterResponse not set") }

    override suspend fun getCharacters(fieldList: String, limit: Int, offset: Int) = charactersResponse()

    override suspend fun getCharacter(id: Int, fieldList: String) = characterResponse(id)
}
