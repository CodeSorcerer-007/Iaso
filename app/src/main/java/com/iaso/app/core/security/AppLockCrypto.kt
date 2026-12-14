package com.iaso.app.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Handles salted PBKDF2 hashing and constant-time verification for the optional 4-digit App Lock PIN.
 * Plaintext PINs are never persisted or logged.
 */
object AppLockCrypto {
    private const val VERSION_PREFIX = "v1"
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256

    fun hashPin(pin: String): String {
        require(pin.length >= 4 && pin.all { it.isDigit() }) { "PIN must contain at least 4 digits." }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val digest = derive(pin, salt)
        return "$VERSION_PREFIX:${salt.toHex()}:${digest.toHex()}"
    }

    fun verifyPin(pin: String, storedHash: String?): Boolean {
        if (pin.isBlank() || storedHash.isNullOrBlank()) return false
        val parts = storedHash.split(":")
        if (parts.size != 3 || parts[0] != VERSION_PREFIX) return false
        val salt = parts[1].fromHexOrNull() ?: return false
        val expected = parts[2].fromHexOrNull() ?: return false
        val actual = derive(pin, salt)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        return runCatching {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            factory.generateSecret(spec).encoded
        }.getOrElse {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(salt)
            md.digest(pin.toByteArray(Charsets.UTF_8))
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHexOrNull(): ByteArray? {
        if (length % 2 != 0) return null
        return runCatching {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}
