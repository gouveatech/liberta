package br.com.gouveatech.liberta

import android.content.SharedPreferences
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminProtectionStoreTest {
    @Test
    fun rejectsIncorrectPinAndAcceptsCorrectPinWithoutPersistingPlaintext() {
        val memory = InMemoryPreferences()
        val store = AdminProtectionStore(memory.preferences, FakeTimeSource())
        val pin = "12345678"

        assertTrue(store.configurePin(pin, pin))
        assertEquals(PinCheckResult.INVALID, store.verifyPin("87654321"))
        assertEquals(PinCheckResult.VALID, store.verifyPin(pin))
        assertFalse(memory.rawValues.values.any { it == pin })
        assertNotEquals(pin, memory.rawValues["pin_hash_hex"])
    }

    @Test
    fun repeatedIncorrectPinsTriggerProgressiveMonotonicLockout() {
        val clock = FakeTimeSource()
        val store = AdminProtectionStore(InMemoryPreferences().preferences, clock)
        assertTrue(store.configurePin("12345678", "12345678"))

        repeat(4) {
            assertEquals(PinCheckResult.INVALID, store.verifyPin("87654321"))
        }
        assertEquals(PinCheckResult.TEMPORARILY_LOCKED, store.verifyPin("87654321"))
        assertEquals(PinCheckResult.TEMPORARILY_LOCKED, store.verifyPin("12345678"))

        clock.wall -= 30L * 24L * 60L * 60L * 1000L
        assertEquals(PinCheckResult.TEMPORARILY_LOCKED, store.verifyPin("12345678"))
        clock.elapsed += 30_000L
        assertEquals(PinCheckResult.VALID, store.verifyPin("12345678"))
    }

    @Test
    fun requestSurvivesStoreRecreationUsesElapsedTimeAndCancellationClearsIt() {
        val memory = InMemoryPreferences()
        val clock = FakeTimeSource()
        val firstProcess = AdminProtectionStore(memory.preferences, clock)
        val requestedAt = firstProcess.requestDeactivation()
        assertEquals(NOW, requestedAt)

        clock.elapsed += 2L * 60L * 60L * 1000L
        clock.wall += 90L * 24L * 60L * 60L * 1000L
        val recreatedProcess = AdminProtectionStore(memory.preferences, clock)
        assertEquals(NOW, recreatedProcess.requestDeactivation())
        assertEquals(
            AdminProtectionPolicy.REFLECTION_PERIOD_MS - 2L * 60L * 60L * 1000L,
            recreatedProcess.deactivationRemainingMs(),
        )

        assertTrue(recreatedProcess.cancelDeactivationRequest())
        assertEquals(0L, AdminProtectionStore(memory.preferences, clock).disableRequestedAtMs)
    }

    @Test
    fun rebootConservativelyRestartsTheFullReflectionPeriod() {
        val memory = InMemoryPreferences()
        val clock = FakeTimeSource()
        val store = AdminProtectionStore(memory.preferences, clock)
        store.requestDeactivation()
        clock.elapsed += 20L * 60L * 60L * 1000L
        assertEquals(4L * 60L * 60L * 1000L, store.deactivationRemainingMs())

        clock.boot += 1
        clock.elapsed = 500L
        clock.wall += 20L * 60L * 60L * 1000L
        val afterReboot = AdminProtectionStore(memory.preferences, clock)
        assertEquals(AdminProtectionPolicy.REFLECTION_PERIOD_MS, afterReboot.deactivationRemainingMs())
    }

    @Test
    fun maturedRequestExpiresAfterLimitedMonotonicValidityWindow() {
        val memory = InMemoryPreferences()
        val clock = FakeTimeSource()
        val store = AdminProtectionStore(memory.preferences, clock)
        store.requestDeactivation()

        clock.elapsed += AdminProtectionPolicy.REFLECTION_PERIOD_MS
        assertEquals(0L, store.deactivationRemainingMs())
        assertEquals(AdminProtectionPolicy.MATURE_REQUEST_VALIDITY_MS, store.maturedRequestRemainingValidityMs())
        clock.elapsed += AdminProtectionPolicy.MATURE_REQUEST_VALIDITY_MS - 1L
        assertEquals(1L, store.maturedRequestRemainingValidityMs())
        clock.elapsed += 1L
        assertEquals(0L, store.disableRequestedAtMs)
    }

    @Test
    fun requestObservedAfterItsEntireMatureValidityWindowExpiresImmediately() {
        val memory = InMemoryPreferences()
        val clock = FakeTimeSource()
        val store = AdminProtectionStore(memory.preferences, clock)
        store.requestDeactivation()

        clock.elapsed += AdminProtectionPolicy.REFLECTION_PERIOD_MS +
            AdminProtectionPolicy.MATURE_REQUEST_VALIDITY_MS + 1L

        assertEquals(0L, store.disableRequestedAtMs)
        assertNullRequest(store)
    }

    @Test
    fun rebootConservativelyRestartsPinLockout() {
        val clock = FakeTimeSource()
        val store = AdminProtectionStore(InMemoryPreferences().preferences, clock)
        assertTrue(store.configurePin("12345678", "12345678"))
        repeat(5) { store.verifyPin("87654321") }
        assertEquals(30_000L, store.lockoutRemainingMs())

        clock.elapsed += 10_000L
        assertEquals(20_000L, store.lockoutRemainingMs())
        clock.boot += 1
        clock.elapsed = 100L
        assertEquals(30_000L, store.lockoutRemainingMs())
    }

    @Test
    fun localRecoveryRemovesPinLockoutAndPendingRequest() {
        val memory = InMemoryPreferences()
        val clock = FakeTimeSource()
        val store = AdminProtectionStore(memory.preferences, clock)
        assertTrue(store.configurePin("12345678", "12345678"))
        store.requestDeactivation()

        assertTrue(store.removePinAndRequest())
        assertFalse(AdminProtectionStore(memory.preferences, clock).isConfigured)
        assertEquals(0L, AdminProtectionStore(memory.preferences, clock).disableRequestedAtMs)
    }

    private class FakeTimeSource(
        var wall: Long = NOW,
        var elapsed: Long = 1_000L,
        var boot: Int = 10,
    ) : AdminTimeSource {
        override fun wallTimeMs(): Long = wall
        override fun elapsedRealtimeMs(): Long = elapsed
        override fun bootCount(): Int = boot
    }

    private fun assertNullRequest(store: AdminProtectionStore) {
        assertEquals(null, store.maturedRequestRemainingValidityMs())
    }

    private class InMemoryPreferences {
        private val values = mutableMapOf<String, Any>()
        val rawValues: Map<String, Any>
            get() = values.toMap()

        val preferences: SharedPreferences = proxy(
            SharedPreferences::class.java,
            InvocationHandler { _, method, args ->
                val key = args?.getOrNull(0) as? String
                when (method.name) {
                    "contains" -> values.containsKey(key)
                    "getString" -> values[key] as? String ?: args?.getOrNull(1) as? String
                    "getLong" -> values[key] as? Long ?: (args?.getOrNull(1) as? Long ?: 0L)
                    "getInt" -> values[key] as? Int ?: (args?.getOrNull(1) as? Int ?: 0)
                    "edit" -> editor()
                    else -> error("SharedPreferences não suportado no fake: ${method.name}")
                }
            },
        )

        private fun editor(): SharedPreferences.Editor {
            val pending = mutableMapOf<String, Any>()
            val removed = mutableSetOf<String>()
            var clear = false
            lateinit var editor: SharedPreferences.Editor
            editor = proxy(
                SharedPreferences.Editor::class.java,
                InvocationHandler { _, method, args ->
                    val key = args?.getOrNull(0) as? String
                    when (method.name) {
                        "putString", "putLong", "putInt" -> {
                            if (key != null) {
                                val value = args?.getOrNull(1)
                                if (value == null) {
                                    removed += key
                                    pending.remove(key)
                                } else {
                                    pending[key] = value
                                    removed -= key
                                }
                            }
                            editor
                        }
                        "remove" -> {
                            if (key != null) {
                                removed += key
                                pending.remove(key)
                            }
                            editor
                        }
                        "clear" -> {
                            clear = true
                            editor
                        }
                        "commit", "apply" -> {
                            if (clear) values.clear()
                            removed.forEach(values::remove)
                            values.putAll(pending)
                            if (method.name == "commit") true else null
                        }
                        else -> error("SharedPreferences.Editor não suportado no fake: ${method.name}")
                    }
                },
            )
            return editor
        }

        @Suppress("UNCHECKED_CAST")
        private fun <T> proxy(type: Class<T>, handler: InvocationHandler): T =
            Proxy.newProxyInstance(type.classLoader, arrayOf(type), handler) as T
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
