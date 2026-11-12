package com.app.sampleandroidcompose.domain.usecase

import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * The cached character list as a stream: emits immediately with whatever is cached,
 * then again every time the cache changes (for example, after a refresh).
 *
 * Not `suspend`: it returns a Flow, which doesn't do any work until it's collected.
 */
class ObserveCharactersUseCase @Inject constructor(
    private val appRepository: AppRepository
) {
    operator fun invoke(): Flow<List<CharacterSummary>> = appRepository.observeCharacters()
}
