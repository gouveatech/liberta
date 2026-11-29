package br.com.gouveatech.liberta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProtectionStatusResolverTest {
    @Test
    fun activeServiceTakesPrecedenceOverOtherFlags() {
        val snapshot = ProtectionStatusResolver.resolve(
            serviceRunning = true,
            serviceStarting = false,
            lastErrorClass = "SecurityException",
            awaitingVpnConsent = true,
            vpnPreparedBySystem = false,
        )

        assertEquals(ProtectionVisualState.ACTIVE, snapshot.state)
        assertNull(snapshot.lastErrorClass)
    }

    @Test
    fun knownPrivateDnsIncompatibilityIsReportedAsDegradedInsteadOfActive() {
        val snapshot = ProtectionStatusResolver.resolve(
            serviceRunning = true,
            serviceStarting = false,
            lastErrorClass = null,
            awaitingVpnConsent = false,
            vpnPreparedBySystem = true,
            degradedReason = FilterVpnService.DEGRADED_PRIVATE_DNS,
        )

        assertEquals(ProtectionVisualState.DEGRADED, snapshot.state)
        assertEquals(FilterVpnService.DEGRADED_PRIVATE_DNS, snapshot.degradedReason)
    }

    @Test
    fun startingServiceIsReportedWhileTunnelIsInitializing() {
        val snapshot = ProtectionStatusResolver.resolve(
            serviceRunning = false,
            serviceStarting = true,
            lastErrorClass = null,
            awaitingVpnConsent = false,
            vpnPreparedBySystem = true,
        )

        assertEquals(ProtectionVisualState.STARTING, snapshot.state)
    }

    @Test
    fun errorStateExposesRealFailureClassWhenServiceIsStopped() {
        val snapshot = ProtectionStatusResolver.resolve(
            serviceRunning = false,
            serviceStarting = false,
            lastErrorClass = "IllegalStateException",
            awaitingVpnConsent = false,
            vpnPreparedBySystem = false,
        )

        assertEquals(ProtectionVisualState.ERROR, snapshot.state)
        assertEquals("IllegalStateException", snapshot.lastErrorClass)
    }

    @Test
    fun awaitingConsentOnlyAppliesWhenSystemConsentIsPending() {
        val pending = ProtectionStatusResolver.resolve(
            serviceRunning = false,
            serviceStarting = false,
            lastErrorClass = null,
            awaitingVpnConsent = true,
            vpnPreparedBySystem = false,
        )
        assertEquals(ProtectionVisualState.AWAITING_CONSENT, pending.state)

        val alreadyPrepared = ProtectionStatusResolver.resolve(
            serviceRunning = false,
            serviceStarting = false,
            lastErrorClass = null,
            awaitingVpnConsent = true,
            vpnPreparedBySystem = true,
        )
        assertEquals(ProtectionVisualState.INACTIVE, alreadyPrepared.state)
    }
}
