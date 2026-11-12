package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import javax.inject.Inject

/**
 * Downloads one character's latest details into the cache. Observers of
 * [ObserveCharacterDetailsUseCase] get the new data automatically; this only reports
 * whether the refresh worked.
 */
class RefreshCharacterDetailsUseCase @Inject constructor(
    private val appRepository: AppRepository
) {
    suspend operator fun invoke(id: Int): NetworkOperation<Unit> =
        appRepository.refreshCharacterDetails(id)
}
