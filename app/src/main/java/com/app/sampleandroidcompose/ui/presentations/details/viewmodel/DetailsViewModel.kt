package com.app.sampleandroidcompose.ui.presentations.details.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.GetCharacterDetailsUseCase
import com.app.sampleandroidcompose.ui.navigation.DetailsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** No details and no error means the screen is loading. */
data class DetailsUiState(
    val details: CharacterDetails? = null,
    val error: DataError? = null
)

@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getCharacterDetailsUseCase: GetCharacterDetailsUseCase
) : ViewModel() {

    // Navigation stores the route's arguments in the SavedStateHandle
    private val characterId = savedStateHandle.toRoute<DetailsRoute>().characterId

    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun load() {
        // Replace any request still in flight, so only the latest result updates the state
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(error = null) }
            val result = getCharacterDetailsUseCase(characterId)
            _uiState.update {
                when (result) {
                    is NetworkOperation.Success -> it.copy(details = result.data, error = null)
                    is NetworkOperation.Failure -> it.copy(error = result.error)
                }
            }
        }
    }

}
