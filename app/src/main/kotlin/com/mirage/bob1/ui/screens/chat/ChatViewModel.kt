package com.mirage.bob1.ui.screens.chat

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.mirage.bob1.domain.model.Attachment
import com.mirage.bob1.ui.core.MediaReader
import kotlinx.coroutines.launch
import java.util.UUID
import androidx.lifecycle.SavedStateHandle
import com.mirage.bob1.domain.model.ChatMessage
import com.mirage.bob1.domain.usecase.*
import com.mirage.bob1.ui.core.Bob1ViewModel
import com.mirage.bob1.ui.core.navigation.ChatDestination
import com.mirage.bob1.ui.core.navigation.GoBack
import com.mirage.bob1.ui.core.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

private const val PAGE = 40
private const val MAX_ATTACHMENTS = 10

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val app: Application,
    savedStateHandle: SavedStateHandle,
    private val getMe: GetMeUseCase,
    private val getConversation: GetConversationUseCase,
    private val getMessages: GetChatMessagesUseCase,
    private val sendMessage: SendChatMessageUseCase,
    private val sendPollUseCase: SendChatPollUseCase,
    private val editMessage: EditChatMessageUseCase,
    private val deleteMessage: DeleteChatMessageUseCase,
    private val reactTo: ReactToMessageUseCase,
    private val voteInPoll: VoteInPollUseCase,
    private val closePollUseCase: ClosePollUseCase,
    private val markRead: MarkChatReadUseCase,
    private val muteChat: MuteChatUseCase,
    private val leaveChat: LeaveChatUseCase,
    private val uploadMedia: UploadMediaUseCase,
    private val setChatPicture: SetChatPictureUseCase,
    private val getConversationList: GetConversationsUseCase,
    private val getChatContacts: GetChatContactsUseCase,
    private val forwardMessage: ForwardMessageUseCase,
) : Bob1ViewModel<ChatState>(ChatState(), app) {

    private val conversationId: String = checkNotNull(savedStateHandle[ChatDestination.ARG])

    init { load() }

    fun load() {
        updateState { copy(loading = true, error = null) }
        call({ getMe() }, onError = {}) { me -> updateState { copy(me = me.id) } }
        call({ getConversation(conversationId) }, onError = { updateState { copy(loading = false, error = it.userMessage()) } }) { d ->
            updateState { copy(detail = d) }
        }
        call({ getMessages(conversationId, null, null, PAGE) }, onError = { updateState { copy(loading = false, error = it.userMessage()) } }) { list ->
            updateState { copy(loading = false, messages = list, hasMore = list.size >= PAGE) }
            markAsRead()
        }
    }

    /** Called every few seconds while the conversation is open: picks up new messages and changes (reactions, votes, edits, previews). */
    fun refreshSilently() {
        if (state.value.loading) return
        call({ getMessages(conversationId, null, null, PAGE) }, onError = {}) { latest ->
            val hadNew = latest.any { n -> state.value.messages.none { it.id == n.id } }
            updateState { copy(messages = merge(messages, latest)) }
            if (hadNew) markAsRead()
        }
    }

    private fun markAsRead() = call({ markRead(conversationId) }, onError = {}) { }

    /** Replaces the messages that came back, keeps the older ones, newest first. */
    private fun merge(current: List<ChatMessage>, latest: List<ChatMessage>): List<ChatMessage> {
        val byId = current.associateBy { it.id }.toMutableMap()
        latest.forEach { byId[it.id] = it }
        return byId.values.sortedByDescending { it.createdAt }
    }

    fun loadMore() {
        val s = state.value
        val oldest = s.messages.lastOrNull() ?: return
        if (!s.hasMore || s.loadingMore) return
        updateState { copy(loadingMore = true) }
        call({ getMessages(conversationId, oldest.createdAt, null, PAGE) }, onError = { updateState { copy(loadingMore = false) } }) { older ->
            updateState { copy(loadingMore = false, messages = merge(messages, older), hasMore = older.size >= PAGE) }
        }
    }

    fun onDraft(value: String) = updateState { copy(draft = value) }

    fun send() {
        val s = state.value
        if (!s.canSend) return
        val text = s.draft.trim()
        val editing = s.editing
        val replyTo = s.replyTo
        val pending = s.pending
        updateState { copy(sending = true, draft = "", editing = null, replyTo = null, pending = emptyList()) }
        val restore: (Throwable) -> Unit = { e ->
            updateState { copy(sending = false, draft = text, editing = editing, replyTo = replyTo, pending = pending) }
            sendError(e)
        }
        if (editing != null) {
            call({ editMessage(editing.id, text) }, onError = restore) { updateState { copy(sending = false) }; refreshSilently() }
            return
        }
        viewModelScope.launch {
            // Pictures, GIFs, videos and files go up first (one by one, in order), then the message carries their ids.
            val ids = mutableListOf<String>()
            for (p in pending) {
                val file = runCatching { MediaReader.read(app, com.mirage.bob1.ui.core.PickedMedia(p.uri, p.name, p.mime)) }.getOrElse { restore(it); return@launch }
                val uploaded = uploadMedia(file.bytes, file.name, file.mime).getOrElse { restore(it); return@launch }
                ids += uploaded.id
            }
            sendMessage(conversationId, text.ifBlank { null }, replyTo?.id, ids).fold(
                onSuccess = { m -> updateState { copy(sending = false, messages = merge(messages, listOf(m))) } },
                onFailure = restore,
            )
        }
    }

    fun attach(uris: List<Uri>) {
        val room = MAX_ATTACHMENTS - state.value.pending.size
        if (room <= 0) { sendInfo("10 pièces jointes au maximum par message"); return }
        val added = uris.take(room).map { uri ->
            val picked = MediaReader.describe(app, uri)
            PendingAttachment(UUID.randomUUID().toString(), uri, picked.name, picked.mime)
        }
        updateState { copy(pending = pending + added, editing = null) }
    }

    fun removePending(id: String) = updateState { copy(pending = pending.filterNot { it.id == id }) }
    fun openViewer(a: Attachment?) = updateState { copy(viewer = a) }

    /** A group admin changes the group's picture (null removes it). */
    fun setGroupPicture(uri: Uri?) {
        if (uri == null) {
            call({ setChatPicture(conversationId, null) }, onError = ::sendError) { reloadDetail() }
            return
        }
        viewModelScope.launch {
            val file = runCatching { MediaReader.read(app, MediaReader.describe(app, uri), MediaReader.AVATAR_SIDE) }.getOrElse { sendError(it); return@launch }
            val uploaded = uploadMedia(file.bytes, file.name, file.mime).getOrElse { sendError(it); return@launch }
            setChatPicture(conversationId, uploaded.id).fold(onSuccess = { reloadDetail() }, onFailure = ::sendError)
        }
    }

    private fun reloadDetail() = call({ getConversation(conversationId) }, onError = {}) { d -> updateState { copy(detail = d) } }

    // ---- Forward ----

    fun startForward(m: ChatMessage) {
        updateState { copy(selected = null, forward = ForwardState(m)) }
        call({ getConversationList() }, onError = { updateState { copy(forward = null) }; sendError(it) }) { list ->
            updateState { copy(forward = forward?.copy(loading = false, conversations = list)) }
        }
        call({ getChatContacts() }, onError = {}) { list -> updateState { copy(forward = forward?.copy(contacts = list)) } }
    }

    fun forwardSearch(q: String) = updateState { copy(forward = forward?.copy(search = q)) }

    fun toggleForward(key: String) = updateState {
        val f = forward ?: return@updateState this
        if (key !in f.selected && f.selected.size >= ForwardState.MAX_FORWARD_TARGETS) return@updateState this
        copy(forward = f.copy(selected = if (key in f.selected) f.selected - key else f.selected + key))
    }

    fun cancelForward() = updateState { copy(forward = null) }

    fun confirmForward() {
        val f = state.value.forward?.takeIf { it.canSend } ?: return
        updateState { copy(forward = f.copy(busy = true)) }
        val conversations = f.selected.filter { it.startsWith("c:") }.map { it.removePrefix("c:") }
        val people = f.selected.filter { it.startsWith("u:") }.map { it.removePrefix("u:") }
        call({ forwardMessage(f.message.id, conversations, people) }, onError = { updateState { copy(forward = f.copy(busy = false)) }; sendError(it) }) {
            updateState { copy(forward = null) }
            sendInfo("Message transféré")
            refreshSilently()
        }
    }

    fun select(m: ChatMessage?) = updateState { copy(selected = m) }

    fun react(m: ChatMessage, emoji: String) {
        updateState { copy(selected = null) }
        call({ reactTo(m.id, emoji) }, onError = ::sendError) { refreshSilently() }
    }

    fun reply(m: ChatMessage) = updateState { copy(replyTo = m, editing = null, selected = null) }
    fun cancelReply() = updateState { copy(replyTo = null) }
    fun edit(m: ChatMessage) = updateState { copy(editing = m, replyTo = null, draft = m.body.orEmpty(), selected = null) }
    fun cancelEdit() = updateState { copy(editing = null, draft = "") }

    fun delete(m: ChatMessage) {
        updateState { copy(selected = null) }
        call({ deleteMessage(m.id) }, onError = ::sendError) { refreshSilently() }
    }

    /** Single choice: tap = my answer (tap again removes it). Multiple choice: tap toggles that option. */
    fun vote(m: ChatMessage, optionId: String) {
        val poll = m.poll ?: return
        val mine = poll.myOptionIds.toSet()
        val next = if (poll.allowMultiple) (if (optionId in mine) mine - optionId else mine + optionId) else (if (optionId in mine) emptySet() else setOf(optionId))
        call({ voteInPoll(m.id, next.toList()) }, onError = ::sendError) { refreshSilently() }
    }

    fun closePoll(m: ChatMessage) {
        updateState { copy(selected = null) }
        call({ closePollUseCase(m.id) }, onError = ::sendError) { refreshSilently() }
    }

    fun openPollDialog() = updateState { copy(pollDraft = PollDraft()) }
    fun updatePoll(draft: PollDraft) = updateState { copy(pollDraft = draft) }
    fun dismissPoll() = updateState { copy(pollDraft = null) }
    fun showVoters(m: ChatMessage?) = updateState { copy(votersFor = m?.takeIf { it.poll?.isAnonymous == false }) }

    fun sendPoll() {
        val d = state.value.pollDraft?.takeIf { it.valid } ?: return
        val closes = d.closesInHours?.let { Instant.now().plus(it.toLong(), ChronoUnit.HOURS) }
        call({ sendPollUseCase(conversationId, d.question.trim(), d.cleanOptions, d.allowMultiple, d.anonymous, closes) }, onError = ::sendError) { m ->
            updateState { copy(pollDraft = null, messages = merge(messages, listOf(m))) }
        }
    }

    fun toggleMute() {
        val muted = state.value.detail?.conversation?.isMuted ?: return
        call({ muteChat(conversationId, !muted) }, onError = ::sendError) {
            updateState { copy(detail = detail?.copy(conversation = detail.conversation.copy(isMuted = !muted))) }
            sendInfo(if (muted) "Notifications réactivées" else "Conversation en sourdine")
        }
    }

    fun showMembers(show: Boolean) = updateState { copy(showMembers = show) }
    fun askLeave(show: Boolean) = updateState { copy(confirmLeave = show) }

    fun leave() {
        updateState { copy(confirmLeave = false) }
        call({ leaveChat(conversationId) }, onError = ::sendError) { sendEvent(GoBack) }
    }
}
