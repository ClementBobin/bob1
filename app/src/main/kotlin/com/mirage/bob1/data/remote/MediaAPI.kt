package com.mirage.bob1.data.remote

import com.mirage.bob1.data.dto.AvatarRequestDto
import com.mirage.bob1.data.dto.MediaDto
import com.mirage.bob1.data.dto.UserDto
import com.mirage.bob1.di.AuthenticatedClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.put
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import javax.inject.Inject

internal class MediaAPI @Inject constructor(@AuthenticatedClient private val client: HttpClient) {

    /** POST /media (multipart): the server decides the file's type from its content. */
    suspend fun upload(bytes: ByteArray, fileName: String, mime: String): MediaDto =
        client.submitFormWithBinaryData(
            url = "media",
            formData = formData {
                append("file", bytes, Headers.build {
                    append(HttpHeaders.ContentType, mime)
                    append(HttpHeaders.ContentDisposition, "filename=\"${fileName.replace("\"", "")}\"")
                })
            },
        ).ok().body()

    suspend fun setAvatar(mediaId: String): UserDto = client.put("me/avatar") { setBodyJson(AvatarRequestDto(mediaId)) }.ok().body()
    suspend fun removeAvatar(): UserDto = client.delete("me/avatar").ok().body()
}
