package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class GetConversationsUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(search: String? = null) = repo.conversations(search) }
