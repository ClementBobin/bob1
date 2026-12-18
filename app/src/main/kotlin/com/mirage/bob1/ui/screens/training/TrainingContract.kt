package com.mirage.bob1.ui.screens.training

import com.mirage.bob1.domain.model.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

// ── Player / child ──

data class TrainingState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val sessions: List<TrainingSession> = emptyList(),
    /** The session being registered / withdrawn (its button spins). */
    val busyId: String? = null,
    /** The person coaches a team (any role): they get the coach screen. */
    val isCoach: Boolean = false,
)

data class TrainingActions(
    val load: () -> Unit,
    val pull: () -> Unit,
    val register: (TrainingSession) -> Unit,
    val withdraw: (TrainingSession) -> Unit,
    val directions: (TrainingSession) -> Unit,
    val openCoach: () -> Unit,
)

// ── Coach ──

private val DATE_FORMAT = DateTimeFormatter.ofPattern("d/M/uuuu", Locale.FRANCE).withResolverStyle(ResolverStyle.STRICT)

/** The form of a training period: the weekdays between two dates, at a time and a place. */
data class SeriesDraft(
    val teamId: String? = null,
    val title: String = "Entraînement",
    val location: String = "",
    val first: String = "",
    val last: String = "",
    val days: Set<DayOfWeek> = emptySet(),
    val start: String = "18:00",
    val duration: String = "90",
    val capacity: String = "",
    val notes: String = "",
) {
    private fun date(s: String) = runCatching { LocalDate.parse(s.trim(), DATE_FORMAT) }.getOrNull()
    private fun time(s: String) = runCatching { LocalTime.parse(s.trim().replace('h', ':').let { if (it.endsWith(":")) it + "00" else it }) }.getOrNull()

    /** Null until every field is valid. */
    fun toSeries(): NewTrainingSeries? {
        val f = date(first) ?: return null
        val l = date(last) ?: return null
        val t = time(start) ?: return null
        val d = duration.trim().toIntOrNull()?.takeIf { it in 15..300 } ?: return null
        val cap = capacity.trim().takeIf { it.isNotEmpty() }?.let { c -> c.toIntOrNull()?.takeIf { it in 1..100 } ?: return null }
        if (teamId == null || title.isBlank() || days.isEmpty() || l.isBefore(f)) return null
        return NewTrainingSeries(teamId, title.trim(), location.trim(), f, l, days, t, d, cap, notes.trim().ifEmpty { null })
    }
}

data class StaffTrainingState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val pending: List<PendingRegistration> = emptyList(),
    val sessions: List<TrainingSession> = emptyList(),
    val teams: List<Team> = emptyList(),
    val busyId: String? = null,
    val draft: SeriesDraft? = null,
    val creating: Boolean = false,
    val cancelTarget: TrainingSession? = null,
)

data class StaffTrainingActions(
    val load: () -> Unit,
    val pull: () -> Unit,
    val confirm: (PendingRegistration) -> Unit,
    val decline: (PendingRegistration) -> Unit,
    val openForm: () -> Unit,
    val updateDraft: (SeriesDraft) -> Unit,
    val closeForm: () -> Unit,
    val create: () -> Unit,
    val askCancel: (TrainingSession?) -> Unit,
    val cancelSession: () -> Unit,
)
