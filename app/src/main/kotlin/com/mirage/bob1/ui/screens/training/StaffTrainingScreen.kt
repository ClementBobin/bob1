package com.mirage.bob1.ui.screens.training

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mirage.bob1.domain.model.PendingRegistration
import com.mirage.bob1.domain.model.TrainingSession
import com.mirage.bob1.ui.components.*
import com.mirage.bob1.ui.core.formatShort
import com.mirage.bob1.ui.core.formatTime
import com.mirage.bob1.ui.core.navigation.rememberUiEventHandler
import dev.kindling.compose.KScreen
import dev.kindling.core.components.ui.KInput
import dev.kindling.core.components.ui.button.KButton
import dev.kindling.core.components.ui.button.KButtonSize
import dev.kindling.core.components.ui.button.KButtonVariant
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StaffTrainingScreen(navController: NavController, viewModel: StaffTrainingViewModel = hiltViewModel()) {
    val handle = rememberUiEventHandler()
    KScreen(viewModel = viewModel, navController = navController, onEvent = { _, _, e -> handle(e) }) { state, vm ->
        StaffTrainingContent(
            state, StaffTrainingActions(
                load = vm::load, pull = vm::pull, confirm = vm::confirm, decline = vm::decline, openForm = vm::openForm, updateDraft = vm::updateDraft,
                closeForm = vm::closeForm, create = vm::create, askCancel = vm::askCancel, cancelSession = vm::cancelSession,
            ),
        )
    }
}

@Composable
fun StaffTrainingContent(state: StaffTrainingState, actions: StaffTrainingActions) {
    Column(Modifier.fillMaxSize()) {
        Bob1TopBar(title = "Entraînements", actions = {
            IconButton(onClick = actions.openForm) { Icon(Icons.Outlined.Add, contentDescription = "Nouvelle période") }
        })
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error, onRetry = { actions.load() })
            else -> PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = actions.pull, modifier = Modifier.fillMaxSize()) {
                if (state.sessions.isEmpty() && state.pending.isEmpty()) {
                    EmptyBox(Icons.Outlined.FitnessCenter, "Aucun entraînement", "Crée une période (jours, horaire, lieu) avec le bouton +, les séances sont générées pour toute l'équipe.")
                } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.pending.isNotEmpty()) {
                        item(key = "pending-title") { Text("À confirmer (${state.pending.size})", fontWeight = FontWeight.ExtraBold) }
                        items(state.pending, key = { it.registrationId }) { p -> PendingCard(p, busy = state.busyId == p.registrationId, actions) }
                    }
                    item(key = "sessions-title") { Text("Séances à venir", fontWeight = FontWeight.ExtraBold) }
                    items(state.sessions, key = { it.id }) { s -> CoachSessionCard(s) { actions.askCancel(s) } }
                }
            }
        }
    }

    state.draft?.let { SeriesDialog(it, state, actions) }
    state.cancelTarget?.let { s ->
        ConfirmDialog(
            title = "Annuler cet entraînement ?",
            message = "${s.title}, ${s.startsAt.formatShort()}. Les joueurs et leurs parents sont prévenus.",
            confirmText = "Annuler l'entraînement", onConfirm = actions.cancelSession, onDismiss = { actions.askCancel(null) }, dismissText = "Garder",
        )
    }
}

@Composable
private fun PendingCard(p: PendingRegistration, busy: Boolean, actions: StaffTrainingActions) {
    SectionCard(title = p.playerName) {
        Text("${p.title} · ${p.startsAt.formatShort()}" + (p.teamName?.let { " · $it" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KButton("Confirmer", { actions.confirm(p) }, Modifier.weight(1f), isLoading = busy)
            KButton("Refuser", { actions.decline(p) }, Modifier.weight(1f), variant = KButtonVariant.Outline)
        }
    }
}

@Composable
private fun CoachSessionCard(s: TrainingSession, onCancel: () -> Unit) {
    SectionCard(title = s.title, trailing = { if (s.isCancelled) StatusBadge("Annulé", Tone.Danger) else if (s.pendingCount > 0) StatusBadge("${s.pendingCount} à confirmer", Tone.Pending) }) {
        Text("${s.startsAt.formatShort()} – ${s.endsAt.formatTime()}" + (s.teamName?.let { " · $it" } ?: ""), fontWeight = FontWeight.SemiBold)
        Text(s.location, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${s.confirmedCount}" + (s.capacity?.let { "/$it" } ?: "") + " confirmé(s)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!s.isCancelled) KButton("Annuler cet entraînement", onCancel, variant = KButtonVariant.Ghost, size = KButtonSize.Sm)
    }
}

@Composable
private fun SeriesDialog(d: SeriesDraft, state: StaffTrainingState, actions: StaffTrainingActions) {
    AlertDialog(
        onDismissRequest = actions.closeForm,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Nouvelle période d'entraînement", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.teams.size != 1) {
                    Text("Équipe", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.teams.forEach { t -> FilterChip(selected = d.teamId == t.id, onClick = { actions.updateDraft(d.copy(teamId = t.id)) }, label = { Text(t.name, fontSize = 12.sp) }) }
                    }
                }
                KInput(d.title, { actions.updateDraft(d.copy(title = it)) }, placeholder = "Intitulé")
                KInput(d.location, { actions.updateDraft(d.copy(location = it)) }, placeholder = "Lieu (gymnase, adresse…)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) { KInput(d.first, { actions.updateDraft(d.copy(first = it)) }, placeholder = "Du JJ/MM/AAAA", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) }
                    Column(Modifier.weight(1f)) { KInput(d.last, { actions.updateDraft(d.copy(last = it)) }, placeholder = "Au JJ/MM/AAAA", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) }
                }
                Text("Jours", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in d.days,
                            onClick = { actions.updateDraft(d.copy(days = if (day in d.days) d.days - day else d.days + day)) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.FRANCE).replaceFirstChar { it.uppercase() }, fontSize = 12.sp) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) { KInput(d.start, { actions.updateDraft(d.copy(start = it)) }, placeholder = "Début HH:MM") }
                    Column(Modifier.weight(1f)) { KInput(d.duration, { actions.updateDraft(d.copy(duration = it)) }, placeholder = "Durée (min)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) }
                }
                KInput(d.capacity, { actions.updateDraft(d.copy(capacity = it)) }, placeholder = "Places (facultatif)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                KInput(d.notes, { actions.updateDraft(d.copy(notes = it)) }, placeholder = "Infos pour les joueurs (facultatif)")
            }
        },
        confirmButton = { KButton("Créer", actions.create, enabled = d.toSeries() != null, isLoading = state.creating) },
        dismissButton = { KButton("Annuler", actions.closeForm, variant = KButtonVariant.Ghost) },
    )
}
