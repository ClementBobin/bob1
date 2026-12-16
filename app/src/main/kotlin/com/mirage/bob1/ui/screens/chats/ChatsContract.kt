package com.mirage.bob1.ui.screens.chats

import com.mirage.bob1.domain.model.Conversation

data class ChatsState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val conversations: List<Conversation> = emptyList(),
    val unread: Int = 0,
) {
    val totalUnread get() = conversations.sumOf { if (it.isMuted) 0 else it.unreadCount }
}

data class ChatsActions(
    val load: () -> Unit,
    val pull: () -> Unit,
    val refreshSilently: () -> Unit,
    val open: (Conversation) -> Unit,
    val newChat: () -> Unit,
)
