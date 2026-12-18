package com.mirage.bob1.ui.screens.chats

import android.app.Application
import com.mirage.bob1.domain.model.ChatContact
import com.mirage.bob1.domain.model.Team
import com.mirage.bob1.domain.model.UserRole
import com.mirage.bob1.domain.usecase.CreateChatGroupUseCase
import com.mirage.bob1.domain.usecase.GetChatContactsUseCase
import com.mirage.bob1.domain.usecase.GetMeUseCase
import com.mirage.bob1.domain.usecase.GetTeamsUseCase
import com.mirage.bob1.domain.usecase.OpenDirectChatUseCase
import com.mirage.bob1.domain.usecase.SyncTeamChatGroupUseCase
import com.mirage.bob1.ui.core.Bob1ViewModel
import com.mirage.bob1.ui.core.navigation.ChatDestination
import com.mirage.bob1.ui.core.navigation.Navigate
import com.mirage.bob1.ui.core.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class NewChatViewModel @Inject constructor(
    application: Application,
    private val getContacts: GetChatContactsUseCase,
    private val getMe: GetMeUseCase,
    private val getTeams: GetTeamsUseCase,
    private val openDirect: OpenDirectChatUseCase,
    private val createGroup: CreateChatGroupUseCase,
    private val syncTeamGroup: SyncTeamChatGroupUseCase,
) : Bob1ViewModel<NewChatState>(NewChatState(), application) {

    init { load() }

    fun load() {
        updateState { copy(loading = true, error = null) }
        call({ getContacts() }, onError = { updateState { copy(loading = false, error = it.userMessage()) } }) { list ->
            updateState { copy(loading = false, contacts = list) }
        }
        // Anyone can create a group; only a coach or an admin gets the one-tap team groups.
        call({ getMe() }, onError = {}) { me ->
            if (UserRole.Staff in me.roles || UserRole.Admin in me.roles) call({ getTeams() }, onError = {}) { teams -> updateState { copy(teams = teams) } }
        }
    }

    fun onSearch(value: String) = updateState { copy(search = value) }
    fun onGroupTitle(value: String) = updateState { copy(groupTitle = value) }
    fun setGroupMode(on: Boolean) = updateState { copy(groupMode = on, selected = emptySet()) }

    /** Direct mode: opens the chat; group mode: ticks the person. */
    fun pick(c: ChatContact) {
        if (state.value.groupMode) {
            updateState { copy(selected = if (c.userId in selected) selected - c.userId else selected + c.userId) }
            return
        }
        if (state.value.busy) return
        updateState { copy(busy = true) }
        call({ openDirect(c.userId) }, onError = { updateState { copy(busy = false) }; sendError(it) }) { id -> goTo(id) }
    }

    fun createGroup() {
        val s = state.value
        if (!s.canCreateGroup) return
        updateState { copy(busy = true) }
        call({ createGroup(s.groupTitle.trim(), s.selected.toList()) }, onError = { updateState { copy(busy = false) }; sendError(it) }) { id -> goTo(id) }
    }

    fun openTeamGroup(team: Team) {
        if (state.value.busy) return
        updateState { copy(busy = true) }
        call({ syncTeamGroup(team.id) }, onError = { updateState { copy(busy = false) }; sendError(it) }) { id -> goTo(id) }
    }

    private fun goTo(conversationId: String) {
        updateState { copy(busy = false) }
        sendEvent(Navigate(ChatDestination(conversationId)))
    }
}
