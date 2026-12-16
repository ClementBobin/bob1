package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class EditChatMessageUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(messageId: String, body: String) = repo.edit(messageId, body) }
