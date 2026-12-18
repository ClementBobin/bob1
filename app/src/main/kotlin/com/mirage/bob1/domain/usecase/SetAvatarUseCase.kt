package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class SetAvatarUseCase @Inject constructor(private val repo: MediaRepository) { suspend operator fun invoke(mediaId: String) = repo.setAvatar(mediaId) }
