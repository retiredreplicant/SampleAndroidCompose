package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import javax.inject.Inject


class GetCharacterDetailsUseCase @Inject constructor(
    private val appRepository: AppRepository
) {

    suspend operator fun invoke(id: Int): NetworkOperation<CharacterDetails> =
        appRepository.getCharacterDetails(id)

}
