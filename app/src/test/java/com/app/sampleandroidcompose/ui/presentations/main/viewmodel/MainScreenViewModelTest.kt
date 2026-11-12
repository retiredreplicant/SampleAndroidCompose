package com.app.sampleandroidcompose.ui.presentations.main.viewmodel

import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.GetCharactersUseCase
import com.app.sampleandroidcompose.testutil.FakeAppRepository
import com.app.sampleandroidcompose.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAppRepository()
    private val items = listOf(CharacterSummary(id = 1, name = "Batman"))

    private fun createViewModel() = MainScreenViewModel(GetCharactersUseCase(repository))

    @Test
    fun `loads characters on creation`() {
        repository.charactersResult = NetworkOperation.Success(items)

        assertEquals(MainUiState(items = items), createViewModel().uiState.value)
    }

    @Test
    fun `exposes error when loading fails`() {
        repository.charactersResult = NetworkOperation.Failure(DataError.Network)

        assertEquals(MainUiState(error = DataError.Network), createViewModel().uiState.value)
    }

    @Test
    fun `retry after failure loads characters`() {
        repository.charactersResult = NetworkOperation.Failure(DataError.Network)
        val viewModel = createViewModel()

        repository.charactersResult = NetworkOperation.Success(items)
        viewModel.getCharacters()

        assertEquals(MainUiState(items = items), viewModel.uiState.value)
        assertEquals(2, repository.charactersCalls)
    }

    @Test
    fun `retry cancels the request still in flight`() {
        // The first request hangs, like a slow network
        val slowRequest = CompletableDeferred<NetworkOperation<List<CharacterSummary>>>()
        repository.pendingCharacters = slowRequest
        val viewModel = createViewModel()

        // The user taps Retry, and this time the request succeeds right away
        repository.pendingCharacters = null
        repository.charactersResult = NetworkOperation.Success(items)
        viewModel.getCharacters()

        // The slow first request finally fails. It was cancelled, so it must not overwrite the result
        slowRequest.complete(NetworkOperation.Failure(DataError.Network))

        assertEquals(MainUiState(items = items), viewModel.uiState.value)
    }
}
