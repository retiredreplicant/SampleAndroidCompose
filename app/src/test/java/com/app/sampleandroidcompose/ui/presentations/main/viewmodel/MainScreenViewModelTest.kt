package com.app.sampleandroidcompose.ui.presentations.main.viewmodel

import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.GetCharactersUseCase
import com.app.sampleandroidcompose.testutil.FakeAppRepository
import com.app.sampleandroidcompose.testutil.MainDispatcherRule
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
}
