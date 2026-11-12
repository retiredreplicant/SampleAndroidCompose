package com.app.sampleandroidcompose.ui.presentations.main.view

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.ui.presentations.main.viewmodel.MainUiState
import com.app.sampleandroidcompose.ui.theme.SampleAndroidComposeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * UI tests for the stateless MainScreenContent: give it a MainUiState, then check what's on
 * screen and which callbacks fire. No ViewModel, repository, or network is involved; that's
 * the payoff of splitting MainScreen (wires the ViewModel) from MainScreenContent (just draws state).
 *
 * How Compose tests find things: the UI exposes a "semantics tree" (the same one accessibility
 * services like TalkBack read). Finders like onNodeWithText search that tree, then you either
 * assert on the node (assertIsDisplayed) or act on it (performClick).
 */
// Robolectric runs these on the JVM (no emulator needed), simulating the Android framework
@RunWith(RobolectricTestRunner::class)
class MainScreenContentTest {

    // Hosts the composable under test and provides the finders/assertions (onNode…)
    @get:Rule
    val composeRule = createComposeRule()

    // Test helper: renders MainScreenContent with the given state. Callbacks default to no-ops,
    // so each test only passes the ones it checks
    private fun setContent(
        state: MainUiState,
        onRetry: () -> Unit = {},
        onCharacterClick: (Int) -> Unit = {}
    ) = composeRule.setContent {
        SampleAndroidComposeTheme {
            MainScreenContent(uiState = state, onRetry = onRetry, onCharacterClick = onCharacterClick)
        }
    }

    @Test
    fun `shows progress while loading`() {
        // Arrange + Act: render the loading state
        setContent(MainUiState(isLoading = true))

        // Assert: a spinner is on screen. An indeterminate CircularProgressIndicator has no text,
        // so it's found by its semantics instead: "a progress bar with no known progress"
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }

    @Test
    fun `shows error and retry invokes callback`() {
        // Arrange: count how many times Retry is called, and render the network error state
        var retries = 0
        setContent(MainUiState(error = DataError.Network), onRetry = { retries++ })

        // Assert: the DataError was turned into the user-facing string from strings.xml
        composeRule.onNodeWithText("Couldn't connect. Check your internet connection.").assertIsDisplayed()

        // Act: tap Retry
        composeRule.onNodeWithText("Retry").performClick()

        // Assert: the screen passed the tap up to its caller exactly once (the ViewModel then refreshes)
        assertEquals(1, retries)
    }

    @Test
    fun `shows character and reports clicked id`() {
        // Arrange: record which id gets clicked, and render one character with no bio
        var clickedId: Int? = null
        setContent(
            MainUiState(items = listOf(CharacterSummary(id = 7, name = "Batman", bio = null))),
            onCharacterClick = { clickedId = it }
        )

        // Assert: a missing bio shows the "no bio" placeholder. useUnmergedTree = true because the
        // clickable row merges its children's text into one node; this searches the individual Texts
        composeRule.onNodeWithText("no bio", useUnmergedTree = true).assertIsDisplayed()

        // Act: tap the row
        composeRule.onNodeWithText("Batman").performClick()

        // Assert: the click reported this character's id, which navigation uses to open its details
        assertEquals(7, clickedId)
    }
}
