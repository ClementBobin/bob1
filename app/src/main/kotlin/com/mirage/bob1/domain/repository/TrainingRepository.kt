package com.mirage.bob1.domain.repository

import com.mirage.bob1.domain.model.*
import java.time.Instant

interface TrainingRepository {
    suspend fun sessions(from: Instant? = null, to: Instant? = null): Result<List<TrainingSession>>
    suspend fun isCoach(): Result<Boolean>
    suspend fun register(sessionId: String): Result<Unit>
    suspend fun withdraw(sessionId: String): Result<Unit>

    // Coach (staff of the team, or admin)
    suspend fun createSeries(series: NewTrainingSeries): Result<Int>
    suspend fun cancelSeries(seriesId: String, reason: String?): Result<Unit>
    suspend fun coachSessions(from: Instant? = null): Result<List<TrainingSession>>
    suspend fun pending(): Result<List<PendingRegistration>>
    suspend fun roster(sessionId: String): Result<List<TrainingRegistration>>
    suspend fun confirm(registrationId: String): Result<Unit>
    suspend fun decline(registrationId: String): Result<Unit>
    suspend fun cancelSession(sessionId: String, reason: String?): Result<Unit>
}
