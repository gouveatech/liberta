package br.com.gouveatech.liberta

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Preferências exclusivas de apresentação e helpers compartilhados da UI. */
internal class UiPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isOnboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()
        }

    var isAwaitingVpnConsent: Boolean
        get() = prefs.getBoolean(KEY_AWAITING_VPN_CONSENT, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AWAITING_VPN_CONSENT, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "liberta_ui_v1"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_AWAITING_VPN_CONSENT = "awaiting_vpn_consent"
    }
}

internal object LibertaUiHelpers {
    private val ptBrLocale = Locale.forLanguageTag("pt-BR")

    fun formatRemainingDuration(context: Context, milliseconds: Long): String {
        val clamped = milliseconds.coerceAtLeast(0L)
        if (clamped < 60_000L) {
            return context.getString(R.string.time_remaining_less_than_minute)
        }
        val totalMinutes = (clamped + 59_999L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) {
            context.getString(R.string.time_remaining_hours_minutes, hours, minutes)
        } else {
            context.getString(R.string.time_remaining_minutes_only, minutes)
        }
    }

    fun formatDeadline(deadlineMs: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, ptBrLocale)
            .format(Date(deadlineMs))

    fun openAndroidVpnSettings(context: Context) {
        try {
            context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.help_vpn_settings_fallback),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun openSafeTestAddress(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.settings_no_browser),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun startProtectionService(context: Context) {
        val intent = Intent(context, FilterVpnService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }
}
