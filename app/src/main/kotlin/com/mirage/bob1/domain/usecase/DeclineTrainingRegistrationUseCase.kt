package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class DeclineTrainingRegistrationUseCase @Inject constructor(private val repo: TrainingRepository) { suspend operator fun invoke(registrationId: String) = repo.decline(registrationId) }
