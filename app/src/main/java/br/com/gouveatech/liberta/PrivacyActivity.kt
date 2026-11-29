package br.com.gouveatech.liberta

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivityPrivacyBinding

/**
 * Compromissos de privacidade e funcionamento local sem coleta de dados.
 */
class PrivacyActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPrivacyBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrivacyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topBar.tvTopTitle.text = getString(R.string.privacy_screen_title)
        binding.topBar.btnTopBack.setOnClickListener { finish() }
    }
}
