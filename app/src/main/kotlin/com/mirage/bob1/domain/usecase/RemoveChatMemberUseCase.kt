package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class RemoveChatMemberUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(id: String, userId: String) = repo.removeMember(id, userId) }
