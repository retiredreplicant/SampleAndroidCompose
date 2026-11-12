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

    private fun character(id: Int, position: Int) =
        CharacterEntity(id = id, name = "Character $id", bio = null, imageUrl = null, position = position)

    @Test
    fun `observeCharacters returns characters ordered by position`() = runTest {
        dao.upsertCharacters(
            listOf(character(id = 1, position = 2), character(id = 2, position = 0), character(id = 3, position = 1))
        )

        assertEquals(listOf(2, 3, 1), dao.observeCharacters().first().map { it.id })
    }

    @Test
    fun `replaceCharacters removes characters missing from the new list`() = runTest {
        dao.replaceCharacters(listOf(character(id = 1, position = 0), character(id = 2, position = 1)))

        dao.replaceCharacters(listOf(character(id = 2, position = 0)))

        assertEquals(listOf(2), dao.observeCharacters().first().map { it.id })
    }

    @Test
    fun `observeCharacters emits again when the table changes`() = runTest {
        // Start observing while the table is empty, and wait for an emission that has data.
        // async starts this collection in parallel with the write below
        val firstNonEmpty = async { dao.observeCharacters().first { it.isNotEmpty() } }

        dao.replaceCharacters(listOf(character(id = 1, position = 0)))

        // The Flow re-ran its query after the write, with no extra code. This is what updates the UI
        assertEquals(listOf(1), firstNonEmpty.await().map { it.id })
    }

    @Test
    fun `observeCharacterDetails emits null for a character that isn't cached`() = runTest {
        assertNull(dao.observeCharacterDetails(42).first())
    }

    @Test
    fun `powers survive the round trip through the converter`() = runTest {
        // A comma inside a value would break naive comma-separated storage; JSON handles it
        val powers = listOf("Flight", "Strength, super", "Invisibility")
        dao.upsertCharacterDetails(
            CharacterDetailsEntity(
                id = 42, name = "Test", realName = null, deck = null,
                imageUrl = null, issueAppearances = null, powers = powers
            )
        )

        assertEquals(powers, dao.observeCharacterDetails(42).first()?.powers)
    }
}
