package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class GetTrainingSessionsUseCase @Inject constructor(private val repo: TrainingRepository) { suspend operator fun invoke(from: java.time.Instant? = null, to: java.time.Instant? = null) = repo.sessions(from, to) }
