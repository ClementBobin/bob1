package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class VoteInPollUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(messageId: String, optionIds: List<String>) = repo.vote(messageId, optionIds) }
