package com.app.sampleandroidcompose

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication

/**
 * Swaps the app's @HiltAndroidApp [App] for Hilt's test application during instrumented tests.
 *
 * The test runner is what starts the app process on the device and runs the tests. It's selected
 * in app/build.gradle.kts (testInstrumentationRunner). Overriding newApplication changes which
 * Application class gets created.
 *
 * Why it's needed: [App]'s dependency graph is fixed at build time. HiltTestApplication builds a
 * fresh graph for each test, which includes test modules like FakeRepositoryModule and lets tests
 * use @Inject fields (see AppNavigationTest).
 */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, HiltTestApplication::class.java.name, context)
}
