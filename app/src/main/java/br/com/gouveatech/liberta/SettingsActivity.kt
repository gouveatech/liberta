package br.com.gouveatech.liberta

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivitySettingsBinding

/**
 * Configurações do LIBERTA: pessoa de confiança, orientação para VPN sempre ativa,
 * verificação segura com domínios reservados e acesso a ajuda, privacidade e sobre.
 */
class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topBar.tvTopTitle.text = getString(R.string.settings_screen_title)
        binding.topBar.btnTopBack.setOnClickListener { finish() }

        binding.cardSettingsTrusted.setOnClickListener {
            startActivity(Intent(this, TrustedPersonActivity::class.java))
        }
        binding.btnSettingsOpenVpn.setOnClickListener {
            LibertaUiHelpers.openAndroidVpnSettings(this)
        }
        binding.btnTestBlockedDomain.setOnClickListener {
            LibertaUiHelpers.openSafeTestAddress(this, TEST_BLOCKED_URL)
        }
        binding.btnTestAllowedDomain.setOnClickListener {
            LibertaUiHelpers.openSafeTestAddress(this, TEST_ALLOWED_URL)
        }
        binding.cardSettingsOnboarding.setOnClickListener {
            startActivity(
                Intent(this, OnboardingActivity::class.java)
                    .putExtra(OnboardingActivity.EXTRA_REVIEW_MODE, true),
            )
        }
        binding.cardSettingsHelp.setOnClickListener {
            startActivity(Intent(this, HelpRecoveryActivity::class.java))
        }
        binding.cardSettingsPrivacy.setOnClickListener {
            startActivity(Intent(this, PrivacyActivity::class.java))
        }
        binding.cardSettingsAbout.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    companion object {
        private const val TEST_BLOCKED_URL = "https://example.com"
        private const val TEST_ALLOWED_URL = "https://example.org"
    }
}
