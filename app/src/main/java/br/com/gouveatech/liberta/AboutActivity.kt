package br.com.gouveatech.liberta

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.pm.PackageInfoCompat
import br.com.gouveatech.liberta.databinding.ActivityAboutBinding
import java.text.NumberFormat
import java.util.Locale

/**
 * Informações institucionais, versão do aplicativo e dados da base local embarcada.
 */
class AboutActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topBar.tvTopTitle.text = getString(R.string.about_screen_title)
        binding.topBar.btnTopBack.setOnClickListener { finish() }

        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        val versionName = packageInfo.versionName ?: "-"
        val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
        val formattedCount = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"))
            .format(DomainBlocklist.EXPECTED_THIRD_PARTY_DOMAIN_COUNT)

        binding.tvAboutAppVersion.text =
            getString(R.string.about_version_format, versionName, versionCode)
        binding.tvAboutBlocklist.text = getString(
            R.string.about_blocklist_format,
            DomainBlocklist.VERSION,
            formattedCount,
        )
    }
}
