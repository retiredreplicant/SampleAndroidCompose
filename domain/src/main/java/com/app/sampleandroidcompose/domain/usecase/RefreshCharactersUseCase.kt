package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import javax.inject.Inject

/**
 * Downloads the latest character list into the cache. Observers of [ObserveCharactersUseCase]
 * get the new data automatically; this only reports whether the refresh worked.
 */
class RefreshCharactersUseCase @Inject constructor(
    private val appRepository: AppRepository
) {
    suspend operator fun invoke(): NetworkOperation<Unit> = appRepository.refreshCharacters()
}
