package com.mirage.bob1.data.dto

import com.mirage.bob1.domain.model.*
import kotlinx.serialization.Serializable

private fun String?.toStatus() = this?.let { s -> RegistrationStatus.entries.firstOrNull { it.name == s } }

@Serializable
data class TrainingSessionDto(
    val id: String,
    val seriesId: String? = null,
    val teamId: String,
    val teamName: String? = null,
    val title: String,
    val startsAtUtc: String,
    val endsAtUtc: String,
    val location: String = "",
    val capacity: Int? = null,
    val confirmedCount: Int = 0,
    val pendingCount: Int = 0,
    val notes: String? = null,
    val status: String = "Scheduled",
    val cancelReason: String? = null,
    val myStatus: String? = null,
) {
    fun toDomain() = TrainingSession(
        id, seriesId, teamId, teamName, title, parseUtc(startsAtUtc), parseUtc(endsAtUtc), location, capacity, confirmedCount, pendingCount,
        notes, status == "Cancelled", cancelReason, myStatus.toStatus(),
    )
}

@Serializable
data class TrainingRegistrationDto(val id: String, val userId: String, val playerName: String = "", val status: String, val requestedAtUtc: String) {
    fun toDomain() = TrainingRegistration(id, userId, playerName, myStatusOf(status), parseUtc(requestedAtUtc))
    private fun myStatusOf(s: String) = s.toStatus() ?: RegistrationStatus.Pending
}

@Serializable
data class PendingRegistrationDto(
    val registrationId: String,
    val sessionId: String,
    val teamName: String? = null,
    val title: String,
    val startsAtUtc: String,
    val playerName: String = "",
    val requestedAtUtc: String,
) {
    fun toDomain() = PendingRegistration(registrationId, sessionId, teamName, title, parseUtc(startsAtUtc), playerName, parseUtc(requestedAtUtc))
}

// ── Requests ──
@Serializable
data class TrainingQueryDto(
    val teamId: String? = null,
    val from: String? = null,
    val to: String? = null,
    val includeCancelled: Boolean? = null,
    val skip: Int? = null,
    val take: Int? = null,
)

@Serializable
data class SeriesRequestDto(
    val teamId: String,
    val title: String,
    val location: String?,
    val firstDate: String,
    val lastDate: String,
    val days: List<String>,
    val startTime: String,
    val durationMinutes: Int,
    val capacity: Int? = null,
    val notes: String? = null,
)

@Serializable data class SeriesCreatedDto(val seriesId: String, val sessions: Int)
@Serializable data class CoachingDto(val isCoach: Boolean = false)
@Serializable data class CancelRequestDto(val reason: String? = null)
