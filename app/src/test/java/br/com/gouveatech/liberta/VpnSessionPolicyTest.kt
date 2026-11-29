package br.com.gouveatech.liberta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnSessionPolicyTest {
    @Test
    fun aRetiredSetupSessionCannotOwnOrRetireTheNewActivation() {
        val epochs = VpnSessionEpoch()
        val firstSession = epochs.begin()
        assertTrue(epochs.owns(firstSession))

        val secondSession = epochs.begin()
        assertNotEquals(firstSession, secondSession)
        assertFalse(epochs.owns(firstSession))
        assertTrue(epochs.owns(secondSession))
        assertFalse(epochs.retire(firstSession))
        assertTrue(epochs.owns(secondSession))
        assertTrue(epochs.retire(secondSession))
        assertFalse(epochs.owns(secondSession))
    }

    @Test
    fun retryBackoffIsProgressiveAndStopsAfterTheConfiguredLimit() {
        assertEquals(1_000L, VpnRetryPolicy.delayAfterFailure(0))
        assertEquals(2_000L, VpnRetryPolicy.delayAfterFailure(1))
        assertEquals(5_000L, VpnRetryPolicy.delayAfterFailure(2))
        assertEquals(15_000L, VpnRetryPolicy.delayAfterFailure(3))
        assertEquals(60_000L, VpnRetryPolicy.delayAfterFailure(4))
        assertNull(VpnRetryPolicy.delayAfterFailure(5))
    }

    @Test
    fun staleStopCallbackCannotFinalizeAReactivatedSession() {
        assertFalse(
            VpnStopPolicy.shouldFinalizeStop(
                stopTicket = 4L,
                currentTicket = 5L,
                protectionDesired = true,
                hasCurrentSession = true,
            ),
        )
        assertFalse(
            VpnStopPolicy.shouldFinalizeStop(
                stopTicket = 5L,
                currentTicket = 5L,
                protectionDesired = false,
                hasCurrentSession = true,
            ),
        )
        assertTrue(
            VpnStopPolicy.shouldFinalizeStop(
                stopTicket = 5L,
                currentTicket = 5L,
                protectionDesired = false,
                hasCurrentSession = false,
            ),
        )
    }
}
