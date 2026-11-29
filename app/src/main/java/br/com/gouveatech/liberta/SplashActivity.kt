package br.com.gouveatech.liberta

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import br.com.gouveatech.liberta.databinding.ActivitySplashBinding

/**
 * Tela de abertura com identidade visual do LIBERTA.
 * Direciona para a apresentação inicial no primeiro acesso ou ao painel principal.
 */
class SplashActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySplashBinding
    private val mainHandler = Handler(Looper.getMainLooper())
    private var navigated = false

    private val autoAdvanceRunnable = Runnable { navigateNext() }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSplashContinue.setOnClickListener { navigateNext() }
        binding.splashRoot.setOnClickListener { navigateNext() }
        mainHandler.postDelayed(autoAdvanceRunnable, SPLASH_DELAY_MS)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(autoAdvanceRunnable)
        super.onDestroy()
    }

    internal fun navigateNext() {
        if (navigated || isFinishing || isDestroyed) return
        navigated = true
        mainHandler.removeCallbacks(autoAdvanceRunnable)

        val nextIntent = if (UiPreferences(this).isOnboardingCompleted) {
            Intent(this, MainActivity::class.java)
        } else {
            Intent(this, OnboardingActivity::class.java)
        }
        startActivity(nextIntent)
        finish()
    }

    companion object {
        private const val SPLASH_DELAY_MS = 650L
    }
}
