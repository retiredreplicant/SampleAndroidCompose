package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests the business rule in ObserveCharactersUseCase: characters without an image are hidden.
 *
 * This is a plain JVM test. :domain has no Android dependency, so there's no Robolectric,
 * emulator or Hilt here: the use case is created with its constructor and given a fake
 * repository. These run in milliseconds.
 */
class ObserveCharactersUseCaseTest {

    /**
     * A minimal fake AppRepository: the "cache" is a MutableStateFlow the test can set.
     * Only observeCharacters matters for this use case; the other functions are never called.
     */
    private class FakeRepository : AppRepository {
        val characters = MutableStateFlow<List<CharacterSummary>>(emptyList())

        override fun observeCharacters(): Flow<List<CharacterSummary>> = characters
        override suspend fun refreshCharacters() = NetworkOperation.Success(Unit)
        override fun observeCharacterDetails(id: Int): Flow<CharacterDetails?> = flowOf(null)
        override suspend fun refreshCharacterDetails(id: Int) = NetworkOperation.Success(Unit)
    }

    private val repository = FakeRepository()
    private val observeCharacters = ObserveCharactersUseCase(repository)

    // runTest runs the test body as a coroutine, so it can call suspend functions like first()
    @Test
    fun `characters without an image are hidden and the rest keep their order`() = runTest {
        // Arrange
        repository.characters.value = listOf(
            CharacterSummary(id = 1, name = "Batman", imageUrl = "https://example.com/1.jpg"),
            CharacterSummary(id = 2, name = "Nobody", imageUrl = null),
            CharacterSummary(id = 3, name = "Robin", imageUrl = "https://example.com/3.jpg")
        )

        // Act: first() collects the Flow's current value and stops
        val result = observeCharacters().first()

        // Assert
        assertEquals(listOf(1, 3), result.map { it.id })
    }

    @Test
    fun `empty and whitespace-only image URLs count as missing`() = runTest {
        // Arrange
        repository.characters.value = listOf(
            CharacterSummary(id = 1, imageUrl = ""),
            CharacterSummary(id = 2, imageUrl = "   "),
            CharacterSummary(id = 3, imageUrl = "https://example.com/3.jpg")
        )

        // Act
        val result = observeCharacters().first()

        // Assert
        assertEquals(listOf(3), result.map { it.id })
    }

    @Test
    fun `the filter is applied again when the cache changes`() = runTest {
        // Arrange: start with one character that has an image
        repository.characters.value = listOf(
            CharacterSummary(id = 1, imageUrl = "https://example.com/1.jpg")
        )
        val flow = observeCharacters()
        assertEquals(listOf(1), flow.first().map { it.id })

        // Act: the cache changes, as it would after a refresh
        repository.characters.value = listOf(
            CharacterSummary(id = 2, imageUrl = null),
            CharacterSummary(id = 4, imageUrl = "https://example.com/4.jpg")
        )

        // Assert: the new list is filtered too
        assertEquals(listOf(4), flow.first().map { it.id })
    }
}
