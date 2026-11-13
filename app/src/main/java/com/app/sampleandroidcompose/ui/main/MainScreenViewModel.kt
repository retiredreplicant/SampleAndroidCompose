package com.app.sampleandroidcompose.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.usecase.ObserveCharactersUseCase
import com.app.sampleandroidcompose.domain.usecase.RefreshCharactersUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Everything the screen needs to draw itself, in one immutable object. The UI never changes it;
 * the ViewModel publishes a new copy instead. One state object (rather than several separate
 * flows) means the screen can never show a mix of old and new values.
 */
data class MainUiState(
    val isLoading: Boolean = false,
    val items: List<CharacterSummary> = emptyList(),
    val error: DataError? = null
)

/** Whether a refresh is running, and why the last one failed (null = it didn't fail). */
private data class RefreshState(
    val isRefreshing: Boolean = false,
    val error: DataError? = null
)

/**
 * A ViewModel holds screen state and logic, and survives configuration changes like rotation
 * (the Activity is recreated, the ViewModel isn't). It's cleared when its screen is removed
 * from the back stack.
 *
 * `@HiltViewModel` + `@Inject constructor`: Hilt creates it with its dependencies (the use cases).
 * The screen gets it through hiltViewModel() and never calls the constructor itself.
 */
@HiltViewModel
class MainScreenViewModel @Inject constructor(
    observeCharacters: ObserveCharactersUseCase,
    private val refreshCharacters: RefreshCharactersUseCase
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshState())

    /**
     * The UI state is DERIVED from two sources instead of being updated by hand:
     * - the cached characters (a Flow from Room that emits whenever the cache changes)
     * - the refresh state (changed by refresh() below)
     *
     * combine: whenever EITHER source emits, the lambda runs with the latest value from each
     * and produces a new MainUiState.
     *
     * stateIn turns that Flow into a StateFlow the screen can collect, with an initial value
     * for before the first emission. WhileSubscribed(5_000) keeps the database query running
     * while the screen is visible, survives rotation (resubscribed within 5 s), and stops it
     * 5 s after the app goes to the background.
     */
    val uiState: StateFlow<MainUiState> =
        combine(observeCharacters(), refreshState) { items, refresh ->
            MainUiState(isLoading = refresh.isRefreshing, items = items, error = refresh.error)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainUiState(isLoading = true)
        )

    // The coroutine of the refresh currently running, kept so a new refresh can cancel it
    private var refreshJob: Job? = null

    init {
        // Show the cache immediately (through uiState) and update it from the network once per ViewModel
        refresh()
    }

    /** Downloads fresh data; the screen updates automatically when it's saved. Also used by Retry. */
    fun refresh() {
        // Replace any refresh still in flight, so only the latest result updates the state
        refreshJob?.cancel()
        // viewModelScope: coroutines started here are cancelled automatically when the ViewModel
        // is cleared, so a download can't outlive its screen. It runs on the main thread;
        // the suspend calls inside (Retrofit, Room) switch to background threads themselves
        refreshJob = viewModelScope.launch {
            refreshState.value = RefreshState(isRefreshing = true)
            val result = refreshCharacters()
            refreshState.value = RefreshState(error = (result as? NetworkOperation.Failure)?.error)
        }
    }
}
