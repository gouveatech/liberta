package br.com.gouveatech.liberta

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsQueryDispatcherTest {
    @Test
    fun concurrentQueriesCompleteWithFixedWorkerCountAndBoundedQueue() {
        val dispatcher = DnsQueryDispatcher<Int>(
            workerCount = 4,
            queueCapacity = 64,
            maxQueueWaitMs = 3_000,
        )
        val completed = CountDownLatch(50)
        try {
            repeat(50) { key ->
                assertTrue(
                    dispatcher.submit(
                        key = key,
                        fallback = { byteArrayOf(-1) },
                        work = {
                            Thread.sleep(30)
                            byteArrayOf(key.toByte())
                        },
                        callback = { completed.countDown() },
                    ),
                )
            }
            assertTrue("Concurrent DNS work did not drain", completed.await(3, TimeUnit.SECONDS))
        } finally {
            dispatcher.close()
        }
    }

    @Test
    fun duplicateRetransmissionsShareOneLookupAndDeliverBothResponses() {
        val dispatcher = DnsQueryDispatcher<String>(workerCount = 1, queueCapacity = 2)
        val releaseWorker = CountDownLatch(1)
        val completed = CountDownLatch(2)
        val executions = AtomicInteger()
        try {
            repeat(2) {
                dispatcher.submit(
                    key = "same-query",
                    fallback = { byteArrayOf(-1) },
                    work = {
                        executions.incrementAndGet()
                        releaseWorker.await(1, TimeUnit.SECONDS)
                        byteArrayOf(1)
                    },
                    callback = { completed.countDown() },
                )
            }
            releaseWorker.countDown()
            assertTrue(completed.await(1, TimeUnit.SECONDS))
            assertEquals(1, executions.get())
        } finally {
            releaseWorker.countDown()
            dispatcher.close()
        }
    }

    @Test
    fun saturatedQueueReturnsBoundedFailureAndLocalBlockStillRepliesImmediately() {
        val dispatcher = DnsQueryDispatcher<Int>(workerCount = 1, queueCapacity = 1)
        val releaseWorker = CountDownLatch(1)
        val started = CountDownLatch(1)
        val firstDone = CountDownLatch(1)
        try {
            dispatcher.submit(1, { byteArrayOf(-1) }, {
                started.countDown()
                releaseWorker.await(2, TimeUnit.SECONDS)
                byteArrayOf(1)
            }, { firstDone.countDown() })
            assertTrue(started.await(1, TimeUnit.SECONDS))
            dispatcher.submit(2, { byteArrayOf(-1) }, { byteArrayOf(2) }, {})

            var blockedResponse: ByteArray? = null
            val startedAt = System.nanoTime()
            val router = DnsQueryRouter(dispatcher)
            val queued = router.route(
                key = 3,
                blockedResponse = byteArrayOf(3),
                fallback = { byteArrayOf(-1) },
                upstream = { byteArrayOf(4) },
                callback = { blockedResponse = it },
            )
            val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L

            assertFalse(queued)
            assertTrue(blockedResponse.contentEquals(byteArrayOf(3)))
            assertTrue("A local block waited behind upstream DNS", elapsedMs < 50)

            var overloadedResponse: ByteArray? = null
            val accepted = dispatcher.submit(4, { byteArrayOf(-2) }, { byteArrayOf(4) }) {
                overloadedResponse = it
            }
            assertFalse(accepted)
            assertTrue(overloadedResponse.contentEquals(byteArrayOf(-2)))
        } finally {
            releaseWorker.countDown()
            assertTrue(firstDone.await(1, TimeUnit.SECONDS))
            dispatcher.close()
        }
    }

    @Test
    fun closingSessionSuppressesLateWorkerCallbacks() {
        val dispatcher = DnsQueryDispatcher<Int>(workerCount = 1, queueCapacity = 1)
        val started = CountDownLatch(1)
        val releaseWorker = CountDownLatch(1)
        val callbackCount = AtomicInteger()
        dispatcher.submit(1, { byteArrayOf(-1) }, {
            started.countDown()
            releaseWorker.await(2, TimeUnit.SECONDS)
            byteArrayOf(1)
        }, { callbackCount.incrementAndGet() })
        assertTrue(started.await(1, TimeUnit.SECONDS))
        dispatcher.close()
        releaseWorker.countDown()
        Thread.sleep(50)
        assertEquals(0, callbackCount.get())
    }

    @Test
    fun serverHealthMovesSilentServerBehindResponsiveOneThenRestoresIt() {
        val health = DnsServerHealth()
        val first = "dns-a"
        val second = "dns-b"
        health.record(first, success = false, nowNanos = 1_000_000_000L)

        assertEquals(listOf(second, first), health.order(listOf(first, second), 1_100_000_000L))
        health.record(first, success = true, nowNanos = 3_000_000_000L)
        assertEquals(listOf(first, second), health.order(listOf(first, second), 3_100_000_000L))
    }
}
