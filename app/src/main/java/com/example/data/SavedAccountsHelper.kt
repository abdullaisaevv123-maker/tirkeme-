package com.example.data

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Instagram-style saved account metadata stored locally in DataStore.
 * Never stores plaintext passwords or OAuth tokens — only display info + optional
 * salted PBKDF2-SHA256 app-lock password hash for quick local re-entry verification.
 */
data class SavedAccountEntry(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val lastUsedAt: Long = 0L,
    val passwordSaltB64: String = "",
    val passwordHashB64: String = "",
    val birthDate: String = ""
) {
    val hasAppPassword: Boolean
        get() = passwordSaltB64.isNotBlank() && passwordHashB64.isNotBlank()

    val avatarInitial: String
        get() = (displayName.trim().firstOrNull() ?: email.trim().firstOrNull() ?: 'C')
            .uppercaseChar()
            .toString()
}

object SavedAccountsCodec {
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val MAX_ACCOUNTS = 8

    fun decodeList(raw: String?): List<SavedAccountEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val email = o.optString("email", "").trim()
                    if (email.isBlank()) continue
                    add(
                        SavedAccountEntry(
                            uid = o.optString("uid", ""),
                            email = email,
                            displayName = o.optString("displayName", ""),
                            lastUsedAt = o.optLong("lastUsedAt", 0L),
                            passwordSaltB64 = o.optString("passwordSaltB64", ""),
                            passwordHashB64 = o.optString("passwordHashB64", ""),
                            birthDate = o.optString("birthDate", "")
                        )
                    )
                }
            }.sortedByDescending { it.lastUsedAt }.take(MAX_ACCOUNTS)
        }.getOrDefault(emptyList())
    }

    fun encodeList(list: List<SavedAccountEntry>): String {
        val arr = JSONArray()
        list.sortedByDescending { it.lastUsedAt }.take(MAX_ACCOUNTS).forEach { entry ->
            val o = JSONObject().apply {
                put("uid", entry.uid)
                put("email", entry.email)
                put("displayName", entry.displayName)
                put("lastUsedAt", entry.lastUsedAt)
                put("passwordSaltB64", entry.passwordSaltB64)
                put("passwordHashB64", entry.passwordHashB64)
                put("birthDate", entry.birthDate)
            }
            arr.put(o)
        }
        return arr.toString()
    }

    fun hashPassword(plainPassword: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = derivePbkdf2(plainPassword.toCharArray(), salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) to
            Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verifyPassword(plainPassword: String, saltB64: String, hashB64: String): Boolean {
        if (plainPassword.isBlank() || saltB64.isBlank() || hashB64.isBlank()) return false
        return runCatching {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expected = Base64.decode(hashB64, Base64.NO_WRAP)
            val actual = derivePbkdf2(plainPassword.toCharArray(), salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun derivePbkdf2(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            password.fill('\u0000')
        }
    }
}
