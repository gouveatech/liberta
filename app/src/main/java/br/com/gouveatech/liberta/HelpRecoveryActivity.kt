package br.com.gouveatech.liberta

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivityHelpRecoveryBinding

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
    }
}
