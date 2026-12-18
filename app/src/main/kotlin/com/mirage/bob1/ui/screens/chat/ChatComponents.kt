package com.mirage.bob1.ui.screens.chat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import coil3.compose.AsyncImage
import com.mirage.bob1.domain.model.Attachment
import com.mirage.bob1.ui.components.Bob1Avatar
import com.mirage.bob1.ui.components.initialsOf
import com.mirage.bob1.ui.core.mediaUrl
import dev.kindling.core.components.ui.avatar.KAvatarSize
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirage.bob1.domain.model.ChatMessage
import com.mirage.bob1.domain.model.ChatReaction
import com.mirage.bob1.domain.model.LinkPreview
import com.mirage.bob1.domain.model.Poll
import com.mirage.bob1.ui.core.formatShort
import com.mirage.bob1.ui.core.formatTime

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: ChatMessage,
    me: String,
    showSender: Boolean,
    onLongPress: () -> Unit,
    onReact: (String) -> Unit,
    onVote: (String) -> Unit,
    onShowVoters: () -> Unit,
    onOpenAttachment: (Attachment) -> Unit,
) {
    val mine = message.senderId == me
    val bubble = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val onBubble = if (mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val shape = RoundedCornerShape(16.dp, 16.dp, if (mine) 4.dp else 16.dp, if (mine) 16.dp else 4.dp)

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom,
    ) {
      // In a group, the picture (or initials) of the person who wrote it.
      if (showSender && !mine) {
          Bob1Avatar(initialsOf(message.senderName), message.senderAvatarMediaId, KAvatarSize.Sm)
          Spacer(Modifier.width(6.dp))
      }
      Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
        Column(
            Modifier.widthIn(max = 300.dp).clip(shape).background(bubble)
                .combinedClickable(onClick = {}, onLongClick = onLongPress).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (message.isForwarded && !message.isDeleted) Text("↪ Transféré", fontSize = 11.sp, fontStyle = FontStyle.Italic, color = onBubble.copy(alpha = .6f))
            if (showSender && !mine) Text(message.senderName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            message.replyTo?.let { r ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(onBubble.copy(alpha = .08f)).padding(8.dp),
                ) {
                    Text(if (r.isDeleted) "Message supprimé" else r.body.orEmpty(), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = onBubble.copy(alpha = .8f))
                }
            }
            when {
                message.isDeleted -> Text("Message supprimé", fontSize = 14.sp, fontStyle = FontStyle.Italic, color = onBubble.copy(alpha = .6f))
                message.poll != null -> PollCard(message, onVote, onShowVoters)
                else -> {
                    if (message.attachments.isNotEmpty()) AttachmentGrid(message.attachments, onOpenAttachment)
                    if (!message.body.isNullOrBlank()) Text(message.body, color = onBubble)
                    message.preview?.let { LinkPreviewCard(it) }
                }
            }
            Text(
                (message.createdAt.formatTime()) + if (message.editedAt != null) " · modifié" else "",
                fontSize = 10.sp, color = onBubble.copy(alpha = .6f), modifier = Modifier.align(Alignment.End),
            )
        }
        if (message.reactions.isNotEmpty() && !message.isDeleted) ReactionChips(message.reactions, me, onReact)
      }
    }
}

/** Pictures and GIFs are shown in the message (a GIF moves), a video shows its first frame, a file is a line. */
@Composable
private fun AttachmentGrid(attachments: List<Attachment>, onOpen: (Attachment) -> Unit) {
    val media = attachments.filter { it.isImage || it.isVideo }
    val files = attachments.filterNot { it.isImage || it.isVideo }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        media.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { a ->
                    val single = media.size == 1
                    Box(
                        Modifier.then(if (single) Modifier.widthIn(max = 260.dp).heightIn(max = 300.dp) else Modifier.size(128.dp))
                            .clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface).clickable { onOpen(a) },
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = mediaUrl(a.mediaId), contentDescription = a.fileName,
                            contentScale = if (single) ContentScale.Fit else ContentScale.Crop,
                            modifier = if (single) Modifier.widthIn(min = 120.dp, max = 260.dp) else Modifier.fillMaxSize(),
                        )
                        if (a.isVideo) Icon(Icons.Filled.PlayCircle, "Lire la vidéo", Modifier.size(44.dp), tint = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
        }
        files.forEach { f ->
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = .7f)).clickable { onOpen(f) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Column {
                    Text(f.fileName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                    Text(sizeLabel(f.sizeBytes), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun sizeLabel(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f Mo".format(bytes / 1_048_576.0)
    bytes >= 1024 -> "${bytes / 1024} Ko"
    else -> "$bytes o"
}

/**
 * A video opens in the phone's player. A file is a download: the browser fetches it (the server sends it as an attachment) and the
 * person opens it from there with whatever app handles its type (Word, Excel, a PDF reader, a zip tool…).
 */
fun openAttachmentExternally(context: android.content.Context, a: Attachment) {
    val url = mediaUrl(a.mediaId) ?: return
    val uri = android.net.Uri.parse(url)
    val typed = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
        setDataAndType(uri, a.contentType.ifBlank { "*/*" })
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val plain = android.content.Intent(android.content.Intent.ACTION_VIEW, uri).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(if (a.isVideo) typed else plain) }
        .onFailure { runCatching { context.startActivity(plain) } }
}

@Composable
private fun ReactionChips(reactions: List<ChatReaction>, me: String, onReact: (String) -> Unit) {
    Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        reactions.forEach { r ->
            val mine = me in r.userIds
            Row(
                Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (mine) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
                    .border(1.dp, if (mine) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable { onReact(r.emoji) }.padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(r.emoji, fontSize = 13.sp)
                if (r.userIds.size > 1) Text(r.userIds.size.toString(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LinkPreviewCard(p: LinkPreview) {
    val uri = LocalUriHandler.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = .7f))
            .clickable { runCatching { uri.openUri(p.url) } }.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        p.imageUrl?.let { AsyncImage(model = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp).clip(RoundedCornerShape(8.dp))) }
        p.siteName?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        p.title?.let { Text(it, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface) }
        p.description?.let { Text(it, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun PollCard(message: ChatMessage, onVote: (String) -> Unit, onShowVoters: () -> Unit) {
    val poll: Poll = message.poll ?: return
    val voters = poll.totalVoters.coerceAtLeast(1)
    Column(Modifier.widthIn(min = 220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("📊 " + poll.question, fontWeight = FontWeight.Bold)
        Text(
            when {
                poll.isClosed -> "Sondage terminé"
                poll.allowMultiple -> "Plusieurs réponses possibles"
                else -> "Une seule réponse"
            } + if (poll.isAnonymous) " · anonyme" else "",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        poll.options.forEach { o ->
            val mine = o.id in poll.myOptionIds
            val share = o.voteCount.toFloat() / voters
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(enabled = !poll.isClosed) { onVote(o.id) }
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = .6f)).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (mine) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, Modifier.size(18.dp),
                        tint = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(o.text, Modifier.weight(1f), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(o.voteCount.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                LinearProgressIndicator(progress = { share }, Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)))
            }
        }
        Text("${poll.totalVoters} votant(s)" + (poll.closesAt?.takeIf { !poll.isClosed }?.let { " · clôture ${it.formatShort()}" } ?: ""), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // A public poll shows who answered (and who did not); an anonymous one only counts.
        if (!poll.isAnonymous) TextButton(onClick = onShowVoters, contentPadding = PaddingValues(0.dp)) { Text("Qui a répondu ?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
    }
}
