package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * One character's cached details as a stream. Emits null until the details have been
 * downloaded at least once, then the details, and again whenever they change.
 */
class ObserveCharacterDetailsUseCase @Inject constructor(
    private val appRepository: AppRepository
) {
    operator fun invoke(id: Int): Flow<CharacterDetails?> = appRepository.observeCharacterDetails(id)
}
