package com.app.sampleandroidcompose.ui.presentations.details.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.ObserveCharacterDetailsUseCase
import com.app.sampleandroidcompose.domain.usecase.RefreshCharacterDetailsUseCase
import com.app.sampleandroidcompose.testutil.FakeAppRepository
import com.app.sampleandroidcompose.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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
        ObserveCharacterDetailsUseCase(repository),
        RefreshCharacterDetailsUseCase(repository)
    )

    /** Collects uiState for the rest of the test; see MainScreenViewModelTest for why. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.collectUiState(viewModel: DetailsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `loads details for the id from the route`() = runTest {
        repository.refreshDetailsResult = NetworkOperation.Success(details)
        val viewModel = createViewModel(id = 42)
        collectUiState(viewModel)

        assertEquals(listOf(42), repository.refreshedDetailIds)
        assertEquals(DetailsUiState(details = details), viewModel.uiState.value)
    }

    @Test
    fun `exposes error when refresh fails and nothing is cached`() = runTest {
        repository.refreshDetailsResult = NetworkOperation.Failure(DataError.Server(500))
        val viewModel = createViewModel()
        collectUiState(viewModel)

        assertEquals(DetailsUiState(error = DataError.Server(500)), viewModel.uiState.value)
    }

    @Test
    fun `keeps showing cached details when refresh fails`() = runTest {
        // Opened earlier while online; now the device is offline
        repository.details.value = mapOf(42 to details)
        repository.refreshDetailsResult = NetworkOperation.Failure(DataError.Network)
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Details are present, so the screen shows them rather than the error
        assertEquals(DetailsUiState(details = details, error = DataError.Network), viewModel.uiState.value)
    }

    @Test
    fun `retry after failure clears error and loads details`() = runTest {
        repository.refreshDetailsResult = NetworkOperation.Failure(DataError.Server(500))
        val viewModel = createViewModel()
        collectUiState(viewModel)

        repository.refreshDetailsResult = NetworkOperation.Success(details)
        viewModel.refresh()

        assertEquals(DetailsUiState(details = details), viewModel.uiState.value)
    }
}
