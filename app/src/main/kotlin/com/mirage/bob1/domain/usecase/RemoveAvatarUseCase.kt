package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class RemoveAvatarUseCase @Inject constructor(private val repo: MediaRepository) { suspend operator fun invoke() = repo.removeAvatar() }
