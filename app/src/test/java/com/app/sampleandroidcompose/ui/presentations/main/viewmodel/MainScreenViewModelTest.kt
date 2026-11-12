package com.app.sampleandroidcompose.ui.presentations.main.viewmodel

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

class MainScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAppRepository()
    private val items = listOf(CharacterSummary(id = 1, name = "Batman"))

    private fun createViewModel() = MainScreenViewModel(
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
    private fun TestScope.collectUiState(viewModel: MainScreenViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `loads characters on creation`() = runTest {
        repository.refreshCharactersResult = NetworkOperation.Success(items)
        val viewModel = createViewModel()
        collectUiState(viewModel)

        assertEquals(MainUiState(items = items), viewModel.uiState.value)
    }

    @Test
    fun `shows loading while the first refresh is in flight`() = runTest {
        repository.pendingCharacters = CompletableDeferred()   // never completed
        val viewModel = createViewModel()
        collectUiState(viewModel)

        assertEquals(MainUiState(isLoading = true), viewModel.uiState.value)
    }

    @Test
    fun `exposes error when refresh fails and nothing is cached`() = runTest {
        repository.refreshCharactersResult = NetworkOperation.Failure(DataError.Network)
        val viewModel = createViewModel()
        collectUiState(viewModel)

        assertEquals(MainUiState(error = DataError.Network), viewModel.uiState.value)
    }

    @Test
    fun `keeps showing cached characters when refresh fails`() = runTest {
        // Saved by an earlier session; now the device is offline
        repository.characters.value = items
        repository.refreshCharactersResult = NetworkOperation.Failure(DataError.Network)
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // The error is reported, but the items are still there, so the screen shows the list
        assertEquals(MainUiState(items = items, error = DataError.Network), viewModel.uiState.value)
    }

    @Test
    fun `retry after failure loads characters`() = runTest {
        repository.refreshCharactersResult = NetworkOperation.Failure(DataError.Network)
        val viewModel = createViewModel()
        collectUiState(viewModel)

        repository.refreshCharactersResult = NetworkOperation.Success(items)
        viewModel.refresh()

        assertEquals(MainUiState(items = items), viewModel.uiState.value)
        assertEquals(2, repository.refreshCharactersCalls)
    }

    @Test
    fun `retry cancels the request still in flight`() = runTest {
        // The first request hangs, like a slow network
        val slowRequest = CompletableDeferred<NetworkOperation<List<CharacterSummary>>>()
        repository.pendingCharacters = slowRequest
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // The user taps Retry, and this time the request succeeds right away
        repository.pendingCharacters = null
        repository.refreshCharactersResult = NetworkOperation.Success(items)
        viewModel.refresh()

        // The slow first request finally fails. It was cancelled, so it must not overwrite the result
        slowRequest.complete(NetworkOperation.Failure(DataError.Network))

        assertEquals(MainUiState(items = items), viewModel.uiState.value)
    }
}
