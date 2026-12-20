package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun generateSaltHex(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return salt.toHexString()
    }

    fun hashPin(pin: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val hash = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return hash.toHexString()
    }

    fun verifyPin(pin: String, storedHashHex: String, saltHex: String): Boolean {
        if (pin.isEmpty() || storedHashHex.isEmpty() || saltHex.isEmpty()) return false
        return try {
            val computed = hashPin(pin, saltHex).hexToBytes()
            val stored = storedHashHex.hexToBytes()
            MessageDigest.isEqual(computed, stored)
        } catch (_: Exception) {
            false
        }
    }

    private fun ByteArray.toHexString(): String {
        val chars = CharArray(size * 2)
        val hexDigits = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            chars[i * 2] = hexDigits[v ushr 4]
            chars[i * 2 + 1] = hexDigits[v and 0x0F]
        }
        return String(chars)
    }

    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0) { "Invalid hex string length" }
        val result = ByteArray(length / 2)
        var i = 0
        while (i < length) {
            val high = Character.digit(this[i], 16)
            val low = Character.digit(this[i + 1], 16)
            require(high >= 0 && low >= 0) { "Invalid hex character" }
            result[i / 2] = ((high shl 4) + low).toByte()
            i += 2
        }
        return result
    }
}
