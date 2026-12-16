package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class CancelTrainingSeriesUseCase @Inject constructor(private val repo: TrainingRepository) { suspend operator fun invoke(seriesId: String, reason: String?) = repo.cancelSeries(seriesId, reason) }
