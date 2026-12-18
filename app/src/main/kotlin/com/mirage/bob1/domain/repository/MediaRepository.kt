package com.mirage.bob1.domain.repository

import com.mirage.bob1.domain.model.UploadedMedia
import com.mirage.bob1.domain.model.User

interface MediaRepository {
    suspend fun upload(bytes: ByteArray, fileName: String, mime: String): Result<UploadedMedia>
    suspend fun setAvatar(mediaId: String): Result<User>
    suspend fun removeAvatar(): Result<User>
}
