package com.app.sampleandroidcompose.data.repostory

import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.model.CharacterSummary
import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineImage
import com.app.sampleandroidcompose.data.model.ComicVinePower
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.testutil.FakeAppService
import kotlinx.coroutines.test.runTest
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
    fun `http error becomes failure with status code`() = runTest {
        service.charactersResponse = { Response.error(500, "".toResponseBody(null)) }

        assertEquals(NetworkOperation.Failure<List<CharacterSummary>>("Server error 500"), repository.getCharacters())
    }

    @Test
    fun `api error in body becomes failure with api message`() = runTest {
        service.charactersResponse = {
            Response.success(ComicVineResponse(statusCode = 100, error = "Invalid API Key"))
        }

        assertEquals(NetworkOperation.Failure<List<CharacterSummary>>("Invalid API Key"), repository.getCharacters())
    }

    @Test
    fun `io exception becomes network error`() = runTest {
        service.charactersResponse = { throw IOException("timeout") }

        assertEquals(NetworkOperation.Failure<List<CharacterSummary>>("Network error: timeout"), repository.getCharacters())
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
