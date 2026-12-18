package com.mirage.bob1.ui.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A picture, video or file chosen on the phone (not read yet). */
data class PickedMedia(val uri: Uri, val name: String, val mime: String) {
    val isImage get() = mime.startsWith("image/")
    val isVideo get() = mime.startsWith("video/")
}

class UploadFile(val bytes: ByteArray, val name: String, val mime: String)

/** Reads what the person picked and prepares it for the upload: photos are shrunk (and HEIC turned into JPEG), GIFs, videos and files go as they are. */
object MediaReader {
    private const val MAX_PHOTO_SIDE = 1600
    const val AVATAR_SIDE = 512
    private const val MAX_VIDEO_BYTES = 60L * 1024 * 1024
    private const val MAX_FILE_BYTES = 20L * 1024 * 1024

    fun describe(context: Context, uri: Uri): PickedMedia {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        var name = "fichier"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0)?.let { name = it }
        }
        return PickedMedia(uri, name, mime)
    }

    suspend fun read(context: Context, media: PickedMedia, maxSide: Int = MAX_PHOTO_SIDE): UploadFile = withContext(Dispatchers.IO) {
        when {
            media.mime == "image/gif" -> raw(context, media, MAX_FILE_BYTES, "Ce GIF est trop lourd (20 Mo max).")
            media.isImage -> shrink(context, media, maxSide)
            media.isVideo -> raw(context, media, MAX_VIDEO_BYTES, "Cette vidéo est trop lourde (60 Mo max).")
            else -> raw(context, media, MAX_FILE_BYTES, "Ce fichier est trop lourd (20 Mo max).")
        }
    }

    private fun raw(context: Context, media: PickedMedia, limit: Long, tooBig: String): UploadFile {
        val size = context.contentResolver.openAssetFileDescriptor(media.uri, "r")?.use { it.length } ?: -1L
        require(size < 0 || size <= limit) { tooBig }
        val bytes = context.contentResolver.openInputStream(media.uri)?.use { it.readBytes() } ?: error("Fichier illisible")
        require(bytes.size <= limit) { tooBig }
        return UploadFile(bytes, media.name, media.mime)
    }

    private fun shrink(context: Context, media: PickedMedia, maxSide: Int): UploadFile {
        val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, media.uri)) { decoder, info, _ ->
                val scale = min(1f, maxSide.toFloat() / max(info.size.width, info.size.height))
                decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(1), (info.size.height * scale).roundToInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(media.uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            context.contentResolver.openInputStream(media.uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
                ?: error("Image illisible")
        }
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bitmap.recycle()
        return UploadFile(out.toByteArray(), media.name.substringBeforeLast('.', media.name) + ".jpg", "image/jpeg")
    }
}
