package br.com.gouveatech.liberta

import java.util.concurrent.atomic.AtomicLong

/** Ownership token prevents callbacks from an old activation touching a new one. */
internal class VpnSessionEpoch {
    private val sequence = AtomicLong()
    private val owner = AtomicLong()

    fun begin(): Long {
        val token = sequence.incrementAndGet()
        owner.set(token)
        return token
    }

    fun owns(token: Long): Boolean = token != 0L && owner.get() == token

    fun retire(token: Long): Boolean = owner.compareAndSet(token, 0L)

    fun invalidate() {
        owner.set(0L)
    }
}

internal object VpnRetryPolicy {
    private val delaysMs = longArrayOf(1_000L, 2_000L, 5_000L, 15_000L, 60_000L)

    fun delayAfterFailure(retryNumber: Int): Long? = delaysMs.getOrNull(retryNumber)
}

internal object VpnStopPolicy {
    fun shouldFinalizeStop(
        stopTicket: Long,
        currentTicket: Long,
        protectionDesired: Boolean,
        hasCurrentSession: Boolean,
    ): Boolean = stopTicket == currentTicket && !protectionDesired && !hasCurrentSession
}
