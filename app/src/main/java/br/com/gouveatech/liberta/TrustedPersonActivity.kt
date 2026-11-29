package br.com.gouveatech.liberta

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivityTrustedPersonBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executors

/**
 * Administração voluntária por pessoa de confiança (criação, troca e remoção do PIN local).
 */
class TrustedPersonActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTrustedPersonBinding
    private val pinExecutor = Executors.newSingleThreadExecutor()
    private val adminStore by lazy {
        AdminProtectionStore(
            getSharedPreferences(AdminProtectionStore.PREFERENCES, MODE_PRIVATE),
            AndroidAdminTimeSource(this),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrustedPersonBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topBar.tvTopTitle.text = getString(R.string.trusted_screen_title)
        binding.topBar.btnTopBack.setOnClickListener { finish() }

        binding.btnTrustedCreatePin.setOnClickListener {
            startActivity(
                Intent(this, PinSetupActivity::class.java)
                    .putExtra(PinSetupActivity.EXTRA_MODE, PinSetupActivity.MODE_CREATE),
            )
        }
        binding.btnTrustedChangePin.setOnClickListener { verifyThenChangePin() }
        binding.btnTrustedRemovePin.setOnClickListener { confirmRemovePin() }
        binding.btnTrustedForgotPin.setOnClickListener {
            startActivity(Intent(this, HelpRecoveryActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        renderState()
    }

    override fun onDestroy() {
        pinExecutor.shutdownNow()
        super.onDestroy()
    }

    internal fun renderState() {
        val configured = adminStore.isConfigured
        binding.tvTrustedCurrentStatus.text = getString(
            if (configured) {
                R.string.trusted_status_configured
            } else {
                R.string.trusted_status_not_configured
            },
        )
        binding.btnTrustedCreatePin.visibility = if (configured) View.GONE else View.VISIBLE
        binding.btnTrustedChangePin.visibility = if (configured) View.VISIBLE else View.GONE
        binding.btnTrustedRemovePin.visibility = if (configured) View.VISIBLE else View.GONE
        binding.btnTrustedForgotPin.visibility = if (configured) View.VISIBLE else View.GONE
    }

    private fun verifyThenChangePin() {
        PinDialogHelper.showVerifyDialog(
            activity = this,
            adminStore = adminStore,
            executor = pinExecutor,
            title = getString(R.string.pin_verify_title_current),
            message = getString(R.string.pin_verify_msg_current),
        ) {
            startActivity(
                Intent(this, PinSetupActivity::class.java)
                    .putExtra(PinSetupActivity.EXTRA_MODE, PinSetupActivity.MODE_CHANGE),
            )
        }
    }

    private fun confirmRemovePin() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.trusted_remove_confirm_title)
            .setMessage(R.string.trusted_remove_confirm_message)
            .setPositiveButton(R.string.trusted_remove_continue) { _, _ ->
                PinDialogHelper.showVerifyDialog(
                    activity = this,
                    adminStore = adminStore,
                    executor = pinExecutor,
                    title = getString(R.string.pin_verify_title_remove),
                    message = getString(R.string.pin_verify_msg_remove),
                ) {
                    val removed = adminStore.removePinAndRequest()
                    renderState()
                    Toast.makeText(
                        this,
                        if (removed) R.string.pin_removed_success else R.string.pin_removed_error,
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
            .setNegativeButton(R.string.activate_choice_cancel, null)
            .show()
    }
}
