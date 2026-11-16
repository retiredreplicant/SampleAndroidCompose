package com.app.sampleandroidcompose.fake

import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.domain.model.NetworkOperation
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fixed data, because MainActivity launches (and the list starts loading)
 * before a test method gets a chance to configure anything.
 * Mimics the offline-first repository: the cache starts empty, and refresh… fills it.
 *
 * A fake (a simple working implementation) rather than a mock: the app runs against it exactly
 * as it would against the real repository, with no network and predictable data.
 *
 * `@Inject constructor`: Hilt can create it, so FakeRepositoryModule can bind it to AppRepository.
 * `@Singleton`: the app and the test class get the SAME instance, so the test can inspect the
 * counters below after the app has used it.
 */
@Singleton
class FakeAppRepository @Inject constructor() : AppRepository {

    private val characters = listOf(
        // imageUrl is required: ObserveCharactersUseCase hides characters without one.
        // The URLs never load in tests; Coil shows the placeholder drawable on error
        CharacterSummary(id = 1, name = "Batman", bio = "Dark Knight", imageUrl = "https://example.com/batman.jpg"),
        CharacterSummary(id = 2, name = "Robin", bio = "Boy Wonder", imageUrl = "https://example.com/robin.jpg")
    )
    private val details = mapOf(
        1 to CharacterDetails(id = 1, name = "Batman", realName = "Bruce Wayne"),
        2 to CharacterDetails(id = 2, name = "Robin", realName = "Dick Grayson")
    )

    // The in-memory "cache" the screens observe. A MutableStateFlow always holds a current value
    // and emits each new one to its collectors, like the Room queries do in the real app
    private val cachedCharacters = MutableStateFlow<List<CharacterSummary>>(emptyList())
    private val cachedDetails = MutableStateFlow<Map<Int, CharacterDetails>>(emptyMap())

    // Read by the test thread while the app's coroutines write them, hence the thread-safe types.
    // @Volatile: every thread sees the latest value instead of a stale cached copy.
    // synchronizedList: a list that's safe to modify and read from different threads
    @Volatile
    var refreshCharactersCalls = 0
        // Readable from outside, but only this class can change it
        private set
    val refreshedDetailIds: MutableList<Int> = Collections.synchronizedList(mutableListOf())

    override fun observeCharacters(): Flow<List<CharacterSummary>> = cachedCharacters

    override suspend fun refreshCharacters(): NetworkOperation<Unit> {
        refreshCharactersCalls++
        cachedCharacters.value = characters
        return NetworkOperation.Success(Unit)
    }

    // Flow's map: each time the whole map emits, pick out this character (null if not cached yet)
    override fun observeCharacterDetails(id: Int): Flow<CharacterDetails?> = cachedDetails.map { it[id] }

    override suspend fun refreshCharacterDetails(id: Int): NetworkOperation<Unit> {
        refreshedDetailIds += id
        // Elvis operator (?:): if the lookup is null, return the failure right away
        val found = details[id] ?: return NetworkOperation.Failure(DataError.NotFound)
        // update { } atomically replaces the value with the lambda's result (`it` = current map),
        // retrying if another thread changed it in between. `id to found` makes a Pair, and
        // map + pair returns a NEW map with that entry added. A new object is required: StateFlow
        // only emits when the value is not equal to the previous one, so mutating the same map
        // in place would never notify the screen
        cachedDetails.update { it + (id to found) }
        return NetworkOperation.Success(Unit)
    }
}
