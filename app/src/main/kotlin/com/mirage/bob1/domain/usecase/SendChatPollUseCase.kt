package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class SendChatPollUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(conversationId: String, question: String, options: List<String>, allowMultiple: Boolean, anonymous: Boolean, closesAt: java.time.Instant?) = repo.sendPoll(conversationId, question, options, allowMultiple, anonymous, closesAt) }
