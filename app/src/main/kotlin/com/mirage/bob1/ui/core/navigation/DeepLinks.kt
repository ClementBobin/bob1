package com.mirage.bob1.ui.core.navigation

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Where a tapped push notification should land. The API puts `type`, `conversationId`, `sessionId`... in the FCM data,
 * which Android hands to the launcher activity as intent extras. The route waits here until the main graph (shown once logged in) consumes it.
 */
object DeepLinks {
    val pending = MutableStateFlow<String?>(null)

    /** Coach-side training events: the coach lands on the requests to answer. */
    private val coachTypes = setOf("training_registration_requested", "training_pending", "training_withdrawn")

    fun handle(intent: Intent?) {
        val extras = intent?.extras ?: return
        val route = when {
            extras.getString("conversationId") != null -> ChatDestination(extras.getString("conversationId")!!).route
            extras.getString("type") in coachTypes -> StaffTrainingDestination.route
            extras.getString("type")?.startsWith("training") == true -> TrainingDestination.route
            else -> null
        }
        if (route != null) pending.value = route
    }
}
