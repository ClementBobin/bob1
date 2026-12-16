package com.mirage.bob1.ui.screens.chats

import android.app.Application
import com.mirage.bob1.domain.model.Conversation
import com.mirage.bob1.domain.usecase.GetConversationsUseCase
import com.mirage.bob1.ui.core.Bob1ViewModel
import com.mirage.bob1.ui.core.navigation.ChatDestination
import com.mirage.bob1.ui.core.navigation.NewChatDestination
import com.mirage.bob1.ui.core.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ChatsViewModel @Inject constructor(
    application: Application,
    private val getConversations: GetConversationsUseCase,
) : Bob1ViewModel<ChatsState>(ChatsState(), application) {

    init { load() }

    fun load() = fetch(pull = false, silent = false)
    fun pull() = fetch(pull = true, silent = false)
    /** Called every few seconds while the list is on screen: no spinner, no toast. */
    fun refreshSilently() = fetch(pull = false, silent = true)

    private fun fetch(pull: Boolean, silent: Boolean) {
        if (!silent) updateState { copy(loading = !pull && conversations.isEmpty(), refreshing = pull, error = null) }
        call(
            block = { getConversations() },
            onError = {
                if (!silent) {
                    updateState { copy(loading = false, refreshing = false, error = if (conversations.isEmpty()) it.userMessage() else null) }
                    sendError(it)
                }
            },
        ) { list -> updateState { copy(loading = false, refreshing = false, conversations = list) } }
    }

    fun open(c: Conversation) = navigate(ChatDestination(c.id))
    fun newChat() = navigate(NewChatDestination)
}
