package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class MarkChatReadUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(id: String) = repo.markRead(id) }
