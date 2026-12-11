package com.example.util

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object CompanyCrypto {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private const val PASSWORD_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val secureRandom = SecureRandom()

    fun normalizeLoginId(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "")

    fun normalizeFarmerMobileLoginId(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10 && (digits.startsWith("91") || digits.startsWith("0"))) {
            digits.takeLast(10)
        } else {
            digits
        }
    }

    fun generateUniqueUserPassword(length: Int = 8): String {
        val safeLen = length.coerceIn(6, 16)
        val sb = StringBuilder(safeLen)
        repeat(safeLen) {
            val idx = secureRandom.nextInt(PASSWORD_CHARS.length)
            sb.append(PASSWORD_CHARS[idx])
        }
        return sb.toString()
    }

    fun directoryKeyForLoginId(rawLoginId: String): String {
        val normalized = normalizeLoginId(rawLoginId)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun aliasKeyForLoginId(rawLoginId: String): String =
        directoryKeyForLoginId(rawLoginId)

    fun directoryKeyForCompanyLoginId(companyId: String, rawLoginId: String): String {
        val cleanCompany = companyId.trim()
        val normalized = normalizeLoginId(rawLoginId)
        val input = "$cleanCompany:$normalized"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    suspend fun hashPassword(password: String, saltBase64: String): String = withContext(Dispatchers.Default) {
        val saltBytes = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH_BITS)
        try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            val hashBytes = factory.generateSecret(spec).encoded
            Base64.encodeToString(hashBytes, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    suspend fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computed = runCatching { hashPassword(password, saltBase64) }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHashBase64.toByteArray(Charsets.UTF_8)
        )
    }
}
