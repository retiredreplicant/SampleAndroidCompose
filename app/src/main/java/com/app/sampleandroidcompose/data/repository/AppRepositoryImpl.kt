package com.app.sampleandroidcompose.data.repository

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineImage
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.data.services.AppService
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.serialization.SerializationException
import retrofit2.Response
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import javax.inject.Inject

// Comic Vine status_code values (https://comicvine.gamespot.com/api/documentation)
private const val STATUS_OK = 1
private const val STATUS_NOT_FOUND = 101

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
            // Comic Vine answers an invalid API key with 401
            response.code() == HTTP_UNAUTHORIZED || response.code() == HTTP_FORBIDDEN ->
                NetworkOperation.Failure(DataError.Unauthorized)
            !response.isSuccessful ->
                NetworkOperation.Failure(DataError.Server(response.code()))
            body == null ->
                NetworkOperation.Failure(DataError.InvalidResponse)
            // Comic Vine reports API errors in the body via status_code
            body.statusCode == STATUS_NOT_FOUND ->
                NetworkOperation.Failure(DataError.NotFound)
            body.statusCode != STATUS_OK ->
                NetworkOperation.Failure(DataError.Api(body.statusCode, body.error))
            results == null ->
                NetworkOperation.Failure(DataError.InvalidResponse)
            else ->
                NetworkOperation.Success(data = transform(results))
        }
    } catch (_: IOException) {
        NetworkOperation.Failure(DataError.Network)
    } catch (_: SerializationException) {
        // The body didn't match our models. Comic Vine reports some errors with "results": []
        // where an object is expected, so decoding fails before status_code can be checked
        NetworkOperation.Failure(DataError.InvalidResponse)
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
