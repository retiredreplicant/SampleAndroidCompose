package com.app.sampleandroidcompose.data.repostory

import com.app.sampleandroidcompose.data.model.CharacterDetails
import com.app.sampleandroidcompose.data.model.CharacterSummary
import com.app.sampleandroidcompose.data.network.NetworkOperation

interface AppRepository {

    suspend fun getCharacters(): NetworkOperation<List<CharacterSummary>>

    suspend fun getCharacterDetails(id: Int): NetworkOperation<CharacterDetails>

}
