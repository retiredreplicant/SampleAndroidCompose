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

@RunWith(RobolectricTestRunner::class)
class MainScreenContentTest {

    @get:Rule
    val composeRule = createComposeRule()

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
        setContent(MainUiState(isLoading = true))

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }

    @Test
    fun `shows error and retry invokes callback`() {
        var retries = 0
        setContent(MainUiState(error = DataError.Network), onRetry = { retries++ })

        composeRule.onNodeWithText("Couldn't connect. Check your internet connection.").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun `shows character and reports clicked id`() {
        var clickedId: Int? = null
        setContent(
            MainUiState(items = listOf(CharacterSummary(id = 7, name = "Batman", bio = null))),
            onCharacterClick = { clickedId = it }
        )

        composeRule.onNodeWithText("no bio", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Batman").performClick()

        assertEquals(7, clickedId)
    }
}
