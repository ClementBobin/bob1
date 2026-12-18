package com.mirage.bob1.ui.screens.training

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mirage.bob1.domain.model.RegistrationStatus
import com.mirage.bob1.domain.model.TrainingSession
import com.mirage.bob1.ui.components.*
import com.mirage.bob1.ui.core.formatLong
import com.mirage.bob1.ui.core.formatTime
import com.mirage.bob1.ui.core.navigation.rememberUiEventHandler
import com.mirage.bob1.ui.core.toLocalDate
import dev.kindling.compose.KScreen
import dev.kindling.core.components.ui.button.KButton
import dev.kindling.core.components.ui.button.KButtonSize
import dev.kindling.core.components.ui.button.KButtonVariant

@Composable
fun TrainingScreen(navController: NavController, viewModel: TrainingViewModel = hiltViewModel()) {
    val handle = rememberUiEventHandler()
    KScreen(viewModel = viewModel, navController = navController, onEvent = { _, _, e -> handle(e) }) { state, vm ->
        TrainingContent(state, TrainingActions(vm::load, vm::pull, vm::register, vm::withdraw, vm::directions, vm::openCoach))
    }
}

@Composable
fun TrainingContent(state: TrainingState, actions: TrainingActions) {
    Column(Modifier.fillMaxSize()) {
        Bob1TopBar(title = "Entraînements", actions = {
            // Whoever coaches a team (any role) manages its trainings from here.
            if (state.isCoach) KButton("Je coache", actions.openCoach, variant = KButtonVariant.Ghost, size = KButtonSize.Sm)
        })
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error, onRetry = { actions.load() })
            else -> PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = actions.pull, modifier = Modifier.fillMaxSize()) {
                if (state.sessions.isEmpty()) {
                    EmptyBox(Icons.Outlined.FitnessCenter, "Pas d'entraînement prévu", "Le coach publie les entraînements de la période ici. Tu pourras demander à venir.")
                } else {
                    val byDay = state.sessions.groupBy { it.startsAt.toLocalDate() }
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        byDay.forEach { (day, list) ->
                            item(key = "day-$day") { Text(day.formatLong(), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            items(list, key = { it.id }) { s -> SessionCard(s, busy = state.busyId == s.id, actions) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(s: TrainingSession, busy: Boolean, actions: TrainingActions) {
    SectionCard(title = s.title, trailing = { StatusBadge(statusLabel(s), statusTone(s)) }) {
        Text("${s.startsAt.formatTime()} – ${s.endsAt.formatTime()}" + (s.teamName?.let { " · $it" } ?: ""), fontWeight = FontWeight.SemiBold)
        Text(s.location, color = MaterialTheme.colorScheme.onSurfaceVariant)
        s.capacity?.let { Text("${s.confirmedCount}/$it places confirmées", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        s.notes?.let { Text(it, fontSize = 13.sp) }
        if (s.isCancelled) {
            s.cancelReason?.let { Text("Motif : $it", fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
        } else {
            if (s.myStatus == RegistrationStatus.Pending) Text("Le coach doit confirmer ta place.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (s.myStatus == RegistrationStatus.Declined) Text("Le coach n'a pas retenu ta demande.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    s.canRegister -> KButton("Je m'inscris", { actions.register(s) }, Modifier.weight(1f), isLoading = busy)
                    s.canWithdraw -> KButton(if (s.myStatus == RegistrationStatus.Confirmed) "Annuler ma place" else "Annuler ma demande", { actions.withdraw(s) }, Modifier.weight(1f), variant = KButtonVariant.Outline, isLoading = busy)
                }
                KButton("Itinéraire", { actions.directions(s) }, variant = KButtonVariant.Ghost, size = KButtonSize.Sm)
            }
        }
    }
}

private fun statusLabel(s: TrainingSession) = when {
    s.isCancelled -> "Annulé"
    s.myStatus == RegistrationStatus.Confirmed -> "Confirmé"
    s.myStatus == RegistrationStatus.Pending -> "En attente"
    s.myStatus == RegistrationStatus.Declined -> "Refusé"
    s.isFull -> "Complet"
    else -> "Ouvert"
}

private fun statusTone(s: TrainingSession) = when {
    s.isCancelled -> Tone.Danger
    s.myStatus == RegistrationStatus.Confirmed -> Tone.Success
    s.myStatus == RegistrationStatus.Pending -> Tone.Pending
    s.myStatus == RegistrationStatus.Declined -> Tone.Danger
    s.isFull -> Tone.Neutral
    else -> Tone.Joined
}
