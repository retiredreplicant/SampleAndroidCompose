package com.app.sampleandroidcompose.fake

import com.app.sampleandroidcompose.domain.repository.AppRepository
import com.app.sampleandroidcompose.di.BindModule
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

/** Replaces the production [BindModule] in every instrumented test. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BindModule::class])
abstract class FakeRepositoryModule {
    @Binds
    abstract fun bindAppRepository(fake: FakeAppRepository): AppRepository
}
