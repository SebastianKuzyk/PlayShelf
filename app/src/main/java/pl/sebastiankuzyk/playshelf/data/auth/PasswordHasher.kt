package pl.sebastiankuzyk.playshelf.data.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ITERATIONS = 20_000
    private const val KEY_BITS = 256

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            Base64.getDecoder().decode(salt),
            ITERATIONS,
            KEY_BITS
        )
        val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(encoded)
    }

    fun matches(password: String, salt: String, expected: String): Boolean {
        return runCatching {
            val actual = Base64.getDecoder().decode(hash(password, salt))
            val stored = Base64.getDecoder().decode(expected)
            MessageDigest.isEqual(actual, stored)
        }.getOrDefault(false)
    }
}
