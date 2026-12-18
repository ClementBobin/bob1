package com.mirage.bob1.data.remote

import com.mirage.bob1.data.dto.*
import com.mirage.bob1.di.AuthenticatedClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import javax.inject.Inject

internal class ChatAPI @Inject constructor(@AuthenticatedClient private val client: HttpClient) {

    /** QUERY /conversations */
    suspend fun conversations(search: String?): PagedDto<ConversationDto> =
        client.query("conversations", ConversationQueryDto(search = search, take = 100)).body()

    suspend fun conversation(id: String): ConversationDetailDto = client.get("conversations/$id").body()

    /** QUERY /contacts */
    suspend fun contacts(): List<ChatContactDto> = client.query("contacts", EmptyQueryDto()).body()

    suspend fun openDirect(userId: String): IdResponseDto = client.post("conversations/direct") { setBodyJson(DirectRequestDto(userId)) }.ok().body()

    suspend fun createGroup(title: String, memberIds: List<String>): IdResponseDto =
        client.post("conversations/groups") { setBodyJson(GroupRequestDto(title, memberIds)) }.ok().body()

    suspend fun syncTeamGroup(teamId: String): IdResponseDto = client.post("conversations/team/$teamId").ok().body()

    suspend fun rename(id: String, title: String) { client.put("conversations/$id") { setBodyJson(TitleRequestDto(title)) }.ok() }
    suspend fun addMembers(id: String, userIds: List<String>) { client.post("conversations/$id/members") { setBodyJson(MembersRequestDto(userIds)) }.ok() }
    suspend fun removeMember(id: String, userId: String) { client.delete("conversations/$id/members/$userId").ok() }
    suspend fun leave(id: String) { client.post("conversations/$id/leave").ok() }
    suspend fun mute(id: String, muted: Boolean) { client.put("conversations/$id/mute") { setBodyJson(MuteRequestDto(muted)) }.ok() }
    suspend fun markRead(id: String) { client.post("conversations/$id/read").ok() }

    /** QUERY /conversations/{id}/messages: newest first. */
    suspend fun messages(id: String, beforeUtc: String?, afterUtc: String?, take: Int): List<ChatMessageDto> =
        client.query("conversations/$id/messages", MessagesQueryDto(beforeUtc, afterUtc, take)).body()

    suspend fun send(id: String, body: String?, replyToId: String?, attachmentIds: List<String>): ChatMessageDto =
        client.post("conversations/$id/messages") { setBodyJson(TextRequestDto(body, replyToId, attachmentIds)) }.ok().body()

    suspend fun setPicture(id: String, mediaId: String?) { client.put("conversations/$id/picture") { setBodyJson(PictureRequestDto(mediaId)) }.ok() }

    suspend fun sendPoll(id: String, request: PollRequestDto): ChatMessageDto =
        client.post("conversations/$id/polls") { setBodyJson(request) }.ok().body()

    suspend fun edit(messageId: String, body: String) { client.put("messages/$messageId") { setBodyJson(EditRequestDto(body)) }.ok() }
    suspend fun forward(messageId: String, conversationIds: List<String>, userIds: List<String>): Int =
        client.post("messages/$messageId/forward") { setBodyJson(ForwardRequestDto(conversationIds, userIds)) }.ok().body<ForwardResultDto>().sent
    suspend fun delete(messageId: String) { client.delete("messages/$messageId").ok() }
    suspend fun react(messageId: String, emoji: String) { client.put("messages/$messageId/reaction") { setBodyJson(ReactionRequestDto(emoji)) }.ok() }
    suspend fun removeReaction(messageId: String) { client.delete("messages/$messageId/reaction").ok() }
    suspend fun vote(messageId: String, optionIds: List<String>) { client.put("messages/$messageId/votes") { setBodyJson(VoteRequestDto(optionIds)) }.ok() }
    suspend fun closePoll(messageId: String) { client.post("messages/$messageId/close-poll").ok() }
}
