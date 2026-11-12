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

/**
 * Same pattern as MainScreenViewModelTest: the fake's `details` map is the "cache", and
 * `refreshDetailsResult` is what the next refresh returns. Creating the ViewModel is the
 * action, because init { refresh() } loads right away.
 */
// Robolectric because SavedStateHandle.toRoute() can touch Android classes (Bundle)
@RunWith(RobolectricTestRunner::class)
class DetailsViewModelTest {

    // Replaces Dispatchers.Main (which doesn't exist in plain JVM tests) for viewModelScope
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAppRepository()
    private val details = CharacterDetails(id = 42, name = "Lightning Lad")

    // SavedStateHandle with "characterId" stands in for navigating to DetailsRoute(characterId = id)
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
        // Arrange: the next refresh will succeed
        repository.refreshDetailsResult = NetworkOperation.Success(details)

        // Act: open the screen for character 42
        val viewModel = createViewModel(id = 42)
        collectUiState(viewModel)

        // Assert: the ViewModel read 42 from the route and refreshed exactly that id...
        assertEquals(listOf(42), repository.refreshedDetailIds)
        // ...and the details are shown
        assertEquals(DetailsUiState(details = details), viewModel.uiState.value)
    }

    @Test
    fun `exposes error when refresh fails and nothing is cached`() = runTest {
        // Arrange: nothing cached for 42, and the refresh will fail
        repository.refreshDetailsResult = NetworkOperation.Failure(DataError.Server(500))

        // Act
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Assert: no details and an error, so the screen shows the error with a Retry button
        assertEquals(DetailsUiState(error = DataError.Server(500)), viewModel.uiState.value)
    }

    @Test
    fun `keeps showing cached details when refresh fails`() = runTest {
        // Arrange: opened earlier while online (so it's cached); now the device is offline
        repository.details.value = mapOf(42 to details)
        repository.refreshDetailsResult = NetworkOperation.Failure(DataError.Network)

        // Act
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Assert: details are present, so the screen shows them rather than the error
        assertEquals(DetailsUiState(details = details, error = DataError.Network), viewModel.uiState.value)
    }

    @Test
    fun `retry after failure clears error and loads details`() = runTest {
        // Arrange: the first refresh fails, leaving the screen in the error state
        repository.refreshDetailsResult = NetworkOperation.Failure(DataError.Server(500))
        val viewModel = createViewModel()
        collectUiState(viewModel)

        // Act: the server recovers and the user taps Retry
        repository.refreshDetailsResult = NetworkOperation.Success(details)
        viewModel.refresh()

        // Assert: the error is cleared and the details are shown
        assertEquals(DetailsUiState(details = details), viewModel.uiState.value)
    }
}
