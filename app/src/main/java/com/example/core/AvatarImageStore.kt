package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object AvatarImageStore {
    private val _versions = MutableStateFlow<Map<String, Long>>(emptyMap())
    val versions: StateFlow<Map<String, Long>> = _versions.asStateFlow()

    private val _photoExists = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val photoExists: StateFlow<Map<String, Boolean>> = _photoExists.asStateFlow()

    fun mentorPhotoKey(userId: String): String = "mentor_photo_${sanitizeKey(userId)}"

    fun mentorSlotPhotoKey(userId: String, avatarId: String): String =
        if (avatarId == "custom_user_photo") {
            mentorPhotoKey(userId)
        } else {
            "mentor_slot_${sanitizeKey(userId)}_${sanitizeKey(avatarId)}"
        }

    fun studentPhotoKey(userId: String): String = "student_photo_${sanitizeKey(userId)}"

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    fun peekPhotoFile(context: Context, key: String): File =
        File(File(context.applicationContext.filesDir, "avatars"), "${sanitizeKey(key)}.jpg")

    fun getPhotoFile(context: Context, key: String): File {
        val dir = File(context.applicationContext.filesDir, "avatars")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${sanitizeKey(key)}.jpg")
    }

    fun hasPhoto(context: Context, key: String): Boolean {
        _photoExists.value[key]?.let { return it }
        val exists = peekPhotoFile(context, key).let { it.exists() && it.length() > 0L }
        _photoExists.update { current -> current + (key to exists) }
        return exists
    }

    suspend fun refreshPhotoExists(context: Context, key: String): Boolean = withContext(Dispatchers.IO) {
        val file = peekPhotoFile(context, key)
        val exists = file.exists() && file.length() > 0L
        _photoExists.update { current ->
            if (current[key] == exists) current else current + (key to exists)
        }
        exists
    }

    @Composable
    fun rememberHasPhoto(key: String?): Boolean {
        if (key.isNullOrBlank()) return false
        val context = LocalContext.current
        val existsMap by photoExists.collectAsState()
        val versionMap by versions.collectAsState()
        val version = versionMap[key] ?: 0L
        val alreadyKnown = existsMap.containsKey(key)
        LaunchedEffect(context, key, version, alreadyKnown) {
            if (!alreadyKnown || version > 0L) {
                refreshPhotoExists(context, key)
            }
        }
        return existsMap[key] ?: false
    }

    suspend fun savePickedPhoto(
        context: Context,
        key: String,
        sourceUri: Uri,
        maxDimension: Int = 384,
    ): Boolean = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rotationDegrees = runCatching {
            resolver.openInputStream(sourceUri)?.use { exifStream ->
                val exif = ExifInterface(exifStream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val bounded = runCatching {
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            bounds.outWidth > 0 && bounds.outHeight > 0
        }.getOrDefault(false)
        if (!bounded) return@withContext false

        var sampleSize = 1
        val minSide = min(bounds.outWidth, bounds.outHeight)
        while (minSide / sampleSize >= maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = runCatching {
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        }.getOrNull() ?: return@withContext false

        val oriented = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val squareSize = min(oriented.width, oriented.height)
        val xOffset = max(0, (oriented.width - squareSize) / 2)
        val yOffset = max(0, (oriented.height - squareSize) / 2)
        val cropped = Bitmap.createBitmap(oriented, xOffset, yOffset, squareSize, squareSize)
        if (cropped !== oriented) oriented.recycle()

        val scaled = if (squareSize > maxDimension) {
            Bitmap.createScaledBitmap(cropped, maxDimension, maxDimension, true).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        val outFile = getPhotoFile(context, key)
        val saved = runCatching {
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                fos.flush()
            }
            true
        }.getOrDefault(false)
        scaled.recycle()

        if (saved) {
            _photoExists.update { current -> current + (key to true) }
            _versions.update { current ->
                current + (key to System.nanoTime())
            }
        }
        saved
    }

    suspend fun clearPhoto(context: Context, key: String) = withContext(Dispatchers.IO) {
        val file = peekPhotoFile(context, key)
        if (file.exists()) {
            file.delete()
        }
        _photoExists.update { current -> current + (key to false) }
        _versions.update { current ->
            current + (key to System.nanoTime())
        }
    }
}
