package com.mirage.bob1.domain.repository

import com.mirage.bob1.domain.model.*
import java.time.Instant

/** Network-only (no Room cache yet); the open conversation is kept fresh by polling, pushes wake the app. */
interface ChatRepository {
    suspend fun conversations(search: String? = null): Result<List<Conversation>>
    suspend fun conversation(id: String): Result<ConversationDetail>
    suspend fun contacts(): Result<List<ChatContact>>
    suspend fun openDirect(userId: String): Result<String>
    suspend fun createGroup(title: String, memberIds: List<String>): Result<String>
    suspend fun syncTeamGroup(teamId: String): Result<String>
    suspend fun rename(id: String, title: String): Result<Unit>
    suspend fun addMembers(id: String, userIds: List<String>): Result<Unit>
    suspend fun removeMember(id: String, userId: String): Result<Unit>
    suspend fun leave(id: String): Result<Unit>
    suspend fun mute(id: String, muted: Boolean): Result<Unit>
    suspend fun markRead(id: String): Result<Unit>
    /** Newest first. */
    suspend fun messages(conversationId: String, before: Instant? = null, after: Instant? = null, take: Int = 50): Result<List<ChatMessage>>
    suspend fun send(conversationId: String, body: String, replyToId: String? = null): Result<ChatMessage>
    suspend fun sendPoll(conversationId: String, question: String, options: List<String>, allowMultiple: Boolean, closesAt: Instant?): Result<ChatMessage>
    suspend fun edit(messageId: String, body: String): Result<Unit>
    suspend fun delete(messageId: String): Result<Unit>
    suspend fun react(messageId: String, emoji: String): Result<Unit>
    suspend fun removeReaction(messageId: String): Result<Unit>
    suspend fun vote(messageId: String, optionIds: List<String>): Result<Unit>
    suspend fun closePoll(messageId: String): Result<Unit>
}
