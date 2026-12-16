package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class CreateTrainingSeriesUseCase @Inject constructor(private val repo: TrainingRepository) { suspend operator fun invoke(series: com.mirage.bob1.domain.model.NewTrainingSeries) = repo.createSeries(series) }
