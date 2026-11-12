package com.app.sampleandroidcompose.data.repository

import com.app.sampleandroidcompose.data.local.AppDatabase
import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineImage
import com.app.sampleandroidcompose.data.model.ComicVinePower
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.testutil.FakeAppService
import com.app.sampleandroidcompose.testutil.createInMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import retrofit2.Response
import java.io.IOException

// Robolectric provides the Android Context and SQLite for the in-memory Room database
@RunWith(RobolectricTestRunner::class)
class AppRepositoryImplTest {

    private val service = FakeAppService()
    private lateinit var database: AppDatabase
    private lateinit var repository: AppRepositoryImpl

    // A new, empty database for every test, so tests can't affect each other
    @Before
    fun setUp() {
        database = createInMemoryDatabase()
        repository = AppRepositoryImpl(service, database.characterDao())
    }

    @After
    fun tearDown() = database.close()

    private fun charactersResponse(vararg characters: ComicVineCharacter) =
        Response.success(ComicVineResponse(statusCode = 1, results = characters.toList()))

    // ---- Successful refreshes: saved to the database, read back through the observe… Flows ----

    @Test
    fun `refreshCharacters saves characters in API order and skips ones without an id`() = runTest {
        service.charactersResponse = {
            charactersResponse(
                ComicVineCharacter(id = 2, name = "Robin"),
                ComicVineCharacter(id = null, name = "Ghost"),
                ComicVineCharacter(
                    id = 1, name = "Batman", deck = "Dark Knight",
                    image = ComicVineImage(screenUrl = "screen", superUrl = "super")
                )
            )
        }

        assertEquals(NetworkOperation.Success(Unit), repository.refreshCharacters())
        // first(): take the Flow's current value (what's cached now) and stop collecting
        assertEquals(
            listOf(
                CharacterSummary(2, "Robin"),
                CharacterSummary(1, "Batman", "Dark Knight", "screen")
            ),
            repository.observeCharacters().first()
        )
    }

    @Test
    fun `refreshCharacters falls back to medium image when others are missing`() = runTest {
        service.charactersResponse = {
            charactersResponse(ComicVineCharacter(id = 1, image = ComicVineImage(mediumUrl = "medium")))
        }

        repository.refreshCharacters()

        assertEquals("medium", repository.observeCharacters().first().single().imageurl)
    }

    @Test
    fun `failed refresh keeps the previously cached characters`() = runTest {
        service.charactersResponse = { charactersResponse(ComicVineCharacter(id = 1, name = "Batman")) }
        repository.refreshCharacters()

        service.charactersResponse = { Response.error(500, "".toResponseBody(null)) }

        assertEquals(NetworkOperation.Failure<Unit>(DataError.Server(500)), repository.refreshCharacters())
        assertEquals(listOf(CharacterSummary(1, "Batman")), repository.observeCharacters().first())
    }

    @Test
    fun `refreshCharacterDetails saves powers and falls back to the requested id`() = runTest {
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

        assertEquals(NetworkOperation.Success(Unit), repository.refreshCharacterDetails(42))

        assertEquals(42, requestedId)
        // Reading back also runs the powers list through StringListConverter and back
        assertEquals(
            CharacterDetails(
                id = 42, name = "Lightning Lad", realName = "Garth Ranzz",
                issueAppearances = 1234, powers = listOf("Flight")
            ),
            repository.observeCharacterDetails(42).first()
        )
    }

    // ---- Errors: mapped to DataError, nothing saved ----

    @Test
    fun `http error becomes server error with status code`() = runTest {
        service.charactersResponse = { Response.error(500, "".toResponseBody(null)) }

        assertEquals(NetworkOperation.Failure<Unit>(DataError.Server(500)), repository.refreshCharacters())
    }

    @Test
    fun `401 becomes unauthorized error`() = runTest {
        // What Comic Vine returns for an invalid API key
        service.charactersResponse = { Response.error(401, "".toResponseBody(null)) }

        assertEquals(NetworkOperation.Failure<Unit>(DataError.Unauthorized), repository.refreshCharacters())
    }

    @Test
    fun `api error in body becomes api error with status and message`() = runTest {
        service.charactersResponse = {
            Response.success(ComicVineResponse(statusCode = 100, error = "Invalid API Key"))
        }

        assertEquals(
            NetworkOperation.Failure<Unit>(DataError.Api(100, "Invalid API Key")),
            repository.refreshCharacters()
        )
    }

    @Test
    fun `not found status becomes not found error`() = runTest {
        service.characterResponse = {
            Response.success(ComicVineResponse(statusCode = 101, error = "Object Not Found"))
        }

        assertEquals(NetworkOperation.Failure<Unit>(DataError.NotFound), repository.refreshCharacterDetails(42))
        assertEquals(null, repository.observeCharacterDetails(42).first())
    }

    @Test
    fun `io exception becomes network error`() = runTest {
        service.charactersResponse = { throw IOException("timeout") }

        assertEquals(NetworkOperation.Failure<Unit>(DataError.Network), repository.refreshCharacters())
    }

    @Test
    fun `body that doesn't match the models becomes failure instead of crashing`() = runTest {
        // What the converter throws when Comic Vine sends "results": [] for a missing character
        service.characterResponse = { throw SerializationException("Expected JsonObject, but was JsonArray") }

        assertEquals(
            NetworkOperation.Failure<Unit>(DataError.InvalidResponse),
            repository.refreshCharacterDetails(42)
        )
    }
}
