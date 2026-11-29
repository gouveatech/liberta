package br.com.gouveatech.liberta

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalDiagnosticLogTest {
    @Test
    fun keepsOnlyBoundedOperationalEventsWithinRetentionWindow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.filesDir, "operational-diagnostics.log").delete()
        var wall = 1_800_000_000_000L
        var elapsed = 10L
        val log = LocalDiagnosticLog(context, { wall }, { elapsed })

        repeat(LocalDiagnosticLog.MAX_ENTRIES + 5) { index ->
            log.record(
                sessionId = "session-001",
                event = DiagnosticEvent.NETWORK_STATE,
                firstValue = index.toLong(),
                label = DiagnosticLabel.WIFI,
            )
            elapsed += 1
        }
        val retained = log.snapshotText().lineSequence().filter(String::isNotBlank).toList()
        assertEquals(LocalDiagnosticLog.MAX_ENTRIES, retained.size)
        assertTrue(retained.first().contains("|5|"))
        assertFalse(retained.any { it.contains("example.com") })
        assertTrue(retained.all { it.contains("|NETWORK_STATE|") })

        wall += LocalDiagnosticLog.MAX_AGE_MS + 1L
        elapsed += 1
        log.record("session-001", DiagnosticEvent.TUNNEL_UP)
        assertEquals(
            1,
            log.snapshotText().lineSequence().filter(String::isNotBlank).count(),
        )
    }
}
