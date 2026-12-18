package com.mirage.bob1.ui.screens.training

import android.app.Application
import com.mirage.bob1.domain.model.TrainingSession
import com.mirage.bob1.domain.usecase.GetTrainingSessionsUseCase
import com.mirage.bob1.domain.usecase.IsCoachUseCase
import com.mirage.bob1.ui.core.navigation.StaffTrainingDestination
import com.mirage.bob1.domain.usecase.RegisterToTrainingUseCase
import com.mirage.bob1.domain.usecase.WithdrawFromTrainingUseCase
import com.mirage.bob1.ui.core.Bob1ViewModel
import com.mirage.bob1.ui.core.navigation.HapticConfirm
import com.mirage.bob1.ui.core.navigation.OpenDirections
import com.mirage.bob1.ui.core.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class TrainingViewModel @Inject constructor(
    application: Application,
    private val getSessions: GetTrainingSessionsUseCase,
    private val registerTo: RegisterToTrainingUseCase,
    private val withdrawFrom: WithdrawFromTrainingUseCase,
    private val isCoachUseCase: IsCoachUseCase,
) : Bob1ViewModel<TrainingState>(TrainingState(), application) {

    init {
        load()
        call({ isCoachUseCase() }, onError = {}) { coach -> updateState { copy(isCoach = coach) } }
    }

    fun openCoach() = navigate(StaffTrainingDestination)

    fun load() = fetch(pull = false)
    fun pull() = fetch(pull = true)

    private fun fetch(pull: Boolean) {
        updateState { copy(loading = !pull && sessions.isEmpty(), refreshing = pull, error = null) }
        call(
            block = { getSessions() },
            onError = { updateState { copy(loading = false, refreshing = false, error = if (sessions.isEmpty()) it.userMessage() else null) }; sendError(it) },
        ) { list -> updateState { copy(loading = false, refreshing = false, sessions = list) } }
    }

    /** The player asks to come: the coach still has to confirm. */
    fun register(s: TrainingSession) = act(s, "Demande envoyée au coach", { registerTo(s.id) })
    fun withdraw(s: TrainingSession) = act(s, "Inscription annulée", { withdrawFrom(s.id) })

    private fun act(s: TrainingSession, success: String, block: suspend () -> Result<Unit>) {
        if (state.value.busyId != null) return
        updateState { copy(busyId = s.id) }
        call(block, onError = { updateState { copy(busyId = null) }; sendError(it); fetch(pull = true) }) {
            updateState { copy(busyId = null) }
            sendEvent(HapticConfirm)
            sendInfo(success)
            fetch(pull = true)
        }
    }

    fun directions(s: TrainingSession) = sendEvent(OpenDirections(s.location))
}
