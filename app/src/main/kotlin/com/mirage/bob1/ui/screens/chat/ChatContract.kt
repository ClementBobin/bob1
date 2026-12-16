package com.mirage.bob1.ui.screens.chat

import com.mirage.bob1.domain.model.ChatMessage
import com.mirage.bob1.domain.model.ConversationDetail

data class PollDraft(
    val question: String = "",
    val options: List<String> = listOf("", ""),
    val allowMultiple: Boolean = false,
    /** Hours from now, or null for no closing date. */
    val closesInHours: Int? = null,
) {
    val cleanOptions get() = options.map { it.trim() }.filter { it.isNotEmpty() }
    val valid get() = question.isNotBlank() && cleanOptions.size >= 2 && cleanOptions.distinctBy { it.lowercase() }.size == cleanOptions.size
}

data class ChatState(
    val loading: Boolean = true,
    val error: String? = null,
    val me: String = "",
    val detail: ConversationDetail? = null,
    /** Newest first (the list is displayed from the bottom). */
    val messages: List<ChatMessage> = emptyList(),
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val draft: String = "",
    val sending: Boolean = false,
    val replyTo: ChatMessage? = null,
    val editing: ChatMessage? = null,
    /** The message whose action sheet is open. */
    val selected: ChatMessage? = null,
    val pollDraft: PollDraft? = null,
    val showMembers: Boolean = false,
    val confirmLeave: Boolean = false,
) {
    val title get() = detail?.conversation?.title.orEmpty()
    val isGroup get() = detail?.conversation?.isGroup == true
    val iAmGroupAdmin get() = detail?.conversation?.iAmAdmin == true
    val subtitle get() = detail?.conversation?.takeIf { it.isGroup }?.let { "${it.memberCount} membres" }
    val canSend get() = draft.isNotBlank() && !sending
}

data class ChatActions(
    val back: () -> Unit,
    val retry: () -> Unit,
    val onDraft: (String) -> Unit,
    val send: () -> Unit,
    val loadMore: () -> Unit,
    val select: (ChatMessage?) -> Unit,
    val react: (ChatMessage, String) -> Unit,
    val reply: (ChatMessage) -> Unit,
    val cancelReply: () -> Unit,
    val edit: (ChatMessage) -> Unit,
    val cancelEdit: () -> Unit,
    val delete: (ChatMessage) -> Unit,
    val vote: (ChatMessage, String) -> Unit,
    val closePoll: (ChatMessage) -> Unit,
    val openPollDialog: () -> Unit,
    val updatePoll: (PollDraft) -> Unit,
    val dismissPoll: () -> Unit,
    val sendPoll: () -> Unit,
    val toggleMute: () -> Unit,
    val showMembers: (Boolean) -> Unit,
    val askLeave: (Boolean) -> Unit,
    val leave: () -> Unit,
)
