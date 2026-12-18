package com.mirage.bob1.ui.screens.chat

import androidx.compose.foundation.background
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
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
import androidx.compose.ui.platform.LocalContext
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
                dismissPoll = vm::dismissPoll, sendPoll = vm::sendPoll, showVoters = vm::showVoters,
                attach = vm::attach, removePending = vm::removePending, openViewer = vm::openViewer, setGroupPicture = vm::setGroupPicture,
                startForward = vm::startForward, forwardSearch = vm::forwardSearch, toggleForward = vm::toggleForward,
                confirmForward = vm::confirmForward, cancelForward = vm::cancelForward, toggleMute = vm::toggleMute, showMembers = vm::showMembers,
                askLeave = vm::askLeave, leave = vm::leave,
            ),
        )
    }
}

@Composable
fun ChatContent(state: ChatState, actions: ChatActions) {
    val context = LocalContext.current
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
                            onShowVoters = { actions.showVoters(m) },
                            onOpenAttachment = { a -> if (a.isImage) actions.openViewer(a) else openAttachmentExternally(context, a) },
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

    state.viewer?.let { ImageViewer(it) { actions.openViewer(null) } }
    state.forward?.let { ForwardDialog(it, actions) }
    state.selected?.let { MessageActionsSheet(it, state.me, state.iAmGroupAdmin, actions) }
    state.pollDraft?.let { NewPollDialog(it, actions) }
    state.votersFor?.let { VotersDialog(it, state.detail?.members.orEmpty(), state.me) { actions.showVoters(null) } }
    if (state.showMembers) MembersDialog(state.detail?.members.orEmpty()) { actions.showMembers(false) }
    if (state.confirmLeave) ConfirmDialog(
        title = "Quitter le groupe ?", message = "Tu ne recevras plus ses messages. Un admin pourra te rajouter.",
        confirmText = "Quitter", onConfirm = actions.leave, onDismiss = { actions.askLeave(false) },
    )
}

@Composable
private fun ChatTopBar(state: ChatState, actions: ChatActions) {
    var menu by remember { mutableStateOf(false) }
    val pickGroupPicture = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) actions.setGroupPicture(uri) }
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
                    if (state.iAmGroupAdmin) {
                        DropdownMenuItem(
                            text = { Text("Changer la photo du groupe") }, leadingIcon = { Icon(Icons.Outlined.Image, null) },
                            onClick = { menu = false; pickGroupPicture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        )
                        if (state.detail.conversation.pictureMediaId != null) DropdownMenuItem(
                            text = { Text("Retirer la photo du groupe") }, leadingIcon = { Icon(Icons.Outlined.HideImage, null) },
                            onClick = { menu = false; actions.setGroupPicture(null) },
                        )
                    }
                    DropdownMenuItem(text = { Text("Quitter le groupe") }, leadingIcon = { Icon(Icons.Outlined.Logout, null) }, onClick = { menu = false; actions.askLeave(true) })
                }
            }
        }
    })
    state.subtitle?.let { Text(it, Modifier.padding(start = 64.dp, bottom = 4.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun Composer(state: ChatState, actions: ChatActions) {
    var attachMenu by remember { mutableStateOf(false) }
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris -> if (uris.isNotEmpty()) actions.attach(uris) }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isNotEmpty()) actions.attach(uris) }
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
        if (state.pending.isNotEmpty()) PendingStrip(state.pending, actions.removePending)
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (state.editing == null) Box {
                IconButton(onClick = { attachMenu = true }) { Icon(Icons.Outlined.AttachFile, contentDescription = "Joindre") }
                DropdownMenu(expanded = attachMenu, onDismissRequest = { attachMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Photo, GIF ou vidéo") }, leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, null) },
                        onClick = { attachMenu = false; pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                    )
                    DropdownMenuItem(
                        text = { Text("Fichier (Word, Excel, PDF, zip…)") }, leadingIcon = { Icon(Icons.Outlined.Description, null) },
                        onClick = { attachMenu = false; pickFile.launch(arrayOf("*/*")) },
                    )
                }
            }
            if (state.editing == null) IconButton(onClick = actions.openPollDialog) { Icon(Icons.Outlined.BarChart, contentDescription = "Créer un sondage") }
            OutlinedTextField(
                value = state.draft, onValueChange = actions.onDraft, modifier = Modifier.weight(1f),
                placeholder = { Text("Message") }, maxLines = 5, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            )
            FilledIconButton(onClick = actions.send, enabled = state.canSend) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Envoyer") }
        }
    }
}

/** What is about to be sent: a thumbnail per picture, GIF or video, a chip per file, each removable. */
@Composable
private fun PendingStrip(pending: List<PendingAttachment>, onRemove: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        pending.forEach { p ->
            Box(Modifier.size(64.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                if (p.isImage || p.isVideo) AsyncImage(model = p.uri, contentDescription = p.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                    Icon(Icons.Outlined.Description, null)
                    Text(p.name, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                if (p.isVideo) Icon(Icons.Filled.PlayCircle, null, Modifier.size(24.dp), tint = androidx.compose.ui.graphics.Color.White)
                IconButton(onClick = { onRemove(p.id) }, modifier = Modifier.align(Alignment.TopEnd).size(22.dp)) {
                    Icon(Icons.Filled.Close, "Retirer", Modifier.size(14.dp), tint = androidx.compose.ui.graphics.Color.White)
                }
            }
        }
    }
}

/** A picture or GIF full screen; a tap closes it. */
@Composable
private fun ImageViewer(a: com.mirage.bob1.domain.model.Attachment, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
            AsyncImage(model = com.mirage.bob1.ui.core.mediaUrl(a.mediaId), contentDescription = a.fileName, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
    }
}
