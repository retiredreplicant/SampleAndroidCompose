package com.app.sampleandroidcompose.data.repostory

import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.model.CharacterSummary
import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineImage
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.services.AppService
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class AppRepositoryImpl @Inject constructor(
    private val appService: AppService
): AppRepository {


    override suspend fun getCharacters(): NetworkOperation<List<CharacterSummary>> =
        safeApiCall({ appService.getCharacters() }) { results ->
            // Characters without an id can't be opened in the details screen, so skip them
            results.mapNotNull { it.toCharacterSummary() }
        }

    override suspend fun getCharacterDetails(id: Int): NetworkOperation<CharacterDetails> =
        safeApiCall({ appService.getCharacter(id) }) { it.toCharacterDetails(id) }

    private suspend fun <T, R> safeApiCall(
        call: suspend () -> Response<ComicVineResponse<T>>,
        transform: (T) -> R
    ): NetworkOperation<R> = try {
        val response = call()
        val body = response.body()
        val results = body?.results
        when {
            !response.isSuccessful ->
                NetworkOperation.Failure(reason = "Server error ${response.code()}")
            // Comic Vine reports API errors in the body via status_code
            body == null || body.statusCode != 1 ->
                NetworkOperation.Failure(reason = body?.error ?: "Unexpected response")
            results == null ->
                NetworkOperation.Failure(reason = "Unexpected response")
            else ->
                NetworkOperation.Success(data = transform(results))
        }
    } catch (e: IOException) {
        NetworkOperation.Failure(reason = "Network error: ${e.message}")
    }

    private fun ComicVineCharacter.toCharacterSummary() = id?.let {
        CharacterSummary(
            id = it,
            name = name,
            bio = deck,
            imageurl = image.bestUrl()
        )
    }

    private fun ComicVineCharacter.toCharacterDetails(fallbackId: Int) = CharacterDetails(
        id = id ?: fallbackId,
        name = name,
        realName = realName,
        deck = deck,
        imageUrl = image.bestUrl(),
        issueAppearances = countOfIssueAppearances,
        powers = powers.orEmpty().mapNotNull { it.name }
    )

    private fun ComicVineImage?.bestUrl() = this?.screenUrl ?: this?.superUrl ?: this?.mediumUrl

}
