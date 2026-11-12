package com.app.sampleandroidcompose.fake

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fixed data, because MainActivity launches (and the list starts loading)
 * before a test method gets a chance to configure anything.
 */
@Singleton
class FakeAppRepository @Inject constructor() : AppRepository {

    private val characters = listOf(
        CharacterSummary(id = 1, name = "Batman", bio = "Dark Knight"),
        CharacterSummary(id = 2, name = "Robin", bio = "Boy Wonder")
    )
    private val details = mapOf(
        1 to CharacterDetails(id = 1, name = "Batman", realName = "Bruce Wayne"),
        2 to CharacterDetails(id = 2, name = "Robin", realName = "Dick Grayson")
    )

    @Volatile
    var charactersCalls = 0
        private set
    val requestedDetailIds: MutableList<Int> = Collections.synchronizedList(mutableListOf())

    override suspend fun getCharacters(): NetworkOperation<List<CharacterSummary>> {
        charactersCalls++
        return NetworkOperation.Success(characters)
    }

    override suspend fun getCharacterDetails(id: Int): NetworkOperation<CharacterDetails> {
        requestedDetailIds += id
        return details[id]?.let { NetworkOperation.Success(it) }
            ?: NetworkOperation.Failure(DataError.NotFound)
    }
}
