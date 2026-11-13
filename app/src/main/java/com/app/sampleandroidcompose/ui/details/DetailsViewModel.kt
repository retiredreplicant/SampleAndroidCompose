package com.app.sampleandroidcompose.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.ObserveCharacterDetailsUseCase
import com.app.sampleandroidcompose.domain.usecase.RefreshCharacterDetailsUseCase
import com.app.sampleandroidcompose.ui.navigation.DetailsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** No details and no error means the screen is loading. */
data class DetailsUiState(
    val details: CharacterDetails? = null,
    val error: DataError? = null
)

/**
 * See MainScreenViewModel for what a ViewModel and @HiltViewModel are.
 *
 * SavedStateHandle is a key-value map Hilt provides automatically (it isn't bound in any module).
 * It survives process death: if Android kills the app in the background, the restored screen
 * still knows which character it was showing.
 */
@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeCharacterDetails: ObserveCharacterDetailsUseCase,
    private val refreshCharacterDetails: RefreshCharacterDetailsUseCase
) : ViewModel() {

    // Navigation stores the route's arguments in the SavedStateHandle.
    // Declared before uiState: properties are initialized top to bottom, and uiState uses it
    private val characterId = savedStateHandle.toRoute<DetailsRoute>().characterId

    /** Why the last refresh failed, or null if it didn't (or hasn't finished). */
    private val refreshError = MutableStateFlow<DataError?>(null)

    /**
     * Derived from the cached details (null until downloaded once) and the last refresh error,
     * like MainScreenViewModel. When cached details exist, a failed refresh still shows them,
     * because the screen checks details first.
     */
    val uiState: StateFlow<DetailsUiState> =
        combine(observeCharacterDetails(characterId), refreshError) { details, error ->
            DetailsUiState(details = details, error = error)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetailsUiState()
        )

    private var refreshJob: Job? = null

    init {
        refresh()
    }

    /** Downloads fresh details; the screen updates automatically when they're saved. Also used by Retry. */
    fun refresh() {
        // Replace any refresh still in flight, so only the latest result updates the state
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            refreshError.value = null
            val result = refreshCharacterDetails(characterId)
            refreshError.value = (result as? NetworkOperation.Failure)?.error
        }
    }
}
