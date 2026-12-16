package com.mirage.bob1

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import android.content.Intent
import com.mirage.bob1.ui.AppRoot
import com.mirage.bob1.ui.core.navigation.DeepLinks
import org.bob1.capacity.permission.NotificationPermission

// FragmentActivity (not ComponentActivity) because Kindling's PermissionHelper registers its launcher on one.
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var notificationPermission: NotificationPermission

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        notificationPermission.register(this) // must happen before STARTED
        DeepLinks.handle(intent)
        setContent { AppRoot() }
    }

    // A notification tapped while the app is open.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        DeepLinks.handle(intent)
    }

    override fun onDestroy() {
        notificationPermission.release()
        super.onDestroy()
    }
}
