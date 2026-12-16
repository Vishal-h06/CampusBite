package com.example.auth

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class StudentAuthSession(
    val uid: String,
    val fullName: String,
    val email: String,
    val rememberMe: Boolean,
)

sealed interface StudentAuthResult {
    data class Success(val session: StudentAuthSession, val message: String) : StudentAuthResult
    data class Error(val message: String) : StudentAuthResult
}

/**
 * Pure Kotlin validation & password-hashing helpers (unit-testable on JVM without Android framework).
 */
object AuthSecurityHelper {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(email: String): Boolean {
        val cleaned = normalizeEmail(email)
        return cleaned.length in 5..120 && EMAIL_REGEX.matches(cleaned)
    }

    fun validateRegistration(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): String? {
        val trimmedName = fullName.trim()
        if (trimmedName.length < 2) {
            return "Please enter your full name (at least 2 characters)."
        }
        if (!isValidEmail(email)) {
            return "Please enter a valid college email address."
        }
        if (password.length < 6) {
            return "Password must be at least 6 characters long."
        }
        if (password != confirmPassword) {
            return "Passwords do not match. Please re-enter carefully."
        }
        return null
    }

    fun validateLogin(email: String, password: String): String? {
        if (!isValidEmail(email)) {
            return "Please enter a valid email address."
        }
        if (password.isBlank()) {
            return "Please enter your password."
        }
        return null
    }

    fun generateSaltBytes(): ByteArray {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun hashPasswordBytes(password: String, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } catch (_: Exception) {
            // Fallback for older JVMs without PBKDF2WithHmacSHA256
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.digest(password.toByteArray(Charsets.UTF_8))
        }
    }

    fun verifyPasswordBytes(password: String, salt: ByteArray, expectedHash: ByteArray): Boolean {
        val candidate = hashPasswordBytes(password, salt)
        return MessageDigest.isEqual(candidate, expectedHash)
    }

    fun deriveStudentUid(normalizedEmail: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalizedEmail.toByteArray(Charsets.UTF_8))
        val hex = digest.take(12).joinToString("") { "%02x".format(it) }
        return "amc_student_$hex"
    }
}

/**
 * Local email/password student account store and Remember-Me session manager
 * for AMC Engineering College students, working cleanly alongside Google Sign-In.
 */
class StudentAuthManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun getRememberedSession(): StudentAuthSession? {
        val remembered = prefs.getBoolean(KEY_SESSION_REMEMBER, false)
        if (!remembered) return null
        val uid = prefs.getString(KEY_SESSION_UID, null)?.takeIf { it.isNotBlank() } ?: return null
        val name = prefs.getString(KEY_SESSION_NAME, null)?.takeIf { it.isNotBlank() } ?: "AMC Student"
        val email = prefs.getString(KEY_SESSION_EMAIL, null)?.takeIf { it.isNotBlank() } ?: return null
        return StudentAuthSession(
            uid = uid,
            fullName = name,
            email = email,
            rememberMe = true,
        )
    }

    fun getLastUsedEmail(): String = prefs.getString(KEY_LAST_EMAIL, "").orEmpty()

    fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): StudentAuthResult {
        val validationError = AuthSecurityHelper.validateRegistration(
            fullName = fullName,
            email = email,
            password = password,
            confirmPassword = confirmPassword,
        )
        if (validationError != null) {
            return StudentAuthResult.Error(validationError)
        }

        val normalizedEmail = AuthSecurityHelper.normalizeEmail(email)
        val accounts = readAccountsMap()
        if (accounts.has(normalizedEmail)) {
            return StudentAuthResult.Error("An account with this email already exists. Please log in instead.")
        }

        val salt = AuthSecurityHelper.generateSaltBytes()
        val hash = AuthSecurityHelper.hashPasswordBytes(password, salt)
        val uid = AuthSecurityHelper.deriveStudentUid(normalizedEmail)
        val cleanedName = fullName.trim().take(80)

        val accountJson = JSONObject().apply {
            put("uid", uid)
            put("fullName", cleanedName)
            put("email", normalizedEmail)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            put("createdAt", System.currentTimeMillis())
        }
        accounts.put(normalizedEmail, accountJson)
        saveAccountsMap(accounts)

        val session = StudentAuthSession(
            uid = uid,
            fullName = cleanedName,
            email = normalizedEmail,
            rememberMe = true,
        )
        persistSession(session)
        return StudentAuthResult.Success(
            session = session,
            message = "Welcome to CampusBite, $cleanedName!",
        )
    }

    fun login(
        email: String,
        password: String,
        rememberMe: Boolean,
    ): StudentAuthResult {
        val validationError = AuthSecurityHelper.validateLogin(email, password)
        if (validationError != null) {
            return StudentAuthResult.Error(validationError)
        }

        val normalizedEmail = AuthSecurityHelper.normalizeEmail(email)
        val accounts = readAccountsMap()
        val accountJson = accounts.optJSONObject(normalizedEmail)
            ?: return StudentAuthResult.Error(
                "No AMC student account found for $normalizedEmail. Tap Sign Up below to create one."
            )

        val saltB64 = accountJson.optString("salt")
        val hashB64 = accountJson.optString("hash")
        if (saltB64.isBlank() || hashB64.isBlank()) {
            return StudentAuthResult.Error("Account record could not be verified. Please reset your password.")
        }

        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
        if (!AuthSecurityHelper.verifyPasswordBytes(password, salt, expectedHash)) {
            return StudentAuthResult.Error("Incorrect password. Please try again or tap Forgot Password.")
        }

        val session = StudentAuthSession(
            uid = accountJson.optString("uid").ifBlank { AuthSecurityHelper.deriveStudentUid(normalizedEmail) },
            fullName = accountJson.optString("fullName").ifBlank { "AMC Student" },
            email = normalizedEmail,
            rememberMe = rememberMe,
        )
        persistSession(session)
        return StudentAuthResult.Success(
            session = session,
            message = "Signed in as ${session.fullName}",
        )
    }

    fun resetPassword(
        email: String,
        newPassword: String,
        confirmPassword: String,
    ): String? {
        if (!AuthSecurityHelper.isValidEmail(email)) {
            return "Please enter a valid registered email address."
        }
        if (newPassword.length < 6) {
            return "New password must be at least 6 characters long."
        }
        if (newPassword != confirmPassword) {
            return "New passwords do not match."
        }
        val normalizedEmail = AuthSecurityHelper.normalizeEmail(email)
        val accounts = readAccountsMap()
        val accountJson = accounts.optJSONObject(normalizedEmail)
            ?: return "No registered account found for $normalizedEmail."

        val salt = AuthSecurityHelper.generateSaltBytes()
        val hash = AuthSecurityHelper.hashPasswordBytes(newPassword, salt)
        accountJson.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
        accountJson.put("hash", Base64.encodeToString(hash, Base64.NO_WRAP))
        accounts.put(normalizedEmail, accountJson)
        saveAccountsMap(accounts)
        return null
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_SESSION_UID)
            .remove(KEY_SESSION_NAME)
            .remove(KEY_SESSION_EMAIL)
            .putBoolean(KEY_SESSION_REMEMBER, false)
            .apply()
    }

    private fun persistSession(session: StudentAuthSession) {
        val editor = prefs.edit().putString(KEY_LAST_EMAIL, session.email)
        if (session.rememberMe) {
            editor
                .putString(KEY_SESSION_UID, session.uid)
                .putString(KEY_SESSION_NAME, session.fullName)
                .putString(KEY_SESSION_EMAIL, session.email)
                .putBoolean(KEY_SESSION_REMEMBER, true)
        } else {
            editor
                .remove(KEY_SESSION_UID)
                .remove(KEY_SESSION_NAME)
                .remove(KEY_SESSION_EMAIL)
                .putBoolean(KEY_SESSION_REMEMBER, false)
        }
        editor.apply()
    }

    private fun readAccountsMap(): JSONObject {
        val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }

    private fun saveAccountsMap(accounts: JSONObject) {
        prefs.edit().putString(KEY_ACCOUNTS_JSON, accounts.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "campusbite_student_auth_store"
        private const val KEY_ACCOUNTS_JSON = "accounts_json"
        private const val KEY_SESSION_UID = "session_uid"
        private const val KEY_SESSION_NAME = "session_name"
        private const val KEY_SESSION_EMAIL = "session_email"
        private const val KEY_SESSION_REMEMBER = "session_remember"
        private const val KEY_LAST_EMAIL = "last_used_email"
    }
}
