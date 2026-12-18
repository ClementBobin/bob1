package com.mirage.bob1.data.remote

import com.mirage.bob1.data.dto.*
import com.mirage.bob1.di.AuthenticatedClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import javax.inject.Inject

internal class TrainingAPI @Inject constructor(@AuthenticatedClient private val client: HttpClient) {

    /** QUERY /trainings: the sessions of my teams (and of my family's players). */
    suspend fun sessions(from: String?, to: String?): PagedDto<TrainingSessionDto> =
        client.query("trainings", TrainingQueryDto(from = from, to = to, take = 100)).body()

    /** GET /trainings/coaching: do I coach a team (any role)? */
    suspend fun isCoach(): Boolean = client.get("trainings/coaching").body<CoachingDto>().isCoach

    suspend fun register(sessionId: String) { client.post("trainings/$sessionId/register").ok() }
    suspend fun withdraw(sessionId: String) { client.delete("trainings/$sessionId/register").ok() }

    // ── Coach ──
    suspend fun createSeries(request: SeriesRequestDto): SeriesCreatedDto = client.post("staff/trainings/series") { setBodyJson(request) }.ok().body()
    suspend fun cancelSeries(id: String, reason: String?) { client.post("staff/trainings/series/$id/cancel") { setBodyJson(CancelRequestDto(reason)) }.ok() }
    suspend fun coachSessions(from: String?): PagedDto<TrainingSessionDto> =
        client.query("staff/trainings/sessions", TrainingQueryDto(from = from, take = 100)).body()
    suspend fun pending(): List<PendingRegistrationDto> = client.query("staff/trainings/pending", EmptyQueryDto()).body()
    suspend fun roster(sessionId: String): List<TrainingRegistrationDto> = client.get("staff/trainings/sessions/$sessionId/registrations").body()
    suspend fun confirm(registrationId: String) { client.post("staff/trainings/registrations/$registrationId/confirm").ok() }
    suspend fun decline(registrationId: String) { client.post("staff/trainings/registrations/$registrationId/decline").ok() }
    suspend fun cancelSession(id: String, reason: String?) { client.post("staff/trainings/sessions/$id/cancel") { setBodyJson(CancelRequestDto(reason)) }.ok() }
}
