package com.mirage.bob1.ui.core

import com.mirage.bob1.data.remote.ApiUrlHolder

/** The address of a picture or video (Media id) on the API the app currently talks to. The id is the only secret: no token is needed. */
fun mediaUrl(mediaId: String?): String? = mediaId?.takeIf { it.isNotBlank() }?.let { ApiUrlHolder.current.trimEnd('/') + "/media/" + it }
