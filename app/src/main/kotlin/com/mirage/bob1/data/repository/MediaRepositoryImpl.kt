package com.mirage.bob1.data.repository

import com.mirage.bob1.data.remote.MediaAPI
import com.mirage.bob1.data.remote.apiCall
import com.mirage.bob1.domain.model.UploadedMedia
import com.mirage.bob1.domain.repository.MediaRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class MediaRepositoryImpl @Inject constructor(private val api: MediaAPI) : MediaRepository {
    override suspend fun upload(bytes: ByteArray, fileName: String, mime: String) =
        apiCall { api.upload(bytes, fileName, mime).let { UploadedMedia(it.id, it.kind, it.fileName) } }
    override suspend fun setAvatar(mediaId: String) = apiCall { api.setAvatar(mediaId).toDomain() }
    override suspend fun removeAvatar() = apiCall { api.removeAvatar().toDomain() }
}
