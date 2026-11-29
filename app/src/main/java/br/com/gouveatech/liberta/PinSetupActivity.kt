package br.com.gouveatech.liberta

import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivityPinSetupBinding
import java.util.concurrent.Executors

/**
 * Configuração inicial ou troca do PIN numérico (8 a 12 dígitos) com pessoa de confiança.
 */
class PinSetupActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPinSetupBinding
    private val pinExecutor = Executors.newSingleThreadExecutor()
    private val adminStore by lazy {
        AdminProtectionStore(
            getSharedPreferences(AdminProtectionStore.PREFERENCES, MODE_PRIVATE),
            AndroidAdminTimeSource(this),
        )
    }

    private var mode: String = MODE_CREATE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPinSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_CREATE
        val isChange = mode == MODE_CHANGE

        binding.topBar.tvTopTitle.text = getString(
            if (isChange) R.string.pin_setup_change_title else R.string.pin_setup_create_title,
        )
        binding.topBar.btnTopBack.setOnClickListener { finish() }

        val maxFilter = arrayOf(InputFilter.LengthFilter(AdminProtectionPolicy.MAX_PIN_DIGITS))
        binding.etPin.filters = maxFilter
        binding.etPinConfirm.filters = maxFilter
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binding.etPin.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            binding.etPinConfirm.importantForAutofill =
                View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }

        updateLengthHint(0)
        binding.etPin.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                binding.tilPin.error = null
                updateLengthHint(s?.length ?: 0)
            }
        })
        binding.etPinConfirm.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                binding.tilPinConfirm.error = null
            }
        })

        binding.btnSavePin.setOnClickListener { submitPin(isChange) }
    }

    override fun onDestroy() {
        pinExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun updateLengthHint(length: Int) {
        binding.tvPinLengthHint.text = getString(R.string.pin_setup_length_hint_format, length)
    }

    private fun submitPin(isChange: Boolean) {
        val pin = binding.etPin.text?.toString().orEmpty()
        val confirmation = binding.etPinConfirm.text?.toString().orEmpty()

        when {
            !AdminProtectionPolicy.isValidPin(pin) -> {
                binding.tilPin.error = getString(R.string.pin_setup_error_length)
                binding.etPin.requestFocus()
                return
            }
            pin != confirmation -> {
                binding.tilPinConfirm.error = getString(R.string.pin_setup_error_mismatch)
                binding.etPinConfirm.requestFocus()
                return
            }
        }

        setSaving(true)
        pinExecutor.execute {
            val saved = runCatching {
                if (isChange) {
                    adminStore.replacePin(pin, confirmation)
                } else {
                    adminStore.configurePin(pin, confirmation)
                }
            }.getOrDefault(false)

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                setSaving(false)
                if (saved) {
                    Toast.makeText(this, R.string.pin_setup_saved, Toast.LENGTH_LONG).show()
                    setResult(RESULT_OK)
                    finish()
                } else {
                    Toast.makeText(this, R.string.pin_setup_error_save, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setSaving(saving: Boolean) {
        binding.progressPinSaving.visibility = if (saving) View.VISIBLE else View.GONE
        binding.tvPinSavingStatus.visibility = if (saving) View.VISIBLE else View.GONE
        binding.btnSavePin.isEnabled = !saving
        binding.etPin.isEnabled = !saving
        binding.etPinConfirm.isEnabled = !saving
    }

    companion object {
        const val EXTRA_MODE = "extra_pin_mode"
        const val MODE_CREATE = "create"
        const val MODE_CHANGE = "change"
    }
}
