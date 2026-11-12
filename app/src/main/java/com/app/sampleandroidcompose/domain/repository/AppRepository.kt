package com.app.sampleandroidcompose.domain.repository

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.NetworkOperation

interface AppRepository {

    suspend fun getCharacters(): NetworkOperation<List<CharacterSummary>>

    suspend fun getCharacterDetails(id: Int): NetworkOperation<CharacterDetails>

}
