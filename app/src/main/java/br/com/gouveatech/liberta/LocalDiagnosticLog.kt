package br.com.gouveatech.liberta

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import java.io.File
import java.util.UUID

internal enum class DiagnosticEvent {
    SERVICE_START,
    TUNNEL_UP,
    TUNNEL_DOWN,
    NETWORK_UP,
    NETWORK_DOWN,
    NETWORK_STATE,
    PRIVATE_DNS_WARNING,
    RETRY_SCHEDULED,
    FAILURE,
    DNS_AGGREGATE,
}

internal enum class DiagnosticLabel {
    NONE,
    WIFI,
    CELLULAR,
    ETHERNET,
    OTHER,
    NO_NETWORK,
    PRIVATE_DNS,
    USER_STOP,
    REVOKED,
    SERVICE_DESTROYED,
}

/**
 * App-private operational log. Values are constrained to counters, event codes,
 * network type labels, and exception class names; DNS names and packet data are
 * never accepted by this API.
 */
internal class LocalDiagnosticLog(
    context: Context,
    private val wallTimeMs: () -> Long = System::currentTimeMillis,
    private val elapsedTimeMs: () -> Long = SystemClock::elapsedRealtime,
) {
    private val file = File(context.filesDir, FILE_NAME)

    fun record(
        sessionId: String,
        event: DiagnosticEvent,
        firstValue: Long = 0,
        secondValue: Long = 0,
        thirdValue: Long = 0,
        fourthValue: Long = 0,
        fifthValue: Long = 0,
        sixthValue: Long = 0,
        label: DiagnosticLabel = DiagnosticLabel.NONE,
        error: Throwable? = null,
    ) {
        val safeSession = sessionId.filter { it.isLetterOrDigit() || it == '-' }.take(36).ifEmpty { "app" }
        val safeErrorClass = error?.javaClass?.simpleName
            ?.filter { it.isLetterOrDigit() || it in "._-" }
            ?.take(40)
            .orEmpty()
        val line = listOf(
            wallTimeMs().toString(),
            elapsedTimeMs().toString(),
            safeSession,
            event.name,
            firstValue.toString(),
            secondValue.toString(),
            thirdValue.toString(),
            fourthValue.toString(),
            fifthValue.toString(),
            sixthValue.toString(),
            label.name,
            safeErrorClass.ifEmpty { "-" },
        ).joinToString("|")
        synchronized(FILE_LOCK) {
            val lines = readLinesLocked().toMutableList()
            lines += line
            writeLinesLocked(lines.takeLast(MAX_ENTRIES))
        }
    }

    fun exportTo(resolver: ContentResolver, destination: Uri): Boolean = synchronized(FILE_LOCK) {
        val contents = readTextLocked()
        val stream = resolver.openOutputStream(destination, "wt") ?: return false
        stream.use { it.write(contents.toByteArray(Charsets.UTF_8)) }
        true
    }

    internal fun snapshotText(): String = synchronized(FILE_LOCK) { readTextLocked() }

    private fun readLinesLocked(): List<String> = if (file.isFile) {
        val now = wallTimeMs()
        runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            .filter { it.length <= MAX_LINE_LENGTH }
            .filter { line ->
                val timestamp = line.substringBefore('|').toLongOrNull() ?: return@filter false
                timestamp >= now || now - timestamp <= MAX_AGE_MS
            }
            .takeLast(MAX_ENTRIES)
    } else {
        emptyList()
    }

    private fun readTextLocked(): String = readLinesLocked().joinToString("\n", postfix = "\n")

    private fun writeLinesLocked(lines: List<String>) {
        file.parentFile?.mkdirs()
        val content = lines.joinToString("\n", postfix = if (lines.isEmpty()) "" else "\n")
        var retained = lines
        var bounded = content
        while (bounded.length > MAX_FILE_CHARS && retained.isNotEmpty()) {
            retained = retained.drop(1)
            bounded = retained.joinToString("\n", postfix = if (retained.isEmpty()) "" else "\n")
        }
        val temporary = File(file.parentFile, "$FILE_NAME.tmp")
        temporary.writeText(bounded, Charsets.UTF_8)
        if (!temporary.renameTo(file)) {
            file.writeText(bounded, Charsets.UTF_8)
            temporary.delete()
        }
    }

    companion object {
        const val MAX_ENTRIES = 200
        const val MAX_FILE_CHARS = 64 * 1024
        const val MAX_AGE_MS = 14L * 24L * 60L * 60L * 1000L
        private const val MAX_LINE_LENGTH = 320
        private const val FILE_NAME = "operational-diagnostics.log"
        private val FILE_LOCK = Any()

        fun newSessionId(): String = UUID.randomUUID().toString()
    }
}
