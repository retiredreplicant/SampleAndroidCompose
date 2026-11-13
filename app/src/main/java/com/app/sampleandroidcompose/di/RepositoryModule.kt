package com.app.sampleandroidcompose.di

import com.app.sampleandroidcompose.domain.repository.AppRepository
import com.app.sampleandroidcompose.data.repository.AppRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * A Hilt module: tells Hilt how to supply types it can't build on its own. AppRepository is an
 * interface, so Hilt can't construct it; this module says "when someone asks for AppRepository,
 * give them AppRepositoryImpl".
 *
 * `@InstallIn(SingletonComponent::class)`: these bindings live in the app-wide container created by
 * `@HiltAndroidApp` (see App.kt), so they're available everywhere.
 *
 * In instrumented tests, FakeRepositoryModule replaces this whole module (@TestInstallIn), which
 * is why the binding sits in its own small module instead of in NetworkModule.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    /**
     * `@Binds` vs `@Provides`:
     * - @Binds maps an interface to an implementation Hilt already knows how to build
     *   (AppRepositoryImpl has an @Inject constructor). Abstract, no body: Hilt generates the code.
     * - @Provides (see NetworkModule) is a function with a body, for objects you must build
     *   yourself, like a Retrofit instance from a builder.
     *
     * `@Singleton`: one shared instance for the app's lifetime. Without a scope, every injection
     * would get a new AppRepositoryImpl.
     */
    @Singleton
    @Binds
    abstract fun bindAppRepository(repositoryImpl: AppRepositoryImpl): AppRepository

}
