package com.app.sampleandroidcompose.fake

import com.app.sampleandroidcompose.domain.repository.AppRepository
import com.app.sampleandroidcompose.di.RepositoryModule
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

/**
 * Replaces the production [RepositoryModule] in every instrumented test.
 *
 * `@TestInstallIn` works like `@InstallIn`, but only in test builds, and `replaces` removes the named
 * production module from the dependency graph. Every class that asks for AppRepository (the
 * use cases, and through them the ViewModels) now gets FakeAppRepository, with no change to app
 * code. NetworkModule and DatabaseModule stay installed but go unused, since only the real
 * repository needed them.
 *
 * This swaps the binding for ALL tests in this source set. To replace it for a single test class
 * instead, use @UninstallModules on that class plus a @BindValue field.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [RepositoryModule::class])
abstract class FakeRepositoryModule {
    @Binds
    abstract fun bindAppRepository(fake: FakeAppRepository): AppRepository
}
