package com.app.sampleandroidcompose.ui.presentations.details.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.GetCharacterDetailsUseCase
import com.app.sampleandroidcompose.testutil.FakeAppRepository
import com.app.sampleandroidcompose.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric because SavedStateHandle.toRoute() can touch Android classes (Bundle)
@RunWith(RobolectricTestRunner::class)
class DetailsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAppRepository()
    private val details = CharacterDetails(id = 42, name = "Lightning Lad")

    private fun createViewModel(id: Int = 42) = DetailsViewModel(
        SavedStateHandle(mapOf("characterId" to id)),
        GetCharacterDetailsUseCase(repository)
    )

    @Test
    fun `loads details for the id from the route`() {
        repository.detailsResult = NetworkOperation.Success(details)

        val viewModel = createViewModel(id = 42)

        assertEquals(listOf(42), repository.requestedDetailIds)
        assertEquals(DetailsUiState(details = details), viewModel.uiState.value)
    }

    @Test
    fun `exposes error when loading fails`() {
        repository.detailsResult = NetworkOperation.Failure(DataError.Server(500))

        assertEquals(DetailsUiState(error = DataError.Server(500)), createViewModel().uiState.value)
    }

    @Test
    fun `retry after failure clears error and loads details`() {
        repository.detailsResult = NetworkOperation.Failure(DataError.Server(500))
        val viewModel = createViewModel()

        repository.detailsResult = NetworkOperation.Success(details)
        viewModel.load()

        assertEquals(DetailsUiState(details = details), viewModel.uiState.value)
    }
}
