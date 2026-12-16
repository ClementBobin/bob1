package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class CreateChatGroupUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(title: String, memberIds: List<String>) = repo.createGroup(title, memberIds) }
