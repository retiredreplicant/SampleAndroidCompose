package com.app.sampleandroidcompose.testutil

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Replaces [Dispatchers.Main] (used by viewModelScope) with a test dispatcher.
 *
 * Dispatchers.Main is backed by Android's main thread (Looper), which doesn't exist in a plain
 * JVM unit test, so any ViewModel that launches a coroutine would crash without this.
 *
 * UnconfinedTestDispatcher runs launched coroutines immediately, up to their first suspension,
 * so a test can call viewModel.refresh() and check the state on the next line.
 *
 * TestWatcher is a JUnit rule base class: starting() runs before each test, finished() after it,
 * so every test gets a fresh dispatcher and Main is always restored.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
