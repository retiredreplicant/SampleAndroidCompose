package com.app.sampleandroidcompose.data.usecase

import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.network.NetworkOperation
import com.app.sampleandroidcompose.data.repostory.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject


class GetCharacterDetailsUseCase @Inject constructor(
    private val appRepository: AppRepository
) {

    operator fun invoke(id: Int): Flow<NetworkOperation<CharacterDetails>> = flow {
        emit(appRepository.getCharacterDetails(id))
    }

}
