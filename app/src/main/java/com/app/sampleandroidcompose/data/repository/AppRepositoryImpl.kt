package com.app.sampleandroidcompose.data.repository

import android.util.Log
import com.app.sampleandroidcompose.BuildConfig
import com.app.sampleandroidcompose.data.local.CharacterDao
import com.app.sampleandroidcompose.data.local.CharacterDetailsEntity
import com.app.sampleandroidcompose.data.local.CharacterEntity
import com.app.sampleandroidcompose.data.local.toDomain
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.data.remote.ComicVineCharacter
import com.app.sampleandroidcompose.data.remote.ComicVineImage
import com.app.sampleandroidcompose.data.remote.ComicVineResponse
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.data.remote.AppService
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.Response
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import javax.inject.Inject

// Comic Vine status_code values (https://comicvine.gamespot.com/api/documentation)
private const val STATUS_OK = 1
private const val STATUS_NOT_FOUND = 101

// File name of Comic Vine's stock "no image" picture, e.g.
// .../uploads/square_avatar/11122/111222211/6373148-blank.png
private const val COMIC_VINE_BLANK_IMAGE = "6373148-blank"

private const val TAG = "AppRepository"

/**
 * Offline-first implementation: the UI reads from Room, and the network only refreshes Room.
 * Model conversions: ComicVineCharacter (network DTO) → entity (saved) → domain model (read).
 *
 * `@Inject constructor(…)` tells Hilt how to create this class. Writing the keyword
 * `constructor` explicitly is required here, because an annotation on the primary constructor
 * has to go in front of that keyword. When something needs an AppRepository, Hilt calls this
 * constructor and supplies each parameter from its dependency graph: AppService from
 * NetworkModule and CharacterDao from DatabaseModule. Nobody in the app writes
 * `AppRepositoryImpl(…)` themselves; tests do, passing fakes instead.
 *
 * `private val` in the parameter list declares a property and assigns it in one step, so the
 * constructor arguments are stored as fields the functions below can use.
 */
class AppRepositoryImpl @Inject constructor(
    private val appService: AppService,
    private val characterDao: CharacterDao
): AppRepository {

    // map transforms each list the database emits into domain models (Flow's map, not List's map)
    override fun observeCharacters(): Flow<List<CharacterSummary>> =
        characterDao.observeCharacters().map { entities -> entities.map { it.toDomain() } }

    override suspend fun refreshCharacters(): NetworkOperation<Unit> =
        safeApiCall({ appService.getCharacters() }) { results ->
            // mapIndexedNotNull passes each item's index (its position in the response) and drops
            // nulls. Characters without an id are skipped: id is the primary key, and the details
            // screen needs it
            results.mapIndexedNotNull { index, character -> character.toCharacterEntity(position = index) }
        }.saveOnSuccess { characterDao.replaceCharacters(it) }

    override fun observeCharacterDetails(id: Int): Flow<CharacterDetails?> =
        characterDao.observeCharacterDetails(id).map { it?.toDomain() }

    override suspend fun refreshCharacterDetails(id: Int): NetworkOperation<Unit> =
        safeApiCall({ appService.getCharacter(id) }) { it.toCharacterDetailsEntity(fallbackId = id) }
            .saveOnSuccess { characterDao.upsertCharacterDetails(it) }

    /**
     * If the download succeeded, saves the data and reports plain success; a failure is passed on.
     * Callers don't receive the data itself, because it reaches them through the observe… Flows.
     */
    private suspend fun <T> NetworkOperation<T>.saveOnSuccess(
        save: suspend (T) -> Unit
    ): NetworkOperation<Unit> = when (this) {
        is NetworkOperation.Success -> {
            save(data)
            NetworkOperation.Success(Unit)
        }
        // A Failure is a NetworkOperation<Nothing>, which fits NetworkOperation<Unit> as it is
        is NetworkOperation.Failure -> this
    }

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
        }.also { if (it is NetworkOperation.Failure) logFailure(it.error) }
    } catch (e: IOException) {
        logFailure(DataError.Network, e)
        NetworkOperation.Failure(DataError.Network)
    } catch (e: SerializationException) {
        // The body didn't match our models. Comic Vine reports some errors with "results": []
        // where an object is expected, so decoding fails before status_code can be checked
        logFailure(DataError.InvalidResponse, e)
        NetworkOperation.Failure(DataError.InvalidResponse)
    }

    /**
     * Logs why a request failed, with the exception when there is one, so developers can see the
     * details the user-facing messages leave out. Debug builds only: release logs can be read by
     * anyone with adb access. A production app would send these to crash reporting instead.
     */
    private fun logFailure(error: DataError, cause: Throwable? = null) {
        if (BuildConfig.DEBUG) Log.w(TAG, "Request failed: $error", cause)
    }

    // Network DTO → database entity
    private fun ComicVineCharacter.toCharacterEntity(position: Int) = id?.let {
        CharacterEntity(
            id = it,
            name = name,
            bio = deck,
            imageUrl = image.bestUrl(),
            position = position
        )
    }

    private fun ComicVineCharacter.toCharacterDetailsEntity(fallbackId: Int) = CharacterDetailsEntity(
        id = id ?: fallbackId,
        name = name,
        realName = realName,
        deck = deck,
        imageUrl = image.bestUrl(),
        issueAppearances = countOfIssueAppearances,
        powers = powers.orEmpty().mapNotNull { it.name }
    )

    // Picks the largest useful size. Comic Vine never sends a null image: when a character has
    // no art it sends a stock "blank" picture instead. We turn that into null here, at the API
    // boundary, so the rest of the app sees "no image" and ObserveCharactersUseCase hides the row
    private fun ComicVineImage?.bestUrl() =
        (this?.screenUrl ?: this?.superUrl ?: this?.mediumUrl)
            ?.takeUnless { it.contains(COMIC_VINE_BLANK_IMAGE) }

}
