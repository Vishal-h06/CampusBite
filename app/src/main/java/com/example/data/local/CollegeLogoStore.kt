package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent local storage for an optional admin-uploaded official college logo
 * path. When empty, UI renders the bundled AMC Engineering College emblem.
 */
class CollegeLogoStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _logoPath = MutableStateFlow(prefs.getString(KEY_COLLEGE_LOGO_PATH, "").orEmpty())
    val logoPath: StateFlow<String> = _logoPath.asStateFlow()

    fun saveLogoPath(path: String) {
        val cleaned = path.trim()
        prefs.edit().putString(KEY_COLLEGE_LOGO_PATH, cleaned).apply()
        _logoPath.value = cleaned
    }

    fun clearLogoPath() {
        prefs.edit().remove(KEY_COLLEGE_LOGO_PATH).apply()
        _logoPath.value = ""
    }

    companion object {
        private const val PREFS_NAME = "campusbite_college_logo_prefs"
        private const val KEY_COLLEGE_LOGO_PATH = "custom_college_logo_path"

        @Volatile
        private var instance: CollegeLogoStore? = null

        fun getInstance(context: Context): CollegeLogoStore =
            instance ?: synchronized(this) {
                instance ?: CollegeLogoStore(context).also { instance = it }
            }
    }
}
