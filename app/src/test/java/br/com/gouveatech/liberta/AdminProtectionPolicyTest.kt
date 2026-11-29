package br.com.gouveatech.liberta

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminProtectionPolicyTest {
    @Test
    fun acceptsOnlyEightToTwelveNumericPinDigits() {
        assertFalse(AdminProtectionPolicy.isValidPin("1234567"))
        assertTrue(AdminProtectionPolicy.isValidPin("12345678"))
        assertTrue(AdminProtectionPolicy.isValidPin("123456789012"))
        assertFalse(AdminProtectionPolicy.isValidPin("1234567890123"))
        assertFalse(AdminProtectionPolicy.isValidPin("1234abcd"))
    }

    @Test
    fun pbkdf2IsStableForPinAndSaltAndChangesForAnotherSalt() {
        val salt = ByteArray(16) { it.toByte() }
        val anotherSalt = ByteArray(16) { (it + 1).toByte() }

        val first = AdminPinCrypto.derive("12345678", salt, "PBKDF2WithHmacSHA256")
        val second = AdminPinCrypto.derive("12345678", salt, "PBKDF2WithHmacSHA256")
        val different = AdminPinCrypto.derive("12345678", anotherSalt, "PBKDF2WithHmacSHA256")

        assertArrayEquals(first, second)
        assertNotEquals(AdminPinCrypto.encodeHex(first), AdminPinCrypto.encodeHex(different))
        assertTrue(AdminPinCrypto.matches(first, second))
        assertFalse(AdminPinCrypto.matches(first, different))
    }

    @Test
    fun pinHashAndSaltHexRoundTripAndRejectMalformedInput() {
        val input = byteArrayOf(0, 1, 15, 16, -1)

        assertArrayEquals(input, AdminPinCrypto.decodeHex(AdminPinCrypto.encodeHex(input)))
        assertNull(AdminPinCrypto.decodeHex("abc"))
        assertNull(AdminPinCrypto.decodeHex("0g"))
    }

    @Test
    fun usesSha256WhereAvailableAndSha1CompatibilityOnApi24And25() {
        assertEquals("PBKDF2WithHmacSHA1", AdminProtectionPolicy.pbkdf2Algorithm(24))
        assertEquals("PBKDF2WithHmacSHA1", AdminProtectionPolicy.pbkdf2Algorithm(25))
        assertEquals("PBKDF2WithHmacSHA256", AdminProtectionPolicy.pbkdf2Algorithm(26))
    }

    @Test
    fun reflectionPeriodCompletesAtTwentyFourHoursAndDoesNotTreatClockRollbackAsElapsed() {
        val requestedAt = 1_000_000L

        assertEquals(
            AdminProtectionPolicy.REFLECTION_PERIOD_MS,
            AdminProtectionPolicy.remainingMs(requestedAt, requestedAt),
        )
        assertEquals(
            AdminProtectionPolicy.REFLECTION_PERIOD_MS - 1,
            AdminProtectionPolicy.remainingMs(requestedAt, requestedAt + 1),
        )
        assertEquals(0L, AdminProtectionPolicy.remainingMs(requestedAt, requestedAt + 86_400_000L))
        assertEquals(
            AdminProtectionPolicy.REFLECTION_PERIOD_MS + 10_000L,
            AdminProtectionPolicy.remainingMs(requestedAt, requestedAt - 10_000L),
        )
        assertEquals(0L, AdminProtectionPolicy.remainingMs(0L, requestedAt))
    }

    @Test
    fun pinLockoutIncreasesInStagesAndNeverBecomesPermanent() {
        assertEquals(0L, AdminProtectionPolicy.pinLockoutMs(4))
        assertEquals(30_000L, AdminProtectionPolicy.pinLockoutMs(5))
        assertEquals(5L * 60L * 1000L, AdminProtectionPolicy.pinLockoutMs(8))
        assertEquals(30L * 60L * 1000L, AdminProtectionPolicy.pinLockoutMs(12))
        assertEquals(30L * 60L * 1000L, AdminProtectionPolicy.pinLockoutMs(Int.MAX_VALUE))
    }
}
