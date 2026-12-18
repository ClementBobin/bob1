package com.mirage.bob1.ui.screens.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirage.bob1.domain.model.ChatMember
import com.mirage.bob1.domain.model.ChatMessage
import dev.kindling.core.components.ui.KInput
import dev.kindling.core.components.ui.button.KButton
import dev.kindling.core.components.ui.button.KButtonSize
import dev.kindling.core.components.ui.button.KButtonVariant
import java.time.Duration
import java.time.Instant

private val EMOJIS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")
private val EDIT_WINDOW: Duration = Duration.ofMinutes(15)

/** What a long press offers: a reaction, reply, edit (own text, 15 minutes), delete (own, or a group admin's), close a poll. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionsSheet(m: ChatMessage, me: String, iAmGroupAdmin: Boolean, actions: ChatActions) {
    val mine = m.senderId == me
    val canEdit = mine && !m.isPoll && !m.isDeleted && Duration.between(m.createdAt, Instant.now()) <= EDIT_WINDOW
    ModalBottomSheet(onDismissRequest = { actions.select(null) }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!m.isDeleted) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                EMOJIS.forEach { e ->
                    TextButton(onClick = { actions.react(m, e) }) {
                        Text(e, fontSize = 26.sp, color = if (m.myReaction(me) == e) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            if (!m.isDeleted) SheetAction(Icons.AutoMirrored.Outlined.Reply, "Répondre") { actions.reply(m) }
            if (!m.isDeleted && !m.isPoll) SheetAction(Icons.AutoMirrored.Outlined.Send, "Transférer") { actions.startForward(m) }
            if (canEdit) SheetAction(Icons.Outlined.Edit, "Modifier") { actions.edit(m) }
            if (m.isPoll && !m.isDeleted && m.poll?.isClosed == false && (mine || iAmGroupAdmin)) SheetAction(Icons.Outlined.Lock, "Clore le sondage") { actions.closePoll(m) }
            if ((mine || iAmGroupAdmin) && !m.isDeleted) SheetAction(Icons.Outlined.Delete, "Supprimer", danger = true) { actions.delete(m) }
        }
    }
}

@Composable
private fun SheetAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = color)
        Text(label, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun NewPollDialog(draft: PollDraft, actions: ChatActions) {
    AlertDialog(
        onDismissRequest = actions.dismissPoll,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Nouveau sondage", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KInput(draft.question, { actions.updatePoll(draft.copy(question = it)) }, placeholder = "Question")
                draft.options.forEachIndexed { i, o ->
                    KInput(o, { v -> actions.updatePoll(draft.copy(options = draft.options.toMutableList().also { it[i] = v })) }, placeholder = "Option ${i + 1}")
                }
                KButton("Ajouter une option", { actions.updatePoll(draft.copy(options = draft.options + "")) }, variant = KButtonVariant.Ghost, size = KButtonSize.Sm)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Plusieurs réponses", Modifier.weight(1f))
                    Switch(draft.allowMultiple, { actions.updatePoll(draft.copy(allowMultiple = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sondage anonyme")
                        Text(
                            if (draft.anonymous) "Personne ne voit qui a répondu quoi." else "Tout le monde voit qui a répondu, et qui n'a pas répondu.",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(draft.anonymous, { actions.updatePoll(draft.copy(anonymous = it)) })
                }
                Text("Se termine", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf<Pair<String, Int?>>("Jamais" to null, "24 h" to 24, "3 jours" to 72, "7 jours" to 168).forEach { (label, hours) ->
                        FilterChip(selected = draft.closesInHours == hours, onClick = { actions.updatePoll(draft.copy(closesInHours = hours)) }, label = { Text(label, fontSize = 12.sp) })
                    }
                }
            }
        },
        confirmButton = { KButton("Envoyer", actions.sendPoll, enabled = draft.valid) },
        dismissButton = { KButton("Annuler", actions.dismissPoll, variant = KButtonVariant.Ghost) },
    )
}

@Composable
fun MembersDialog(members: List<ChatMember>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Membres (${members.size})", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                members.forEach { m ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        com.mirage.bob1.ui.components.Bob1Avatar(com.mirage.bob1.ui.components.initialsOf(m.name), m.avatarMediaId, dev.kindling.core.components.ui.avatar.KAvatarSize.Sm)
                        Text(m.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        if (m.isAdmin) Text("admin", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = { KButton("Fermer", onDismiss) },
    )
}

/** Who answered what in a public poll, and who has not answered yet (the members of the conversation). */
@Composable
fun VotersDialog(message: ChatMessage, members: List<ChatMember>, me: String, onDismiss: () -> Unit) {
    val poll = message.poll ?: return
    val names = members.associate { it.userId to it.name }
    val answered = poll.options.flatMap { it.voterIds }.toSet()
    val silent = members.filter { it.userId !in answered }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(poll.question, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                poll.options.forEach { o ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${o.text} (${o.voteCount})", fontWeight = FontWeight.SemiBold)
                        if (o.voterIds.isEmpty()) Text("Personne", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        o.voterIds.forEach { id -> Text(if (id == me) "Toi" else names[id] ?: "Ancien membre", fontSize = 13.sp) }
                    }
                }
                if (members.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Pas encore répondu (${silent.size})", fontWeight = FontWeight.SemiBold)
                    if (silent.isEmpty()) Text("Tout le monde a répondu.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    silent.forEach { m -> Text(if (m.userId == me) "Toi" else m.name, fontSize = 13.sp) }
                }
            }
        },
        confirmButton = { KButton("Fermer", onDismiss) },
    )
}

/** Where to send a copy of the message: conversations and/or people (up to 10). A direct chat is opened for a person. */
@Composable
fun ForwardDialog(f: ForwardState, actions: ChatActions) {
    AlertDialog(
        onDismissRequest = actions.cancelForward,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Transférer à…", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(f.message.body?.takeIf { it.isNotBlank() } ?: if (f.message.attachments.isNotEmpty()) "${f.message.attachments.size} pièce(s) jointe(s)" else "",
                    fontSize = 12.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                KInput(f.search, actions.forwardSearch, placeholder = "Rechercher")
                Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (f.loading) Text("Chargement…", fontSize = 13.sp)
                    f.shownConversations.forEach { c ->
                        ForwardRow("c:${c.id}", f, actions) {
                            if (c.isGroup) com.mirage.bob1.ui.components.GroupAvatar(c.pictureMediaId, dev.kindling.core.components.ui.avatar.KAvatarSize.Sm)
                            else com.mirage.bob1.ui.components.Bob1Avatar(com.mirage.bob1.ui.components.initialsOf(c.title), c.pictureMediaId, dev.kindling.core.components.ui.avatar.KAvatarSize.Sm)
                            Text(c.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                    if (f.shownContacts.isNotEmpty()) Text("Autres personnes", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    f.shownContacts.forEach { c ->
                        ForwardRow("u:${c.userId}", f, actions) {
                            com.mirage.bob1.ui.components.Bob1Avatar(com.mirage.bob1.ui.components.initialsOf(c.name), c.avatarMediaId, dev.kindling.core.components.ui.avatar.KAvatarSize.Sm)
                            Text(c.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
                if (f.selected.size >= ForwardState.MAX_FORWARD_TARGETS) Text("10 destinataires au maximum", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { KButton("Envoyer (${f.selected.size})", actions.confirmForward, enabled = f.canSend, isLoading = f.busy) },
        dismissButton = { KButton("Annuler", actions.cancelForward, variant = KButtonVariant.Ghost) },
    )
}

@Composable
private fun ForwardRow(key: String, f: ForwardState, actions: ChatActions, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { actions.toggleForward(key) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
        Checkbox(checked = key in f.selected, onCheckedChange = { actions.toggleForward(key) })
    }
}
