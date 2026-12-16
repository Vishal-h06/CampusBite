package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.File

/**
 * Zero-Firebase, per-student persistent local storage for profile photo file paths.
 * Backed by app-private SharedPreferences + a reactive in-memory StateFlow so any change
 * updates the header/navbar, Profile page, and Student Dashboard immediately and survives
 * app refreshes, restarts, and student logout/login cycles.
 */
class LocalProfilePhotoStore private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val photoPathsByUser = MutableStateFlow(loadAllValidEntries())

    fun observePhotoPath(userId: String): Flow<String> {
        val key = storageKey(userId)
        return photoPathsByUser.map { map ->
            val path = map[key].orEmpty()
            if (isReadableLocalImage(path)) path else ""
        }
    }

    fun getPhotoPath(userId: String): String {
        val key = storageKey(userId)
        val path = photoPathsByUser.value[key] ?: prefs.getString(key, "").orEmpty()
        return if (isReadableLocalImage(path)) path else ""
    }

    fun savePhotoPath(userId: String, filePath: String) {
        val key = storageKey(userId)
        val cleaned = filePath.trim()
        if (cleaned.isEmpty()) {
            clearPhotoPath(userId)
            return
        }
        prefs.edit().putString(key, cleaned).commit()
        photoPathsByUser.value = photoPathsByUser.value + (key to cleaned)
    }

    fun clearPhotoPath(userId: String) {
        val key = storageKey(userId)
        prefs.edit().remove(key).commit()
        photoPathsByUser.value = photoPathsByUser.value - key
    }

    private fun loadAllValidEntries(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        prefs.all.forEach { (k, v) ->
            if (k.startsWith(KEY_PREFIX) && v is String && isReadableLocalImage(v)) {
                result[k] = v
            }
        }
        return result
    }

    private fun storageKey(userId: String): String = "$KEY_PREFIX${userId.trim()}"

    private fun isReadableLocalImage(path: String): Boolean {
        if (path.isBlank()) return false
        val file = File(path)
        return file.isFile && file.canRead() && file.length() > 0L
    }

    companion object {
        private const val PREFS_NAME = "campusbite_local_profile_photos_v1"
        private const val KEY_PREFIX = "student_photo_"

        @Volatile
        private var INSTANCE: LocalProfilePhotoStore? = null

        fun getInstance(context: Context): LocalProfilePhotoStore =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: LocalProfilePhotoStore(context).also { INSTANCE = it }
            }
    }
}
