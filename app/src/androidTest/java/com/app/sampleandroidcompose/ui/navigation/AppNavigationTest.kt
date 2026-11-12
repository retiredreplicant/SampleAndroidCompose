package com.app.sampleandroidcompose.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.sampleandroidcompose.MainActivity
import com.app.sampleandroidcompose.fake.FakeAppRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    // Hilt must set up its component before the activity launches
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repository: FakeAppRepository

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun startsOnCharacterList() {
        composeRule.onNodeWithText("Comic Characters").assertIsDisplayed()
        composeRule.onNodeWithText("Batman").assertIsDisplayed()
    }

    @Test
    fun clickingCharacterOpensItsDetails() {
        openBatmanDetails()

        composeRule.onNodeWithText("Bruce Wayne").assertIsDisplayed()
        assertEquals(listOf(1), repository.refreshedDetailIds.toList())
    }

    @Test
    fun backArrowReturnsToList() {
        openBatmanDetails()

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertOnList()
    }

    @Test
    fun systemBackReturnsToList() {
        openBatmanDetails()

        Espresso.pressBack()

        assertOnList()
    }

    @Test
    fun returningFromDetailsDoesNotReloadList() {
        openBatmanDetails()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()

        assertEquals(1, repository.refreshCharactersCalls)
    }

    private fun openBatmanDetails() {
        composeRule.onNodeWithText("Batman").performClick()
        composeRule.onNodeWithText("Bruce Wayne").assertIsDisplayed()
    }

    private fun assertOnList() {
        composeRule.onNodeWithText("Comic Characters").assertIsDisplayed()
        composeRule.onNodeWithText("Bruce Wayne").assertDoesNotExist()
    }
}
