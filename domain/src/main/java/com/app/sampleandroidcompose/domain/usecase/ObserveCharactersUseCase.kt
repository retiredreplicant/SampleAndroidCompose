package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * The cached character list as a stream: emits immediately with whatever is cached,
 * then again every time the cache changes (for example, after a refresh).
 *
 * Business rule: characters without an image are left out of the list, because a list
 * of placeholder pictures looks broken. The rule lives here, in the domain layer, rather
 * than in the DAO (data shouldn't decide what's shown) or the composable (the UI should
 * just draw what it's given). The full cache is untouched, so the rule can change later
 * without a migration or a re-download.
 *
 * Not `suspend`: it returns a Flow, which doesn't do any work until it's collected.
 */
class ObserveCharactersUseCase @Inject constructor(
    private val appRepository: AppRepository
) {
    // Flow's map transforms each emitted list; List's filter then drops the rows without
    // an image. isNullOrBlank() also catches "" and "   ", which a missing URL can arrive as
    operator fun invoke(): Flow<List<CharacterSummary>> =
        appRepository.observeCharacters().map { characters ->
            characters.filter { !it.imageUrl.isNullOrBlank() }
        }
}
