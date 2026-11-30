package br.com.gouveatech.liberta

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivityHelpRecoveryBinding
import android.widget.Toast

/**
 * Orientações de recuperação pelo Android, solução de rede e nota de apoio.
 */
class HelpRecoveryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHelpRecoveryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHelpRecoveryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topBar.tvTopTitle.text = getString(R.string.help_screen_title)
        binding.topBar.btnTopBack.setOnClickListener { finish() }

        binding.btnHelpOpenVpnSettings.setOnClickListener {
            LibertaUiHelpers.openAndroidVpnSettings(this)
        }

        binding.btnHelpOpenSus.setOnClickListener {
            openExternalPage(SUS_SUPPORT_URL, getString(R.string.help_support_browser_failed))
        }

        binding.btnHelpDialCvv.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(CVV_DIAL_URI)))
            } catch (_: Exception) {
                Toast.makeText(
                    this,
                    R.string.help_support_dialer_failed,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    private fun openExternalPage(url: String, fallbackMessage: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, fallbackMessage, Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val SUS_SUPPORT_URL =
            "https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude"
        const val CVV_DIAL_URI = "tel:188"
    }
}
