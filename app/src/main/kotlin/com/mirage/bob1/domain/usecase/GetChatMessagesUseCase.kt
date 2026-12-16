package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class GetChatMessagesUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(conversationId: String, before: java.time.Instant? = null, after: java.time.Instant? = null, take: Int = 50) = repo.messages(conversationId, before, after, take) }
