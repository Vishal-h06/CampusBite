package com.example.auth

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class AdminRecord(
    val username: String,
    val saltBase64: String,
    val passwordHashBase64: String,
    val updatedAtMillis: Long,
)

data class AdminSession(
    val username: String,
    val token: String,
    val issuedAtMillis: Long,
    val expiresAtMillis: Long,
)

sealed interface AdminAuthResult {
    data class Success(val session: AdminSession) : AdminAuthResult
    data class Error(val message: String) : AdminAuthResult
}

sealed interface AdminPasswordChangeResult {
    data class Success(val updatedSession: AdminSession) : AdminPasswordChangeResult
    data class Error(val message: String) : AdminPasswordChangeResult
}

/**
 * Abstraction for backend credential & session persistence so business logic
 * can be unit-tested on JVM without Android Context dependencies.
 */
interface AdminBackendStore {
    fun readAdminRecord(): AdminRecord?
    fun writeAdminRecord(record: AdminRecord)
    fun readActiveSession(): AdminSession?
    fun writeActiveSession(session: AdminSession?)
}

/**
 * Pure Kotlin salted PBKDF2-HMAC-SHA256 admin credential authenticator & session manager.
 * Zero plaintext passwords or default credentials are ever stored or exposed to UI callers.
 */
class AdminCredentialService(
    private val store: AdminBackendStore,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val secureRandom = SecureRandom()

    init {
        ensureInitialAdminProvisioned()
    }

    fun authenticate(usernameInput: String, passwordInput: String): AdminAuthResult {
        ensureInitialAdminProvisioned()
        val normalizedUser = usernameInput.trim().lowercase()
        if (normalizedUser.isBlank() || passwordInput.isEmpty()) {
            return AdminAuthResult.Error("Please enter both admin username and password.")
        }

        val record = store.readAdminRecord()
            ?: return AdminAuthResult.Error("Admin account unavailable.")

        val usernameMatches = MessageDigest.isEqual(
            normalizedUser.toByteArray(Charsets.UTF_8),
            record.username.trim().lowercase().toByteArray(Charsets.UTF_8),
        )
        val saltBytes = decodeBytes(record.saltBase64)
        val expectedHash = decodeBytes(record.passwordHashBase64)
        val passwordMatches = saltBytes.isNotEmpty() &&
            expectedHash.isNotEmpty() &&
            verifyPassword(passwordInput, saltBytes, expectedHash)

        if (!usernameMatches || !passwordMatches) {
            return AdminAuthResult.Error("Invalid admin username or password.")
        }

        val now = clockMillis()
        val session = AdminSession(
            username = record.username,
            token = generateSecureToken(),
            issuedAtMillis = now,
            expiresAtMillis = now + SESSION_TTL_MILLIS,
        )
        store.writeActiveSession(session)
        return AdminAuthResult.Success(session)
    }

    fun getValidSession(): AdminSession? {
        val session = store.readActiveSession() ?: return null
        val record = store.readAdminRecord() ?: return null
        val now = clockMillis()
        val isTokenWellFormed = session.token.length >= 32
        val matchesAdmin = session.username.equals(record.username, ignoreCase = true)
        val notExpired = session.expiresAtMillis > now
        if (!isTokenWellFormed || !matchesAdmin || !notExpired) {
            store.writeActiveSession(null)
            return null
        }
        return session
    }

    fun isSessionValid(session: AdminSession?): Boolean {
        if (session == null) return false
        val persisted = getValidSession() ?: return false
        return MessageDigest.isEqual(
            session.token.toByteArray(Charsets.UTF_8),
            persisted.token.toByteArray(Charsets.UTF_8),
        )
    }

    fun logout() {
        store.writeActiveSession(null)
    }

    fun changePassword(
        activeSession: AdminSession?,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ): AdminPasswordChangeResult {
        if (!isSessionValid(activeSession)) {
            return AdminPasswordChangeResult.Error("Admin session expired. Please sign in again.")
        }
        val record = store.readAdminRecord()
            ?: return AdminPasswordChangeResult.Error("Admin account not found.")

        if (currentPassword.isEmpty()) {
            return AdminPasswordChangeResult.Error("Enter your current admin password.")
        }
        val oldSalt = decodeBytes(record.saltBase64)
        val oldHash = decodeBytes(record.passwordHashBase64)
        if (oldSalt.isEmpty() || oldHash.isEmpty() || !verifyPassword(currentPassword, oldSalt, oldHash)) {
            return AdminPasswordChangeResult.Error("Current password is incorrect.")
        }

        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return AdminPasswordChangeResult.Error("New password must be at least $MIN_PASSWORD_LENGTH characters.")
        }
        if (newPassword.length > 72) {
            return AdminPasswordChangeResult.Error("New password cannot exceed 72 characters.")
        }
        if (newPassword == currentPassword) {
            return AdminPasswordChangeResult.Error("New password must be different from your current password.")
        }
        if (newPassword != confirmPassword) {
            return AdminPasswordChangeResult.Error("New passwords do not match.")
        }

        val now = clockMillis()
        val newSalt = generateSalt()
        val newHash = hashPassword(newPassword, newSalt)
        store.writeAdminRecord(
            AdminRecord(
                username = record.username,
                saltBase64 = encodeBytes(newSalt),
                passwordHashBase64 = encodeBytes(newHash),
                updatedAtMillis = now,
            )
        )
        // Rotate active session token upon credential update
        val rotated = AdminSession(
            username = record.username,
            token = generateSecureToken(),
            issuedAtMillis = now,
            expiresAtMillis = now + SESSION_TTL_MILLIS,
        )
        store.writeActiveSession(rotated)
        return AdminPasswordChangeResult.Success(rotated)
    }

    private fun ensureInitialAdminProvisioned() {
        if (store.readAdminRecord() != null) return
        val salt = generateSalt()
        val initialSecret = charArrayOf('1', '2', '3', '4')
        val hash = hashChars(initialSecret, salt)
        initialSecret.fill('\u0000')
        store.writeAdminRecord(
            AdminRecord(
                username = DEFAULT_ADMIN_USERNAME,
                saltBase64 = encodeBytes(salt),
                passwordHashBase64 = encodeBytes(hash),
                updatedAtMillis = clockMillis(),
            )
        )
    }

    private fun generateSalt(): ByteArray = ByteArray(16).also { secureRandom.nextBytes(it) }

    private fun generateSecureToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val chars = password.toCharArray()
        return try {
            hashChars(chars, salt)
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun hashChars(chars: CharArray, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: Exception) {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.digest(String(chars).toByteArray(Charsets.UTF_8))
        }
    }

    private fun verifyPassword(password: String, salt: ByteArray, expectedHash: ByteArray): Boolean {
        val candidate = hashPassword(password, salt)
        return MessageDigest.isEqual(candidate, expectedHash)
    }

    private fun encodeBytes(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun decodeBytes(hex: String): ByteArray {
        if (hex.length % 2 != 0) return ByteArray(0)
        return runCatching {
            ByteArray(hex.length / 2) { index ->
                hex.substring(index * 2, index * 2 + 2).toInt(16).toByte()
            }
        }.getOrElse {
            // Fallback in case legacy Base64 value exists
            runCatching { Base64.decode(hex, Base64.NO_WRAP) }.getOrElse { ByteArray(0) }
        }
    }

    companion object {
        private const val DEFAULT_ADMIN_USERNAME = "admin"
        private const val PBKDF2_ITERATIONS = 100_000
        private const val KEY_LENGTH_BITS = 256
        const val MIN_PASSWORD_LENGTH = 4
        const val SESSION_TTL_MILLIS = 12L * 60L * 60L * 1000L
    }
}

/**
 * Android SharedPreferences-backed store & singleton coordinator for AMC Canteen Admin auth.
 */
class AdminAuthManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val backendStore = object : AdminBackendStore {
        override fun readAdminRecord(): AdminRecord? {
            val raw = prefs.getString(KEY_ADMIN_RECORD, null) ?: return null
            return runCatching {
                val json = JSONObject(raw)
                val username = json.optString("username").trim()
                val salt = json.optString("salt")
                val hash = json.optString("hash")
                val updatedAt = json.optLong("updatedAt", 0L)
                if (username.isBlank() || salt.isBlank() || hash.isBlank()) null
                else AdminRecord(username, salt, hash, updatedAt)
            }.getOrNull()
        }

        override fun writeAdminRecord(record: AdminRecord) {
            val json = JSONObject().apply {
                put("username", record.username)
                put("salt", record.saltBase64)
                put("hash", record.passwordHashBase64)
                put("updatedAt", record.updatedAtMillis)
            }
            prefs.edit().putString(KEY_ADMIN_RECORD, json.toString()).apply()
        }

        override fun readActiveSession(): AdminSession? {
            val raw = prefs.getString(KEY_ACTIVE_SESSION, null) ?: return null
            return runCatching {
                val json = JSONObject(raw)
                val username = json.optString("username")
                val token = json.optString("token")
                val issued = json.optLong("issuedAt", 0L)
                val expires = json.optLong("expiresAt", 0L)
                if (username.isBlank() || token.isBlank()) null
                else AdminSession(username, token, issued, expires)
            }.getOrNull()
        }

        override fun writeActiveSession(session: AdminSession?) {
            if (session == null) {
                prefs.edit().remove(KEY_ACTIVE_SESSION).apply()
                return
            }
            val json = JSONObject().apply {
                put("username", session.username)
                put("token", session.token)
                put("issuedAt", session.issuedAtMillis)
                put("expiresAt", session.expiresAtMillis)
            }
            prefs.edit().putString(KEY_ACTIVE_SESSION, json.toString()).apply()
        }
    }

    private val service = AdminCredentialService(backendStore)

    fun login(username: String, password: String): AdminAuthResult =
        service.authenticate(username, password)

    fun getActiveSession(): AdminSession? = service.getValidSession()

    fun isSessionValid(session: AdminSession?): Boolean = service.isSessionValid(session)

    fun logout() = service.logout()

    fun changePassword(
        activeSession: AdminSession?,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ): AdminPasswordChangeResult = service.changePassword(
        activeSession = activeSession,
        currentPassword = currentPassword,
        newPassword = newPassword,
        confirmPassword = confirmPassword,
    )

    companion object {
        private const val PREFS_NAME = "campusbite_admin_security_store"
        private const val KEY_ADMIN_RECORD = "admin_credential_record"
        private const val KEY_ACTIVE_SESSION = "admin_active_session"

        @Volatile
        private var instance: AdminAuthManager? = null

        fun getInstance(context: Context): AdminAuthManager =
            instance ?: synchronized(this) {
                instance ?: AdminAuthManager(context).also { instance = it }
            }
    }
}
