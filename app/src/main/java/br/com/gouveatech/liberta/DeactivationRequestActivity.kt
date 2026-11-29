package br.com.gouveatech.liberta

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivityDeactivationRequestBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executors

/**
 * Fluxo dedicado para solicitação de desativação, contagem regressiva de 24 horas,
 * cancelamento voluntário e exceção imediata autorizada pela pessoa de confiança.
 */
class DeactivationRequestActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDeactivationRequestBinding
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pinExecutor = Executors.newSingleThreadExecutor()
    private val adminStore by lazy {
        AdminProtectionStore(
            getSharedPreferences(AdminProtectionStore.PREFERENCES, MODE_PRIVATE),
            AndroidAdminTimeSource(this),
        )
    }

    private val countdownTicker = object : Runnable {
        override fun run() {
            renderState()
            mainHandler.postDelayed(this, COUNTDOWN_REFRESH_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeactivationRequestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topBar.tvTopTitle.text = getString(R.string.deactivation_screen_title)
        binding.topBar.btnTopBack.setOnClickListener { finish() }
        binding.btnImmediatePinException.setOnClickListener { verifyPinForImmediateException() }

        renderState()
    }

    override fun onResume() {
        super.onResume()
        mainHandler.removeCallbacks(countdownTicker)
        mainHandler.post(countdownTicker)
    }

    override fun onPause() {
        mainHandler.removeCallbacks(countdownTicker)
        super.onPause()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(countdownTicker)
        pinExecutor.shutdownNow()
        super.onDestroy()
    }

    internal fun renderState() {
        if (!adminStore.isConfigured) {
            finish()
            return
        }

        val requestAt = adminStore.disableRequestedAtMs
        if (requestAt <= 0L) {
            binding.ivReflectionShield.setImageResource(R.drawable.ic_shield_active)
            binding.tvReflectionTitle.text = getString(R.string.deactivation_start_title)
            binding.tvReflectionBody.text = getString(R.string.deactivation_start_body)
            binding.groupCountdownDetails.visibility = View.GONE
            binding.btnReflectionPrimary.text = getString(R.string.deactivation_start_cta)
            binding.btnReflectionPrimary.setOnClickListener { startReflectionPeriod() }
            binding.btnReflectionSecondary.visibility = View.GONE
            return
        }

        val remainingMs = adminStore.deactivationRemainingMs()
        val deadlineMs = adminStore.deactivationDeadlineWallTimeMs()
        val total = AdminProtectionPolicy.REFLECTION_PERIOD_MS.toDouble()
        val elapsedPercent = (((total - remainingMs.toDouble()) / total) * 100.0)
            .toInt()
            .coerceIn(0, 100)

        binding.ivReflectionShield.setImageResource(R.drawable.ic_shield_reflection)
        binding.groupCountdownDetails.visibility = View.VISIBLE
        binding.progressCountdown.progress = elapsedPercent

        if (remainingMs > 0L) {
            binding.tvReflectionTitle.text = getString(R.string.deactivation_pending_title)
            binding.tvReflectionBody.text = getString(R.string.deactivation_pending_body)
            binding.tvCountdownRemaining.text = getString(
                R.string.dashboard_reflection_remaining_format,
                LibertaUiHelpers.formatRemainingDuration(this, remainingMs),
            )
            binding.tvCountdownDeadline.text = getString(
                R.string.dashboard_reflection_deadline_format,
                LibertaUiHelpers.formatDeadline(deadlineMs),
            )
            binding.btnReflectionPrimary.text = getString(R.string.dashboard_btn_cancel_request)
            binding.btnReflectionPrimary.setOnClickListener { cancelRequest() }
            binding.btnReflectionSecondary.visibility = View.GONE
        } else {
            binding.tvReflectionTitle.text = getString(R.string.deactivation_ready_title)
            val validityRemaining = adminStore.maturedRequestRemainingValidityMs() ?: 0L
            binding.tvReflectionBody.text = getString(
                R.string.deactivation_ready_validity_format,
                LibertaUiHelpers.formatRemainingDuration(this, validityRemaining),
            )
            binding.tvCountdownRemaining.text = getString(R.string.dashboard_reflection_ready_title)
            binding.tvCountdownDeadline.text = getString(
                R.string.dashboard_reflection_deadline_format,
                LibertaUiHelpers.formatDeadline(deadlineMs),
            )
            binding.btnReflectionPrimary.text = getString(R.string.dashboard_btn_confirm_stop_ready)
            binding.btnReflectionPrimary.setOnClickListener { stopProtectionAndClose() }
            binding.btnReflectionSecondary.text = getString(R.string.dashboard_btn_cancel_request)
            binding.btnReflectionSecondary.visibility = View.VISIBLE
            binding.btnReflectionSecondary.setOnClickListener { cancelRequest() }
        }
    }

    private fun startReflectionPeriod() {
        val requestedAt = adminStore.requestDeactivation()
        if (requestedAt != null) {
            Toast.makeText(this, R.string.deactivation_request_saved, Toast.LENGTH_LONG).show()
            renderState()
        } else {
            Toast.makeText(this, R.string.deactivation_request_save_error, Toast.LENGTH_LONG).show()
        }
    }

    private fun cancelRequest() {
        val cancelled = adminStore.cancelDeactivationRequest()
        Toast.makeText(
            this,
            if (cancelled) {
                R.string.deactivation_request_cancelled
            } else {
                R.string.deactivation_request_cancel_error
            },
            Toast.LENGTH_LONG,
        ).show()
        renderState()
    }

    private fun verifyPinForImmediateException() {
        PinDialogHelper.showVerifyDialog(
            activity = this,
            adminStore = adminStore,
            executor = pinExecutor,
            title = getString(R.string.pin_verify_title_exception),
            message = getString(R.string.pin_verify_msg_exception),
        ) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.deactivation_exception_confirm_title)
                .setMessage(R.string.deactivation_exception_confirm_msg)
                .setPositiveButton(R.string.deactivate_no_pin_confirm) { _, _ ->
                    stopProtectionAndClose()
                }
                .setNegativeButton(R.string.deactivate_keep_protected, null)
                .show()
        }
    }

    private fun stopProtectionAndClose() {
        val cleared = adminStore.clearDeactivationRequest()
        startService(
            Intent(this, FilterVpnService::class.java)
                .setAction(FilterVpnService.ACTION_STOP),
        )
        if (!cleared) {
            Toast.makeText(this, R.string.deactivation_stop_clear_error, Toast.LENGTH_LONG).show()
        }
        finish()
    }

    companion object {
        private const val COUNTDOWN_REFRESH_MS = 15_000L
    }
}
