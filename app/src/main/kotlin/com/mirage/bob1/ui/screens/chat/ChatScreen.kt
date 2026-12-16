package com.mirage.bob1.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mirage.bob1.ui.components.*
import com.mirage.bob1.ui.core.navigation.GoBack
import com.mirage.bob1.ui.core.navigation.rememberUiEventHandler
import dev.kindling.compose.KScreen
import kotlinx.coroutines.delay

private const val REFRESH_MS = 4_000L

@Composable
fun ChatScreen(navController: NavController, viewModel: ChatViewModel = hiltViewModel()) {
    val handle = rememberUiEventHandler()
    KScreen(
        viewModel = viewModel, navController = navController,
        onEvent = { _, _, e -> if (e is GoBack) navController.popBackStack() else handle(e) },
    ) { state, vm ->
        // Polling while the conversation is on screen; a push notification brings people back here.
        LaunchedEffect(Unit) { while (true) { delay(REFRESH_MS); vm.refreshSilently() } }
        ChatContent(
            state, ChatActions(
                back = { navController.popBackStack() }, retry = vm::load, onDraft = vm::onDraft, send = vm::send, loadMore = vm::loadMore,
                select = vm::select, react = vm::react, reply = vm::reply, cancelReply = vm::cancelReply, edit = vm::edit, cancelEdit = vm::cancelEdit,
                delete = vm::delete, vote = vm::vote, closePoll = vm::closePoll, openPollDialog = vm::openPollDialog, updatePoll = vm::updatePoll,
                dismissPoll = vm::dismissPoll, sendPoll = vm::sendPoll, toggleMute = vm::toggleMute, showMembers = vm::showMembers,
                askLeave = vm::askLeave, leave = vm::leave,
            ),
        )
    }
}

@Composable
fun ChatContent(state: ChatState, actions: ChatActions) {
    Column(Modifier.fillMaxSize().imePadding()) {
        ChatTopBar(state, actions)
        when {
            state.loading -> LoadingBox(Modifier.weight(1f))
            state.error != null -> ErrorBox(state.error, onRetry = { actions.retry() })
            else -> {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true, contentPadding = PaddingValues(vertical = 8.dp)) {
                    // Newest first + reverseLayout: index 0 sits at the bottom; "older" loads from the top.
                    items(state.messages, key = { it.id }) { m ->
                        MessageBubble(
                            m, state.me, showSender = state.isGroup,
                            onLongPress = { actions.select(m) }, onReact = { e -> actions.react(m, e) }, onVote = { o -> actions.vote(m, o) },
                        )
                    }
                    if (state.hasMore) item(key = "more") {
                        LaunchedEffect(state.messages.size) { actions.loadMore() }
                        Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                    }
                    if (state.messages.isEmpty()) item(key = "empty") {
                        Text("Aucun message. Dis bonjour 👋", Modifier.fillMaxWidth().padding(24.dp), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Composer(state, actions)
            }
        }
    }

    state.selected?.let { MessageActionsSheet(it, state.me, state.iAmGroupAdmin, actions) }
    state.pollDraft?.let { NewPollDialog(it, actions) }
    if (state.showMembers) MembersDialog(state.detail?.members.orEmpty()) { actions.showMembers(false) }
    if (state.confirmLeave) ConfirmDialog(
        title = "Quitter le groupe ?", message = "Tu ne recevras plus ses messages. Un admin pourra te rajouter.",
        confirmText = "Quitter", onConfirm = actions.leave, onDismiss = { actions.askLeave(false) },
    )
}

@Composable
private fun ChatTopBar(state: ChatState, actions: ChatActions) {
    var menu by remember { mutableStateOf(false) }
    Bob1TopBar(title = state.title.ifBlank { "Conversation" }, onBack = actions.back, actions = {
        if (state.detail != null) Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Options") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val muted = state.detail.conversation.isMuted
                DropdownMenuItem(
                    text = { Text(if (muted) "Réactiver les notifications" else "Mettre en sourdine") },
                    leadingIcon = { Icon(if (muted) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff, null) },
                    onClick = { menu = false; actions.toggleMute() },
                )
                if (state.isGroup) {
                    DropdownMenuItem(text = { Text("Membres") }, leadingIcon = { Icon(Icons.Outlined.Groups, null) }, onClick = { menu = false; actions.showMembers(true) })
                    DropdownMenuItem(text = { Text("Quitter le groupe") }, leadingIcon = { Icon(Icons.Outlined.Logout, null) }, onClick = { menu = false; actions.askLeave(true) })
                }
            }
        }
    })
    state.subtitle?.let { Text(it, Modifier.padding(start = 64.dp, bottom = 4.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun Composer(state: ChatState, actions: ChatActions) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
        val banner = state.editing?.let { "Modification du message" } ?: state.replyTo?.let { "Réponse à ${it.senderName}" }
        if (banner != null) Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(banner, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                (state.editing ?: state.replyTo)?.body?.let { Text(it, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            IconButton(onClick = { if (state.editing != null) actions.cancelEdit() else actions.cancelReply() }) { Icon(Icons.Filled.Close, contentDescription = "Annuler") }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (state.editing == null) IconButton(onClick = actions.openPollDialog) { Icon(Icons.Outlined.BarChart, contentDescription = "Créer un sondage") }
            OutlinedTextField(
                value = state.draft, onValueChange = actions.onDraft, modifier = Modifier.weight(1f),
                placeholder = { Text("Message") }, maxLines = 5, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            )
            FilledIconButton(onClick = actions.send, enabled = state.canSend) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Envoyer") }
        }
    }
}
