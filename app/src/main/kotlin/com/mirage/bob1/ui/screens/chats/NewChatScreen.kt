package com.mirage.bob1.ui.screens.chats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mirage.bob1.ui.components.*
import com.mirage.bob1.ui.core.navigation.rememberUiEventHandler
import dev.kindling.compose.KScreen
import dev.kindling.core.components.ui.KInput
import dev.kindling.core.components.ui.button.KButton
import dev.kindling.core.components.ui.button.KButtonSize
import dev.kindling.core.components.ui.button.KButtonVariant

@Composable
fun NewChatScreen(navController: NavController, viewModel: NewChatViewModel = hiltViewModel()) {
    val handle = rememberUiEventHandler()
    KScreen(viewModel = viewModel, navController = navController, onEvent = { _, _, e -> handle(e) }) { state, vm ->
        NewChatContent(
            state, NewChatActions(
                load = vm::load, back = { navController.popBackStack() }, onSearch = vm::onSearch, pick = vm::pick,
                setGroupMode = vm::setGroupMode, onGroupTitle = vm::onGroupTitle, createGroup = vm::createGroup, openTeamGroup = vm::openTeamGroup,
            ),
        )
    }
}

@Composable
fun NewChatContent(state: NewChatState, actions: NewChatActions) {
    Column(Modifier.fillMaxSize()) {
        Bob1TopBar(title = if (state.groupMode) "Nouveau groupe" else "Nouveau message", onBack = actions.back)
        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error, onRetry = { actions.load() })
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.canCreateGroups) item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KButton("Message", { actions.setGroupMode(false) }, Modifier.weight(1f), variant = if (!state.groupMode) KButtonVariant.Default else KButtonVariant.Outline)
                        KButton("Groupe", { actions.setGroupMode(true) }, Modifier.weight(1f), variant = if (state.groupMode) KButtonVariant.Default else KButtonVariant.Outline)
                    }
                }
                if (state.canCreateGroups && state.groupMode && state.teams.isNotEmpty()) item {
                    SectionCard(title = "Groupe d'une équipe") {
                        Text("Les joueurs de l'équipe et son coach. Ré-ouvrir le groupe ajoute les nouveaux joueurs.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.teams.forEach { t -> KButton(t.name, { actions.openTeamGroup(t) }, Modifier.fillMaxWidth(), variant = KButtonVariant.Secondary, size = KButtonSize.Sm) }
                    }
                }
                if (state.groupMode) item { KInput(state.groupTitle, actions.onGroupTitle, placeholder = "Nom du groupe") }
                item { KInput(state.search, actions.onSearch, placeholder = "Rechercher une personne") }
                if (state.filtered.isEmpty()) item {
                    EmptyBox(Icons.Outlined.PersonSearch, "Personne à écrire", "Tu peux écrire aux personnes de tes équipes, à leurs parents et aux coachs.")
                }
                items(state.filtered, key = { it.userId }) { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { actions.pick(c) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PersonAvatar(c.name.split(' ').take(2).joinToString("") { it.take(1) }.uppercase().ifBlank { "?" })
                        Text(c.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        if (state.groupMode) Checkbox(checked = c.userId in state.selected, onCheckedChange = { actions.pick(c) })
                    }
                }
                if (state.groupMode) item {
                    KButton("Créer le groupe (${state.selected.size})", actions.createGroup, Modifier.fillMaxWidth(), enabled = state.canCreateGroup, isLoading = state.busy)
                }
            }
        }
    }
}
