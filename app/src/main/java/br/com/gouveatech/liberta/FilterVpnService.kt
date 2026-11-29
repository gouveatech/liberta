package br.com.gouveatech.liberta

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

private data class UpstreamNetwork(
    val network: Network,
    val dnsServers: List<InetAddress>,
    val strictPrivateDns: Boolean,
    val validated: Boolean,
    val transportLabel: DiagnosticLabel,
)

/** A single consented activation and the resources owned only by that activation. */
private class VpnSession(
    val token: Long,
    val id: String,
    val startId: Int,
    val retryNumber: Int,
) {
    val valid = AtomicBoolean(true)
    val starting = AtomicBoolean(true)
    val running = AtomicBoolean(false)
    val upstream = AtomicReference<UpstreamNetwork?>(null)
    val upstreamLock = Any()
    val availableUpstreams = LinkedHashMap<Network, UpstreamNetwork>()
    val dnsHealth = DnsServerHealth()
    val dnsSockets = ConcurrentHashMap.newKeySet<DatagramSocket>()
    val dnsDispatcher = DnsQueryDispatcher<DnsQueryKey>()
    val writeLock = Any()
    val metrics = DnsAggregateMetrics()

    @Volatile var connectivityManager: ConnectivityManager? = null
    @Volatile var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile var networkCallbackThread: HandlerThread? = null
    @Volatile var descriptor: ParcelFileDescriptor? = null
    @Volatile var setupThread: Thread? = null
    @Volatile var domainFilter: DomainFilter? = null
    @Volatile var selectedTransportLabel: DiagnosticLabel? = null
    @Volatile var degradedReason: String? = null
}

private data class DnsMetricsSnapshot(
    val samples: Long,
    val successful: Long,
    val timeouts: Long,
    val averageLatencyMs: Long,
    val maximumLatencyMs: Long,
    val maximumQueueDepth: Long,
)

private class DnsAggregateMetrics {
    private var samples = 0L
    private var successful = 0L
    private var timeouts = 0L
    private var totalLatencyMs = 0L
    private var maximumLatencyMs = 0L
    private var maximumQueueDepth = 0L
    private var lastEmitAtMs = 0L

    @Synchronized
    fun record(latencyMs: Long, succeeded: Boolean, queueDepth: Int, elapsedMs: Long): DnsMetricsSnapshot? {
        samples += 1
        if (succeeded) successful += 1 else timeouts += 1
        val boundedLatency = latencyMs.coerceAtLeast(0L)
        totalLatencyMs += boundedLatency
        maximumLatencyMs = maxOf(maximumLatencyMs, boundedLatency)
        maximumQueueDepth = maxOf(maximumQueueDepth, queueDepth.toLong())
        return if (elapsedMs - lastEmitAtMs >= AGGREGATE_INTERVAL_MS || samples >= MAX_SAMPLES_PER_AGGREGATE) {
            snapshotAndReset(elapsedMs)
        } else {
            null
        }
    }

    @Synchronized
    fun flush(elapsedMs: Long): DnsMetricsSnapshot? =
        if (samples == 0L) null else snapshotAndReset(elapsedMs)

    @Synchronized
    fun observeQueueDepth(queueDepth: Int) {
        maximumQueueDepth = maxOf(maximumQueueDepth, queueDepth.toLong())
    }

    private fun snapshotAndReset(elapsedMs: Long): DnsMetricsSnapshot {
        val snapshot = DnsMetricsSnapshot(
            samples = samples,
            successful = successful,
            timeouts = timeouts,
            averageLatencyMs = totalLatencyMs / samples.coerceAtLeast(1),
            maximumLatencyMs = maximumLatencyMs,
            maximumQueueDepth = maximumQueueDepth,
        )
        samples = 0
        successful = 0
        timeouts = 0
        totalLatencyMs = 0
        maximumLatencyMs = 0
        maximumQueueDepth = 0
        lastEmitAtMs = elapsedMs
        return snapshot
    }

    private companion object {
        const val AGGREGATE_INTERVAL_MS = 60_000L
        const val MAX_SAMPLES_PER_AGGREGATE = 100L
    }
}

class FilterVpnService : VpnService() {
    private val lifecycleLock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionEpoch = VpnSessionEpoch()
    private val retrySequence = AtomicLong()
    private val diagnostics by lazy { LocalDiagnosticLog(applicationContext) }

    @Volatile private var currentSession: VpnSession? = null
    @Volatile private var desiredActive = false
    @Volatile private var pendingRetry: Runnable? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopProtection(startId, DiagnosticLabel.USER_STOP)
            return START_NOT_STICKY
        }

        synchronized(lifecycleLock) {
            desiredActive = true
            pendingRetry?.let(mainHandler::removeCallbacks)
            pendingRetry = null
            retrySequence.incrementAndGet()
        }
        startProtectionAttempt(startId, retryNumber = 0)
        return START_STICKY
    }

    override fun onRevoke() {
        stopProtection(null, DiagnosticLabel.REVOKED)
        super.onRevoke()
    }

    override fun onDestroy() {
        synchronized(lifecycleLock) {
            desiredActive = false
            retrySequence.incrementAndGet()
            pendingRetry?.let(mainHandler::removeCallbacks)
            pendingRetry = null
            currentSession?.let { session ->
                diagnostics.record(
                    session.id,
                    DiagnosticEvent.TUNNEL_DOWN,
                    label = DiagnosticLabel.SERVICE_DESTROYED,
                )
                session.valid.set(false)
                disposeSessionLocked(session)
                sessionEpoch.retire(session.token)
            } ?: sessionEpoch.invalidate()
            currentSession = null
            startingServiceInstance.set(false)
            activeServiceInstance.set(false)
            setActive(false)
            setDegradedReason(null)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun startProtectionAttempt(startId: Int, retryNumber: Int) {
        val session = synchronized(lifecycleLock) {
            val existing = currentSession
            if (existing != null && (existing.starting.get() || existing.running.get())) {
                return
            }
            if (!desiredActive) return

            val created = VpnSession(
                token = sessionEpoch.begin(),
                id = LocalDiagnosticLog.newSessionId(),
                startId = startId,
                retryNumber = retryNumber,
            )
            currentSession = created
            startingServiceInstance.set(true)
            activeServiceInstance.set(false)
            setActive(false)
            setLastError(null)
            setDegradedReason(null)
            created
        }

        diagnostics.record(session.id, DiagnosticEvent.SERVICE_START, retryNumber.toLong())
        try {
            startForegroundCompat(getString(R.string.vpn_notification_starting))
            val setupThread = Thread(
                { configureSessionAndReadTun(session) },
                "liberta-vpn-${session.token}",
            ).apply { isDaemon = true }
            session.setupThread = setupThread
            setupThread.start()
        } catch (error: Exception) {
            handleSessionFailure(session, error)
        }
    }

    private fun configureSessionAndReadTun(session: VpnSession) {
        try {
            if (!isCurrent(session)) return
            val snapshot = DomainBlocklist.load(
                assets.open("blocklists/gambling-shadowwhisperer.txt"),
            )
            session.domainFilter = DomainFilter(
                DomainBlocklist.domainsForRuntime(snapshot, BuildConfig.DEBUG),
                snapshot.exceptions,
            )
            if (!isCurrent(session)) return

            val manager = getSystemService(ConnectivityManager::class.java)
            session.connectivityManager = manager
            findInitialUpstream(session, manager)
            if (!isCurrent(session)) return
            registerNetworkCallback(session, manager)
            if (!isCurrent(session)) return

            val descriptor = synchronized(lifecycleLock) {
                if (currentSession !== session || !session.valid.get()) {
                    null
                } else {
                    val selected = session.upstream.get()
                    val underlying = selected?.let { arrayOf(it.network) }
                    val established = Builder()
                        .setSession(getString(R.string.app_name))
                        .setMtu(1500)
                        .setBlocking(true)
                        .addAddress(TUN_ADDRESS, 32)
                        .addAddress(TUN_ADDRESS_IPV6, 128)
                        .addDnsServer(TUN_DNS)
                        .addDnsServer(TUN_DNS_IPV6)
                        .addRoute(TUN_DNS, 32)
                        .addRoute(TUN_DNS_IPV6, 128)
                        .setUnderlyingNetworks(underlying)
                        .establish() ?: error("Android não criou a interface VPN.")
                    session.descriptor = established
                    session.starting.set(false)
                    session.running.set(true)
                    startingServiceInstance.set(false)
                    activeServiceInstance.set(true)
                    setActive(true)
                    established
                }
            } ?: return

            diagnostics.record(session.id, DiagnosticEvent.TUNNEL_UP)
            updateDegradedState(session)
            applyUnderlyingNetwork(session, session.upstream.get())
            updateForegroundForSession(session)
            packetLoop(session, descriptor, requireNotNull(session.domainFilter))
        } catch (error: Exception) {
            if (isCurrent(session)) handleSessionFailure(session, error)
        }
    }

    @Suppress("DEPRECATION")
    private fun findInitialUpstream(session: VpnSession, manager: ConnectivityManager) {
        val candidates = LinkedHashMap<Network, UpstreamNetwork>()
        manager.activeNetwork?.let { network ->
            readUpstream(manager, network)?.let { candidates[network] = it }
        }
        manager.allNetworks.forEach { network ->
            if (network !in candidates) readUpstream(manager, network)?.let { candidates[network] = it }
        }
        synchronized(session.upstreamLock) {
            session.availableUpstreams.putAll(candidates)
            val selected = selectAvailableUpstream(session, manager)
            session.upstream.set(selected)
            session.selectedTransportLabel = selected?.transportLabel
        }
        val initial = session.upstream.get()
        diagnostics.record(
            session.id,
            DiagnosticEvent.NETWORK_STATE,
            firstValue = if (initial == null) 0 else 1,
            secondValue = if (initial?.strictPrivateDns == true) 1 else 0,
            label = initial?.transportLabel ?: DiagnosticLabel.NO_NETWORK,
        )
        updateDegradedState(session)
    }

    private fun registerNetworkCallback(session: VpnSession, manager: ConnectivityManager) {
        val callbackThread = HandlerThread("liberta-network-${session.token}").apply { start() }
        session.networkCallbackThread = callbackThread
        val callbackHandler = Handler(callbackThread.looper)
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                callbackHandler.post {
                    if (isCurrent(session)) {
                        val candidate = readUpstream(manager, network)
                        diagnostics.record(
                            session.id,
                            DiagnosticEvent.NETWORK_UP,
                            label = candidate?.transportLabel ?: DiagnosticLabel.OTHER,
                        )
                        refreshUpstream(session, manager, network, preferCandidate = true)
                    }
                }
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                callbackHandler.post {
                    if (isCurrent(session)) refreshUpstream(session, manager, network)
                }
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                callbackHandler.post {
                    if (isCurrent(session)) refreshUpstream(session, manager, network, linkProperties)
                }
            }

            override fun onLost(network: Network) {
                callbackHandler.post {
                    if (!isCurrent(session)) return@post
                    diagnostics.record(
                        session.id,
                        DiagnosticEvent.NETWORK_DOWN,
                        label = session.selectedTransportLabel ?: DiagnosticLabel.OTHER,
                    )
                    refreshUpstream(session, manager, network, lost = true)
                }
            }
        }
        try {
            synchronized(lifecycleLock) {
                if (currentSession !== session || !session.valid.get()) {
                    callbackThread.quitSafely()
                    return
                }
                manager.registerNetworkCallback(request, callback)
                session.networkCallback = callback
            }
        } catch (error: Exception) {
            callbackThread.quitSafely()
            throw error
        }
    }

    private fun refreshUpstream(
        session: VpnSession,
        manager: ConnectivityManager,
        network: Network,
        linkProperties: LinkProperties? = null,
        preferCandidate: Boolean = false,
        lost: Boolean = false,
    ) {
        if (!isCurrent(session)) return
        val candidate = if (lost) null else readUpstream(manager, network, linkProperties)
        val previous = session.upstream.get()
        val next = synchronized(session.upstreamLock) {
            if (candidate == null) session.availableUpstreams.remove(network)
            else session.availableUpstreams[network] = candidate

            val activeNetwork = manager.activeNetwork
            val activePhysical = session.availableUpstreams[activeNetwork]
            val current = session.upstream.get()
            val selected = when {
                activePhysical != null -> activePhysical
                preferCandidate && candidate != null -> candidate
                current?.network == network -> candidate ?: selectAvailableUpstream(session, manager)
                current == null -> selectAvailableUpstream(session, manager)
                else -> current
            }
            session.upstream.set(selected)
            selected
        }
        session.selectedTransportLabel = next?.transportLabel

        if (previous?.network != next?.network || previous?.strictPrivateDns != next?.strictPrivateDns) {
            diagnostics.record(
                session.id,
                DiagnosticEvent.NETWORK_STATE,
                firstValue = if (next == null) 0 else 1,
                secondValue = if (next?.strictPrivateDns == true) 1 else 0,
                label = next?.transportLabel ?: DiagnosticLabel.NO_NETWORK,
            )
        }
        updateDegradedState(session)
        applyUnderlyingNetwork(session, next)
        updateForegroundForSession(session)
    }

    private fun selectAvailableUpstream(
        session: VpnSession,
        manager: ConnectivityManager,
    ): UpstreamNetwork? {
        val activeNetwork = manager.activeNetwork
        return activeNetwork?.let(session.availableUpstreams::get)
            ?: session.availableUpstreams.values
                .sortedWith(compareByDescending<UpstreamNetwork> { it.validated }
                    .thenBy { it.network.networkHandle })
                .firstOrNull()
    }

    private fun readUpstream(
        manager: ConnectivityManager,
        network: Network,
        linkProperties: LinkProperties? = null,
    ): UpstreamNetwork? {
        val capabilities = manager.getNetworkCapabilities(network) ?: return null
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
            !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        ) {
            return null
        }
        val properties = linkProperties ?: manager.getLinkProperties(network) ?: return null
        val dnsServers = properties.dnsServers.takeIf { it.isNotEmpty() } ?: return null
        val privateDnsConfigured = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            properties.privateDnsServerName != null
        return UpstreamNetwork(
            network = network,
            dnsServers = dnsServers.toList(),
            strictPrivateDns = privateDnsConfigured,
            validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            transportLabel = networkTransportLabel(capabilities),
        )
    }

    private fun networkTransportLabel(capabilities: NetworkCapabilities): DiagnosticLabel = when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> DiagnosticLabel.WIFI
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> DiagnosticLabel.CELLULAR
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> DiagnosticLabel.ETHERNET
        else -> DiagnosticLabel.OTHER
    }

    private fun applyUnderlyingNetwork(session: VpnSession, selected: UpstreamNetwork?) {
        if (!isCurrent(session) || session.descriptor == null) return
        try {
            val networks = selected?.let { arrayOf(it.network) }
            setUnderlyingNetworks(networks)
        } catch (error: Exception) {
            diagnostics.record(session.id, DiagnosticEvent.FAILURE, error = error)
        }
    }

    private fun packetLoop(session: VpnSession, descriptor: ParcelFileDescriptor, domainFilter: DomainFilter) {
        val input = FileInputStream(descriptor.fileDescriptor)
        val output = FileOutputStream(descriptor.fileDescriptor)
        val packetBuffer = ByteArray(MAX_TUN_PACKET_BYTES)
        try {
            while (isCurrent(session) && session.running.get()) {
                val packetLength = input.read(packetBuffer)
                if (packetLength < 0) {
                    if (isCurrent(session)) error("A interface VPN foi encerrada inesperadamente.")
                    return
                }
                if (packetLength == 0) continue
                val request = when ((packetBuffer[0].toInt() ushr 4) and 0x0f) {
                    4 -> DnsIpv4Packet.parseDnsQuery(packetBuffer, packetLength)
                    6 -> DnsIpv6Packet.parseDnsQuery(packetBuffer, packetLength)
                    else -> null
                } ?: continue
                if (!DnsMessage.isQuery(request.payload)) continue

                val receivedAtNanos = System.nanoTime()
                val question = DnsMessage.readQuestion(request.payload)
                if (question == null || request.payload.size > MAX_DNS_QUERY_BYTES) {
                    val malformed = DnsMessage.malformedQueryResponse(request.payload) ?: continue
                    writeResponse(session, output, request, malformed)
                    recordDnsSample(session, 0L, succeeded = false, queueDepth = session.dnsDispatcher.queueDepth())
                    continue
                }

                if (domainFilter.isBlocked(question.name)) {
                    val blocked = DnsMessage.errorResponse(request.payload, question, DNS_RCODE_NAME_ERROR)
                    writeResponse(session, output, request, blocked)
                    recordDnsSample(session, 0L, succeeded = true, queueDepth = session.dnsDispatcher.queueDepth())
                    continue
                }

                if (session.upstream.get() == null) {
                    val unavailable = DnsMessage.errorResponse(request.payload, question, DNS_RCODE_SERVER_FAILURE)
                    writeResponse(session, output, request, unavailable)
                    recordDnsSample(session, 0L, succeeded = false, queueDepth = session.dnsDispatcher.queueDepth())
                    continue
                }

                val serverFailure = { DnsMessage.errorResponse(request.payload, question, DNS_RCODE_SERVER_FAILURE) }
                val key = DnsQueryKey(
                    sourceAddress = request.sourceAddress,
                    destinationAddress = request.destinationAddress,
                    sourcePort = request.sourcePort,
                    query = request.payload,
                )
                val router = DnsQueryRouter(session.dnsDispatcher)
                router.route(
                    key = key,
                    blockedResponse = null,
                    fallback = {
                        recordDnsSample(
                            session,
                            elapsedMillis(receivedAtNanos),
                            succeeded = false,
                            queueDepth = session.dnsDispatcher.queueDepth(),
                        )
                        serverFailure()
                    },
                    upstream = {
                        forwardQuery(session, request.payload, question, domainFilter, receivedAtNanos)
                    },
                    callback = { response -> writeResponse(session, output, request, response) },
                )
                session.metrics.observeQueueDepth(session.dnsDispatcher.queueDepth())
            }
        } catch (error: Exception) {
            if (isCurrent(session)) handleSessionFailure(session, error)
        } finally {
            runCatching { input.close() }
            runCatching { output.close() }
        }
    }

    private fun forwardQuery(
        session: VpnSession,
        query: ByteArray,
        question: DnsQuestion,
        domainFilter: DomainFilter,
        receivedAtNanos: Long,
    ): ByteArray? {
        val current = session.upstream.get()
        if (!isCurrent(session) || current == null) return null
        val socket = createDnsSocket(session, current.network)
        try {
            val endpoints = current.dnsServers.map { InetSocketAddress(it, DNS_PORT) }
            val endpointByLabel = endpoints.associateBy(::dnsServerKey)
            val ordered = session.dnsHealth.order(
                endpoints.map(::dnsServerKey),
                System.nanoTime(),
            ).mapNotNull(endpointByLabel::get)
            val result = DnsUpstreamForwarder.forwardDetailed(
                socket = socket,
                query = query,
                upstreamDnsServers = ordered,
                timeoutMillis = DNS_TIMEOUT_MS,
            )
            val succeededAt = System.nanoTime()
            result.attemptedServers.forEach { server ->
                session.dnsHealth.record(
                    dnsServerKey(server),
                    success = server == result.respondingServer,
                    nowNanos = succeededAt,
                )
            }
            var response = result.response
            if (response != null && DnsMessage.containsBlockedAnswer(response, domainFilter)) {
                response = DnsMessage.errorResponse(query, question, DNS_RCODE_NAME_ERROR)
            }
            recordDnsSample(
                session,
                elapsedMillis(receivedAtNanos),
                succeeded = result.response != null,
                queueDepth = session.dnsDispatcher.queueDepth(),
            )
            return response ?: DnsMessage.errorResponse(query, question, DNS_RCODE_SERVER_FAILURE)
        } catch (_: Exception) {
            recordDnsSample(
                session,
                elapsedMillis(receivedAtNanos),
                succeeded = false,
                queueDepth = session.dnsDispatcher.queueDepth(),
            )
            return DnsMessage.errorResponse(query, question, DNS_RCODE_SERVER_FAILURE)
        } finally {
            session.dnsSockets.remove(socket)
            socket.close()
        }
    }

    private fun createDnsSocket(session: VpnSession, network: Network): DatagramSocket {
        val socket = DatagramSocket()
        try {
            if (!protect(socket)) error("Não foi possível proteger o socket DNS contra loops.")
            network.bindSocket(socket)
            if (!isCurrent(session)) error("A sessão de proteção foi encerrada.")
            session.dnsSockets.add(socket)
            if (!isCurrent(session) && session.dnsSockets.remove(socket)) {
                socket.close()
                error("A sessão de proteção foi encerrada.")
            }
            socket.soTimeout = DNS_TIMEOUT_MS.toInt()
            return socket
        } catch (error: Exception) {
            socket.close()
            throw error
        }
    }

    private fun dnsServerKey(address: InetSocketAddress): String =
        address.address?.hostAddress ?: address.hostString

    private fun writeResponse(
        session: VpnSession,
        output: FileOutputStream,
        request: DnsUdpPacket,
        dnsPayload: ByteArray,
    ) {
        if (!isCurrent(session) || !session.running.get()) return
        val packet = when (request.sourceAddress.size) {
            4 -> DnsIpv4Packet.buildResponse(
                sourceAddress = request.destinationAddress,
                destinationAddress = request.sourceAddress,
                sourcePort = DNS_PORT,
                destinationPort = request.sourcePort,
                dnsPayload = dnsPayload,
            )
            16 -> DnsIpv6Packet.buildResponse(
                sourceAddress = request.destinationAddress,
                destinationAddress = request.sourceAddress,
                sourcePort = DNS_PORT,
                destinationPort = request.sourcePort,
                dnsPayload = dnsPayload,
            )
            else -> return
        }
        try {
            synchronized(session.writeLock) {
                if (isCurrent(session) && session.running.get()) output.write(packet)
            }
        } catch (error: Exception) {
            if (isCurrent(session)) handleSessionFailure(session, error)
        }
    }

    private fun recordDnsSample(session: VpnSession, latencyMs: Long, succeeded: Boolean, queueDepth: Int) {
        val snapshot = session.metrics.record(
            latencyMs = latencyMs,
            succeeded = succeeded,
            queueDepth = queueDepth,
            elapsedMs = android.os.SystemClock.elapsedRealtime(),
        ) ?: return
        recordAggregate(session, snapshot)
    }

    private fun recordAggregate(session: VpnSession, snapshot: DnsMetricsSnapshot) {
        diagnostics.record(
            sessionId = session.id,
            event = DiagnosticEvent.DNS_AGGREGATE,
            firstValue = snapshot.samples,
            secondValue = snapshot.averageLatencyMs,
            thirdValue = snapshot.maximumQueueDepth,
            fourthValue = snapshot.successful,
            fifthValue = snapshot.timeouts,
            sixthValue = snapshot.maximumLatencyMs,
        )
    }

    private fun elapsedMillis(startedAtNanos: Long): Long =
        ((System.nanoTime() - startedAtNanos).coerceAtLeast(0L) / NANOS_PER_MILLISECOND)

    private fun updateDegradedState(session: VpnSession) {
        if (!isCurrent(session)) return
        val upstream = session.upstream.get()
        val reason = when {
            upstream == null -> DEGRADED_NO_NETWORK
            upstream.strictPrivateDns -> DEGRADED_PRIVATE_DNS
            else -> null
        }
        val previous = session.degradedReason
        session.degradedReason = reason
        synchronized(lifecycleLock) {
            if (currentSession !== session) return
            val editor = getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            if (reason == null) editor.remove(KEY_DEGRADED_REASON) else editor.putString(KEY_DEGRADED_REASON, reason)
            editor.apply()
        }
        if (previous != reason && reason == DEGRADED_PRIVATE_DNS) {
            diagnostics.record(session.id, DiagnosticEvent.PRIVATE_DNS_WARNING)
        }
    }

    private fun updateForegroundForSession(session: VpnSession) {
        mainHandler.post {
            if (!isCurrent(session)) return@post
            val text = when (session.degradedReason) {
                DEGRADED_PRIVATE_DNS -> getString(R.string.vpn_notification_private_dns)
                DEGRADED_NO_NETWORK -> getString(R.string.vpn_notification_no_network)
                else -> getString(R.string.vpn_notification_text)
            }
            runCatching { startForegroundCompat(text) }
        }
    }

    private fun handleSessionFailure(session: VpnSession, error: Exception) {
        val retryNumber = session.retryNumber
        var shouldRetry = false
        var retryDelayMs = 0L
        synchronized(lifecycleLock) {
            if (currentSession !== session || !session.valid.compareAndSet(true, false)) return
            diagnostics.record(session.id, DiagnosticEvent.TUNNEL_DOWN)
            diagnostics.record(session.id, DiagnosticEvent.FAILURE, error = error)
            setLastError(error.javaClass.simpleName)
            setActive(false)
            setDegradedReason(null)
            disposeSessionLocked(session)
            currentSession = null
            sessionEpoch.retire(session.token)
            startingServiceInstance.set(false)
            activeServiceInstance.set(false)
            val retryable = error !is SecurityException && error !is IllegalArgumentException
            val retryDelay = VpnRetryPolicy.delayAfterFailure(retryNumber)
            if (desiredActive && retryable && retryDelay != null) {
                shouldRetry = true
                retryDelayMs = retryDelay
            } else {
                desiredActive = false
            }
        }

        val notificationText = if (shouldRetry) {
            getString(R.string.vpn_notification_reconnecting)
        } else {
            getString(R.string.vpn_notification_error)
        }
        mainHandler.post {
            synchronized(lifecycleLock) {
                if (currentSession == null && getLastError() == error.javaClass.simpleName) {
                    runCatching { startForegroundCompat(notificationText) }
                }
            }
        }
        if (shouldRetry) scheduleRetry(session, retryNumber + 1, retryDelayMs, error)
    }

    private fun scheduleRetry(
        failedSession: VpnSession,
        nextRetryNumber: Int,
        delayMs: Long,
        error: Exception,
    ) {
        val ticket = retrySequence.incrementAndGet()
        val retry = Runnable {
            val canRetry = synchronized(lifecycleLock) {
                if (ticket != retrySequence.get() || !desiredActive || currentSession != null) {
                    false
                } else {
                    pendingRetry = null
                    true
                }
            }
            if (canRetry) startProtectionAttempt(failedSession.startId, nextRetryNumber)
        }
        synchronized(lifecycleLock) {
            if (!desiredActive || currentSession != null) return
            pendingRetry = retry
        }
        diagnostics.record(
            failedSession.id,
            DiagnosticEvent.RETRY_SCHEDULED,
            firstValue = nextRetryNumber.toLong(),
            secondValue = delayMs,
            error = error,
        )
        mainHandler.postDelayed(retry, delayMs)
    }

    private fun stopProtection(startId: Int?, reason: DiagnosticLabel, clearError: Boolean = true) {
        val stopTicket = synchronized(lifecycleLock) {
            desiredActive = false
            retrySequence.incrementAndGet()
            pendingRetry?.let(mainHandler::removeCallbacks)
            pendingRetry = null
            val session = currentSession
            currentSession = null
            if (session != null) {
                diagnostics.record(session.id, DiagnosticEvent.TUNNEL_DOWN, label = reason)
                session.valid.set(false)
                disposeSessionLocked(session)
                sessionEpoch.retire(session.token)
            } else {
                sessionEpoch.invalidate()
            }
            startingServiceInstance.set(false)
            activeServiceInstance.set(false)
            setActive(false)
            setDegradedReason(null)
            if (clearError) setLastError(null)
            retrySequence.get()
        }
        mainHandler.post {
            val shouldFinalize = synchronized(lifecycleLock) {
                VpnStopPolicy.shouldFinalizeStop(
                    stopTicket = stopTicket,
                    currentTicket = retrySequence.get(),
                    protectionDesired = desiredActive,
                    hasCurrentSession = currentSession != null,
                )
            }
            if (shouldFinalize) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                if (startId == null) stopSelf() else stopSelfResult(startId)
            }
        }
    }

    private fun disposeSessionLocked(session: VpnSession) {
        session.valid.set(false)
        session.starting.set(false)
        session.running.set(false)
        session.dnsDispatcher.close()
        session.dnsSockets.forEach { socket -> runCatching { socket.close() } }
        session.dnsSockets.clear()
        val callback = session.networkCallback
        session.networkCallback = null
        if (callback != null) {
            runCatching { session.connectivityManager?.unregisterNetworkCallback(callback) }
        }
        session.connectivityManager = null
        session.networkCallbackThread?.quitSafely()
        session.networkCallbackThread = null
        session.setupThread?.takeIf { it !== Thread.currentThread() }?.interrupt()
        session.setupThread = null
        session.descriptor?.let { descriptor -> runCatching { descriptor.close() } }
        session.descriptor = null
        synchronized(session.upstreamLock) {
            session.availableUpstreams.clear()
            session.upstream.set(null)
        }
        session.metrics.flush(android.os.SystemClock.elapsedRealtime())?.let { recordAggregate(session, it) }
    }

    private fun isCurrent(session: VpnSession): Boolean =
        synchronized(lifecycleLock) {
            currentSession === session && session.valid.get() && sessionEpoch.owns(session.token)
        }

    private fun setActive(active: Boolean) {
        val editor = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVE, active)
        if (active) editor.remove(KEY_LAST_ERROR)
        editor.apply()
    }

    private fun setLastError(errorClass: String?) {
        getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_ERROR, errorClass)
            .apply()
    }

    private fun getLastError(): String? =
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).getString(KEY_LAST_ERROR, null)

    private fun setDegradedReason(reason: String?) {
        val editor = getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
        if (reason == null) editor.remove(KEY_DEGRADED_REASON) else editor.putString(KEY_DEGRADED_REASON, reason)
        editor.apply()
    }

    private fun startForegroundCompat(contentText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    NOTIFICATION_CHANNEL,
                    getString(R.string.vpn_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, NOTIFICATION_CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
            .setSmallIcon(R.drawable.ic_stat_liberta)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText(contentText)
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val ACTION_STOP = "br.com.gouveatech.liberta.STOP"
        const val PREFERENCES = "protection"
        const val KEY_ACTIVE = "active"
        const val KEY_LAST_ERROR = "last_error_class"
        const val KEY_DEGRADED_REASON = "degraded_reason"
        const val DEGRADED_PRIVATE_DNS = "PRIVATE_DNS"
        const val DEGRADED_NO_NETWORK = "NO_NETWORK"

        private val activeServiceInstance = AtomicBoolean(false)
        private val startingServiceInstance = AtomicBoolean(false)

        fun isRunningNow(): Boolean = activeServiceInstance.get()
        fun isStartingNow(): Boolean = startingServiceInstance.get()

        private const val TUN_ADDRESS = "10.111.0.2"
        private const val TUN_DNS = "10.111.0.1"
        private const val TUN_ADDRESS_IPV6 = "fd66:6d69:7373::2"
        private const val TUN_DNS_IPV6 = "fd66:6d69:7373::1"
        private const val DNS_TIMEOUT_MS = 2_000L
        private const val DNS_PORT = 53
        private const val DNS_RCODE_NAME_ERROR = 3
        private const val DNS_RCODE_SERVER_FAILURE = 2
        private const val MAX_TUN_PACKET_BYTES = 32_767
        private const val MAX_DNS_QUERY_BYTES = 4_096
        private const val NANOS_PER_MILLISECOND = 1_000_000L
        private const val NOTIFICATION_CHANNEL = "dns-protection"
        private const val NOTIFICATION_ID = 1001
    }
}
