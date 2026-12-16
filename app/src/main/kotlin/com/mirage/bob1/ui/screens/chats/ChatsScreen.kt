package com.mirage.bob1.ui.screens.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mirage.bob1.domain.model.Conversation
import com.mirage.bob1.ui.components.*
import com.mirage.bob1.ui.core.formatShort
import com.mirage.bob1.ui.core.formatTime
import com.mirage.bob1.ui.core.navigation.rememberUiEventHandler
import com.mirage.bob1.ui.core.toLocalDate
import dev.kindling.compose.KScreen
import dev.kindling.core.components.ui.avatar.KAvatarSize
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate

private const val REFRESH_MS = 8_000L

@Composable
fun ChatsScreen(navController: NavController, viewModel: ChatsViewModel = hiltViewModel()) {
    val handle = rememberUiEventHandler()
    KScreen(viewModel = viewModel, navController = navController, onEvent = { _, _, e -> handle(e) }) { state, vm ->
        // Poll while the list is on screen (it leaves the composition when the tab changes).
        LaunchedEffect(Unit) { while (true) { delay(REFRESH_MS); vm.refreshSilently() } }
        ChatsContent(state, ChatsActions(vm::load, vm::pull, vm::refreshSilently, vm::open, vm::newChat))
    }
}

@Composable
fun ChatsContent(state: ChatsState, actions: ChatsActions) {
    Column(Modifier.fillMaxSize()) {
        Bob1TopBar(title = "Messages", actions = {
            IconButton(onClick = actions.newChat) { Icon(Icons.Outlined.Edit, contentDescription = "Nouveau message") }
        })
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error, onRetry = { actions.load() })
            else -> PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = actions.pull, modifier = Modifier.fillMaxSize()) {
                if (state.conversations.isEmpty()) {
                    EmptyBox(Icons.Outlined.ChatBubbleOutline, "Aucune conversation", "Écris à un coéquipier ou à ton coach avec le bouton en haut à droite.")
                } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(state.conversations, key = { it.id }) { c -> ConversationRow(c) { actions.open(c) } }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(c: Conversation, onClick: () -> Unit) {
    val unread = c.unreadCount > 0 && !c.isMuted
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (c.isGroup) Box(
            Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Groups, null, tint = MaterialTheme.colorScheme.onSecondaryContainer) }
        else PersonAvatar(c.title.split(' ').take(2).joinToString("") { it.take(1) }.uppercase().ifBlank { "?" }, KAvatarSize.Default)

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(c.title, Modifier.weight(1f, fill = false), fontWeight = if (unread) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.isMuted) Icon(Icons.Outlined.NotificationsOff, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                c.lastMessagePreview ?: "Aucun message", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp,
                color = if (unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            c.lastMessageAt?.let { Text(it.label(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (unread) Badge { Text(if (c.unreadCount > 99) "99+" else c.unreadCount.toString()) }
        }
    }
}

/** Today: the hour; otherwise the short date. */
private fun Instant.label(): String = if (toLocalDate() == LocalDate.now()) formatTime() else formatShort().substringBefore(" ·")
