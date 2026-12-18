package com.mirage.bob1.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.mirage.bob1.ui.core.mediaUrl
import dev.kindling.core.components.ui.avatar.KAvatarSize

private fun KAvatarSize.dp(): Dp = when (this) {
    KAvatarSize.Sm -> 28.dp
    KAvatarSize.Lg -> 64.dp
    else -> 40.dp
}

/** The person's picture, or their initials while it loads, when they have none, or when it cannot be loaded. */
@Composable
fun Bob1Avatar(initials: String, mediaId: String?, size: KAvatarSize = KAvatarSize.Default, modifier: Modifier = Modifier) {
    val url = mediaUrl(mediaId)
    if (url == null) {
        PersonAvatar(initials, size)
        return
    }
    Box(modifier.size(size.dp()).clip(CircleShape)) {
        SubcomposeAsyncImage(
            model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            loading = { PersonAvatar(initials, size) }, error = { PersonAvatar(initials, size) },
        )
    }
}

/** A group's picture, or the group icon. */
@Composable
fun GroupAvatar(mediaId: String?, size: KAvatarSize = KAvatarSize.Default) {
    val url = mediaUrl(mediaId)
    Box(
        Modifier.size(size.dp()).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) SubcomposeAsyncImage(
            model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            error = { Icon(Icons.Outlined.Groups, null, tint = MaterialTheme.colorScheme.onSecondaryContainer) },
        ) else Icon(Icons.Outlined.Groups, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

fun initialsOf(name: String): String = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.uppercase().ifBlank { "?" }
