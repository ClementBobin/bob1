package com.mirage.bob1.ui.screens.chat

import android.net.Uri
import com.mirage.bob1.domain.model.Attachment
import com.mirage.bob1.domain.model.ChatContact
import com.mirage.bob1.domain.model.ChatMessage
import com.mirage.bob1.domain.model.Conversation
import com.mirage.bob1.domain.model.ConversationDetail

data class PollDraft(
    val question: String = "",
    val options: List<String> = listOf("", ""),
    val allowMultiple: Boolean = false,
    /** Anonymous: nobody sees who answered what. Otherwise everybody sees who answered (and who did not). */
    val anonymous: Boolean = false,
    /** Hours from now, or null for no closing date. */
    val closesInHours: Int? = null,
) {
    val cleanOptions get() = options.map { it.trim() }.filter { it.isNotEmpty() }
    val valid get() = question.isNotBlank() && cleanOptions.size >= 2 && cleanOptions.distinctBy { it.lowercase() }.size == cleanOptions.size
}

/** Something chosen to be sent with the message (uploaded when the person taps send). */
data class PendingAttachment(val id: String, val uri: Uri, val name: String, val mime: String) {
    val isImage get() = mime.startsWith("image/")
    val isVideo get() = mime.startsWith("video/")
}

/** Choosing where to send a copy of a message: my conversations, and people I have no chat with yet. */
data class ForwardState(
    val message: ChatMessage,
    val loading: Boolean = true,
    val conversations: List<Conversation> = emptyList(),
    val contacts: List<ChatContact> = emptyList(),
    val search: String = "",
    /** "c:<conversationId>" or "u:<userId>". */
    val selected: Set<String> = emptySet(),
    val busy: Boolean = false,
) {
    val shownConversations get() = conversations.filter { search.isBlank() || it.title.contains(search, ignoreCase = true) }
    /** People who already have a direct chat with me are listed as that conversation. */
    val shownContacts get() = contacts.filter { c -> conversations.none { it.otherUserId == c.userId } && (search.isBlank() || c.name.contains(search, ignoreCase = true)) }
    val canSend get() = selected.isNotEmpty() && selected.size <= MAX_FORWARD_TARGETS && !busy

    companion object { const val MAX_FORWARD_TARGETS = 10 }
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
    val pending: List<PendingAttachment> = emptyList(),
    val forward: ForwardState? = null,
    /** The picture shown full screen. */
    val viewer: Attachment? = null,
    val replyTo: ChatMessage? = null,
    val editing: ChatMessage? = null,
    /** The message whose action sheet is open. */
    val selected: ChatMessage? = null,
    val pollDraft: PollDraft? = null,
    /** The poll whose voters are shown (never an anonymous one). */
    val votersFor: ChatMessage? = null,
    val showMembers: Boolean = false,
    val confirmLeave: Boolean = false,
) {
    val title get() = detail?.conversation?.title.orEmpty()
    val isGroup get() = detail?.conversation?.isGroup == true
    val iAmGroupAdmin get() = detail?.conversation?.iAmAdmin == true
    val subtitle get() = detail?.conversation?.takeIf { it.isGroup }?.let { "${it.memberCount} membres" }
    val canSend get() = (draft.isNotBlank() || pending.isNotEmpty()) && !sending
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
    val showVoters: (ChatMessage?) -> Unit,
    val attach: (List<Uri>) -> Unit,
    val removePending: (String) -> Unit,
    val openViewer: (Attachment?) -> Unit,
    val setGroupPicture: (Uri?) -> Unit,
    val startForward: (ChatMessage) -> Unit,
    val forwardSearch: (String) -> Unit,
    val toggleForward: (String) -> Unit,
    val confirmForward: () -> Unit,
    val cancelForward: () -> Unit,
    val toggleMute: () -> Unit,
    val showMembers: (Boolean) -> Unit,
    val askLeave: (Boolean) -> Unit,
    val leave: () -> Unit,
)
