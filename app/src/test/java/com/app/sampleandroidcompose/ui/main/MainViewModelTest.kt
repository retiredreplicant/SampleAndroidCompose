package com.app.sampleandroidcompose.ui.main

import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.ObserveCharactersUseCase
import com.app.sampleandroidcompose.domain.usecase.RefreshCharactersUseCase
import com.app.sampleandroidcompose.testutil.FakeAppRepository
import com.app.sampleandroidcompose.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Tests the ViewModel against FakeAppRepository. The fake's `characters` is the "cache", and
 * `refreshCharactersResult` is what the next refresh returns (saved to the cache on Success).
 *
 * Note: creating the ViewModel IS the action in most tests, because init { refresh() }
 * starts loading as soon as it's created.
 */
class MainViewModelTest {

    // Replaces Dispatchers.Main (which doesn't exist in plain JVM tests) for viewModelScope
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAppRepository()
    // Needs an imageUrl: ObserveCharactersUseCase hides characters without one
    private val items = listOf(CharacterSummary(id = 1, name = "Batman", imageUrl = "https://example.com/batman.jpg"))

    private fun createViewModel() = MainViewModel(
        ObserveCharactersUseCase(repository),
        RefreshCharactersUseCase(repository)
    )

    /**
     * uiState uses stateIn(WhileSubscribed), so it only runs while something collects it
     * (in the app, that's the screen). This starts a collector for the rest of the test:
     * - backgroundScope: cancelled automatically when the test ends
     * - UnconfinedTestDispatcher(testScheduler): the collector starts immediately instead of
     *   waiting in the queue, so uiState.value is up to date on the next line
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.collectUiState(viewModel: MainViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `loads characters on creation`() = runTest {
        // Arrange: the next refresh will succeed with one character
        repository.refreshCharactersResult = NetworkOperation.Success(items)

        // Act: create the ViewModel (init triggers refresh) and start observing, like the screen does
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Assert: not loading, no error, and the characters are shown
        assertEquals(MainUiState(items = items), viewModel.uiState.value)
    }

    @Test
    fun `shows loading while the first refresh is in flight`() = runTest {
        // Arrange: make the refresh hang. A CompletableDeferred that is never completed
        // suspends forever, like a request that hasn't answered yet
        repository.pendingCharacters = CompletableDeferred()

        // Act
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Assert: nothing cached and still waiting, so the screen shows the loading indicator
        assertEquals(MainUiState(isLoading = true), viewModel.uiState.value)
    }

    @Test
    fun `exposes error when refresh fails and nothing is cached`() = runTest {
        // Arrange: empty cache, and the refresh will fail (e.g. offline on first launch)
        repository.refreshCharactersResult = NetworkOperation.Failure(DataError.Network)

        // Act
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Assert: no items and an error, so the screen shows the error with a Retry button
        assertEquals(MainUiState(error = DataError.Network), viewModel.uiState.value)
    }

    @Test
    fun `keeps showing cached characters when refresh fails`() = runTest {
        // Arrange: characters saved by an earlier session; now the device is offline
        repository.characters.value = items
        repository.refreshCharactersResult = NetworkOperation.Failure(DataError.Network)

        // Act
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Assert: the error is reported, but the items are still there, so the screen shows the list
        assertEquals(MainUiState(items = items, error = DataError.Network), viewModel.uiState.value)
    }

    @Test
    fun `retry after failure loads characters`() = runTest {
        // Arrange: the first refresh fails, leaving the screen in the error state
        repository.refreshCharactersResult = NetworkOperation.Failure(DataError.Network)
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Act: the network comes back and the user taps Retry
        repository.refreshCharactersResult = NetworkOperation.Success(items)
        viewModel.refresh()

        // Assert: the error is cleared and the characters are shown...
        assertEquals(MainUiState(items = items), viewModel.uiState.value)
        // ...and the repository was asked twice (once from init, once from Retry)
        assertEquals(2, repository.refreshCharactersCalls)
    }

    @Test
    fun `retry cancels the request still in flight`() = runTest {
        // Arrange: the first request hangs, like a slow network
        val slowRequest = CompletableDeferred<NetworkOperation<List<CharacterSummary>>>()
        repository.pendingCharacters = slowRequest
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Act: the user taps Retry, and this time the request succeeds right away
        repository.pendingCharacters = null
        repository.refreshCharactersResult = NetworkOperation.Success(items)
        viewModel.refresh()

        // ...then the slow first request finally fails. It was cancelled, so it must not overwrite the result
        slowRequest.complete(NetworkOperation.Failure(DataError.Network))

        // Assert: the screen still shows Retry's success, not the stale failure
        assertEquals(MainUiState(items = items), viewModel.uiState.value)
    }
}
