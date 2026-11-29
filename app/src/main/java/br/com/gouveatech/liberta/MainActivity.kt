package br.com.gouveatech.liberta

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import br.com.gouveatech.liberta.databinding.ActivityMainBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Painel principal do LIBERTA.
 * Exibe o estado real da proteção local, contagem regressiva de 24 h quando ativa
 * e atalhos para pessoa de confiança, configurações e ajuda/recuperação.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val mainHandler = Handler(Looper.getMainLooper())
    private val uiPrefs by lazy { UiPreferences(this) }
    private val adminStore by lazy {
        AdminProtectionStore(
            getSharedPreferences(AdminProtectionStore.PREFERENCES, MODE_PRIVATE),
            AndroidAdminTimeSource(this),
        )
    }

    private val refreshTicker = object : Runnable {
        override fun run() {
            refreshUi()
            mainHandler.postDelayed(this, STATUS_REFRESH_INTERVAL_MS)
        }
    }

    private val pinSetupForActivationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            beginVpnConsentFlow()
        } else {
            refreshUi()
        }
    }

    private val vpnConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        uiPrefs.isAwaitingVpnConsent = false
        if (result.resultCode == RESULT_OK) {
            LibertaUiHelpers.startProtectionService(this)
            refreshSoon()
        } else {
            Toast.makeText(this, R.string.onboarding_vpn_denied, Toast.LENGTH_LONG).show()
            refreshUi()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnMainHelp.setOnClickListener {
            startActivity(Intent(this, HelpRecoveryActivity::class.java))
        }
        binding.btnMainSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.btnMainManageTrusted.setOnClickListener {
            startActivity(Intent(this, TrustedPersonActivity::class.java))
        }
        binding.btnMainPrivacy.setOnClickListener {
            startActivity(Intent(this, PrivacyActivity::class.java))
        }
        binding.btnMainErrorRecovery.setOnClickListener {
            startActivity(Intent(this, HelpRecoveryActivity::class.java))
        }
        binding.btnBannerCancelRequest.setOnClickListener {
            cancelPendingRequest()
        }
        binding.btnBannerDetails.setOnClickListener {
            startActivity(Intent(this, DeactivationRequestActivity::class.java))
        }

        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        mainHandler.removeCallbacks(refreshTicker)
        mainHandler.post(refreshTicker)
    }

    override fun onPause() {
        mainHandler.removeCallbacks(refreshTicker)
        super.onPause()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(refreshTicker)
        super.onDestroy()
    }

    internal fun refreshUi() {
        val snapshot = ProtectionStatusResolver.readCurrent(this)
        renderProtectionCard(snapshot)
        renderReflectionBanner(snapshot)
        renderTrustedSummary()
    }

    private fun renderProtectionCard(snapshot: ProtectionSnapshot) {
        when (snapshot.state) {
            ProtectionVisualState.ACTIVE -> {
                binding.ivStatusShield.setImageResource(R.drawable.ic_shield_active)
                binding.ivStatusShield.contentDescription = getString(R.string.cd_status_active)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_badge_active)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(this, R.color.liberta_status_active_fg),
                )
                binding.tvStatusBadge.text = getString(R.string.dashboard_status_active_badge)
                binding.tvStatusTitle.text = getString(R.string.dashboard_status_active_title)
                binding.tvStatusDescription.text = getString(R.string.dashboard_status_active_desc)
                binding.cardProtectionStatus.strokeColor =
                    ContextCompat.getColor(this, R.color.liberta_status_active_border)
                binding.btnMainErrorRecovery.visibility = View.GONE
                configureActiveProtectionAction()
            }

            ProtectionVisualState.STARTING -> {
                binding.ivStatusShield.setImageResource(R.drawable.ic_shield_active)
                binding.ivStatusShield.contentDescription = getString(R.string.cd_status_active)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_badge_active)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(this, R.color.liberta_status_active_fg),
                )
                binding.tvStatusBadge.text = getString(R.string.dashboard_status_starting_badge)
                binding.tvStatusTitle.text = getString(R.string.dashboard_status_starting_title)
                binding.tvStatusDescription.text =
                    getString(R.string.dashboard_status_starting_desc)
                binding.cardProtectionStatus.strokeColor =
                    ContextCompat.getColor(this, R.color.liberta_status_active_border)
                binding.btnMainProtectionAction.text =
                    getString(R.string.dashboard_status_starting_badge)
                binding.btnMainProtectionAction.isEnabled = false
                binding.btnMainErrorRecovery.visibility = View.GONE
            }

            ProtectionVisualState.DEGRADED -> {
                binding.ivStatusShield.setImageResource(R.drawable.ic_shield_error)
                binding.ivStatusShield.contentDescription = getString(R.string.cd_status_error)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_badge_warning)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(this, R.color.liberta_status_warning_fg),
                )
                binding.tvStatusBadge.text = getString(R.string.dashboard_status_degraded_badge)
                binding.tvStatusTitle.text = getString(R.string.dashboard_status_degraded_title)
                binding.tvStatusDescription.text = getString(
                    if (snapshot.degradedReason == FilterVpnService.DEGRADED_PRIVATE_DNS) {
                        R.string.dashboard_status_degraded_private_dns
                    } else {
                        R.string.dashboard_status_degraded_no_network
                    },
                )
                binding.cardProtectionStatus.strokeColor =
                    ContextCompat.getColor(this, R.color.liberta_status_warning_border)
                binding.btnMainErrorRecovery.visibility = View.VISIBLE
                configureActiveProtectionAction()
            }

            ProtectionVisualState.AWAITING_CONSENT -> {
                binding.ivStatusShield.setImageResource(R.drawable.ic_shield_reflection)
                binding.ivStatusShield.contentDescription =
                    getString(R.string.cd_status_inactive)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_badge_warning)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(this, R.color.liberta_status_warning_fg),
                )
                binding.tvStatusBadge.text = getString(R.string.dashboard_status_consent_badge)
                binding.tvStatusTitle.text = getString(R.string.dashboard_status_consent_title)
                binding.tvStatusDescription.text = getString(R.string.dashboard_status_consent_desc)
                binding.cardProtectionStatus.strokeColor =
                    ContextCompat.getColor(this, R.color.liberta_status_warning_border)
                binding.btnMainProtectionAction.text = getString(R.string.dashboard_btn_activate)
                binding.btnMainProtectionAction.isEnabled = true
                binding.btnMainProtectionAction.setOnClickListener { beginActivation() }
                binding.btnMainErrorRecovery.visibility = View.GONE
            }

            ProtectionVisualState.ERROR -> {
                binding.ivStatusShield.setImageResource(R.drawable.ic_shield_error)
                binding.ivStatusShield.contentDescription = getString(R.string.cd_status_error)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_badge_error)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(this, R.color.liberta_status_error_fg),
                )
                binding.tvStatusBadge.text = getString(R.string.dashboard_status_error_badge)
                binding.tvStatusTitle.text = getString(R.string.dashboard_status_error_title)
                val errorName = snapshot.lastErrorClass.orEmpty()
                binding.tvStatusDescription.text =
                    getString(R.string.dashboard_status_error_desc, errorName)
                binding.cardProtectionStatus.strokeColor =
                    ContextCompat.getColor(this, R.color.liberta_status_error_border)
                binding.btnMainProtectionAction.text = getString(R.string.dashboard_btn_activate)
                binding.btnMainProtectionAction.isEnabled = true
                binding.btnMainProtectionAction.setOnClickListener { beginActivation() }
                binding.btnMainErrorRecovery.visibility = View.VISIBLE
            }

            ProtectionVisualState.INACTIVE -> {
                binding.ivStatusShield.setImageResource(R.drawable.ic_shield_inactive)
                binding.ivStatusShield.contentDescription = getString(R.string.cd_status_inactive)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_badge_inactive)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(this, R.color.liberta_status_inactive_fg),
                )
                binding.tvStatusBadge.text = getString(R.string.dashboard_status_inactive_badge)
                binding.tvStatusTitle.text = getString(R.string.dashboard_status_inactive_title)
                binding.tvStatusDescription.text =
                    getString(R.string.dashboard_status_inactive_desc)
                binding.cardProtectionStatus.strokeColor =
                    ContextCompat.getColor(this, R.color.liberta_outline)
                binding.btnMainProtectionAction.text = getString(R.string.dashboard_btn_activate)
                binding.btnMainProtectionAction.isEnabled = true
                binding.btnMainProtectionAction.setOnClickListener { beginActivation() }
                binding.btnMainErrorRecovery.visibility = View.GONE
            }
        }
    }

    private fun configureActiveProtectionAction() {
        if (adminStore.isConfigured) {
            val hasRequest = adminStore.disableRequestedAtMs > 0L
            binding.btnMainProtectionAction.text = getString(
                if (hasRequest) {
                    R.string.dashboard_btn_manage_request
                } else {
                    R.string.dashboard_btn_request_deactivation
                },
            )
            binding.btnMainProtectionAction.setOnClickListener {
                startActivity(Intent(this, DeactivationRequestActivity::class.java))
            }
        } else {
            binding.btnMainProtectionAction.text =
                getString(R.string.dashboard_btn_deactivate_no_pin)
            binding.btnMainProtectionAction.setOnClickListener {
                confirmImmediateDeactivationWithoutPin()
            }
        }
        binding.btnMainProtectionAction.isEnabled = true
    }

    private fun renderReflectionBanner(snapshot: ProtectionSnapshot) {
        val requestAt = adminStore.disableRequestedAtMs
        val shouldShow = adminStore.isConfigured &&
            requestAt > 0L &&
            (snapshot.state == ProtectionVisualState.ACTIVE ||
                snapshot.state == ProtectionVisualState.DEGRADED ||
                snapshot.state == ProtectionVisualState.STARTING)

        if (!shouldShow) {
            binding.cardReflectionBanner.visibility = View.GONE
            return
        }

        binding.cardReflectionBanner.visibility = View.VISIBLE
        val remainingMs = adminStore.deactivationRemainingMs()
        val deadlineMs = adminStore.deactivationDeadlineWallTimeMs()
        val total = AdminProtectionPolicy.REFLECTION_PERIOD_MS.toDouble()
        val elapsedPercent = (((total - remainingMs.toDouble()) / total) * 100.0)
            .toInt()
            .coerceIn(0, 100)
        binding.progressReflectionBanner.progress = elapsedPercent

        if (remainingMs > 0L) {
            binding.tvReflectionBannerTitle.text = getString(R.string.dashboard_reflection_title)
            binding.tvReflectionBannerRemaining.text = getString(
                R.string.dashboard_reflection_remaining_format,
                LibertaUiHelpers.formatRemainingDuration(this, remainingMs),
            )
            binding.tvReflectionBannerDeadline.text = getString(
                R.string.dashboard_reflection_deadline_format,
                LibertaUiHelpers.formatDeadline(deadlineMs),
            )
            binding.tvReflectionBannerDeadline.visibility = View.VISIBLE
            binding.btnBannerDetails.text = getString(R.string.dashboard_btn_manage_request)
        } else {
            binding.tvReflectionBannerTitle.text =
                getString(R.string.dashboard_reflection_ready_title)
            binding.tvReflectionBannerRemaining.text =
                getString(R.string.dashboard_reflection_ready_desc)
            binding.tvReflectionBannerDeadline.visibility = View.GONE
            binding.btnBannerDetails.text = getString(R.string.dashboard_btn_confirm_stop_ready)
        }
    }

    private fun renderTrustedSummary() {
        binding.tvTrustedSummary.text = getString(
            if (adminStore.isConfigured) {
                R.string.dashboard_trusted_configured
            } else {
                R.string.dashboard_trusted_not_configured
            },
        )
    }

    private fun beginActivation() {
        if (adminStore.isConfigured) {
            beginVpnConsentFlow()
            return
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.activate_choice_title)
            .setMessage(R.string.activate_choice_message)
            .setPositiveButton(R.string.activate_choice_configure_pin) { _, _ ->
                val intent = Intent(this, PinSetupActivity::class.java)
                    .putExtra(PinSetupActivity.EXTRA_MODE, PinSetupActivity.MODE_CREATE)
                pinSetupForActivationLauncher.launch(intent)
            }
            .setNeutralButton(R.string.activate_choice_without_pin) { _, _ ->
                beginVpnConsentFlow()
            }
            .setNegativeButton(R.string.activate_choice_cancel, null)
            .show()
    }

    private fun beginVpnConsentFlow() {
        val consentIntent = VpnService.prepare(this)
        if (consentIntent == null) {
            uiPrefs.isAwaitingVpnConsent = false
            LibertaUiHelpers.startProtectionService(this)
            refreshSoon()
            return
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.vpn_consent_explain_title)
            .setMessage(R.string.vpn_consent_explain_message)
            .setPositiveButton(R.string.vpn_consent_explain_continue) { _, _ ->
                uiPrefs.isAwaitingVpnConsent = true
                refreshUi()
                vpnConsentLauncher.launch(consentIntent)
            }
            .setNegativeButton(R.string.activate_choice_cancel, null)
            .show()
    }

    private fun confirmImmediateDeactivationWithoutPin() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.deactivate_no_pin_title)
            .setMessage(R.string.deactivate_no_pin_message)
            .setPositiveButton(R.string.deactivate_no_pin_confirm) { _, _ ->
                stopProtectionService()
            }
            .setNegativeButton(R.string.deactivate_keep_protected, null)
            .show()
    }

    private fun cancelPendingRequest() {
        val cancelled = adminStore.cancelDeactivationRequest()
        refreshUi()
        Toast.makeText(
            this,
            if (cancelled) {
                R.string.deactivation_request_cancelled
            } else {
                R.string.deactivation_request_cancel_error
            },
            Toast.LENGTH_LONG,
        ).show()
    }

    private fun stopProtectionService() {
        val cleared = adminStore.clearDeactivationRequest()
        startService(
            Intent(this, FilterVpnService::class.java)
                .setAction(FilterVpnService.ACTION_STOP),
        )
        refreshSoon()
        if (!cleared) {
            Toast.makeText(this, R.string.deactivation_stop_clear_error, Toast.LENGTH_LONG).show()
        }
    }

    private fun refreshSoon() {
        mainHandler.postDelayed({ refreshUi() }, STATUS_REFRESH_DELAY_MS)
    }

    companion object {
        private const val STATUS_REFRESH_INTERVAL_MS = 30_000L
        private const val STATUS_REFRESH_DELAY_MS = 450L
    }
}
