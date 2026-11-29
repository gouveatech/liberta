package br.com.gouveatech.liberta

import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Fixed-size DNS work queue. Duplicate packets share one upstream lookup, while
 * callbacks and queued work remain bounded even if a client retransmits rapidly.
 */
internal class DnsQueryDispatcher<K : Any>(
    private val workerCount: Int = DEFAULT_WORKERS,
    queueCapacity: Int = DEFAULT_QUEUE_CAPACITY,
    private val maxWaitersPerQuery: Int = DEFAULT_MAX_WAITERS,
    private val maxQueueWaitMs: Long = DEFAULT_MAX_QUEUE_WAIT_MS,
    private val clockNanos: () -> Long = System::nanoTime,
) : AutoCloseable {
    private data class Pending(
        val enqueuedAtNanos: Long,
        val fallback: () -> ByteArray,
        val work: () -> ByteArray?,
        val callbacks: MutableList<(ByteArray) -> Unit>,
    )

    private val lock = Any()
    private val pending = HashMap<K, Pending>()
    private var closed = false
    private val executor = ThreadPoolExecutor(
        workerCount,
        workerCount,
        0L,
        TimeUnit.MILLISECONDS,
        ArrayBlockingQueue(queueCapacity),
        ThreadFactory { task ->
            Thread(task, "liberta-dns-${THREAD_NUMBER.incrementAndGet()}").apply {
                isDaemon = true
            }
        },
        ThreadPoolExecutor.AbortPolicy(),
    )

    init {
        require(workerCount > 0)
        require(queueCapacity > 0)
        require(maxWaitersPerQuery > 0)
        require(maxQueueWaitMs >= 0)
    }

    /** Returns true if work was queued or coalesced with an existing query. */
    fun submit(
        key: K,
        fallback: () -> ByteArray,
        work: () -> ByteArray?,
        callback: (ByteArray) -> Unit,
    ): Boolean {
        var immediate: ByteArray? = null
        var accepted = false
        synchronized(lock) {
            if (closed) {
                immediate = fallback()
            } else {
                val existing = pending[key]
                if (existing != null) {
                    if (existing.callbacks.size < maxWaitersPerQuery) {
                        existing.callbacks += callback
                        accepted = true
                    } else {
                        immediate = fallback()
                    }
                } else {
                    val entry = Pending(clockNanos(), fallback, work, mutableListOf(callback))
                    pending[key] = entry
                    try {
                        executor.execute {
                            val response = if (queueWaitExceeded(entry)) {
                                null
                            } else {
                                try {
                                    entry.work()
                                } catch (_: Exception) {
                                    null
                                }
                            }
                            complete(key, entry, response)
                        }
                        accepted = true
                    } catch (_: RejectedExecutionException) {
                        pending.remove(key)
                        immediate = fallback()
                    }
                }
            }
        }
        immediate?.let(callback)
        return accepted
    }

    fun queueDepth(): Int = executor.queue.size + executor.activeCount

    fun inFlightCount(): Int = synchronized(lock) { pending.size }

    override fun close() {
        synchronized(lock) {
            closed = true
            pending.clear()
        }
        executor.shutdownNow()
    }

    private fun queueWaitExceeded(entry: Pending): Boolean =
        clockNanos() - entry.enqueuedAtNanos > maxQueueWaitMs * NANOS_PER_MILLISECOND

    private fun complete(key: K, entry: Pending, response: ByteArray?) {
        val callbacks = synchronized(lock) {
            if (closed || pending[key] !== entry) return
            pending.remove(key)
            entry.callbacks.toList()
        }
        val result = response ?: entry.fallback()
        callbacks.forEach { callback -> runCatching { callback(result.copyOf()) } }
    }

    companion object {
        const val DEFAULT_WORKERS = 4
        const val DEFAULT_QUEUE_CAPACITY = 32
        const val DEFAULT_MAX_WAITERS = 8
        const val DEFAULT_MAX_QUEUE_WAIT_MS = 500L
        private const val NANOS_PER_MILLISECOND = 1_000_000L
        private val THREAD_NUMBER = AtomicInteger()
    }
}

/** Content based key used only in memory to coalesce DNS retransmissions. */
internal class DnsQueryKey(
    sourceAddress: ByteArray,
    destinationAddress: ByteArray,
    val sourcePort: Int,
    query: ByteArray,
) {
    private val source = sourceAddress.copyOf()
    private val destination = destinationAddress.copyOf()
    private val payload = query.copyOf()
    private val hash = 31 * (31 * (31 * source.contentHashCode() + destination.contentHashCode()) +
        sourcePort) + payload.contentHashCode()

    override fun hashCode(): Int = hash

    override fun equals(other: Any?): Boolean = other is DnsQueryKey &&
        sourcePort == other.sourcePort &&
        source.contentEquals(other.source) &&
        destination.contentEquals(other.destination) &&
        payload.contentEquals(other.payload)
}

/** Local block answers bypass all upstream workers and queue capacity checks. */
internal class DnsQueryRouter<K : Any>(private val dispatcher: DnsQueryDispatcher<K>) {
    fun route(
        key: K,
        blockedResponse: ByteArray?,
        fallback: () -> ByteArray,
        upstream: () -> ByteArray?,
        callback: (ByteArray) -> Unit,
    ): Boolean {
        if (blockedResponse != null) {
            callback(blockedResponse.copyOf())
            return false
        }
        return dispatcher.submit(key, fallback, upstream, callback)
    }
}

internal class DnsServerHealth(
    private val cooldownsMs: List<Long> = listOf(1_000L, 5_000L, 30_000L),
) {
    private data class State(var failures: Int = 0, var retryAtNanos: Long = 0L)
    private val states = HashMap<String, State>()

    @Synchronized
    fun order(servers: List<String>, nowNanos: Long): List<String> = servers
        .withIndex()
        .sortedWith(
            compareBy<IndexedValue<String>> { indexState(it.value).retryAtNanos > nowNanos }
                .thenBy { indexState(it.value).failures }
                .thenBy { it.index },
        )
        .map { it.value }

    @Synchronized
    fun record(server: String, success: Boolean, nowNanos: Long) {
        val state = indexState(server)
        if (success) {
            state.failures = 0
            state.retryAtNanos = 0L
            return
        }
        state.failures = (state.failures + 1).coerceAtMost(cooldownsMs.size)
        val cooldown = cooldownsMs.getOrElse(state.failures - 1) { cooldownsMs.lastOrNull() ?: 0L }
        state.retryAtNanos = nowNanos + cooldown * 1_000_000L
    }

    private fun indexState(server: String): State = states.getOrPut(server) { State() }
}
