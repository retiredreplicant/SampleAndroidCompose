package com.app.sampleandroidcompose.ui.presentations.details.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.network.DataError
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.usecase.GetCharacterDetailsUseCase
import com.app.sampleandroidcompose.ui.navigation.DetailsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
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

    init {
        load()
    }

    fun load() {
        getCharacterDetailsUseCase(characterId)
            .onStart { _uiState.update { it.copy(error = null) } }
            .onEach { result ->
                when (result) {
                    is NetworkOperation.Failure -> _uiState.update {
                        it.copy(error = result.error)
                    }
                    is NetworkOperation.Loading -> Unit
                    is NetworkOperation.Success -> _uiState.update {
                        it.copy(details = result.data, error = null)
                    }
                }
            }.launchIn(viewModelScope)
    }

}
