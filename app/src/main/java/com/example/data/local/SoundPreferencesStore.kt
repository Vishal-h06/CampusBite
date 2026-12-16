package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SoundPreferences(
    val enabled: Boolean = true,
    val volume: Float = 0.8f,
)

/**
 * Persistent SharedPreferences store for canteen sound notification settings
 * (ON/OFF toggle & volume slider) retained across app restarts.
 */
class SoundPreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _preferences = MutableStateFlow(loadInitial())
    val preferences: StateFlow<SoundPreferences> = _preferences.asStateFlow()

    private fun loadInitial(): SoundPreferences = SoundPreferences(
        enabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
        volume = prefs.getFloat(KEY_SOUND_VOLUME, 0.8f).coerceIn(0f, 1f),
    )

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        _preferences.value = _preferences.value.copy(enabled = enabled)
    }

    fun setSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_SOUND_VOLUME, clamped).apply()
        _preferences.value = _preferences.value.copy(volume = clamped)
    }

    companion object {
        private const val PREFS_NAME = "campusbite_sound_preferences"
        private const val KEY_SOUND_ENABLED = "sound_notifications_enabled"
        private const val KEY_SOUND_VOLUME = "sound_notifications_volume"

        @Volatile
        private var instance: SoundPreferencesStore? = null

        fun getInstance(context: Context): SoundPreferencesStore =
            instance ?: synchronized(this) {
                instance ?: SoundPreferencesStore(context).also { instance = it }
            }
    }
}
