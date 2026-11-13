package com.app.sampleandroidcompose.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.app.sampleandroidcompose.data.local.AppDatabase
import com.app.sampleandroidcompose.data.local.CharacterDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module that creates the Room database and makes its DAO injectable.
 * Like NetworkModule, it's installed in SingletonComponent, so it lives as long as the app.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * `@Singleton`: Hilt creates the database once and gives every class the same instance.
     * Opening a database is expensive, and multiple instances of the same database file
     * could get out of sync.
     *
     * `@ApplicationContext`: Room needs a Context to find the app's database folder. It must be
     * the application context; holding an Activity context in a singleton would leak the Activity.
     */
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        // "characters.db" is the file name, stored in the app's private databases/ folder
        Room.databaseBuilder<AppDatabase>(context, "characters.db")
            // Use Android's built-in SQLite. (BundledSQLiteDriver would ship its own copy of SQLite:
            // the same version on every device and platform, but a larger app.)
            .setDriver(AndroidSQLiteDriver())
            // Queries run on Dispatchers.IO by default, so DAO calls are safe from the main thread
            .build()

    /**
     * Lets classes inject CharacterDao directly (e.g. AppRepositoryImpl), instead of
     * depending on the whole database. No @Singleton needed: Room already returns the
     * same DAO instance every time.
     */
    @Provides
    fun provideCharacterDao(database: AppDatabase): CharacterDao = database.characterDao()
}
