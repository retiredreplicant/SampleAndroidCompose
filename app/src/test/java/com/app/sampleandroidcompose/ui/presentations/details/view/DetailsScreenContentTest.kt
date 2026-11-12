package com.app.sampleandroidcompose.ui.presentations.details.view

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.ui.presentations.details.viewmodel.DetailsUiState
import com.app.sampleandroidcompose.ui.theme.SampleAndroidComposeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * UI tests for the stateless DetailsScreenContent: render a DetailsUiState, then check what's
 * shown and which callbacks fire. See MainScreenContentTest for how Compose test finders work.
 */
// Robolectric runs these on the JVM (no emulator needed), simulating the Android framework
@RunWith(RobolectricTestRunner::class)
class DetailsScreenContentTest {

    // Hosts the composable under test and provides the finders/assertions (onNode…)
    @get:Rule
    val composeRule = createComposeRule()

    // Test helper: renders DetailsScreenContent with the given state. Callbacks default to no-ops
    private fun setContent(
        state: DetailsUiState,
        onBack: () -> Unit = {},
        onRetry: () -> Unit = {}
    ) = composeRule.setContent {
        SampleAndroidComposeTheme {
            DetailsScreenContent(uiState = state, onBack = onBack, onRetry = onRetry)
        }
    }

    @Test
    fun `shows progress while loading`() {
        // Arrange + Act: render the default state (no details, no error), which means "still loading"
        setContent(DetailsUiState())

        // Assert: a spinner is on screen, found by its semantics since it has no text
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }

    @Test
    fun `shows character details`() {
        // Arrange + Act: render a fully populated character
        setContent(
            DetailsUiState(
                details = CharacterDetails(
                    id = 1, name = "Lightning Lad", realName = "Garth Ranzz",
                    issueAppearances = 1234, powers = listOf("Flight", "Electricity Control")
                )
            )
        )

        // Assert: every field made it onto the screen.
        // The name appears twice (top bar and body), so onAllNodes… counts the matches
        composeRule.onAllNodesWithText("Lightning Lad").assertCountEquals(2)
        composeRule.onNodeWithText("Garth Ranzz").assertExists()
        // The count is formatted with a thousands separator, not shown as the raw "1234"
        composeRule.onNodeWithText("1,234").assertExists()
        // Each power is shown as its own item
        composeRule.onNodeWithText("Flight").assertExists()
        composeRule.onNodeWithText("Electricity Control").assertExists()
    }

    @Test
    fun `back button invokes callback`() {
        // Arrange: count back presses
        var backs = 0
        setContent(DetailsUiState(), onBack = { backs++ })

        // Act: tap the top bar's back arrow. It's an icon, so it's found by its contentDescription
        // (the label TalkBack reads), which is also why icons should always have one
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Assert: the screen reported the tap once (navigation then pops back to the list)
        assertEquals(1, backs)
    }

    @Test
    fun `shows error and retry invokes callback`() {
        // Arrange: count retries, and render the not-found error state
        var retries = 0
        setContent(DetailsUiState(error = DataError.NotFound), onRetry = { retries++ })

        // Assert: NotFound was turned into its user-facing message from strings.xml
        composeRule.onNodeWithText("That character couldn't be found.").assertIsDisplayed()

        // Act: tap Retry
        composeRule.onNodeWithText("Retry").performClick()

        // Assert: the screen passed the tap up to its caller exactly once
        assertEquals(1, retries)
    }
}
