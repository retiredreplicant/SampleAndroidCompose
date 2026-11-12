package com.app.sampleandroidcompose.data.repository

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineImage
import com.app.sampleandroidcompose.data.model.ComicVinePower
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.testutil.FakeAppService
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class AppRepositoryImplTest {

    private val service = FakeAppService()
    private val repository = AppRepositoryImpl(service)

    @Test
    fun `getCharacters maps characters and skips ones without an id`() = runTest {
        service.charactersResponse = {
            Response.success(
                ComicVineResponse(
                    statusCode = 1,
                    results = listOf(
                        ComicVineCharacter(
                            id = 1, name = "Batman", deck = "Dark Knight",
                            image = ComicVineImage(screenUrl = "screen", superUrl = "super")
                        ),
                        ComicVineCharacter(id = null, name = "Ghost")
                    )
                )
            )
        }

        assertEquals(
            NetworkOperation.Success(listOf(CharacterSummary(1, "Batman", "Dark Knight", "screen"))),
            repository.getCharacters()
        )
    }

    @Test
    fun `getCharacters falls back to medium image when others are missing`() = runTest {
        service.charactersResponse = {
            Response.success(
                ComicVineResponse(
                    statusCode = 1,
                    results = listOf(ComicVineCharacter(id = 1, image = ComicVineImage(mediumUrl = "medium")))
                )
            )
        }

        val result = repository.getCharacters() as NetworkOperation.Success
        assertEquals("medium", result.data.single().imageurl)
    }

    @Test
    fun `http error becomes server error with status code`() = runTest {
        service.charactersResponse = { Response.error(500, "".toResponseBody(null)) }

        assertEquals(NetworkOperation.Failure<List<CharacterSummary>>(DataError.Server(500)), repository.getCharacters())
    }

    @Test
    fun `401 becomes unauthorized error`() = runTest {
        // What Comic Vine returns for an invalid API key
        service.charactersResponse = { Response.error(401, "".toResponseBody(null)) }

        assertEquals(NetworkOperation.Failure<List<CharacterSummary>>(DataError.Unauthorized), repository.getCharacters())
    }

    @Test
    fun `api error in body becomes api error with status and message`() = runTest {
        service.charactersResponse = {
            Response.success(ComicVineResponse(statusCode = 100, error = "Invalid API Key"))
        }

        assertEquals(
            NetworkOperation.Failure<List<CharacterSummary>>(DataError.Api(100, "Invalid API Key")),
            repository.getCharacters()
        )
    }

    @Test
    fun `not found status becomes not found error`() = runTest {
        service.characterResponse = {
            Response.success(ComicVineResponse(statusCode = 101, error = "Object Not Found"))
        }

        assertEquals(NetworkOperation.Failure<CharacterDetails>(DataError.NotFound), repository.getCharacterDetails(42))
    }

    @Test
    fun `io exception becomes network error`() = runTest {
        service.charactersResponse = { throw IOException("timeout") }

        assertEquals(NetworkOperation.Failure<List<CharacterSummary>>(DataError.Network), repository.getCharacters())
    }

    @Test
    fun `body that doesn't match the models becomes failure instead of crashing`() = runTest {
        // What the converter throws when Comic Vine sends "results": [] for a missing character
        service.characterResponse = { throw SerializationException("Expected JsonObject, but was JsonArray") }

        assertEquals(
            NetworkOperation.Failure<CharacterDetails>(DataError.InvalidResponse),
            repository.getCharacterDetails(42)
        )
    }

    @Test
    fun `getCharacterDetails maps powers and falls back to requested id`() = runTest {
        var requestedId: Int? = null
        service.characterResponse = { id ->
            requestedId = id
            Response.success(
                ComicVineResponse(
                    statusCode = 1,
                    results = ComicVineCharacter(
                        id = null, name = "Lightning Lad", realName = "Garth Ranzz",
                        countOfIssueAppearances = 1234,
                        powers = listOf(ComicVinePower(name = "Flight"), ComicVinePower(name = null))
                    )
                )
            )
        }

        val result = repository.getCharacterDetails(42)

        assertEquals(42, requestedId)
        assertEquals(
            NetworkOperation.Success(
                CharacterDetails(
                    id = 42, name = "Lightning Lad", realName = "Garth Ranzz",
                    issueAppearances = 1234, powers = listOf("Flight")
                )
            ),
            result
        )
    }
}
