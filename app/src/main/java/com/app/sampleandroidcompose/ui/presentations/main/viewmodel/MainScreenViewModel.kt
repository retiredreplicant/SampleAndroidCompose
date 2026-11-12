package com.app.sampleandroidcompose.ui.presentations.main.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.sampleandroidcompose.data.model.CharacterSummary
import com.app.sampleandroidcompose.data.network.DataError
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.usecase.GetCharactersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class MainUiState(
    val isLoading: Boolean = false,
    val items: List<CharacterSummary> = emptyList(),
    val error: DataError? = null
)

@HiltViewModel
class MainScreenViewModel @Inject constructor(
    private val getCharactersUseCase: GetCharactersUseCase
) : ViewModel() {


    private val _uiState = MutableStateFlow(MainUiState())
    val uiState = _uiState.asStateFlow()

    init {
        // Load once per ViewModel, so returning from the details screen doesn't refetch
        getCharacters()
    }


    fun getCharacters() {
        getCharactersUseCase()
            .onStart { _uiState.update { it.copy(isLoading = true, error = null) } }
            .onEach { result ->
                when (result) {
                    is NetworkOperation.Failure -> _uiState.update {
                        it.copy(isLoading = false, error = result.error)
                    }
                    is NetworkOperation.Loading -> _uiState.update {
                        it.copy(isLoading = true)
                    }
                    is NetworkOperation.Success -> _uiState.update {
                        it.copy(isLoading = false, items = result.data, error = null)
                    }
                }
            }.launchIn(viewModelScope)
    }



}
