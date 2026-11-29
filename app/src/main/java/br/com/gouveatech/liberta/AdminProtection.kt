package br.com.gouveatech.liberta

import android.content.SharedPreferences
import android.os.Build
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal enum class PinCheckResult {
    VALID,
    INVALID,
    TEMPORARILY_LOCKED,
    NOT_CONFIGURED,
}

internal object AdminProtectionPolicy {
    const val REFLECTION_PERIOD_MS = 24L * 60L * 60L * 1000L
    const val MIN_PIN_DIGITS = 8
    const val MAX_PIN_DIGITS = 12

    fun isValidPin(pin: String): Boolean =
        pin.length in MIN_PIN_DIGITS..MAX_PIN_DIGITS && pin.all { it in '0'..'9' }

    fun deadline(requestedAtMs: Long): Long =
        if (requestedAtMs > Long.MAX_VALUE - REFLECTION_PERIOD_MS) {
            Long.MAX_VALUE
        } else {
            requestedAtMs + REFLECTION_PERIOD_MS
        }

    fun remainingMs(requestedAtMs: Long, nowMs: Long): Long {
        if (requestedAtMs <= 0L) return 0L
        val deadlineMs = deadline(requestedAtMs)
        return if (nowMs >= deadlineMs) 0L else deadlineMs - nowMs
    }

    fun pinLockoutMs(failedAttempts: Int): Long = when {
        failedAttempts < 5 -> 0L
        failedAttempts < 8 -> 30_000L
        failedAttempts < 12 -> 5L * 60L * 1000L
        else -> 30L * 60L * 1000L
    }

    fun pbkdf2Algorithm(sdkInt: Int): String =
        if (sdkInt >= Build.VERSION_CODES.O) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
}

internal object AdminPinCrypto {
    const val ITERATIONS = 210_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    fun newSalt(): ByteArray = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)

    fun derive(pin: String, salt: ByteArray, algorithm: String): ByteArray {
        val password = pin.toCharArray()
        val keySpec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(keySpec).encoded
        } finally {
            keySpec.clearPassword()
            password.fill('\u0000')
        }
    }

    fun encodeHex(bytes: ByteArray): String = buildString(bytes.size * 2) {
        val digits = "0123456789abcdef"
        bytes.forEach { byte ->
            val value = byte.toInt() and 0xff
            append(digits[value ushr 4])
            append(digits[value and 0x0f])
        }
    }

    fun decodeHex(value: String): ByteArray? {
        if (value.length % 2 != 0 || value.any { it.digitToIntOrNull(16) == null }) return null
        return ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }

    fun matches(expected: ByteArray, actual: ByteArray): Boolean =
        MessageDigest.isEqual(expected, actual)
}

internal class AdminProtectionStore(private val preferences: SharedPreferences) {
    val isConfigured: Boolean
        get() = preferences.contains(KEY_PIN_HASH) && preferences.contains(KEY_PIN_SALT)

    val disableRequestedAtMs: Long
        get() = preferences.getLong(KEY_DISABLE_REQUESTED_AT, 0L)

    fun configurePin(pin: String, confirmation: String): Boolean {
        if (isConfigured || !AdminProtectionPolicy.isValidPin(pin) || pin != confirmation) {
            return false
        }
        return writePin(pin)
    }

    fun replacePin(pin: String, confirmation: String): Boolean {
        if (!isConfigured || !AdminProtectionPolicy.isValidPin(pin) || pin != confirmation) {
            return false
        }
        return writePin(pin)
    }

    fun verifyPin(pin: String, nowMs: Long): PinCheckResult {
        if (!isConfigured) return PinCheckResult.NOT_CONFIGURED
        if (lockoutRemainingMs(nowMs) > 0L) return PinCheckResult.TEMPORARILY_LOCKED
        if (!AdminProtectionPolicy.isValidPin(pin)) return recordFailure(nowMs)

        val salt = AdminPinCrypto.decodeHex(preferences.getString(KEY_PIN_SALT, null).orEmpty())
            ?: return PinCheckResult.NOT_CONFIGURED
        val expected = AdminPinCrypto.decodeHex(preferences.getString(KEY_PIN_HASH, null).orEmpty())
            ?: return PinCheckResult.NOT_CONFIGURED
        val algorithm = preferences.getString(KEY_PIN_ALGORITHM, null)
            ?: return PinCheckResult.NOT_CONFIGURED
        val actual = AdminPinCrypto.derive(pin, salt, algorithm)
        val valid = AdminPinCrypto.matches(expected, actual)
        actual.fill(0)

        if (!valid) return recordFailure(nowMs)
        preferences.edit()
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL)
            .commit()
        return PinCheckResult.VALID
    }

    fun lockoutRemainingMs(nowMs: Long): Long {
        val lockoutUntil = preferences.getLong(KEY_LOCKOUT_UNTIL, 0L)
        return if (nowMs >= lockoutUntil) 0L else lockoutUntil - nowMs
    }

    fun requestDeactivation(nowMs: Long): Long? {
        val requestedAt = disableRequestedAtMs.takeIf { it > 0L } ?: nowMs
        return if (preferences.edit().putLong(KEY_DISABLE_REQUESTED_AT, requestedAt).commit()) {
            requestedAt
        } else {
            null
        }
    }

    fun cancelDeactivationRequest(): Boolean =
        preferences.edit().remove(KEY_DISABLE_REQUESTED_AT).commit()

    fun clearDeactivationRequest(): Boolean = cancelDeactivationRequest()

    fun removePinAndRequest(): Boolean = preferences.edit()
        .remove(KEY_PIN_SALT)
        .remove(KEY_PIN_HASH)
        .remove(KEY_PIN_ALGORITHM)
        .remove(KEY_FAILED_ATTEMPTS)
        .remove(KEY_LOCKOUT_UNTIL)
        .remove(KEY_DISABLE_REQUESTED_AT)
        .commit()

    private fun writePin(pin: String): Boolean {
        val salt = AdminPinCrypto.newSalt()
        val algorithm = AdminProtectionPolicy.pbkdf2Algorithm(Build.VERSION.SDK_INT)
        val derived = AdminPinCrypto.derive(pin, salt, algorithm)
        val success = preferences.edit()
            .putString(KEY_PIN_SALT, AdminPinCrypto.encodeHex(salt))
            .putString(KEY_PIN_HASH, AdminPinCrypto.encodeHex(derived))
            .putString(KEY_PIN_ALGORITHM, algorithm)
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL)
            .commit()
        salt.fill(0)
        derived.fill(0)
        return success
    }

    private fun recordFailure(nowMs: Long): PinCheckResult {
        val attempts = preferences.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val lockoutMs = AdminProtectionPolicy.pinLockoutMs(attempts)
        val editor = preferences.edit().putInt(KEY_FAILED_ATTEMPTS, attempts)
        if (lockoutMs > 0L) {
            val lockoutUntil = if (nowMs > Long.MAX_VALUE - lockoutMs) {
                Long.MAX_VALUE
            } else {
                nowMs + lockoutMs
            }
            editor.putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
        }
        editor.commit()
        return if (lockoutMs > 0L) PinCheckResult.TEMPORARILY_LOCKED else PinCheckResult.INVALID
    }

    companion object {
        const val PREFERENCES = "delegated_protection_v1"
        private const val KEY_PIN_SALT = "pin_salt_hex"
        private const val KEY_PIN_HASH = "pin_hash_hex"
        private const val KEY_PIN_ALGORITHM = "pin_algorithm"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until_ms"
        private const val KEY_DISABLE_REQUESTED_AT = "disable_requested_at_ms"
    }
}
