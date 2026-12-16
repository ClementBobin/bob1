package com.mirage.bob1.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mirage.bob1.domain.model.UserRole
import com.mirage.bob1.ui.components.Bob1BottomBar
import com.mirage.bob1.ui.core.AppMode
import com.mirage.bob1.ui.core.navigation.CalendarDestination
import com.mirage.bob1.ui.core.navigation.DeepLinks
import com.mirage.bob1.ui.core.navigation.ChatDestination
import com.mirage.bob1.ui.core.navigation.ChatsDestination
import com.mirage.bob1.ui.core.navigation.NewChatDestination
import com.mirage.bob1.ui.core.navigation.StaffTrainingDestination
import com.mirage.bob1.ui.core.navigation.TrainingDestination
import com.mirage.bob1.ui.core.navigation.CommitmentsDestination
import com.mirage.bob1.ui.core.navigation.MatchDestination
import com.mirage.bob1.ui.core.navigation.NotificationsDestination
import com.mirage.bob1.ui.core.navigation.ProfileDestination
import com.mirage.bob1.ui.core.navigation.RankingDestination
import com.mirage.bob1.ui.core.navigation.StaffAssignmentsDestination
import com.mirage.bob1.ui.core.navigation.StaffCalendarDestination
import com.mirage.bob1.ui.core.navigation.StaffMatchDestination
import com.mirage.bob1.ui.core.navigation.StaffRankingDestination
import com.mirage.bob1.ui.core.navigation.tabsFor
import com.mirage.bob1.ui.screens.calendar.CalendarScreen
import com.mirage.bob1.ui.screens.chat.ChatScreen
import com.mirage.bob1.ui.screens.chats.ChatsScreen
import com.mirage.bob1.ui.screens.chats.NewChatScreen
import com.mirage.bob1.ui.screens.training.StaffTrainingScreen
import com.mirage.bob1.ui.screens.training.TrainingScreen
import com.mirage.bob1.ui.screens.commitments.CommitmentsScreen
import com.mirage.bob1.ui.screens.match.MatchScreen
import com.mirage.bob1.ui.screens.notifications.NotificationsScreen
import com.mirage.bob1.ui.screens.profile.ProfileScreen
import com.mirage.bob1.ui.screens.ranking.RankingScreen
import com.mirage.bob1.ui.screens.staff.StaffAssignmentsScreen
import com.mirage.bob1.ui.screens.staff.StaffCalendarScreen
import com.mirage.bob1.ui.screens.staff.StaffMatchScreen
import com.mirage.bob1.ui.screens.staff.StaffRankingScreen
import dev.kindling.compose.KNavHost

private val matchArgs = listOf(navArgument(MatchDestination.ARG) { type = NavType.StringType })
private val chatArgs = listOf(navArgument(ChatDestination.ARG) { type = NavType.StringType })

@Composable
fun MainNavGraph(roles: Set<UserRole>, mode: AppMode) {
    val nav: NavHostController = rememberNavController()
    val tabs = tabsFor(roles, mode)
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    // The bar also stays on the screens reached from the profile shortcuts (they are not tabs any more).
    // A tapped push notification: open the conversation or the training screen it is about.
    val deepLink by DeepLinks.pending.collectAsState()
    LaunchedEffect(deepLink) {
        deepLink?.let { nav.navigate(it) { launchSingleTop = true }; DeepLinks.pending.value = null }
    }
    val showBar = route in tabs.map { it.destination.route } + listOf(CommitmentsDestination.route, StaffRankingDestination.route)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) Bob1BottomBar(tabs, route) { dest ->
                nav.navigate(dest.route) {
                    popUpTo(tabs.first().destination.route) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
    ) { inner: PaddingValues ->
        KNavHost(
            nav, startDestination = tabs.first().destination,
            modifier = Modifier.padding(inner).let { if (showBar) it else it.navigationBarsPadding() },
        ) {
            // Parent
            composable(CalendarDestination.route) { CalendarScreen(nav) }
            composable(CommitmentsDestination.route) { CommitmentsScreen(nav) }
            composable(RankingDestination.route) { RankingScreen(nav) }
            composable(MatchDestination.PATTERN, arguments = matchArgs) { MatchScreen(nav) }
            // Staff
            composable(StaffCalendarDestination.route) { StaffCalendarScreen(nav) }
            composable(StaffAssignmentsDestination.route) { StaffAssignmentsScreen(nav) }
            composable(StaffRankingDestination.route) { StaffRankingScreen(nav) }
            composable(StaffMatchDestination.PATTERN, arguments = matchArgs) { StaffMatchScreen(nav) }
            composable(TrainingDestination.route) { TrainingScreen(nav) }
            composable(StaffTrainingDestination.route) { StaffTrainingScreen(nav) }
            // Shared
            composable(ChatsDestination.route) { ChatsScreen(nav) }
            composable(NewChatDestination.route) { NewChatScreen(nav) }
            composable(ChatDestination.PATTERN, arguments = chatArgs) { ChatScreen(nav) }
            composable(ProfileDestination.route) { ProfileScreen(nav) }
            composable(NotificationsDestination.route) { NotificationsScreen(nav) }
        }
    }
}
