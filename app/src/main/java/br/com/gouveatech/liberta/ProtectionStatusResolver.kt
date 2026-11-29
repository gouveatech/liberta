package br.com.gouveatech.liberta

import android.content.Context
import android.net.VpnService

/** Estados reais da proteção exibidos pela interface do LIBERTA. */
internal enum class ProtectionVisualState {
    ACTIVE,
    INACTIVE,
    AWAITING_CONSENT,
    STARTING,
    DEGRADED,
    ERROR,
}

/** Retrato consolidado do estado atual do serviço de proteção. */
internal data class ProtectionSnapshot(
    val state: ProtectionVisualState,
    val lastErrorClass: String? = null,
    val degradedReason: String? = null,
)

/**
 * Resolve o estado visual da proteção exclusivamente a partir dos sinais reais
 * do serviço em execução, preferências gravadas e consentimento do sistema.
 */
internal object ProtectionStatusResolver {
    fun resolve(
        serviceRunning: Boolean,
        serviceStarting: Boolean,
        lastErrorClass: String?,
        awaitingVpnConsent: Boolean,
        vpnPreparedBySystem: Boolean,
        degradedReason: String? = null,
    ): ProtectionSnapshot = when {
        serviceRunning && !degradedReason.isNullOrBlank() -> ProtectionSnapshot(
            state = ProtectionVisualState.DEGRADED,
            degradedReason = degradedReason,
        )
        serviceRunning -> ProtectionSnapshot(ProtectionVisualState.ACTIVE)
        serviceStarting -> ProtectionSnapshot(ProtectionVisualState.STARTING)
        !lastErrorClass.isNullOrBlank() -> ProtectionSnapshot(
            state = ProtectionVisualState.ERROR,
            lastErrorClass = lastErrorClass,
        )
        awaitingVpnConsent && !vpnPreparedBySystem -> ProtectionSnapshot(
            state = ProtectionVisualState.AWAITING_CONSENT,
        )
        else -> ProtectionSnapshot(ProtectionVisualState.INACTIVE)
    }

    fun readCurrent(context: Context): ProtectionSnapshot {
        val serviceRunning = FilterVpnService.isRunningNow()
        val serviceStarting = FilterVpnService.isStartingNow()
        val protectionPrefs = context.getSharedPreferences(
            FilterVpnService.PREFERENCES,
            Context.MODE_PRIVATE,
        )
        val uiPrefs = UiPreferences(context)

        if (serviceRunning) {
            uiPrefs.isAwaitingVpnConsent = false
        }

        val lastError = protectionPrefs.getString(FilterVpnService.KEY_LAST_ERROR, null)
        val degradedReason = protectionPrefs.getString(FilterVpnService.KEY_DEGRADED_REASON, null)
        val vpnPrepared = runCatching { VpnService.prepare(context) == null }.getOrDefault(false)

        if (!serviceRunning && !serviceStarting &&
            protectionPrefs.getBoolean(FilterVpnService.KEY_ACTIVE, false)
        ) {
            // Limpa marcação antiga caso o processo ou a VPN tenha sido encerrado pelo sistema.
            protectionPrefs.edit().putBoolean(FilterVpnService.KEY_ACTIVE, false).apply()
        }

        return resolve(
            serviceRunning = serviceRunning,
            serviceStarting = serviceStarting,
            lastErrorClass = lastError,
            awaitingVpnConsent = uiPrefs.isAwaitingVpnConsent,
            vpnPreparedBySystem = vpnPrepared,
            degradedReason = degradedReason,
        )
    }
}
