package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class RenameChatGroupUseCase @Inject constructor(private val repo: ChatRepository) { suspend operator fun invoke(id: String, title: String) = repo.rename(id, title) }
