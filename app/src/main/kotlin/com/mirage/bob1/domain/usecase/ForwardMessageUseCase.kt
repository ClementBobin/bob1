package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class ForwardMessageUseCase @Inject constructor(private val repo: ChatRepository) {
    suspend operator fun invoke(messageId: String, conversationIds: List<String>, userIds: List<String>) = repo.forward(messageId, conversationIds, userIds)
}
