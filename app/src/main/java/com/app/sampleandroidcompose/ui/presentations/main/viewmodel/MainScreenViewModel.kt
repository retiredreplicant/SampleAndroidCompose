package com.app.sampleandroidcompose.ui.presentations.main.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.GetCharactersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

    private var loadJob: Job? = null

    init {
        // Load once per ViewModel, so returning from the details screen doesn't refetch
        getCharacters()
    }


    fun getCharacters() {
        // Replace any request still in flight, so only the latest result updates the state
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = getCharactersUseCase()
            _uiState.update {
                when (result) {
                    is NetworkOperation.Success ->
                        it.copy(isLoading = false, items = result.data, error = null)
                    is NetworkOperation.Failure ->
                        it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }



}
