package com.mirage.bob1.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** Pending = the player asked to come, the coach has not answered yet. */
enum class RegistrationStatus { Pending, Confirmed, Declined, Cancelled }

data class TrainingSession(
    val id: String,
    val seriesId: String?,
    val teamId: String,
    val teamName: String?,
    val title: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val location: String,
    val capacity: Int?,
    val confirmedCount: Int,
    val pendingCount: Int,
    val notes: String?,
    val isCancelled: Boolean,
    val cancelReason: String?,
    val myStatus: RegistrationStatus?,
) {
    val isFull get() = capacity != null && confirmedCount >= capacity
    /** The player can ask to come (or ask again after withdrawing). */
    val canRegister get() = !isCancelled && (myStatus == null || myStatus == RegistrationStatus.Cancelled)
    val canWithdraw get() = !isCancelled && (myStatus == RegistrationStatus.Pending || myStatus == RegistrationStatus.Confirmed)
}

data class TrainingRegistration(
    val id: String,
    val userId: String,
    val playerName: String,
    val status: RegistrationStatus,
    val requestedAt: Instant,
)

data class PendingRegistration(
    val registrationId: String,
    val sessionId: String,
    val teamName: String?,
    val title: String,
    val startsAt: Instant,
    val playerName: String,
    val requestedAt: Instant,
)

/** A training period: weekdays between two dates at a time and a place; one session is generated per matching day. */
data class NewTrainingSeries(
    val teamId: String,
    val title: String,
    val location: String,
    val firstDate: LocalDate,
    val lastDate: LocalDate,
    val days: Set<DayOfWeek>,
    val startTime: LocalTime,
    val durationMinutes: Int,
    val capacity: Int?,
    val notes: String?,
)
