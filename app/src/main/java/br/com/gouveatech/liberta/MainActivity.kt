package br.com.gouveatech.liberta

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var statusView: TextView
    private lateinit var adminStatusView: TextView
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pinExecutor = Executors.newSingleThreadExecutor()
    private val adminStore by lazy {
        AdminProtectionStore(
            getSharedPreferences(AdminProtectionStore.PREFERENCES, MODE_PRIVATE),
        )
    }
    private val refreshStatusTicker = object : Runnable {
        override fun run() {
            refreshStatus()
            mainHandler.postDelayed(this, STATUS_REFRESH_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }

        content.addView(textView("LIBERTA — PoC 0.4.0", 24f), matchWrap())
        content.addView(
            textView("Sua vida vale mais.\nUma iniciativa social da GouveaTech.", 16f, topPaddingDp = 6),
            matchWrap(),
        )
        content.addView(
            textView(
                "A proteção filtra somente DNS convencional UDP/53 por IPv4 e IPv6. A ativação sempre depende do consentimento oficial da VPN no Android. Não registra consultas, não lê HTTPS e não envia histórico.",
                16f,
                topPaddingDp = 18,
            ),
            matchWrap(),
        )
        content.addView(
            textView(
                "Administração por confiança é uma barreira dentro deste app. O PIN não impede parar a VPN nas Configurações, forçar parada, apagar dados ou desinstalar o app. Não equivale a Device Owner nem a uma restrição do Android.",
                16f,
                topPaddingDp = 14,
            ),
            matchWrap(),
        )
        content.addView(
            textView(
                "A lista é local e pode estar desatualizada ou conter falsos positivos. example.com é apenas domínio reservado para teste; bet.br aparece como referência histórica, não como classificação jurídica atual.",
                14f,
                topPaddingDp = 12,
            ),
            matchWrap(),
        )
        content.addView(
            textView(
                "Consultas permitidas seguem para os resolvedores divulgados pela rede ativa; esse resolvedor recebe o nome consultado. A GouveaTech não recebe essas consultas. DNS seguro/DoH do navegador pode contornar o teste; se alterar essa opção, restaure-a depois.",
                14f,
                topPaddingDp = 10,
            ),
            matchWrap(),
        )

        statusView = textView("Status: verificando…", 16f, topPaddingDp = 18)
        content.addView(statusView, matchWrap())
        adminStatusView = textView("Administração: verificando…", 14f, topPaddingDp = 8)
        content.addView(adminStatusView, matchWrap())

        content.addView(button("Ativar proteção") { beginActivation() }, matchWrap())
        content.addView(button("Desativar proteção…") { beginDeactivation() }, matchWrap())
        content.addView(button("Configurar / gerenciar PIN de confiança") { manageAdminPin() }, matchWrap())
        content.addView(button("Orientação para VPN sempre ativa") { showAlwaysOnGuidance() }, matchWrap())
        content.addView(button("Recuperação pelas Configurações do Android") { showRecoveryGuidance() }, matchWrap())
        content.addView(
            button("Testar bloqueio seguro: example.com") {
                openTestAddress("https://example.com")
            },
            matchWrap(),
        )
        content.addView(
            button("Testar navegação normal: example.org") {
                openTestAddress("https://example.org")
            },
            matchWrap(),
        )
        content.addView(
            textView(
                "A PoC não bloqueia aplicativos. DNS por TCP, DNS criptografado (DoH/DoT), outro resolvedor, acesso direto por IP e outra VPN podem contornar o filtro. Não ative “Bloquear conexões sem VPN”: esta PoC não encaminha o tráfego geral.",
                14f,
                topPaddingDp = 18,
            ),
            matchWrap(),
        )

        val scroll = ScrollView(this).apply {
            addView(
                content,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        setContentView(scroll)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        mainHandler.removeCallbacks(refreshStatusTicker)
        mainHandler.post(refreshStatusTicker)
    }

    override fun onPause() {
        mainHandler.removeCallbacks(refreshStatusTicker)
        super.onPause()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(refreshStatusTicker)
        pinExecutor.shutdownNow()
        super.onDestroy()
    }

    @Deprecated("Usado para manter a PoC sem dependência de AndroidX Activity.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_VPN) return

        if (resultCode == RESULT_OK) {
            startProtectionService()
        } else {
            Toast.makeText(this, "A proteção não foi ativada.", Toast.LENGTH_SHORT).show()
        }
        refreshStatusSoon()
    }

    private fun beginActivation() {
        if (adminStore.isConfigured) {
            requestVpnConsent()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Ativação voluntária")
            .setMessage(
                "Você pode ativar sem PIN ou configurar um PIN escolhido por uma pessoa de confiança. O PIN só acrescenta fricção dentro do app; não bloqueia os controles do Android nem a desinstalação.",
            )
            .setPositiveButton("Configurar PIN") { _, _ ->
                showNewPinDialog(isInitialSetup = true) { requestVpnConsent() }
            }
            .setNeutralButton("Ativar sem PIN") { _, _ -> requestVpnConsent() }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun requestVpnConsent() {
        val consent = VpnService.prepare(this)
        if (consent == null) {
            startProtectionService()
        } else {
            @Suppress("DEPRECATION")
            startActivityForResult(consent, REQUEST_VPN)
        }
    }

    private fun startProtectionService() {
        val intent = Intent(this, FilterVpnService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        refreshStatusSoon()
    }

    private fun beginDeactivation() {
        if (!adminStore.isConfigured) {
            AlertDialog.Builder(this)
                .setTitle("Desativar proteção")
                .setMessage(
                    "Sem PIN de confiança configurado, a proteção pode ser desativada após esta confirmação. O Android também permite parar ou remover o app pelas Configurações.",
                )
                .setPositiveButton("Desativar agora") { _, _ -> stopProtection() }
                .setNegativeButton("Continuar protegido", null)
                .show()
            return
        }

        val requestAt = adminStore.disableRequestedAtMs
        if (requestAt <= 0L) {
            showStartReflectionDialog()
            return
        }

        val now = System.currentTimeMillis()
        val remainingMs = AdminProtectionPolicy.remainingMs(requestAt, now)
        if (remainingMs > 0L) {
            showReflectionPendingDialog(requestAt, remainingMs)
        } else {
            showReflectionCompleteDialog()
        }
    }

    private fun showStartReflectionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Pedir desativação")
            .setMessage(
                "A solicitação inicia uma espera local de 24 horas. A VPN continua ativa e você pode cancelar o pedido. Para uma exceção urgente, a pessoa de confiança pode autorizar a desativação imediata com o PIN.",
            )
            .setPositiveButton("Iniciar reflexão de 24 h") { _, _ ->
                val requestAt = adminStore.requestDeactivation(System.currentTimeMillis())
                if (requestAt != null) {
                    refreshStatus()
                    Toast.makeText(this, "Solicitação registrada; a proteção continua ativa.", Toast.LENGTH_LONG)
                        .show()
                } else {
                    Toast.makeText(this, "Não foi possível salvar a solicitação neste aparelho.", Toast.LENGTH_LONG)
                        .show()
                }
            }
            .setNeutralButton("Desativar agora com PIN") { _, _ -> verifyPinForImmediateDeactivation() }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showReflectionPendingDialog(requestAt: Long, remainingMs: Long) {
        val deadline = AdminProtectionPolicy.deadline(requestAt)
        val deadlineLabel = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(deadline))
        AlertDialog.Builder(this)
            .setTitle("Período de reflexão em andamento")
            .setMessage(
                "A desativação voluntária ficará disponível em aproximadamente ${formatRemaining(remainingMs)} (após $deadlineLabel). A VPN continua ativa. Você pode cancelar a solicitação ou usar o PIN da pessoa de confiança para uma exceção imediata.",
            )
            .setPositiveButton("Cancelar solicitação") { _, _ ->
                val cancelled = adminStore.cancelDeactivationRequest()
                refreshStatus()
                Toast.makeText(
                    this,
                    if (cancelled) "Solicitação cancelada." else "Não foi possível salvar o cancelamento.",
                    Toast.LENGTH_LONG,
                ).show()
            }
            .setNeutralButton("Desativar agora com PIN") { _, _ -> verifyPinForImmediateDeactivation() }
            .setNegativeButton("Voltar", null)
            .show()
    }

    private fun showReflectionCompleteDialog() {
        AlertDialog.Builder(this)
            .setTitle("Período de reflexão concluído")
            .setMessage(
                "A solicitação foi aguardada por 24 horas. Confirme se deseja interromper agora a filtragem local. A pessoa de confiança também pode autorizar uma exceção imediata com o PIN.",
            )
            .setPositiveButton("Desativar proteção") { _, _ -> stopProtection() }
            .setNeutralButton("Desativar agora com PIN") { _, _ -> verifyPinForImmediateDeactivation() }
            .setNegativeButton("Continuar protegido", null)
            .show()
    }

    private fun verifyPinForImmediateDeactivation() {
        showPinEntryDialog(
            title = "Autorização da pessoa de confiança",
            message = "Peça à pessoa que configurou a proteção para inserir o PIN. O PIN não é transmitido nem salvo em texto.",
        ) { pin ->
            runPinOperation(
                operation = { adminStore.verifyPin(pin, System.currentTimeMillis()) },
            ) { result ->
                if (result == PinCheckResult.VALID) {
                    AlertDialog.Builder(this)
                        .setTitle("Desativar agora")
                        .setMessage("O PIN foi validado. Deseja interromper a VPN local agora?")
                        .setPositiveButton("Desativar proteção") { _, _ -> stopProtection() }
                        .setNegativeButton("Manter proteção", null)
                        .show()
                } else {
                    showPinFailure(result)
                }
            }
        }
    }

    private fun stopProtection() {
        val requestCleared = adminStore.clearDeactivationRequest()
        startService(
            Intent(this, FilterVpnService::class.java)
                .setAction(FilterVpnService.ACTION_STOP),
        )
        refreshStatusSoon()
        if (!requestCleared) {
            Toast.makeText(this, "A VPN será interrompida, mas o pedido local não pôde ser limpo.", Toast.LENGTH_LONG)
                .show()
        }
    }

    private fun manageAdminPin() {
        if (!adminStore.isConfigured) {
            showNewPinDialog(isInitialSetup = true)
            return
        }

        AlertDialog.Builder(this)
            .setTitle("PIN da pessoa de confiança")
            .setMessage(
                "Trocar ou remover o PIN exige a autorização atual. Remover o PIN também cancela um pedido de desativação pendente.",
            )
            .setPositiveButton("Trocar PIN") { _, _ -> changeAdminPin() }
            .setNeutralButton("Remover PIN") { _, _ -> removeAdminPin() }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun changeAdminPin() {
        showPinEntryDialog("PIN atual", "Peça à pessoa de confiança para inserir o PIN atual.") { currentPin ->
            runPinOperation({ adminStore.verifyPin(currentPin, System.currentTimeMillis()) }) { result ->
                if (result == PinCheckResult.VALID) {
                    showNewPinDialog(isInitialSetup = false)
                } else {
                    showPinFailure(result)
                }
            }
        }
    }

    private fun removeAdminPin() {
        AlertDialog.Builder(this)
            .setTitle("Remover administração delegada?")
            .setMessage(
                "Depois disso, o app não pedirá o PIN nem aplicará a espera de 24 horas. O consentimento e a VPN do Android continuam sob seu controle.",
            )
            .setPositiveButton("Continuar") { _, _ ->
                showPinEntryDialog("Confirmar remoção", "Insira o PIN atual da pessoa de confiança.") { pin ->
                    runPinOperation({ adminStore.verifyPin(pin, System.currentTimeMillis()) }) { result ->
                        if (result == PinCheckResult.VALID) {
                            val removed = adminStore.removePinAndRequest()
                            refreshStatus()
                            Toast.makeText(
                                this,
                                if (removed) "PIN removido." else "Não foi possível salvar a remoção do PIN.",
                                Toast.LENGTH_LONG,
                            ).show()
                        } else {
                            showPinFailure(result)
                        }
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showNewPinDialog(isInitialSetup: Boolean, onSaved: (() -> Unit)? = null) {
        showPinFieldsDialog(
            title = if (isInitialSetup) "Configurar PIN de confiança" else "Trocar PIN de confiança",
            message =
                "Faça esta configuração junto da pessoa de confiança. Peça a ela que escolha e guarde um PIN numérico de 8 a 12 dígitos. Não use o PIN de desbloqueio do celular.",
        ) { pin, confirmation ->
            runPinOperation(
                operation = {
                    if (isInitialSetup) {
                        adminStore.configurePin(pin, confirmation)
                    } else {
                        adminStore.replacePin(pin, confirmation)
                    }
                },
            ) { saved ->
                if (saved) {
                    refreshStatus()
                    Toast.makeText(this, "PIN de confiança configurado neste aparelho.", Toast.LENGTH_LONG)
                        .show()
                    onSaved?.invoke()
                } else {
                    Toast.makeText(this, "Não foi possível salvar o PIN. Confira se ele tem 8 a 12 dígitos e se as confirmações coincidem.", Toast.LENGTH_LONG)
                        .show()
                }
            }
        }
    }

    private fun showPinEntryDialog(title: String, message: String, onSubmit: (String) -> Unit) {
        val pinInput = pinEditText("PIN numérico")
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), 0)
            addView(pinInput, matchWrap())
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setView(fields)
            .setPositiveButton("Verificar", null)
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pin = pinInput.text.toString()
                if (!AdminProtectionPolicy.isValidPin(pin)) {
                    pinInput.error = "Use de 8 a 12 dígitos."
                } else {
                    dialog.dismiss()
                    onSubmit(pin)
                }
            }
        }
        dialog.show()
    }

    private fun showPinFieldsDialog(title: String, message: String, onSubmit: (String, String) -> Unit) {
        val pinInput = pinEditText("Novo PIN (8 a 12 dígitos)")
        val confirmationInput = pinEditText("Confirme o PIN")
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), 0)
            addView(pinInput, matchWrap())
            addView(confirmationInput, matchWrap())
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setView(fields)
            .setPositiveButton("Salvar PIN", null)
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pin = pinInput.text.toString()
                val confirmation = confirmationInput.text.toString()
                when {
                    !AdminProtectionPolicy.isValidPin(pin) ->
                        pinInput.error = "Use de 8 a 12 dígitos."
                    pin != confirmation ->
                        confirmationInput.error = "Os PINs não coincidem."
                    else -> {
                        dialog.dismiss()
                        onSubmit(pin, confirmation)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun pinEditText(hintText: String): EditText = EditText(this).apply {
        hint = hintText
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        filters = arrayOf(InputFilter.LengthFilter(AdminProtectionPolicy.MAX_PIN_DIGITS))
        gravity = Gravity.CENTER_VERTICAL
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
    }

    private fun showPinFailure(result: PinCheckResult) {
        val message = when (result) {
            PinCheckResult.TEMPORARILY_LOCKED -> {
                val waitMs = adminStore.lockoutRemainingMs(System.currentTimeMillis())
                "Muitas tentativas. Aguarde aproximadamente ${formatRemaining(waitMs)}. Para recuperação, abra as Configurações de VPN do Android."
            }
            PinCheckResult.NOT_CONFIGURED -> "Não há PIN configurado. Use a recuperação pelas Configurações do Android."
            else -> "PIN incorreto. A proteção continua ativa."
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun <T> runPinOperation(operation: () -> T, onComplete: (T) -> Unit) {
        Toast.makeText(this, "Verificando configuração local…", Toast.LENGTH_SHORT).show()
        pinExecutor.execute {
            val result = runCatching(operation)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                result.fold(
                    onSuccess = onComplete,
                    onFailure = {
                        Toast.makeText(this, "Falha ao verificar o PIN neste aparelho.", Toast.LENGTH_LONG)
                            .show()
                    },
                )
            }
        }
    }

    private fun showAlwaysOnGuidance() {
        AlertDialog.Builder(this)
            .setTitle("VPN sempre ativa — opcional")
            .setMessage(
                "Nas Configurações do Android, abra a VPN deste app e ative “VPN sempre ativa” se desejar que o sistema tente iniciá-la após reiniciar. Não ative “Bloquear conexões sem VPN” (Lockdown): esta PoC roteia apenas DNS sintético e não transporta o tráfego geral. O Android sempre mantém controles para o proprietário do aparelho.",
            )
            .setPositiveButton("Abrir Configurações de VPN") { _, _ -> openVpnSettings() }
            .setNegativeButton("Voltar", null)
            .show()
    }

    private fun showRecoveryGuidance() {
        AlertDialog.Builder(this)
            .setTitle("Recuperação pelo Android")
            .setMessage(
                "Se esquecer o PIN, a VPN ficar indisponível ou precisar recuperar conectividade, abra as Configurações de VPN do Android, desligue VPN sempre ativa/Lockdown se estiverem ligados e desconecte esta VPN. Se necessário, use Configurações > Aplicativos para forçar parada ou desinstalar o app. O PIN local não restringe essas ações e não exige restauração de fábrica.",
            )
            .setPositiveButton("Abrir Configurações de VPN") { _, _ -> openVpnSettings() }
            .setNegativeButton("Voltar", null)
            .show()
    }

    private fun openVpnSettings() {
        try {
            startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Abra Configurações > Conexões/Redes > VPN no aparelho.", Toast.LENGTH_LONG)
                .show()
        }
    }

    private fun refreshStatus() {
        val preferences = getSharedPreferences(FilterVpnService.PREFERENCES, MODE_PRIVATE)
        val active = preferences.getBoolean(FilterVpnService.KEY_ACTIVE, false)
        val errorClass = preferences.getString(FilterVpnService.KEY_LAST_ERROR, null)
        statusView.text = when {
            active -> "Status: proteção local ativa."
            errorClass != null -> "Status: falha ao iniciar proteção ($errorClass)."
            else -> "Status: proteção desativada."
        }

        adminStatusView.text = when {
            !adminStore.isConfigured ->
                "Administração: PIN de confiança não configurado; o app pede confirmação simples para desativar."
            adminStore.disableRequestedAtMs <= 0L ->
                "Administração: PIN configurado; pedido voluntário de desativação aguarda 24 h."
            else -> {
                val requestAt = adminStore.disableRequestedAtMs
                val remaining = AdminProtectionPolicy.remainingMs(requestAt, System.currentTimeMillis())
                if (remaining > 0L) {
                    "Administração: reflexão em andamento (${formatRemaining(remaining)} restantes)."
                } else {
                    "Administração: reflexão concluída; desativação voluntária disponível."
                }
            }
        }
    }

    private fun refreshStatusSoon() {
        mainHandler.postDelayed({ refreshStatus() }, STATUS_REFRESH_DELAY_MS)
    }

    private fun formatRemaining(milliseconds: Long): String {
        val totalMinutes = ((milliseconds.coerceAtLeast(0L) + 59_999L) / 60_000L)
        return "${totalMinutes / 60} h ${totalMinutes % 60} min"
    }

    private fun openTestAddress(address: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)))
        } catch (_: Exception) {
            Toast.makeText(this, "Não há navegador disponível para o teste.", Toast.LENGTH_LONG)
                .show()
        }
    }

    private fun textView(label: String, sizeSp: Float, topPaddingDp: Int = 0): TextView =
        TextView(this).apply {
            text = label
            textSize = sizeSp
            if (topPaddingDp > 0) setPadding(0, dp(topPaddingDp), 0, 0)
        }

    private fun button(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        gravity = Gravity.CENTER
        setOnClickListener { action() }
    }

    private fun matchWrap(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_VPN = 10
        private const val STATUS_REFRESH_INTERVAL_MS = 60_000L
        private const val STATUS_REFRESH_DELAY_MS = 500L
    }
}
