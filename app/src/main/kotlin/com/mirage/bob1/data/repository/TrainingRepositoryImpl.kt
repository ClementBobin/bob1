package com.mirage.bob1.data.repository

import com.mirage.bob1.data.dto.SeriesRequestDto
import com.mirage.bob1.data.remote.TrainingAPI
import com.mirage.bob1.data.remote.apiCall
import com.mirage.bob1.domain.model.NewTrainingSeries
import com.mirage.bob1.domain.repository.TrainingRepository
import java.time.DayOfWeek
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class TrainingRepositoryImpl @Inject constructor(private val api: TrainingAPI) : TrainingRepository {
    override suspend fun sessions(from: Instant?, to: Instant?) = apiCall { api.sessions(from?.toString(), to?.toString()).items.map { it.toDomain() } }
    override suspend fun isCoach() = apiCall { api.isCoach() }
    override suspend fun register(sessionId: String) = apiCall { api.register(sessionId) }
    override suspend fun withdraw(sessionId: String) = apiCall { api.withdraw(sessionId) }

    override suspend fun createSeries(series: NewTrainingSeries) = apiCall {
        api.createSeries(
            SeriesRequestDto(
                teamId = series.teamId, title = series.title, location = series.location.ifBlank { null },
                firstDate = series.firstDate.toString(), lastDate = series.lastDate.toString(),
                days = series.days.sortedBy(DayOfWeek::getValue).map { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                startTime = series.startTime.toString().let { if (it.length == 5) "$it:00" else it }, durationMinutes = series.durationMinutes,
                capacity = series.capacity, notes = series.notes?.ifBlank { null },
            ),
        ).sessions
    }

    override suspend fun cancelSeries(seriesId: String, reason: String?) = apiCall { api.cancelSeries(seriesId, reason) }
    override suspend fun coachSessions(from: Instant?) = apiCall { api.coachSessions(from?.toString()).items.map { it.toDomain() } }
    override suspend fun pending() = apiCall { api.pending().map { it.toDomain() } }
    override suspend fun roster(sessionId: String) = apiCall { api.roster(sessionId).map { it.toDomain() } }
    override suspend fun confirm(registrationId: String) = apiCall { api.confirm(registrationId) }
    override suspend fun decline(registrationId: String) = apiCall { api.decline(registrationId) }
    override suspend fun cancelSession(sessionId: String, reason: String?) = apiCall { api.cancelSession(sessionId, reason) }
}
