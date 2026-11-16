package com.app.sampleandroidcompose.data.repository

import com.app.sampleandroidcompose.data.local.AppDatabase
import com.app.sampleandroidcompose.data.remote.ComicVineCharacter
import com.app.sampleandroidcompose.data.remote.ComicVineImage
import com.app.sampleandroidcompose.data.remote.ComicVinePower
import com.app.sampleandroidcompose.data.remote.ComicVineResponse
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import retrofit2.Response
import java.io.IOException

/**
 * Tests the repository with a fake network (FakeAppService) and a real in-memory database.
 * Each test: Arrange what the "server" returns, Act by calling refresh…, then Assert on the
 * returned NetworkOperation and on what the observe… Flows now read from the database.
 */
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

    // Test-data helper: wraps characters in a successful Comic Vine response (status 1 = OK)
    private fun charactersResponse(vararg characters: ComicVineCharacter) =
        Response.success(ComicVineResponse(statusCode = 1, results = characters.toList()))

    // ---- Successful refreshes: saved to the database, read back through the observe… Flows ----

    @Test
    fun `refreshCharacters saves characters in API order and skips ones without an id`() = runTest {
        // Arrange: the server returns Robin, a character with no id, then Batman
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

        // Act: download and save
        val result = repository.refreshCharacters()

        // Assert: refresh reports success...
        assertEquals(NetworkOperation.Success(Unit), result)
        // ...and the cache holds Robin then Batman in the server's order (not sorted by id).
        // "Ghost" was dropped: without an id it can't be a primary key. Batman uses the
        // screen image, which is preferred over super.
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
        // Arrange: the server sends a character with only a medium-size image
        service.charactersResponse = {
            charactersResponse(ComicVineCharacter(id = 1, image = ComicVineImage(mediumUrl = "medium")))
        }

        // Act
        repository.refreshCharacters()

        // Assert: the mapper used the medium image instead of leaving the image empty
        assertEquals("medium", repository.observeCharacters().first().single().imageUrl)
    }

    @Test
    fun `refreshCharacters treats Comic Vine's blank placeholder image as no image`() = runTest {
        // Arrange: Comic Vine sends its stock "blank" picture for characters without art
        val blank = "https://comicvine.gamespot.com/a/uploads/screen_medium/11122/111222211/6373148-blank.png"
        service.charactersResponse = {
            charactersResponse(ComicVineCharacter(id = 1, image = ComicVineImage(screenUrl = blank)))
        }

        // Act
        repository.refreshCharacters()

        // Assert: the mapper stored null, so the domain sees "no image" rather than the placeholder.
        // The repository is read directly here; hiding the row is the use case's job, tested in :domain
        assertNull(repository.observeCharacters().first().single().imageUrl)
    }

    @Test
    fun `failed refresh keeps the previously cached characters`() = runTest {
        // Arrange: one successful refresh caches Batman, then the server starts failing
        service.charactersResponse = { charactersResponse(ComicVineCharacter(id = 1, name = "Batman")) }
        repository.refreshCharacters()
        service.charactersResponse = { Response.error(500, "".toResponseBody(null)) }

        // Act: refresh again, which fails
        val result = repository.refreshCharacters()

        // Assert: the failure is reported, but the cache was not wiped. This is what lets the
        // app show the old list offline (saveOnSuccess only writes on Success)
        assertEquals(NetworkOperation.Failure<Unit>(DataError.Server(500)), result)
        assertEquals(listOf(CharacterSummary(1, "Batman")), repository.observeCharacters().first())
    }

    @Test
    fun `refreshCharacterDetails saves powers and falls back to the requested id`() = runTest {
        // Arrange: record which id was requested; the server returns details with id = null
        // and one power that has no name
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

        // Act: refresh character 42
        val result = repository.refreshCharacterDetails(42)

        // Assert: success, and the request went to id 42
        assertEquals(NetworkOperation.Success(Unit), result)
        assertEquals(42, requestedId)
        // The saved row uses 42 as its id (the body had none), and the unnamed power was dropped.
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
    // Each test: Arrange a failing server response, Act by refreshing, Assert the DataError type

    @Test
    fun `http error becomes server error with status code`() = runTest {
        // Arrange: HTTP 500
        service.charactersResponse = { Response.error(500, "".toResponseBody(null)) }

        // Act + Assert: the status code is kept so the UI can show it
        assertEquals(NetworkOperation.Failure<Unit>(DataError.Server(500)), repository.refreshCharacters())
    }

    @Test
    fun `401 becomes unauthorized error`() = runTest {
        // Arrange: HTTP 401, what Comic Vine returns for an invalid API key
        service.charactersResponse = { Response.error(401, "".toResponseBody(null)) }

        // Act + Assert: its own error type (not Server(401)), so the cause stays identifiable for
        // logging and the UI can choose a suitable message
        assertEquals(NetworkOperation.Failure<Unit>(DataError.Unauthorized), repository.refreshCharacters())
    }

    @Test
    fun `api error in body becomes api error with status and message`() = runTest {
        // Arrange: HTTP 200, but the JSON body reports an error (Comic Vine status 100)
        service.charactersResponse = {
            Response.success(ComicVineResponse(statusCode = 100, error = "Invalid API Key"))
        }

        // Act + Assert: a 200 isn't automatically success; the body's status code is checked too
        assertEquals(
            NetworkOperation.Failure<Unit>(DataError.Api(100, "Invalid API Key")),
            repository.refreshCharacters()
        )
    }

    @Test
    fun `not found status becomes not found error`() = runTest {
        // Arrange: Comic Vine status 101 = "Object Not Found"
        service.characterResponse = {
            Response.success(ComicVineResponse(statusCode = 101, error = "Object Not Found"))
        }

        // Act + Assert: NotFound is returned, and nothing was saved for that id
        assertEquals(NetworkOperation.Failure<Unit>(DataError.NotFound), repository.refreshCharacterDetails(42))
        assertEquals(null, repository.observeCharacterDetails(42).first())
    }

    @Test
    fun `io exception becomes network error`() = runTest {
        // Arrange: the call throws IOException, which is what no connection or a timeout looks like
        service.charactersResponse = { throw IOException("timeout") }

        // Act + Assert: the exception is caught and becomes a value, so the app doesn't crash
        assertEquals(NetworkOperation.Failure<Unit>(DataError.Network), repository.refreshCharacters())
    }

    @Test
    fun `body that doesn't match the models becomes failure instead of crashing`() = runTest {
        // Arrange: what the converter throws when Comic Vine sends "results": [] for a missing character
        service.characterResponse = { throw SerializationException("Expected JsonObject, but was JsonArray") }

        // Act + Assert: the malformed body becomes InvalidResponse instead of an uncaught exception
        assertEquals(
            NetworkOperation.Failure<Unit>(DataError.InvalidResponse),
            repository.refreshCharacterDetails(42)
        )
    }
}
