package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic helpers for member passwords and canonical contact identifiers.
 * Never logs or stores plaintext passwords; uses unique 16-byte random salt + PBKDF2-HMAC-SHA256.
 */
object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    const val DEFAULT_ITERATIONS = 120_000

    data class HashedPassword(
        val saltBase64: String,
        val hashBase64: String,
        val iterations: Int
    )

    fun hash(password: String, iterations: Int = DEFAULT_ITERATIONS): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = derive(password.toCharArray(), salt, iterations)
        return HashedPassword(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            hashBase64 = Base64.encodeToString(derived, Base64.NO_WRAP),
            iterations = iterations
        )
    }

    fun verify(
        password: String,
        saltBase64: String,
        expectedHashBase64: String,
        iterations: Int
    ): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank() || iterations < 10_000) return false
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = derive(password.toCharArray(), salt, iterations)
            val match = MessageDigest.isEqual(actual, expected)
            actual.fill(0)
            match
        } catch (_: Exception) {
            false
        }
    }

    private fun derive(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}

object ContactNormalizer {
    private val EMAIL_REGEX = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(raw: String): Boolean {
        val clean = normalizeEmail(raw)
        return clean.length in 5..128 && EMAIL_REGEX.matches(clean)
    }

    /**
     * Converts Bengali numerals to ASCII digits, strips formatting, and normalizes Bangladesh
     * prefixes (+8801... / 8801... -> 01...) so duplicates always produce the exact same key.
     */
    fun normalizePhoneKey(raw: String): String {
        val ascii = buildString(raw.length) {
            raw.forEach { ch ->
                val mapped = when (ch) {
                    '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
                    '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
                    else -> ch
                }
                if (mapped.isDigit()) append(mapped)
            }
        }
        return when {
            ascii.startsWith("8801") && ascii.length == 13 -> ascii.substring(2) // -> 01XXXXXXXXX
            ascii.startsWith("880") && ascii.length == 13 -> ascii.substring(2)
            ascii.startsWith("1") && ascii.length == 10 -> "0$ascii"
            else -> ascii
        }
    }

    fun isValidPhoneKey(phoneKey: String): Boolean =
        phoneKey.length in 10..15 && phoneKey.all { it.isDigit() }
}
