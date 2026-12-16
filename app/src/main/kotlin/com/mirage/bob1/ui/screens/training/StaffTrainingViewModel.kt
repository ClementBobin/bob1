package com.mirage.bob1.ui.screens.training

import android.app.Application
import com.mirage.bob1.domain.model.PendingRegistration
import com.mirage.bob1.domain.model.TrainingSession
import com.mirage.bob1.domain.usecase.*
import com.mirage.bob1.ui.core.Bob1ViewModel
import com.mirage.bob1.ui.core.navigation.HapticConfirm
import com.mirage.bob1.ui.core.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class StaffTrainingViewModel @Inject constructor(
    application: Application,
    private val getSessions: GetCoachTrainingSessionsUseCase,
    private val getPending: GetPendingTrainingRegistrationsUseCase,
    private val getTeams: GetTeamsUseCase,
    private val confirmRegistration: ConfirmTrainingRegistrationUseCase,
    private val declineRegistration: DeclineTrainingRegistrationUseCase,
    private val createSeries: CreateTrainingSeriesUseCase,
    private val cancelTraining: CancelTrainingSessionUseCase,
) : Bob1ViewModel<StaffTrainingState>(StaffTrainingState(), application) {

    init {
        load()
        call({ getTeams() }, onError = {}) { teams -> updateState { copy(teams = teams) } }
    }

    fun load() = fetch(pull = false)
    fun pull() = fetch(pull = true)

    private fun fetch(pull: Boolean) {
        updateState { copy(loading = !pull && sessions.isEmpty() && pending.isEmpty(), refreshing = pull, error = null) }
        call(
            block = { getSessions() },
            onError = { updateState { copy(loading = false, refreshing = false, error = if (sessions.isEmpty()) it.userMessage() else null) }; sendError(it) },
        ) { list -> updateState { copy(loading = false, refreshing = false, sessions = list) } }
        call({ getPending() }, onError = {}) { list -> updateState { copy(pending = list) } }
    }

    fun confirm(p: PendingRegistration) = decide(p) { confirmRegistration(p.registrationId) }
    fun decline(p: PendingRegistration) = decide(p) { declineRegistration(p.registrationId) }

    private fun decide(p: PendingRegistration, block: suspend () -> Result<Unit>) {
        if (state.value.busyId != null) return
        updateState { copy(busyId = p.registrationId) }
        call(block, onError = { updateState { copy(busyId = null) }; sendError(it); fetch(pull = true) }) {
            updateState { copy(busyId = null) }
            sendEvent(HapticConfirm)
            fetch(pull = true)
        }
    }

    fun openForm() = updateState { copy(draft = SeriesDraft(teamId = teams.singleOrNull()?.id)) }
    fun updateDraft(d: SeriesDraft) = updateState { copy(draft = d) }
    fun closeForm() = updateState { copy(draft = null) }

    fun create() {
        val series = state.value.draft?.toSeries() ?: return
        updateState { copy(creating = true) }
        call({ createSeries(series) }, onError = { updateState { copy(creating = false) }; sendError(it) }) { n ->
            updateState { copy(creating = false, draft = null) }
            sendInfo("$n entraînement(s) créé(s), l'équipe est prévenue")
            fetch(pull = true)
        }
    }

    fun askCancel(s: TrainingSession?) = updateState { copy(cancelTarget = s) }

    fun cancelSession() {
        val s = state.value.cancelTarget ?: return
        updateState { copy(cancelTarget = null) }
        call({ cancelTraining(s.id, null) }, onError = ::sendError) {
            sendInfo("Entraînement annulé, l'équipe est prévenue")
            fetch(pull = true)
        }
    }
}
