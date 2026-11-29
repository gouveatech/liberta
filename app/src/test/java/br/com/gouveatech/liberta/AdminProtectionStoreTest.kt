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
        val store = AdminProtectionStore(memory.preferences)
        val pin = "12345678"

        assertTrue(store.configurePin(pin, pin))
        assertEquals(PinCheckResult.INVALID, store.verifyPin("87654321", NOW))
        assertEquals(PinCheckResult.VALID, store.verifyPin(pin, NOW))
        assertFalse(memory.rawValues.values.any { it == pin })
        assertNotEquals(pin, memory.rawValues["pin_hash_hex"])
    }

    @Test
    fun repeatedIncorrectPinsTriggerProgressiveLockoutAndCorrectPinWorksAfterExpiry() {
        val store = AdminProtectionStore(InMemoryPreferences().preferences)
        assertTrue(store.configurePin("12345678", "12345678"))

        repeat(4) {
            assertEquals(PinCheckResult.INVALID, store.verifyPin("87654321", NOW))
        }
        assertEquals(PinCheckResult.TEMPORARILY_LOCKED, store.verifyPin("87654321", NOW))
        assertEquals(PinCheckResult.TEMPORARILY_LOCKED, store.verifyPin("12345678", NOW))
        assertEquals(PinCheckResult.VALID, store.verifyPin("12345678", NOW + 30_000L))
    }

    @Test
    fun requestSurvivesStoreRecreationAndCancellationClearsIt() {
        val memory = InMemoryPreferences()
        val firstProcess = AdminProtectionStore(memory.preferences)
        val requestedAt = NOW

        assertEquals(requestedAt, firstProcess.requestDeactivation(requestedAt))
        val recreatedProcess = AdminProtectionStore(memory.preferences)
        assertEquals(requestedAt, recreatedProcess.requestDeactivation(requestedAt + 60_000L))
        assertEquals(
            AdminProtectionPolicy.REFLECTION_PERIOD_MS - 2L * 60L * 60L * 1000L,
            AdminProtectionPolicy.remainingMs(
                recreatedProcess.disableRequestedAtMs,
                requestedAt + 2L * 60L * 60L * 1000L,
            ),
        )

        assertTrue(recreatedProcess.cancelDeactivationRequest())
        assertEquals(0L, AdminProtectionStore(memory.preferences).disableRequestedAtMs)
    }

    @Test
    fun simulatedClockChangesAffectThePersistedWallClockDeadline() {
        val memory = InMemoryPreferences()
        val store = AdminProtectionStore(memory.preferences)
        assertEquals(NOW, store.requestDeactivation(NOW))

        val recreatedProcess = AdminProtectionStore(memory.preferences)
        assertEquals(0L, AdminProtectionPolicy.remainingMs(NOW, NOW + 24L * 60L * 60L * 1000L))
        assertEquals(
            AdminProtectionPolicy.REFLECTION_PERIOD_MS + 60_000L,
            AdminProtectionPolicy.remainingMs(NOW, NOW - 60_000L),
        )
        assertEquals(NOW, recreatedProcess.disableRequestedAtMs)
    }

    @Test
    fun localRecoveryRemovesPinAndPendingRequest() {
        val memory = InMemoryPreferences()
        val store = AdminProtectionStore(memory.preferences)
        assertTrue(store.configurePin("12345678", "12345678"))
        assertEquals(NOW, store.requestDeactivation(NOW))

        assertTrue(store.removePinAndRequest())
        assertFalse(AdminProtectionStore(memory.preferences).isConfigured)
        assertEquals(0L, AdminProtectionStore(memory.preferences).disableRequestedAtMs)
    }

    private class InMemoryPreferences {
        private val values = mutableMapOf<String, Any>()
        val rawValues: Map<String, Any>
            get() = values.toMap()

        val preferences: SharedPreferences = proxy(SharedPreferences::class.java, InvocationHandler { _, method, args ->
            val key = args?.getOrNull(0) as? String
            when (method.name) {
                "contains" -> values.containsKey(key)
                "getString" -> values[key] as? String ?: args?.getOrNull(1) as? String
                "getLong" -> values[key] as? Long ?: (args?.getOrNull(1) as? Long ?: 0L)
                "getInt" -> values[key] as? Int ?: (args?.getOrNull(1) as? Int ?: 0)
                "edit" -> editor()
                else -> error("SharedPreferences não suportado no fake: ${method.name}")
            }
        })

        private fun editor(): SharedPreferences.Editor {
            val pending = mutableMapOf<String, Any>()
            val removed = mutableSetOf<String>()
            var clear = false
            lateinit var editor: SharedPreferences.Editor
            editor = proxy(SharedPreferences.Editor::class.java, InvocationHandler { _, method, args ->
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
            })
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
