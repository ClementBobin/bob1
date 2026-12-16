package com.mirage.bob1.domain.model

import java.time.Instant

enum class ConversationKind { Direct, Group }

data class Conversation(
    val id: String,
    val kind: ConversationKind,
    /** For a direct chat: the other person's name. */
    val title: String,
    val teamId: String?,
    val otherUserId: String?,
    val memberCount: Int,
    val lastMessagePreview: String?,
    val lastMessageSenderId: String?,
    val lastMessageAt: Instant?,
    val unreadCount: Int,
    val isMuted: Boolean,
    val iAmAdmin: Boolean,
) {
    val isGroup get() = kind == ConversationKind.Group
}

data class ChatMember(val userId: String, val name: String, val isAdmin: Boolean)

data class ConversationDetail(val conversation: Conversation, val members: List<ChatMember>)

data class ChatContact(val userId: String, val name: String)

data class ChatReaction(val emoji: String, val userIds: List<String>)

data class LinkPreview(val url: String, val title: String?, val description: String?, val imageUrl: String?, val siteName: String?)

data class PollOption(val id: String, val text: String, val voterIds: List<String>)

data class Poll(
    val question: String,
    val allowMultiple: Boolean,
    val closesAt: Instant?,
    val isClosed: Boolean,
    val options: List<PollOption>,
) {
    val totalVoters get() = options.flatMap { it.voterIds }.toSet().size
}

data class ChatReply(val id: String, val senderId: String, val body: String?, val isDeleted: Boolean)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val body: String?,
    val replyToId: String?,
    val replyTo: ChatReply?,
    val createdAt: Instant,
    val editedAt: Instant?,
    val isDeleted: Boolean,
    val preview: LinkPreview?,
    val reactions: List<ChatReaction>,
    val poll: Poll?,
) {
    val isPoll get() = poll != null
    fun myReaction(me: String): String? = reactions.firstOrNull { me in it.userIds }?.emoji
}
