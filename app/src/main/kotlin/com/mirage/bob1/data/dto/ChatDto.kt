package com.mirage.bob1.data.dto

import com.mirage.bob1.domain.model.*
import kotlinx.serialization.Serializable

@Serializable
data class ConversationDto(
    val id: String,
    val kind: String,
    val title: String = "",
    val teamId: String? = null,
    val otherUserId: String? = null,
    val memberCount: Int = 0,
    val lastMessagePreview: String? = null,
    val lastMessageSenderId: String? = null,
    val lastMessageAtUtc: String? = null,
    val unreadCount: Int = 0,
    val isMuted: Boolean = false,
    val iAmAdmin: Boolean = false,
) {
    fun toDomain() = Conversation(
        id, if (kind == "Group") ConversationKind.Group else ConversationKind.Direct, title, teamId, otherUserId, memberCount,
        lastMessagePreview, lastMessageSenderId, lastMessageAtUtc?.let(::parseUtc), unreadCount, isMuted, iAmAdmin,
    )
}

@Serializable data class ChatMemberDto(val userId: String, val name: String, val isAdmin: Boolean = false) {
    fun toDomain() = ChatMember(userId, name, isAdmin)
}

@Serializable
data class ConversationDetailDto(val conversation: ConversationDto, val members: List<ChatMemberDto> = emptyList()) {
    fun toDomain() = ConversationDetail(conversation.toDomain(), members.map { it.toDomain() })
}

@Serializable data class ChatContactDto(val userId: String, val name: String) { fun toDomain() = ChatContact(userId, name) }

@Serializable data class ChatReactionDto(val emoji: String, val userIds: List<String> = emptyList())

@Serializable
data class LinkPreviewDto(val url: String, val title: String? = null, val description: String? = null, val imageUrl: String? = null, val siteName: String? = null)

@Serializable data class PollOptionDto(val id: String, val text: String, val voterIds: List<String> = emptyList())

@Serializable
data class PollDto(
    val question: String,
    val allowMultiple: Boolean = false,
    val closesAtUtc: String? = null,
    val isClosed: Boolean = false,
    val options: List<PollOptionDto> = emptyList(),
)

@Serializable data class ChatReplyDto(val id: String, val senderUserId: String, val body: String? = null, val isDeleted: Boolean = false)

@Serializable
data class ChatMessageDto(
    val id: String,
    val conversationId: String,
    val senderUserId: String,
    val senderName: String = "",
    val body: String? = null,
    val replyToId: String? = null,
    val replyTo: ChatReplyDto? = null,
    val createdAtUtc: String,
    val editedAtUtc: String? = null,
    val isDeleted: Boolean = false,
    val preview: LinkPreviewDto? = null,
    val reactions: List<ChatReactionDto> = emptyList(),
    val poll: PollDto? = null,
) {
    fun toDomain() = ChatMessage(
        id, conversationId, senderUserId, senderName, body, replyToId,
        replyTo?.let { ChatReply(it.id, it.senderUserId, it.body, it.isDeleted) },
        parseUtc(createdAtUtc), editedAtUtc?.let(::parseUtc), isDeleted,
        preview?.let { LinkPreview(it.url, it.title, it.description, it.imageUrl, it.siteName) },
        reactions.map { ChatReaction(it.emoji, it.userIds) },
        poll?.let { p -> Poll(p.question, p.allowMultiple, p.closesAtUtc?.let(::parseUtc), p.isClosed, p.options.map { PollOption(it.id, it.text, it.voterIds) }) },
    )
}

// ── Requests ──
@Serializable data class ConversationQueryDto(val search: String? = null, val skip: Int? = null, val take: Int? = null)
@Serializable data class MessagesQueryDto(val beforeUtc: String? = null, val afterUtc: String? = null, val take: Int? = null)
@Serializable data class DirectRequestDto(val userId: String)
@Serializable data class GroupRequestDto(val title: String, val memberIds: List<String>)
@Serializable data class TitleRequestDto(val title: String)
@Serializable data class MembersRequestDto(val userIds: List<String>)
@Serializable data class MuteRequestDto(val muted: Boolean)
@Serializable data class TextRequestDto(val body: String, val replyToId: String? = null)
@Serializable data class EditRequestDto(val body: String)
@Serializable data class ReactionRequestDto(val emoji: String)
@Serializable data class VoteRequestDto(val optionIds: List<String>)
@Serializable data class PollRequestDto(val question: String, val options: List<String>, val allowMultiple: Boolean, val closesAtUtc: String? = null)
@Serializable data class IdResponseDto(val id: String)
