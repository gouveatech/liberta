package br.com.gouveatech.liberta

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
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
    const val MATURE_REQUEST_VALIDITY_MS = 24L * 60L * 60L * 1000L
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

internal interface AdminTimeSource {
    fun wallTimeMs(): Long
    fun elapsedRealtimeMs(): Long
    fun bootCount(): Int
}

internal class AndroidAdminTimeSource(context: Context) : AdminTimeSource {
    private val resolver = context.applicationContext.contentResolver

    override fun wallTimeMs(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
    override fun bootCount(): Int = runCatching {
        Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT, UNKNOWN_BOOT_COUNT)
    }.getOrDefault(UNKNOWN_BOOT_COUNT)

    private companion object {
        const val UNKNOWN_BOOT_COUNT = -1
    }
}

internal class AdminProtectionStore(
    private val preferences: SharedPreferences,
    private val timeSource: AdminTimeSource,
) {
    val isConfigured: Boolean
        get() = preferences.contains(KEY_PIN_HASH) && preferences.contains(KEY_PIN_SALT)

    val disableRequestedAtMs: Long
        get() = currentRequest()?.wallTimeMs ?: 0L

    fun deactivationRemainingMs(): Long {
        val request = currentRequest() ?: return 0L
        return (AdminProtectionPolicy.REFLECTION_PERIOD_MS - (now().elapsedMs - request.startedElapsedMs))
            .coerceAtLeast(0L)
    }

    fun deactivationDeadlineWallTimeMs(): Long {
        val remaining = deactivationRemainingMs()
        return safeAdd(now().wallMs, remaining)
    }

    fun maturedRequestRemainingValidityMs(): Long? {
        val request = currentRequest() ?: return null
        if (deactivationRemainingMs() > 0L) return null
        val now = now()
        val maturedAt = safeAdd(request.startedElapsedMs, AdminProtectionPolicy.REFLECTION_PERIOD_MS)
        val maturedBoot = preferences.getInt(KEY_REQUEST_MATURED_BOOT, UNKNOWN_BOOT_COUNT)
        val storedMaturity = preferences.getLong(KEY_REQUEST_MATURED_ELAPSED, -1L)
        if (maturedBoot != now.bootCount || storedMaturity != maturedAt) {
            preferences.edit()
                .putLong(KEY_REQUEST_MATURED_ELAPSED, maturedAt)
                .putInt(KEY_REQUEST_MATURED_BOOT, now.bootCount)
                .commit()
        }
        val remaining = AdminProtectionPolicy.MATURE_REQUEST_VALIDITY_MS -
            (now.elapsedMs - maturedAt)
        if (remaining <= 0L) {
            clearDeactivationRequest()
            return 0L
        }
        return remaining
    }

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

    fun verifyPin(pin: String): PinCheckResult {
        if (!isConfigured) return PinCheckResult.NOT_CONFIGURED
        if (lockoutRemainingMs() > 0L) return PinCheckResult.TEMPORARILY_LOCKED
        if (!AdminProtectionPolicy.isValidPin(pin)) return recordFailure()

        val salt = AdminPinCrypto.decodeHex(preferences.getString(KEY_PIN_SALT, null).orEmpty())
            ?: return PinCheckResult.NOT_CONFIGURED
        val expected = AdminPinCrypto.decodeHex(preferences.getString(KEY_PIN_HASH, null).orEmpty())
            ?: return PinCheckResult.NOT_CONFIGURED
        val algorithm = preferences.getString(KEY_PIN_ALGORITHM, null)
            ?: return PinCheckResult.NOT_CONFIGURED
        val actual = AdminPinCrypto.derive(pin, salt, algorithm)
        val valid = AdminPinCrypto.matches(expected, actual)
        actual.fill(0)

        if (!valid) return recordFailure()
        preferences.edit()
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_DURATION)
            .remove(KEY_LOCKOUT_STARTED_ELAPSED)
            .remove(KEY_LOCKOUT_BOOT)
            .remove(KEY_LEGACY_LOCKOUT_UNTIL)
            .commit()
        return PinCheckResult.VALID
    }

    fun lockoutRemainingMs(): Long {
        var duration = preferences.getLong(KEY_LOCKOUT_DURATION, 0L)
        if (duration <= 0L && preferences.contains(KEY_LEGACY_LOCKOUT_UNTIL)) {
            val attempts = preferences.getInt(KEY_FAILED_ATTEMPTS, 0)
            duration = AdminProtectionPolicy.pinLockoutMs(attempts)
            if (duration > 0L) {
                val now = now()
                preferences.edit()
                    .putLong(KEY_LOCKOUT_DURATION, duration)
                    .putLong(KEY_LOCKOUT_STARTED_ELAPSED, now.elapsedMs)
                    .putInt(KEY_LOCKOUT_BOOT, now.bootCount)
                    .remove(KEY_LEGACY_LOCKOUT_UNTIL)
                    .commit()
            }
        }
        if (duration <= 0L) return 0L
        val now = now()
        val startedAt = preferences.getLong(KEY_LOCKOUT_STARTED_ELAPSED, -1L)
        val boot = preferences.getInt(KEY_LOCKOUT_BOOT, UNKNOWN_BOOT_COUNT)
        if (boot != now.bootCount || startedAt < 0L || now.elapsedMs < startedAt) {
            preferences.edit()
                .putLong(KEY_LOCKOUT_STARTED_ELAPSED, now.elapsedMs)
                .putInt(KEY_LOCKOUT_BOOT, now.bootCount)
                .commit()
            return duration
        }
        val remaining = duration - (now.elapsedMs - startedAt)
        if (remaining <= 0L) clearLockoutDeadline()
        return remaining.coerceAtLeast(0L)
    }

    fun requestDeactivation(): Long? {
        val existing = currentRequest()
        if (existing != null) return existing.wallTimeMs
        val now = now()
        val success = preferences.edit()
            .putLong(KEY_DISABLE_REQUESTED_AT, now.wallMs)
            .putLong(KEY_REQUEST_STARTED_ELAPSED, now.elapsedMs)
            .putInt(KEY_REQUEST_BOOT, now.bootCount)
            .remove(KEY_REQUEST_MATURED_ELAPSED)
            .remove(KEY_REQUEST_MATURED_BOOT)
            .commit()
        return if (success) now.wallMs else null
    }

    fun cancelDeactivationRequest(): Boolean = preferences.edit()
        .remove(KEY_DISABLE_REQUESTED_AT)
        .remove(KEY_REQUEST_STARTED_ELAPSED)
        .remove(KEY_REQUEST_BOOT)
        .remove(KEY_REQUEST_MATURED_ELAPSED)
        .remove(KEY_REQUEST_MATURED_BOOT)
        .commit()

    fun clearDeactivationRequest(): Boolean = cancelDeactivationRequest()

    fun removePinAndRequest(): Boolean = preferences.edit()
        .remove(KEY_PIN_SALT)
        .remove(KEY_PIN_HASH)
        .remove(KEY_PIN_ALGORITHM)
        .remove(KEY_FAILED_ATTEMPTS)
        .remove(KEY_LOCKOUT_DURATION)
        .remove(KEY_LOCKOUT_STARTED_ELAPSED)
        .remove(KEY_LOCKOUT_BOOT)
        .remove(KEY_LEGACY_LOCKOUT_UNTIL)
        .remove(KEY_DISABLE_REQUESTED_AT)
        .remove(KEY_REQUEST_STARTED_ELAPSED)
        .remove(KEY_REQUEST_BOOT)
        .remove(KEY_REQUEST_MATURED_ELAPSED)
        .remove(KEY_REQUEST_MATURED_BOOT)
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
            .remove(KEY_LOCKOUT_DURATION)
            .remove(KEY_LOCKOUT_STARTED_ELAPSED)
            .remove(KEY_LOCKOUT_BOOT)
            .remove(KEY_LEGACY_LOCKOUT_UNTIL)
            .commit()
        salt.fill(0)
        derived.fill(0)
        return success
    }

    private fun recordFailure(): PinCheckResult {
        val attempts = preferences.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val lockoutMs = AdminProtectionPolicy.pinLockoutMs(attempts)
        val editor = preferences.edit().putInt(KEY_FAILED_ATTEMPTS, attempts)
        if (lockoutMs > 0L) {
            val now = now()
            editor.putLong(KEY_LOCKOUT_DURATION, lockoutMs)
                .putLong(KEY_LOCKOUT_STARTED_ELAPSED, now.elapsedMs)
                .putInt(KEY_LOCKOUT_BOOT, now.bootCount)
        }
        editor.commit()
        return if (lockoutMs > 0L) PinCheckResult.TEMPORARILY_LOCKED else PinCheckResult.INVALID
    }

    private data class Request(val wallTimeMs: Long, val startedElapsedMs: Long)
    private data class ClockSnapshot(val wallMs: Long, val elapsedMs: Long, val bootCount: Int)

    private fun currentRequest(): Request? {
        val wallTime = preferences.getLong(KEY_DISABLE_REQUESTED_AT, 0L)
        if (wallTime <= 0L) return null
        val now = now()
        val startedAt = preferences.getLong(KEY_REQUEST_STARTED_ELAPSED, -1L)
        val storedBoot = preferences.getInt(KEY_REQUEST_BOOT, UNKNOWN_BOOT_COUNT)
        if (storedBoot != now.bootCount || startedAt < 0L || now.elapsedMs < startedAt) {
            val rebased = preferences.edit()
                .putLong(KEY_DISABLE_REQUESTED_AT, now.wallMs)
                .putLong(KEY_REQUEST_STARTED_ELAPSED, now.elapsedMs)
                .putInt(KEY_REQUEST_BOOT, now.bootCount)
                .remove(KEY_REQUEST_MATURED_ELAPSED)
                .remove(KEY_REQUEST_MATURED_BOOT)
                .commit()
            if (!rebased) return null
            return Request(now.wallMs, now.elapsedMs)
        }

        val reflectionElapsed = now.elapsedMs - startedAt
        if (reflectionElapsed >= AdminProtectionPolicy.REFLECTION_PERIOD_MS) {
            val maturedAt = safeAdd(startedAt, AdminProtectionPolicy.REFLECTION_PERIOD_MS)
            val storedMaturity = preferences.getLong(KEY_REQUEST_MATURED_ELAPSED, -1L)
            val maturedBoot = preferences.getInt(KEY_REQUEST_MATURED_BOOT, UNKNOWN_BOOT_COUNT)
            if (maturedBoot != now.bootCount || storedMaturity != maturedAt) {
                preferences.edit()
                    .putLong(KEY_REQUEST_MATURED_ELAPSED, maturedAt)
                    .putInt(KEY_REQUEST_MATURED_BOOT, now.bootCount)
                    .commit()
            }
            if (now.elapsedMs - maturedAt >= AdminProtectionPolicy.MATURE_REQUEST_VALIDITY_MS) {
                clearDeactivationRequest()
                return null
            }
        }
        return Request(wallTime, startedAt)
    }

    private fun clearLockoutDeadline() {
        preferences.edit()
            .remove(KEY_LOCKOUT_DURATION)
            .remove(KEY_LOCKOUT_STARTED_ELAPSED)
            .remove(KEY_LOCKOUT_BOOT)
            .commit()
    }

    private fun now() = ClockSnapshot(
        wallMs = timeSource.wallTimeMs(),
        elapsedMs = timeSource.elapsedRealtimeMs(),
        bootCount = timeSource.bootCount(),
    )

    private fun safeAdd(left: Long, right: Long): Long =
        if (left > Long.MAX_VALUE - right) Long.MAX_VALUE else left + right

    companion object {
        const val PREFERENCES = "delegated_protection_v1"
        private const val KEY_PIN_SALT = "pin_salt_hex"
        private const val KEY_PIN_HASH = "pin_hash_hex"
        private const val KEY_PIN_ALGORITHM = "pin_algorithm"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LEGACY_LOCKOUT_UNTIL = "lockout_until_ms"
        private const val KEY_LOCKOUT_DURATION = "lockout_duration_ms"
        private const val KEY_LOCKOUT_STARTED_ELAPSED = "lockout_started_elapsed_ms"
        private const val KEY_LOCKOUT_BOOT = "lockout_boot_count"
        private const val KEY_DISABLE_REQUESTED_AT = "disable_requested_at_ms"
        private const val KEY_REQUEST_STARTED_ELAPSED = "disable_request_started_elapsed_ms"
        private const val KEY_REQUEST_BOOT = "disable_request_boot_count"
        private const val KEY_REQUEST_MATURED_ELAPSED = "disable_request_matured_elapsed_ms"
        private const val KEY_REQUEST_MATURED_BOOT = "disable_request_matured_boot_count"
        private const val UNKNOWN_BOOT_COUNT = -1
    }
}
