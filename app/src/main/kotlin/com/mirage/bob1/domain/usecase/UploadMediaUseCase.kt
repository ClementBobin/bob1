package com.mirage.bob1.domain.usecase

import javax.inject.Inject
import com.mirage.bob1.domain.repository.*

class UploadMediaUseCase @Inject constructor(private val repo: MediaRepository) { suspend operator fun invoke(bytes: ByteArray, fileName: String, mime: String) = repo.upload(bytes, fileName, mime) }
