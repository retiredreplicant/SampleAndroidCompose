package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import javax.inject.Inject


class GetCharactersUseCase @Inject constructor(
    private val appRepository: AppRepository
) {

    suspend operator fun invoke(): NetworkOperation<List<CharacterSummary>> =
        appRepository.getCharacters()

}
