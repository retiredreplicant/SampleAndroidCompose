package com.app.sampleandroidcompose.data.usecase

import com.app.sampleandroidcompose.data.model.CharacterSummary
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.repostory.AppRepository
import javax.inject.Inject


class GetCharactersUseCase @Inject constructor(
    private val appRepository: AppRepository
) {

    suspend operator fun invoke(): NetworkOperation<List<CharacterSummary>> =
        appRepository.getCharacters()

}
