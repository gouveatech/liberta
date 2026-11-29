package br.com.gouveatech.liberta

import android.app.Activity
import android.os.Build
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import br.com.gouveatech.liberta.databinding.DialogPinVerifyBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.ExecutorService

/**
 * Diálogo reutilizável e acessível para validação do PIN da pessoa de confiança
 * sem armazenar ou registrar o valor digitado.
 */
internal object PinDialogHelper {
    fun showVerifyDialog(
        activity: Activity,
        adminStore: AdminProtectionStore,
        executor: ExecutorService,
        title: String,
        message: String,
        onVerified: () -> Unit,
    ) {
        val binding = DialogPinVerifyBinding.inflate(LayoutInflater.from(activity))
        binding.tvPinVerifyMessage.text = message
        binding.etPinVerify.filters = arrayOf(
            InputFilter.LengthFilter(AdminProtectionPolicy.MAX_PIN_DIGITS),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binding.etPinVerify.importantForAutofill =
                View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setView(binding.root)
            .setPositiveButton(R.string.pin_verify_submit, null)
            .setNegativeButton(R.string.activate_choice_cancel, null)
            .create()

        dialog.setOnShowListener {
            val positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            val negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)

            positive.setOnClickListener {
                val pin = binding.etPinVerify.text?.toString().orEmpty()
                if (!AdminProtectionPolicy.isValidPin(pin)) {
                    binding.tilPinVerify.error =
                        activity.getString(R.string.pin_setup_error_length)
                    return@setOnClickListener
                }

                binding.tilPinVerify.error = null
                binding.progressPinVerify.visibility = View.VISIBLE
                binding.tvPinVerifyFeedback.text =
                    activity.getString(R.string.pin_verify_checking)
                binding.tvPinVerifyFeedback.visibility = View.VISIBLE
                positive.isEnabled = false
                negative.isEnabled = false
                binding.etPinVerify.isEnabled = false

                executor.execute {
                    val result = runCatching {
                        adminStore.verifyPin(pin, System.currentTimeMillis())
                    }
                    activity.runOnUiThread {
                        if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                        binding.progressPinVerify.visibility = View.GONE
                        positive.isEnabled = true
                        negative.isEnabled = true
                        binding.etPinVerify.isEnabled = true

                        result.fold(
                            onSuccess = { checkResult ->
                                if (checkResult == PinCheckResult.VALID) {
                                    dialog.dismiss()
                                    onVerified()
                                } else {
                                    val failureMsg = failureMessage(
                                        activity,
                                        adminStore,
                                        checkResult,
                                    )
                                    binding.etPinVerify.setText("")
                                    binding.tilPinVerify.error = failureMsg
                                    binding.tvPinVerifyFeedback.visibility = View.GONE
                                }
                            },
                            onFailure = {
                                Toast.makeText(
                                    activity,
                                    R.string.pin_verify_error_generic,
                                    Toast.LENGTH_LONG,
                                ).show()
                                dialog.dismiss()
                            },
                        )
                    }
                }
            }
        }
        dialog.show()
    }

    private fun failureMessage(
        activity: Activity,
        adminStore: AdminProtectionStore,
        result: PinCheckResult,
    ): String = when (result) {
        PinCheckResult.TEMPORARILY_LOCKED -> {
            val waitMs = adminStore.lockoutRemainingMs(System.currentTimeMillis())
            val waitText = LibertaUiHelpers.formatRemainingDuration(activity, waitMs)
            activity.getString(R.string.pin_verify_locked_format, waitText)
        }
        PinCheckResult.NOT_CONFIGURED ->
            activity.getString(R.string.pin_verify_not_configured)
        else ->
            activity.getString(R.string.pin_verify_invalid)
    }
}
