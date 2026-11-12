package com.app.sampleandroidcompose.testutil

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.app.sampleandroidcompose.data.local.AppDatabase
import org.robolectric.RuntimeEnvironment

/**
 * A real Room database that lives only in memory: nothing is written to disk, and it's
 * empty each time. Tests get real SQL behavior (queries, transactions, converters, Flows)
 * without a device. Robolectric provides the Android Context and SQLite on the JVM,
 * so tests using this must run with @RunWith(RobolectricTestRunner::class).
 * Close it in @After.
 */
fun createInMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder<AppDatabase>(RuntimeEnvironment.getApplication())
        .setDriver(AndroidSQLiteDriver())
        .build()
