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

@RunWith(RobolectricTestRunner::class)
class DetailsScreenContentTest {

    @get:Rule
    val composeRule = createComposeRule()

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
        setContent(DetailsUiState())

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }

    @Test
    fun `shows character details`() {
        setContent(
            DetailsUiState(
                details = CharacterDetails(
                    id = 1, name = "Lightning Lad", realName = "Garth Ranzz",
                    issueAppearances = 1234, powers = listOf("Flight", "Electricity Control")
                )
            )
        )

        // Name appears in the top bar and in the body
        composeRule.onAllNodesWithText("Lightning Lad").assertCountEquals(2)
        composeRule.onNodeWithText("Garth Ranzz").assertExists()
        composeRule.onNodeWithText("1,234").assertExists()
        composeRule.onNodeWithText("Flight").assertExists()
        composeRule.onNodeWithText("Electricity Control").assertExists()
    }

    @Test
    fun `back button invokes callback`() {
        var backs = 0
        setContent(DetailsUiState(), onBack = { backs++ })

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `shows error and retry invokes callback`() {
        var retries = 0
        setContent(DetailsUiState(error = DataError.NotFound), onRetry = { retries++ })

        composeRule.onNodeWithText("That character couldn't be found.").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(1, retries)
    }
}
