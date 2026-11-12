package com.app.sampleandroidcompose.data.usecase

import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.repostory.AppRepository
import javax.inject.Inject


class GetCharacterDetailsUseCase @Inject constructor(
    private val appRepository: AppRepository
) {

    suspend operator fun invoke(id: Int): NetworkOperation<CharacterDetails> =
        appRepository.getCharacterDetails(id)

}
