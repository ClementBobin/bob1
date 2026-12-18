package com.mirage.bob1.data.repository

import com.mirage.bob1.data.dto.PollRequestDto
import com.mirage.bob1.data.remote.ChatAPI
import com.mirage.bob1.data.remote.apiCall
import com.mirage.bob1.domain.model.*
import com.mirage.bob1.domain.repository.ChatRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ChatRepositoryImpl @Inject constructor(private val api: ChatAPI) : ChatRepository {
    override suspend fun conversations(search: String?) = apiCall { api.conversations(search).items.map { it.toDomain() } }
    override suspend fun conversation(id: String) = apiCall { api.conversation(id).toDomain() }
    override suspend fun contacts() = apiCall { api.contacts().map { it.toDomain() } }
    override suspend fun openDirect(userId: String) = apiCall { api.openDirect(userId).id }
    override suspend fun createGroup(title: String, memberIds: List<String>) = apiCall { api.createGroup(title, memberIds).id }
    override suspend fun syncTeamGroup(teamId: String) = apiCall { api.syncTeamGroup(teamId).id }
    override suspend fun rename(id: String, title: String) = apiCall { api.rename(id, title) }
    override suspend fun addMembers(id: String, userIds: List<String>) = apiCall { api.addMembers(id, userIds) }
    override suspend fun removeMember(id: String, userId: String) = apiCall { api.removeMember(id, userId) }
    override suspend fun leave(id: String) = apiCall { api.leave(id) }
    override suspend fun mute(id: String, muted: Boolean) = apiCall { api.mute(id, muted) }
    override suspend fun markRead(id: String) = apiCall { api.markRead(id) }

    override suspend fun messages(conversationId: String, before: Instant?, after: Instant?, take: Int) =
        apiCall { api.messages(conversationId, before?.toString(), after?.toString(), take).map { it.toDomain() } }

    override suspend fun send(conversationId: String, body: String?, replyToId: String?, attachmentIds: List<String>) =
        apiCall { api.send(conversationId, body, replyToId, attachmentIds).toDomain() }

    override suspend fun setPicture(id: String, mediaId: String?) = apiCall { api.setPicture(id, mediaId) }

    override suspend fun sendPoll(conversationId: String, question: String, options: List<String>, allowMultiple: Boolean, anonymous: Boolean, closesAt: Instant?) =
        apiCall { api.sendPoll(conversationId, PollRequestDto(question, options, allowMultiple, anonymous, closesAt?.toString())).toDomain() }

    override suspend fun edit(messageId: String, body: String) = apiCall { api.edit(messageId, body) }
    override suspend fun forward(messageId: String, conversationIds: List<String>, userIds: List<String>) = apiCall { api.forward(messageId, conversationIds, userIds) }
    override suspend fun delete(messageId: String) = apiCall { api.delete(messageId) }
    override suspend fun react(messageId: String, emoji: String) = apiCall { api.react(messageId, emoji) }
    override suspend fun removeReaction(messageId: String) = apiCall { api.removeReaction(messageId) }
    override suspend fun vote(messageId: String, optionIds: List<String>) = apiCall { api.vote(messageId, optionIds) }
    override suspend fun closePoll(messageId: String) = apiCall { api.closePoll(messageId) }
}
