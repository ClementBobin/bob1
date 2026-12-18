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
    /** Direct chat: the other person's picture. Group: the group's picture. Null = initials / icon. */
    val pictureMediaId: String?,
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

/** A file just uploaded (POST /media). */
data class UploadedMedia(val id: String, val kind: String, val fileName: String)

data class ChatMember(val userId: String, val name: String, val isAdmin: Boolean, val avatarMediaId: String? = null)

data class ConversationDetail(val conversation: Conversation, val members: List<ChatMember>)

data class ChatContact(val userId: String, val name: String, val avatarMediaId: String? = null)

data class ChatReaction(val emoji: String, val userIds: List<String>)

data class LinkPreview(val url: String, val title: String?, val description: String?, val imageUrl: String?, val siteName: String?)

/** voterIds is empty in an anonymous poll: only the count is known. */
data class PollOption(val id: String, val text: String, val voteCount: Int, val voterIds: List<String>)

data class Poll(
    val question: String,
    val allowMultiple: Boolean,
    val isAnonymous: Boolean,
    val closesAt: Instant?,
    val isClosed: Boolean,
    val totalVoters: Int,
    val options: List<PollOption>,
    /** My own answer(s): the only vote an anonymous poll reveals to me. */
    val myOptionIds: List<String>,
)

/** A picture, GIF, video or file carried by a message (Media id). */
data class Attachment(val mediaId: String, val kind: String, val contentType: String, val fileName: String, val sizeBytes: Long) {
    val isImage get() = kind == "Image"
    val isVideo get() = kind == "Video"
    val isGif get() = contentType == "image/gif"
}

data class ChatReply(val id: String, val senderId: String, val body: String?, val isDeleted: Boolean)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatarMediaId: String?,
    val body: String?,
    val replyToId: String?,
    val replyTo: ChatReply?,
    val createdAt: Instant,
    val editedAt: Instant?,
    val isDeleted: Boolean,
    /** A copy sent on by the person who wrote it (the original author is not named). */
    val isForwarded: Boolean,
    val preview: LinkPreview?,
    val attachments: List<Attachment>,
    val reactions: List<ChatReaction>,
    val poll: Poll?,
) {
    val isPoll get() = poll != null
    fun myReaction(me: String): String? = reactions.firstOrNull { me in it.userIds }?.emoji
}
