package com.app.sampleandroidcompose.data.local

import com.app.sampleandroidcompose.testutil.createInMemoryDatabase
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Tests the DAO's SQL against a real (in-memory) Room database: queries, ordering,
 * the replace transaction, the powers converter, and that observe… Flows emit after writes.
 */
@RunWith(RobolectricTestRunner::class)
class CharacterDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: CharacterDao

    @Before
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.characterDao()
    }

    @After
    fun tearDown() = database.close()

    // Test-data helper: builds a CharacterEntity with only the fields these tests care about
    private fun character(id: Int, position: Int) =
        CharacterEntity(id = id, name = "Character $id", bio = null, imageUrl = null, position = position)

    @Test
    fun `observeCharacters returns characters ordered by position`() = runTest {
        // Arrange: insert characters deliberately out of order (ids 1, 2, 3 at positions 2, 0, 1)
        dao.upsertCharacters(
            listOf(character(id = 1, position = 2), character(id = 2, position = 0), character(id = 3, position = 1))
        )

        // Act: read the current list. first() takes the Flow's first emission and stops collecting
        val ids = dao.observeCharacters().first().map { it.id }

        // Assert: results come back sorted by position (ORDER BY position), not by id or insert order
        assertEquals(listOf(2, 3, 1), ids)
    }

    @Test
    fun `replaceCharacters replaces the entire cached list`() = runTest {
        // Arrange: cache an initial list of two characters (as if from an earlier refresh)
        dao.replaceCharacters(listOf(character(id = 1, position = 0), character(id = 2, position = 1)))

        // Act: replace it with a new list that no longer contains character 1
        dao.replaceCharacters(listOf(character(id = 2, position = 0)))

        // Assert: only the new list remains. Character 1 was deleted, not left behind as stale data.
        // (A plain upsert would have kept it; that's why replace = delete all + upsert in one @Transaction)
        val ids = dao.observeCharacters().first().map { it.id }
        assertEquals(listOf(2), ids)
    }

    @Test
    fun `observeCharacters emits again when the table changes`() = runTest {
        // Arrange: start observing while the table is empty. first { … } keeps collecting until
        // an emission matches, so this waits for a non-empty list. async runs it concurrently
        // with the write below and gives back a Deferred we can await later
        val firstNonEmpty = async { dao.observeCharacters().first { it.isNotEmpty() } }

        // Act: write to the table while the observer above is still waiting
        dao.replaceCharacters(listOf(character(id = 1, position = 0)))

        // Assert: Room's InvalidationTracker saw the write and re-ran the query, so the Flow
        // emitted the new data with no extra code. This is what updates the UI after a refresh
        assertEquals(listOf(1), firstNonEmpty.await().map { it.id })
    }

    @Test
    fun `observeCharacterDetails emits null for a character that isn't cached`() = runTest {
        // Arrange: nothing. The database starts empty

        // Act + Assert: asking for an unknown id gives null (not an exception). The repository and
        // ViewModel rely on this null to mean "nothing cached yet": show loading or the error screen
        assertNull(dao.observeCharacterDetails(42).first())
    }

    @Test
    fun `powers survive the round trip through the converter`() = runTest {
        // Arrange: a powers list that includes a comma inside one value. Naive comma-separated
        // storage would split it into two powers; the JSON converter must keep it intact
        val powers = listOf("Flight", "Strength, super", "Invisibility")

        // Act: save it. StringListConverter.fromList turns the List<String> into a JSON TEXT column
        dao.upsertCharacterDetails(
            CharacterDetailsEntity(
                id = 42, name = "Test", realName = null, deck = null,
                imageUrl = null, issueAppearances = null, powers = powers
            )
        )

        // Assert: reading back runs toList, which turns the JSON into a List again, and it equals the original
        assertEquals(powers, dao.observeCharacterDetails(42).first()?.powers)
    }
}
