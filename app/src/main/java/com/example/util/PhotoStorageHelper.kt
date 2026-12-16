package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

enum class SupportedImageFormat(
    val extension: String,
    val mimeType: String,
    val label: String,
) {
    JPEG("jpg", "image/jpeg", "JPG"),
    PNG("png", "image/png", "PNG"),
    WEBP("webp", "image/webp", "WEBP"),
}

sealed interface ProfilePhotoSaveResult {
    data class Success(
        val filePath: String,
        val format: SupportedImageFormat,
        val sizeBytes: Long,
    ) : ProfilePhotoSaveResult

    data class Error(val message: String) : ProfilePhotoSaveResult
}

/**
 * Pure Kotlin image validation & per-student naming utilities (JVM unit-testable).
 */
object ProfileImageValidator {
    const val MAX_FILE_SIZE_BYTES: Long = 5L * 1024L * 1024L // 5 MB

    val ALLOWED_MIME_TYPES: Set<String> = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
    )

    val ALLOWED_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png", "webp")

    fun detectImageFormat(bytes: ByteArray): SupportedImageFormat? {
        if (bytes.size < 12) return null
        // JPEG: FF D8 FF
        if ((bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        ) {
            return SupportedImageFormat.JPEG
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1].toInt() == 0x50 &&
            bytes[2].toInt() == 0x4E &&
            bytes[3].toInt() == 0x47 &&
            bytes[4].toInt() == 0x0D &&
            bytes[5].toInt() == 0x0A &&
            bytes[6].toInt() == 0x1A &&
            bytes[7].toInt() == 0x0A
        ) {
            return SupportedImageFormat.PNG
        }
        // WEBP: "RIFF" + 4 bytes + "WEBP"
        if (bytes[0].toInt() == 0x52 &&
            bytes[1].toInt() == 0x49 &&
            bytes[2].toInt() == 0x46 &&
            bytes[3].toInt() == 0x46 &&
            bytes[8].toInt() == 0x57 &&
            bytes[9].toInt() == 0x45 &&
            bytes[10].toInt() == 0x42 &&
            bytes[11].toInt() == 0x50
        ) {
            return SupportedImageFormat.WEBP
        }
        return null
    }

    fun validateMetadata(
        mimeType: String?,
        displayName: String?,
        fileSizeBytes: Long?,
    ): String? {
        if (fileSizeBytes != null && fileSizeBytes > MAX_FILE_SIZE_BYTES) {
            return "Image is too large (maximum size is 5 MB). Please choose a smaller photo."
        }
        val normalizedMime = mimeType?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (normalizedMime != null && normalizedMime !in ALLOWED_MIME_TYPES) {
            return "Unsupported image format ($normalizedMime). Please select a JPG, JPEG, PNG, or WEBP image."
        }
        val ext = displayName?.substringAfterLast('.', missingDelimiterValue = "")?.trim()?.lowercase()
        if (!ext.isNullOrEmpty() && ext !in ALLOWED_EXTENSIONS) {
            return "Unsupported file type (.$ext). Please select a JPG, JPEG, PNG, or WEBP image."
        }
        return null
    }

    /**
     * Generates a strictly isolated, filesystem-safe filename prefix unique to each student ID
     * so one student's profile photo can never overwrite or delete another student's photo.
     */
    fun studentPhotoPrefix(userId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(userId.trim().lowercase().toByteArray(Charsets.UTF_8))
        val hex = digest.take(10).joinToString("") { "%02x".format(it) }
        return "student_avatar_$hex"
    }
}

/**
 * Android 10–15+ scoped-storage compliant helper that validates, safely downsamples,
 * and persists user-selected photos into app-private internal storage without Firebase.
 */
object PhotoStorageHelper {

    private const val MAX_EDGE_PX = 960
    private const val JPEG_QUALITY = 88

    /**
     * Validates JPG/JPEG/PNG/WEBP format and 5 MB max size, reads the URI in a single pass
     * (compatible with all Android Photo Picker and SAF document providers), compresses safely,
     * and stores the image under a per-student isolated filename inside internal app storage.
     */
    suspend fun saveStudentProfilePhoto(
        context: Context,
        sourceUri: Uri,
        userId: String,
    ): ProfilePhotoSaveResult = withContext(Dispatchers.IO) {
        if (userId.isBlank()) {
            return@withContext ProfilePhotoSaveResult.Error("Unable to identify student account for photo upload.")
        }
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(sourceUri)
            var displayName: String? = null
            var reportedSize: Long? = null

            runCatching {
                resolver.query(
                    sourceUri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx)
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            reportedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }
            }

            ProfileImageValidator.validateMetadata(mimeType, displayName, reportedSize)?.let { err ->
                return@withContext ProfilePhotoSaveResult.Error(err)
            }

            // Single-pass bounded read (prevents OOM & catches >5 MB streams even if SIZE column was null)
            val rawBytes = readBoundedBytes(context, sourceUri, ProfileImageValidator.MAX_FILE_SIZE_BYTES)
                ?: return@withContext ProfilePhotoSaveResult.Error(
                    "Could not open the selected image. Please try selecting it again."
                )

            if (rawBytes.isEmpty()) {
                return@withContext ProfilePhotoSaveResult.Error("Selected image file is empty. Please choose another photo.")
            }
            if (rawBytes.size.toLong() > ProfileImageValidator.MAX_FILE_SIZE_BYTES) {
                return@withContext ProfilePhotoSaveResult.Error(
                    "Image is too large (maximum size is 5 MB). Please choose a smaller photo."
                )
            }

            val detectedFormat = ProfileImageValidator.detectImageFormat(rawBytes)
                ?: return@withContext ProfilePhotoSaveResult.Error(
                    "Unsupported file format. Only JPG, JPEG, PNG, and WEBP images are supported."
                )

            val photosDir = File(context.filesDir, "profile_photos").apply { mkdirs() }
            val prefix = ProfileImageValidator.studentPhotoPrefix(userId)
            val destFile = File(photosDir, "${prefix}_${System.currentTimeMillis()}.${detectedFormat.extension}")

            // Confine output path strictly inside app-private profile_photos directory
            val canonicalDir = photosDir.canonicalPath + File.separator
            if (!destFile.canonicalPath.startsWith(canonicalDir)) {
                return@withContext ProfilePhotoSaveResult.Error("Unable to store profile photo securely.")
            }

            // Two-pass decode from already-buffered bytes (never fails on single-use ContentResolver streams)
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@withContext ProfilePhotoSaveResult.Error(
                    "The selected file is not a valid image. Please pick another JPG, PNG, or WEBP photo."
                )
            }

            val sampleSize = computeInSampleSize(boundsOptions.outWidth, boundsOptions.outHeight, MAX_EDGE_PX)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = if (detectedFormat == SupportedImageFormat.JPEG) {
                    Bitmap.Config.RGB_565
                } else {
                    Bitmap.Config.ARGB_8888
                }
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: return@withContext ProfilePhotoSaveResult.Error(
                    "Failed to process the selected image. Please try a different photo."
                )

            try {
                FileOutputStream(destFile).use { out ->
                    val compressFormat = when (detectedFormat) {
                        SupportedImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
                        SupportedImageFormat.PNG -> Bitmap.CompressFormat.PNG
                        SupportedImageFormat.WEBP -> {
                            @Suppress("DEPRECATION")
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                Bitmap.CompressFormat.WEBP_LOSSY
                            } else {
                                Bitmap.CompressFormat.WEBP
                            }
                        }
                    }
                    val ok = decoded.compress(compressFormat, JPEG_QUALITY, out)
                    out.flush()
                    if (!ok || destFile.length() == 0L) {
                        destFile.delete()
                        return@withContext ProfilePhotoSaveResult.Error("Could not save profile image to device storage.")
                    }
                }
            } finally {
                decoded.recycle()
            }

            // Clean up ONLY previous photos belonging to THIS specific student
            cleanupStudentFiles(photosDir, prefix, keepFile = destFile)

            ProfilePhotoSaveResult.Success(
                filePath = destFile.absolutePath,
                format = detectedFormat,
                sizeBytes = destFile.length(),
            )
        } catch (_: SecurityException) {
            ProfilePhotoSaveResult.Error("Permission to read the selected image was denied. Please pick the photo again.")
        } catch (_: OutOfMemoryError) {
            ProfilePhotoSaveResult.Error("Image resolution is too large for this device. Please pick a smaller image.")
        } catch (_: Exception) {
            ProfilePhotoSaveResult.Error("Could not upload profile photo. Please try another JPG, PNG, or WEBP image.")
        }
    }

    /**
     * Deletes ONLY this student's locally stored profile photos (never affects any other student).
     */
    suspend fun deleteStudentProfilePhotos(
        context: Context,
        userId: String,
    ) = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext
        try {
            val photosDir = File(context.filesDir, "profile_photos")
            val prefix = ProfileImageValidator.studentPhotoPrefix(userId)
            photosDir.listFiles()
                ?.filter { it.name.startsWith("${prefix}_") }
                ?.forEach { it.delete() }
        } catch (_: Exception) {
            // Non-fatal cleanup
        }
    }

    /**
     * General image saver used by Admin Dashboard dish photo uploads.
     */
    suspend fun copyImageToInternalStorage(
        context: Context,
        sourceUri: Uri,
        prefix: String,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val rawBytes = readBoundedBytes(context, sourceUri, ProfileImageValidator.MAX_FILE_SIZE_BYTES)
                ?: return@withContext null
            if (rawBytes.isEmpty() || rawBytes.size.toLong() > ProfileImageValidator.MAX_FILE_SIZE_BYTES) {
                return@withContext null
            }

            val safePrefix = prefix.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40).ifBlank { "dish_img" }
            val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
            val destFile = File(photosDir, "${safePrefix}_${System.currentTimeMillis()}.jpg")

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)

            if (boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
                val sampleSize = computeInSampleSize(boundsOptions.outWidth, boundsOptions.outHeight, MAX_EDGE_PX)
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                if (decoded != null) {
                    try {
                        FileOutputStream(destFile).use { out ->
                            decoded.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                        }
                    } finally {
                        decoded.recycle()
                    }
                    return@withContext destFile.absolutePath
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun readBoundedBytes(context: Context, uri: Uri, maxBytes: Long): ByteArray? {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    // Return sentinel exceeding maxBytes so caller reports exact 5 MB size error
                    return ByteArray(maxBytes.toInt() + 1)
                }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
    }

    internal fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        var longestEdge = maxOf(width, height)
        while (longestEdge / 2 >= maxEdge) {
            inSampleSize *= 2
            longestEdge /= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun cleanupStudentFiles(dir: File, studentPrefix: String, keepFile: File) {
        try {
            dir.listFiles()
                ?.filter { it.name.startsWith("${studentPrefix}_") && it.absolutePath != keepFile.absolutePath }
                ?.forEach { it.delete() }
        } catch (_: Exception) {
            // Non-fatal cleanup
        }
    }
}
