package com.app.sampleandroidcompose.data.repostory

import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ListResponse
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.services.AppService
import java.io.IOException
import javax.inject.Inject

class AppRepositoryImpl @Inject constructor(
    private val appService: AppService
): AppRepository {


    override suspend fun getList(): NetworkOperation<List<ListResponse>> {
        return try {
            val response = appService.getCharacters()
            val body = response.body()
            when {
                !response.isSuccessful ->
                    NetworkOperation.Failure(reason = "Server error ${response.code()}")
                // Comic Vine reports API errors in the body via status_code
                body == null || body.statusCode != 1 ->
                    NetworkOperation.Failure(reason = body?.error ?: "Unexpected response")
                else ->
                    NetworkOperation.Success(data = body.results.orEmpty().map { it.toListResponse() })
            }
        } catch (e: IOException) {
            NetworkOperation.Failure(reason = "Network error: ${e.message}")
        }
    }

    private fun ComicVineCharacter.toListResponse() = ListResponse(
        name = name,
        bio = deck,
        imageurl = image?.screenUrl ?: image?.superUrl ?: image?.mediumUrl
    )

}
