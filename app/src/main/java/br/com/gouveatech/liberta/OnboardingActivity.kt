package br.com.gouveatech.liberta

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import br.com.gouveatech.liberta.databinding.ActivityOnboardingBinding

/**
 * Assistente guiado de apresentação inicial, funcionamento, pessoa de confiança
 * e autorização oficial da VPN do Android.
 */
class OnboardingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOnboardingBinding
    private val uiPrefs by lazy { UiPreferences(this) }
    private val adminStore by lazy {
        AdminProtectionStore(
            getSharedPreferences(AdminProtectionStore.PREFERENCES, MODE_PRIVATE),
            AndroidAdminTimeSource(this),
        )
    }

    private var currentStep = STEP_WELCOME
    private var isReviewMode = false

    private val pinSetupLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            currentStep = STEP_VPN
        }
        renderStep()
    }

    private val vpnConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        uiPrefs.isAwaitingVpnConsent = false
        if (result.resultCode == RESULT_OK) {
            LibertaUiHelpers.startProtectionService(this)
            completeOnboardingAndOpenMain()
        } else {
            binding.tvStepFeedback.text = getString(R.string.onboarding_vpn_denied)
            binding.tvStepFeedback.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isReviewMode = intent.getBooleanExtra(EXTRA_REVIEW_MODE, false)
        currentStep = savedInstanceState?.getInt(STATE_STEP, STEP_WELCOME) ?: STEP_WELCOME

        binding.btnOnboardingBack.setOnClickListener { handleBack() }
        renderStep()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_STEP, currentStep)
        super.onSaveInstanceState(outState)
    }

    private fun handleBack() {
        if (currentStep > STEP_WELCOME) {
            currentStep--
            renderStep()
        } else if (isReviewMode) {
            finish()
        }
    }

    internal fun currentStepIndex(): Int = currentStep

    private fun renderStep() {
        binding.tvStepCounter.text = getString(R.string.onboarding_step_format, currentStep, TOTAL_STEPS)
        binding.tvStepFeedback.visibility = View.GONE
        updateStepDots()

        binding.btnOnboardingBack.visibility =
            if (currentStep > STEP_WELCOME || isReviewMode) View.VISIBLE else View.INVISIBLE

        when (currentStep) {
            STEP_WELCOME -> {
                binding.ivStepIllustration.setImageResource(R.drawable.illu_welcome_liberta)
                binding.ivStepIllustration.contentDescription =
                    getString(R.string.cd_illustration_welcome)
                binding.tvStepTag.text = getString(R.string.app_slogan)
                binding.tvStepTitle.text = getString(R.string.onboarding_welcome_title)
                binding.tvStepBody.text = getString(R.string.onboarding_welcome_body)
                binding.tvStepNote.text = getString(R.string.onboarding_welcome_disclaimer)
                binding.cardStepNote.visibility = View.VISIBLE
                binding.tvStepSignature.visibility = View.VISIBLE

                binding.btnStepPrimary.text = getString(R.string.onboarding_next)
                binding.btnStepPrimary.setOnClickListener {
                    currentStep = STEP_HOW_IT_WORKS
                    renderStep()
                }
                binding.btnStepSecondary.visibility = View.GONE
            }

            STEP_HOW_IT_WORKS -> {
                binding.ivStepIllustration.setImageResource(R.drawable.illu_how_it_works)
                binding.ivStepIllustration.contentDescription =
                    getString(R.string.cd_illustration_how_it_works)
                binding.tvStepTag.text = getString(R.string.app_social_commitments)
                binding.tvStepTitle.text = getString(R.string.onboarding_how_title)
                binding.tvStepBody.text = getString(R.string.onboarding_how_body)
                binding.tvStepNote.text = getString(R.string.onboarding_how_limits)
                binding.cardStepNote.visibility = View.VISIBLE
                binding.tvStepSignature.visibility = View.GONE

                binding.btnStepPrimary.text = getString(R.string.onboarding_next)
                binding.btnStepPrimary.setOnClickListener {
                    currentStep = STEP_TRUSTED_PERSON
                    renderStep()
                }
                binding.btnStepSecondary.text = getString(R.string.onboarding_back)
                binding.btnStepSecondary.visibility = View.VISIBLE
                binding.btnStepSecondary.setOnClickListener { handleBack() }
            }

            STEP_TRUSTED_PERSON -> {
                binding.ivStepIllustration.setImageResource(R.drawable.illu_trusted_person)
                binding.ivStepIllustration.contentDescription =
                    getString(R.string.cd_illustration_trusted)
                binding.tvStepTag.text = getString(R.string.dashboard_trusted_title)
                binding.tvStepTitle.text = getString(R.string.onboarding_trusted_title)
                binding.tvStepBody.text = getString(R.string.onboarding_trusted_body)
                binding.tvStepSignature.visibility = View.GONE

                if (adminStore.isConfigured) {
                    binding.tvStepNote.text = getString(R.string.onboarding_trusted_already_set)
                    binding.cardStepNote.visibility = View.VISIBLE
                    binding.btnStepPrimary.text = getString(R.string.onboarding_next)
                    binding.btnStepPrimary.setOnClickListener {
                        currentStep = STEP_VPN
                        renderStep()
                    }
                    binding.btnStepSecondary.visibility = View.GONE
                } else {
                    binding.cardStepNote.visibility = View.GONE
                    binding.btnStepPrimary.text = getString(R.string.onboarding_trusted_configure)
                    binding.btnStepPrimary.setOnClickListener {
                        val intent = Intent(this, PinSetupActivity::class.java)
                            .putExtra(PinSetupActivity.EXTRA_MODE, PinSetupActivity.MODE_CREATE)
                        pinSetupLauncher.launch(intent)
                    }
                    binding.btnStepSecondary.text = getString(R.string.onboarding_trusted_skip)
                    binding.btnStepSecondary.visibility = View.VISIBLE
                    binding.btnStepSecondary.setOnClickListener {
                        currentStep = STEP_VPN
                        renderStep()
                    }
                }
            }

            STEP_VPN -> {
                binding.ivStepIllustration.setImageResource(R.drawable.illu_vpn_consent)
                binding.ivStepIllustration.contentDescription =
                    getString(R.string.cd_illustration_vpn)
                binding.tvStepTag.text = getString(R.string.app_name)
                binding.tvStepTitle.text = getString(R.string.onboarding_vpn_title)
                binding.tvStepBody.text = getString(R.string.onboarding_vpn_body)
                binding.tvStepNote.text = getString(R.string.onboarding_vpn_busy_hint)
                binding.cardStepNote.visibility = View.VISIBLE
                binding.tvStepSignature.visibility = View.GONE

                val snapshot = ProtectionStatusResolver.readCurrent(this)
                if (snapshot.state == ProtectionVisualState.ACTIVE) {
                    binding.btnStepPrimary.text = getString(R.string.onboarding_finish)
                    binding.btnStepPrimary.setOnClickListener { completeOnboardingAndOpenMain() }
                    binding.btnStepSecondary.visibility = View.GONE
                } else {
                    binding.btnStepPrimary.text = getString(R.string.onboarding_vpn_cta)
                    binding.btnStepPrimary.setOnClickListener { requestVpnConsent() }
                    binding.btnStepSecondary.text = getString(R.string.onboarding_vpn_go_dashboard)
                    binding.btnStepSecondary.visibility = View.VISIBLE
                    binding.btnStepSecondary.setOnClickListener { completeOnboardingAndOpenMain() }
                }
            }
        }
    }

    private fun updateStepDots() {
        val dots = listOf(binding.dotStep1, binding.dotStep2, binding.dotStep3, binding.dotStep4)
        val density = resources.displayMetrics.density
        dots.forEachIndexed { index, view ->
            val active = index + 1 == currentStep
            view.setBackgroundResource(
                if (active) R.drawable.bg_step_dot_active else R.drawable.bg_step_dot_inactive,
            )
            val params = view.layoutParams
            params.width = ((if (active) 20 else 8) * density).toInt()
            view.layoutParams = params
        }
    }

    private fun requestVpnConsent() {
        val consentIntent = VpnService.prepare(this)
        if (consentIntent == null) {
            uiPrefs.isAwaitingVpnConsent = false
            LibertaUiHelpers.startProtectionService(this)
            Toast.makeText(this, R.string.dashboard_status_starting_title, Toast.LENGTH_SHORT).show()
            completeOnboardingAndOpenMain()
        } else {
            uiPrefs.isAwaitingVpnConsent = true
            vpnConsentLauncher.launch(consentIntent)
        }
    }

    private fun completeOnboardingAndOpenMain() {
        uiPrefs.isOnboardingCompleted = true
        if (isReviewMode) {
            finish()
        } else {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    companion object {
        const val EXTRA_REVIEW_MODE = "extra_review_mode"
        private const val STATE_STEP = "state_onboarding_step"
        private const val STEP_WELCOME = 1
        private const val STEP_HOW_IT_WORKS = 2
        private const val STEP_TRUSTED_PERSON = 3
        private const val STEP_VPN = 4
        private const val TOTAL_STEPS = 4
    }
}
