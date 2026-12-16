package com.mirage.bob1.ui.screens.chats

import com.mirage.bob1.domain.model.ChatContact
import com.mirage.bob1.domain.model.Team

data class NewChatState(
    val loading: Boolean = true,
    val error: String? = null,
    val contacts: List<ChatContact> = emptyList(),
    val search: String = "",
    /** Staff and admins can also create groups. */
    val canCreateGroups: Boolean = false,
    val teams: List<Team> = emptyList(),
    val groupMode: Boolean = false,
    val groupTitle: String = "",
    val selected: Set<String> = emptySet(),
    val busy: Boolean = false,
) {
    val filtered get() = contacts.filter { search.isBlank() || it.name.contains(search, ignoreCase = true) }
    val canCreateGroup get() = groupTitle.isNotBlank() && selected.isNotEmpty() && !busy
}

data class NewChatActions(
    val load: () -> Unit,
    val back: () -> Unit,
    val onSearch: (String) -> Unit,
    val pick: (ChatContact) -> Unit,
    val setGroupMode: (Boolean) -> Unit,
    val onGroupTitle: (String) -> Unit,
    val createGroup: () -> Unit,
    val openTeamGroup: (Team) -> Unit,
)
