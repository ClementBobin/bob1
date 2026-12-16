package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class SendChatMessageUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(conversationId: String, body: String, replyToId: String? = null) = repo.send(conversationId, body, replyToId) }
