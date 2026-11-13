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

/**
 * Instrumented (androidTest) UI test: runs on a device or emulator, launches the real MainActivity
 * and drives it like a user would. Unlike the unit tests under src/test (JVM + Robolectric), this
 * exercises the whole app together: Hilt, navigation, ViewModels and screens. The only fake is
 * the repository (see FakeRepositoryModule), so results don't depend on the network.
 *
 * `@HiltAndroidTest`: Hilt builds a fresh dependency graph for each test, so every test starts with
 * a new FakeAppRepository (empty cache, counters at zero).
 * `@RunWith(AndroidJUnit4::class)`: runs the class with AndroidX Test's JUnit runner.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    // JUnit rules wrap every test with setup and teardown. @get:Rule puts the annotation on the
    // property's getter, where JUnit looks for it. `order` sets which rule runs first:
    // Hilt must set up its component before the activity launches
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // Launches MainActivity before each test, and finds and interacts with its composables
    // (onNodeWithText, performClick…). It also waits until the UI is idle before each check
    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    // The same @Singleton fake the app uses, so the test can check what the app did with it.
    // lateinit: assigned later (by hiltRule.inject()), not in the constructor
    @Inject
    lateinit var repository: FakeAppRepository

    @Before
    fun setUp() {
        // Fills the @Inject fields of this test class
        hiltRule.inject()
    }

    @Test
    fun startsOnCharacterList() {
        // Arrange + Act: nothing to do, the rule already launched the app

        // Assert: the list screen's title and the fake's first character are shown
        composeRule.onNodeWithText("Comic Characters").assertIsDisplayed()
        composeRule.onNodeWithText("Batman").assertIsDisplayed()
    }

    @Test
    fun clickingCharacterOpensItsDetails() {
        // Act
        openBatmanDetails()

        // Assert: the details are shown, and only Batman's (id 1) were requested
        composeRule.onNodeWithText("Bruce Wayne").assertIsDisplayed()
        assertEquals(listOf(1), repository.refreshedDetailIds.toList())
    }

    @Test
    fun backArrowReturnsToList() {
        // Arrange
        openBatmanDetails()

        // Act: tap the top bar's back arrow (found by its accessibility label)
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Assert
        assertOnList()
    }

    @Test
    fun systemBackReturnsToList() {
        // Arrange
        openBatmanDetails()

        // Act: the system Back button, which NavHost handles (not a button inside our UI)
        Espresso.pressBack()

        // Assert
        assertOnList()
    }

    @Test
    fun returningFromDetailsDoesNotReloadList() {
        // Act: open the details, then go back
        openBatmanDetails()
        composeRule.onNodeWithContentDescription("Back").performClick()
        // Wait for navigation and any recomposition to finish before checking the counter
        composeRule.waitForIdle()

        // Assert: the list's ViewModel survived on the back stack, so its init { refresh() }
        // didn't run again
        assertEquals(1, repository.refreshCharactersCalls)
    }

    // Shared Arrange step: also waits until the details screen is really showing
    private fun openBatmanDetails() {
        composeRule.onNodeWithText("Batman").performClick()
        composeRule.onNodeWithText("Bruce Wayne").assertIsDisplayed()
    }

    // The list title is visible, and the details screen is gone from the UI entirely
    private fun assertOnList() {
        composeRule.onNodeWithText("Comic Characters").assertIsDisplayed()
        composeRule.onNodeWithText("Bruce Wayne").assertDoesNotExist()
    }
}
