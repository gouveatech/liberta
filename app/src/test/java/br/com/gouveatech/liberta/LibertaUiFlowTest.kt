package br.com.gouveatech.liberta

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import java.time.Duration
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibertaUiFlowTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("liberta_ui_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AdminProtectionStore.PREFERENCES, Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences(FilterVpnService.PREFERENCES, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun splashNavigatesToOnboardingFirstAndMainAfterCompletion() {
        val firstSplash = Robolectric.buildActivity(SplashActivity::class.java).setup().get()
        firstSplash.navigateNext()
        val firstNext = shadowOf(firstSplash).nextStartedActivity
        assertNotNull(firstNext)
        assertEquals(OnboardingActivity::class.java.name, firstNext.component?.className)

        UiPreferences(context).isOnboardingCompleted = true
        val returningSplash = Robolectric.buildActivity(SplashActivity::class.java).setup().get()
        returningSplash.navigateNext()
        val returningNext = shadowOf(returningSplash).nextStartedActivity
        assertNotNull(returningNext)
        assertEquals(MainActivity::class.java.name, returningNext.component?.className)
    }

    @Test
    fun legacyBackupRulesExcludeAllPrivateAppDomains() {
        val parser = context.resources.getXml(R.xml.backup_rules)
        val excludedDomains = mutableListOf<String>()
        try {
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "exclude") {
                    assertEquals(".", parser.getAttributeValue(null, "path"))
                    excludedDomains += parser.getAttributeValue(null, "domain")
                }
            }
        } finally {
            parser.close()
        }

        assertEquals(
            setOf(
                "root",
                "file",
                "database",
                "sharedpref",
                "external",
                "device_root",
                "device_file",
                "device_database",
                "device_sharedpref",
            ),
            excludedDomains.toSet(),
        )
        assertEquals(9, excludedDomains.size)
    }

    @Test
    fun onboardingGuidesThroughFourStepsAndSupportsSkippingPin() {
        val activity = Robolectric.buildActivity(OnboardingActivity::class.java).setup().get()

        assertEquals(
            "Passo 1 de 4",
            activity.findViewById<TextView>(R.id.tvStepCounter).text.toString(),
        )
        assertEquals(
            "Bem-vindo ao LIBERTA",
            activity.findViewById<TextView>(R.id.tvStepTitle).text.toString(),
        )
        assertEquals(
            activity.getString(R.string.cd_illustration_welcome),
            activity.findViewById<android.widget.ImageView>(R.id.ivStepIllustration).contentDescription,
        )

        activity.findViewById<Button>(R.id.btnStepPrimary).performClick()
        assertEquals(
            "Passo 2 de 4",
            activity.findViewById<TextView>(R.id.tvStepCounter).text.toString(),
        )
        assertEquals(
            activity.getString(R.string.cd_illustration_how_it_works),
            activity.findViewById<android.widget.ImageView>(R.id.ivStepIllustration).contentDescription,
        )

        activity.findViewById<Button>(R.id.btnStepPrimary).performClick()
        assertEquals(
            "Passo 3 de 4",
            activity.findViewById<TextView>(R.id.tvStepCounter).text.toString(),
        )
        assertEquals(
            activity.getString(R.string.cd_illustration_trusted),
            activity.findViewById<android.widget.ImageView>(R.id.ivStepIllustration).contentDescription,
        )

        // Continuar sem PIN avança para autorização da VPN
        activity.findViewById<Button>(R.id.btnStepSecondary).performClick()
        assertEquals(
            "Passo 4 de 4",
            activity.findViewById<TextView>(R.id.tvStepCounter).text.toString(),
        )
        assertEquals(
            "Autorização da VPN do Android",
            activity.findViewById<TextView>(R.id.tvStepTitle).text.toString(),
        )
        assertEquals(
            activity.getString(R.string.cd_illustration_vpn),
            activity.findViewById<android.widget.ImageView>(R.id.ivStepIllustration).contentDescription,
        )

        // Ir para o painel mesmo assim conclui onboarding e abre MainActivity
        activity.findViewById<Button>(R.id.btnStepSecondary).performClick()
        assertTrue(UiPreferences(context).isOnboardingCompleted)
        val next = shadowOf(activity).nextStartedActivity
        assertEquals(MainActivity::class.java.name, next.component?.className)
    }

    @Test
    fun mainDashboardReflectsInactiveStateAndAccessibleNavigation() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().resume().get()

        assertEquals(
            "Proteção desativada",
            activity.findViewById<TextView>(R.id.tvStatusBadge).text.toString(),
        )
        assertEquals(
            View.GONE,
            activity.findViewById<View>(R.id.cardReflectionBanner).visibility,
        )

        val helpBtn = activity.findViewById<ImageButton>(R.id.btnMainHelp)
        val settingsBtn = activity.findViewById<ImageButton>(R.id.btnMainSettings)
        assertEquals("Ajuda e recuperação", helpBtn.contentDescription.toString())
        assertEquals("Configurações", settingsBtn.contentDescription.toString())

        settingsBtn.performClick()
        assertEquals(
            SettingsActivity::class.java.name,
            shadowOf(activity).nextStartedActivity.component?.className,
        )
    }

    @Test
    fun pinSetupValidatesInputAndSavesHashedPin() {
        val intent = Intent(context, PinSetupActivity::class.java)
            .putExtra(PinSetupActivity.EXTRA_MODE, PinSetupActivity.MODE_CREATE)
        val controller = Robolectric.buildActivity(PinSetupActivity::class.java, intent).setup()
        val activity = controller.get()

        val etPin = activity.findViewById<TextInputEditText>(R.id.etPin)
        val etConfirm = activity.findViewById<TextInputEditText>(R.id.etPinConfirm)
        val tilPin = activity.findViewById<TextInputLayout>(R.id.tilPin)
        val tilConfirm = activity.findViewById<TextInputLayout>(R.id.tilPinConfirm)
        val btnSave = activity.findViewById<Button>(R.id.btnSavePin)

        // PIN curto deve exibir erro
        etPin.setText("1234")
        etConfirm.setText("1234")
        btnSave.performClick()
        assertNotNull(tilPin.error)

        // PINs divergentes devem exibir erro de confirmação
        etPin.setText("12345678")
        etConfirm.setText("87654321")
        btnSave.performClick()
        assertNotNull(tilConfirm.error)

        // PIN válido deve gravar no store em segundo plano e encerrar com RESULT_OK
        etConfirm.setText("12345678")
        btnSave.performClick()

        val store = AdminProtectionStore(
            context.getSharedPreferences(AdminProtectionStore.PREFERENCES, Context.MODE_PRIVATE),
            AndroidAdminTimeSource(context),
        )
        val deadline = System.currentTimeMillis() + 10_000L
        while ((!store.isConfigured || !activity.isFinishing) && System.currentTimeMillis() < deadline) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            Thread.sleep(25)
        }
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        assertTrue(store.isConfigured)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun deactivationRequestHandlesCountdownStartCancellationAndCompletion() {
        val prefs = context.getSharedPreferences(AdminProtectionStore.PREFERENCES, Context.MODE_PRIVATE)
        val store = AdminProtectionStore(prefs, AndroidAdminTimeSource(context))
        assertTrue(store.configurePin("12345678", "12345678"))

        val activity = Robolectric.buildActivity(DeactivationRequestActivity::class.java)
            .setup()
            .resume()
            .get()

        // Sem solicitação ainda: deve permitir iniciar espera de 24 h
        assertEquals(
            "Deseja pedir a desativação?",
            activity.findViewById<TextView>(R.id.tvReflectionTitle).text.toString(),
        )
        activity.findViewById<Button>(R.id.btnReflectionPrimary).performClick()

        // Agora em contagem regressiva com opção de cancelar
        assertTrue(store.disableRequestedAtMs > 0L)
        assertEquals(
            "Espera de 24 horas em andamento",
            activity.findViewById<TextView>(R.id.tvReflectionTitle).text.toString(),
        )
        assertEquals(
            "Cancelar solicitação",
            activity.findViewById<Button>(R.id.btnReflectionPrimary).text.toString(),
        )

        // Cancela solicitação
        activity.findViewById<Button>(R.id.btnReflectionPrimary).performClick()
        assertEquals(0L, store.disableRequestedAtMs)
        assertFalse(activity.isFinishing)

        // Simula pedido concluído há mais de 24 h
        assertTrue(store.requestDeactivation() != null)
        ShadowSystemClock.advanceBy(
            Duration.ofMillis(AdminProtectionPolicy.REFLECTION_PERIOD_MS + 60_000L),
        )
        activity.renderState()
        assertEquals(
            "Período de 24 horas concluído",
            activity.findViewById<TextView>(R.id.tvReflectionTitle).text.toString(),
        )
        assertEquals(
            "Confirmar desativação",
            activity.findViewById<Button>(R.id.btnReflectionPrimary).text.toString(),
        )
    }

    @Test
    fun secondaryInfoScreensRenderRealMetadataAndRecoveryContent() {
        val about = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        val blocklistText = about.findViewById<TextView>(R.id.tvAboutBlocklist).text.toString()
        assertTrue(blocklistText.contains(DomainBlocklist.VERSION.toString()))
        assertTrue(blocklistText.contains("9.703"))

        val privacy = Robolectric.buildActivity(PrivacyActivity::class.java).setup().get()
        assertNotNull(privacy.findViewById<View>(R.id.topBar))

        val help = Robolectric.buildActivity(HelpRecoveryActivity::class.java).setup().get()
        assertNotNull(help.findViewById<Button>(R.id.btnHelpOpenVpnSettings))
        assertNotNull(help.findViewById<Button>(R.id.btnHelpOpenSus))
        assertNotNull(help.findViewById<Button>(R.id.btnHelpDialCvv))

        val settings = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        assertNotNull(settings.findViewById<Button>(R.id.btnSettingsOpenVpn))

        val trusted = Robolectric.buildActivity(TrustedPersonActivity::class.java).setup().resume().get()
        assertEquals(
            View.VISIBLE,
            trusted.findViewById<Button>(R.id.btnTrustedCreatePin).visibility,
        )
    }

    @Test
    fun supportActionsOpenOfficialSusInformationAndUseUserConfirmedDialer() {
        val help = Robolectric.buildActivity(HelpRecoveryActivity::class.java).setup().get()

        help.findViewById<Button>(R.id.btnHelpOpenSus).performClick()
        val susIntent = shadowOf(help).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, susIntent.action)
        assertEquals(
            "https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude",
            susIntent.dataString,
        )

        help.findViewById<Button>(R.id.btnHelpDialCvv).performClick()
        val dialIntent = shadowOf(help).nextStartedActivity
        assertEquals(Intent.ACTION_DIAL, dialIntent.action)
        assertEquals("tel:188", dialIntent.dataString)
    }
}
