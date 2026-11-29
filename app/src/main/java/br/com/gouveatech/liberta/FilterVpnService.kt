package br.com.gouveatech.liberta

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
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
import android.content.pm.ServiceInfo
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.LinkedHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private data class UpstreamNetwork(
    val network: Network,
    val dnsServers: List<InetAddress>,
)

private data class PreparedTunnel(
    val descriptor: android.os.ParcelFileDescriptor,
    val socket: DatagramSocket?,
    val network: Network?,
)

class FilterVpnService : VpnService() {
    private val running = AtomicBoolean(false)
    private val starting = AtomicBoolean(false)
    private val lifecycleLock = Any()
    private val upstreamLock = Any()
    private val availableUpstreams = LinkedHashMap<Network, UpstreamNetwork>()
    private val upstream = AtomicReference<UpstreamNetwork?>(null)
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var connectivityManager: ConnectivityManager? = null
    @Volatile private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile private var networkCallbackThread: HandlerThread? = null
    @Volatile private var tunDescriptor: android.os.ParcelFileDescriptor? = null
    @Volatile private var dnsSocket: DatagramSocket? = null
    @Volatile private var worker: Thread? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            closeResources()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (running.get() || !starting.compareAndSet(false, true)) return START_STICKY

        startingServiceInstance.set(true)
        setLastError(null)
        try {
            startForegroundCompat()
            beginDnsOnlyVpnSetup(startId)
        } catch (error: Exception) {
            handleStartFailure(error, startId)
        }
        return START_STICKY
    }

    override fun onRevoke() {
        closeResources()
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        closeResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun beginDnsOnlyVpnSetup(startId: Int) {
        val setupWorker = Thread(
            {
                try {
                    val snapshot = DomainBlocklist.load(
                        assets.open("blocklists/gambling-shadowwhisperer.txt"),
                    )
                    if (starting.get()) {
                        establishDnsOnlyVpn(
                            startId = startId,
                            domainFilter = DomainFilter(snapshot.domains, snapshot.exceptions),
                        )
                    }
                } catch (error: Exception) {
                    handleStartFailure(error, startId)
                }
            },
            "liberta-vpn-dns",
        ).apply { isDaemon = true }

        val shouldStart = synchronized(lifecycleLock) {
            if (starting.get()) {
                worker = setupWorker
                true
            } else {
                false
            }
        }
        if (shouldStart) setupWorker.start()
    }

    private fun establishDnsOnlyVpn(startId: Int, domainFilter: DomainFilter) {
        if (!starting.get()) return

        val manager = getSystemService(ConnectivityManager::class.java)
        val initialUpstream = manager.activeNetwork
            ?.let { network -> readUpstream(manager, network) }
            ?: findAvailableUpstream(manager)
        if (initialUpstream != null) {
            synchronized(upstreamLock) {
                if (starting.get()) {
                    availableUpstreams[initialUpstream.network] = initialUpstream
                    upstream.set(initialUpstream)
                }
            }
        }
        registerNetworkCallback(manager)
        if (!starting.get()) return

        val preparedTunnel = synchronized(lifecycleLock) {
            if (!starting.get()) {
                null
            } else {
                var socket: DatagramSocket? = null
                try {
                    val selectedUpstream = upstream.get()
                    socket = selectedUpstream?.let { createDnsSocket(it.network) }
                    val initialNetworks: Array<Network> = if (selectedUpstream == null) {
                        emptyArray()
                    } else {
                        arrayOf(selectedUpstream.network)
                    }
                    val descriptor = Builder()
                        .setSession(getString(R.string.app_name))
                        .setMtu(1500)
                        .setBlocking(true)
                        .addAddress(TUN_ADDRESS, 32)
                        .addAddress(TUN_ADDRESS_IPV6, 128)
                        .addDnsServer(TUN_DNS)
                        .addDnsServer(TUN_DNS_IPV6)
                        .addRoute(TUN_DNS, 32)
                        .addRoute(TUN_DNS_IPV6, 128)
                        .setUnderlyingNetworks(initialNetworks)
                        .establish() ?: error("Android não criou a interface VPN.")

                    dnsSocket = socket
                    tunDescriptor = descriptor
                    PreparedTunnel(descriptor, socket, selectedUpstream?.network)
                } catch (error: Exception) {
                    socket?.close()
                    throw error
                }
            }
        }
        if (preparedTunnel == null) return

        applyUnderlyingNetwork(upstream.get())
        setupDnsSocketAndRun(
            descriptor = preparedTunnel.descriptor,
            initialSocket = preparedTunnel.socket,
            initialNetwork = preparedTunnel.network,
            startId = startId,
            domainFilter = domainFilter,
        )
    }

    @Suppress("DEPRECATION")
    private fun findAvailableUpstream(manager: ConnectivityManager): UpstreamNetwork? {
        return manager.allNetworks.asSequence()
            .mapNotNull { network -> readUpstream(manager, network) }
            .firstOrNull()
    }

    private fun setupDnsSocketAndRun(
        descriptor: android.os.ParcelFileDescriptor,
        initialSocket: DatagramSocket?,
        initialNetwork: Network?,
        startId: Int,
        domainFilter: DomainFilter,
    ) {
        try {
            val activated = synchronized(lifecycleLock) {
                if (!starting.get()) {
                    false
                } else {
                    running.set(true)
                    starting.set(false)
                    activeServiceInstance.set(true)
                    startingServiceInstance.set(false)
                    setActive(true)
                    true
                }
            }
            if (!activated) return

            packetLoop(descriptor, initialSocket, initialNetwork, startId, domainFilter)
        } catch (error: Exception) {
            handleStartFailure(error, startId)
        }
    }

    private fun packetLoop(
        descriptor: android.os.ParcelFileDescriptor,
        initialSocket: DatagramSocket?,
        initialNetwork: Network?,
        startId: Int,
        domainFilter: DomainFilter,
    ) {
        var socket = initialSocket
        var boundNetwork = initialNetwork
        try {
            val input = FileInputStream(descriptor.fileDescriptor)
            val output = FileOutputStream(descriptor.fileDescriptor)
            val packetBuffer = ByteArray(32767)

            while (running.get()) {
                val packetLength = input.read(packetBuffer)
                if (packetLength <= 0) continue

                val request = when ((packetBuffer[0].toInt() ushr 4) and 0x0f) {
                    4 -> DnsIpv4Packet.parseDnsQuery(packetBuffer, packetLength)
                    6 -> DnsIpv6Packet.parseDnsQuery(packetBuffer, packetLength)
                    else -> null
                } ?: continue
                if (!DnsMessage.isQuery(request.payload)) continue
                val question = DnsMessage.readQuestion(request.payload) ?: continue
                val response = when {
                    domainFilter.isBlocked(question.name) ->
                        DnsMessage.errorResponse(request.payload, question, DNS_RCODE_NAME_ERROR)
                    else -> {
                        val currentUpstream = upstream.get()
                        if (currentUpstream == null) {
                            DnsMessage.errorResponse(
                                request.payload,
                                question,
                                DNS_RCODE_SERVER_FAILURE,
                            )
                        } else {
                            if (socket == null || currentUpstream.network != boundNetwork) {
                                val replacement = try {
                                    createDnsSocket(currentUpstream.network)
                                } catch (_: Exception) {
                                    null
                                }
                                if (replacement == null) {
                                    DnsMessage.errorResponse(
                                        request.payload,
                                        question,
                                        DNS_RCODE_SERVER_FAILURE,
                                    )
                                } else {
                                    val previous = socket
                                    socket = replacement
                                    boundNetwork = currentUpstream.network
                                    dnsSocket = replacement
                                    previous?.close()
                                    forwardQuery(
                                        socket,
                                        request.payload,
                                        question,
                                        currentUpstream.dnsServers,
                                    )
                                }
                            } else {
                                forwardQuery(
                                    requireNotNull(socket),
                                    request.payload,
                                    question,
                                    currentUpstream.dnsServers,
                                )
                            }
                        }
                    }
                } ?: continue

                val responsePacket = when (request.sourceAddress.size) {
                    4 -> DnsIpv4Packet.buildResponse(
                        sourceAddress = request.destinationAddress,
                        destinationAddress = request.sourceAddress,
                        sourcePort = 53,
                        destinationPort = request.sourcePort,
                        dnsPayload = response,
                    )
                    16 -> DnsIpv6Packet.buildResponse(
                        sourceAddress = request.destinationAddress,
                        destinationAddress = request.sourceAddress,
                        sourcePort = 53,
                        destinationPort = request.sourcePort,
                        dnsPayload = response,
                    )
                    else -> continue
                }
                output.write(responsePacket)
            }
        } catch (error: Exception) {
            handleStartFailure(error, startId)
        } finally {
            socket?.close()
        }
    }

    private fun createDnsSocket(network: Network): DatagramSocket {
        val socket = DatagramSocket()
        try {
            if (!protect(socket)) {
                error("Não foi possível proteger o socket DNS contra loops.")
            }
            network.bindSocket(socket)
            socket.soTimeout = DNS_TIMEOUT_MS
            return socket
        } catch (error: Exception) {
            socket.close()
            throw error
        }
    }

    private fun registerNetworkCallback(manager: ConnectivityManager) {
        val callbackThread = HandlerThread("liberta-network-state").apply { start() }
        val callbackHandler = Handler(callbackThread.looper)

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                callbackHandler.post {
                    if (starting.get() || running.get()) refreshUpstream(manager, network)
                }
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                callbackHandler.post {
                    if (starting.get() || running.get()) refreshUpstream(manager, network)
                }
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                callbackHandler.post {
                    if (starting.get() || running.get()) {
                        refreshUpstream(manager, network, linkProperties)
                    }
                }
            }

            override fun onLost(network: Network) {
                callbackHandler.post {
                    if (starting.get() || running.get()) {
                        val next = synchronized(upstreamLock) {
                            availableUpstreams.remove(network)
                            val current = upstream.get()
                            if (current == null || current.network == network) {
                                selectAvailableUpstream(manager).also(upstream::set)
                            } else {
                                current
                            }
                        }
                        applyUnderlyingNetwork(next)
                    }
                }
            }
        }
        try {
            val registered = synchronized(lifecycleLock) {
                if (!starting.get()) {
                    false
                } else {
                    connectivityManager = manager
                    networkCallbackThread = callbackThread
                    manager.registerNetworkCallback(request, callback)
                    networkCallback = callback
                    true
                }
            }
            if (!registered) callbackThread.quitSafely()
        } catch (error: Exception) {
            synchronized(lifecycleLock) {
                if (networkCallback === callback) networkCallback = null
                if (networkCallbackThread === callbackThread) networkCallbackThread = null
            }
            callbackThread.quitSafely()
            throw error
        }
    }

    private fun refreshUpstream(
        manager: ConnectivityManager,
        network: Network,
        linkProperties: LinkProperties? = null,
    ) {
        val candidate = readUpstream(manager, network, linkProperties)
        val next = synchronized(upstreamLock) {
            if (candidate == null) {
                availableUpstreams.remove(network)
            } else {
                availableUpstreams[network] = candidate
            }
            val current = upstream.get()
            val selected = when {
                candidate != null && manager.activeNetwork == network -> candidate
                current?.network == network -> candidate ?: selectAvailableUpstream(manager)
                current != null -> current
                else -> selectAvailableUpstream(manager)
            }
            upstream.set(selected)
            selected
        }
        applyUnderlyingNetwork(next)
    }

    private fun selectAvailableUpstream(manager: ConnectivityManager): UpstreamNetwork? {
        val activeNetwork = manager.activeNetwork
        return availableUpstreams[activeNetwork] ?: availableUpstreams.values.firstOrNull()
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
        val dnsServers = (linkProperties ?: manager.getLinkProperties(network))
            ?.dnsServers
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        return UpstreamNetwork(network, dnsServers.toList())
    }

    private fun applyUnderlyingNetwork(selected: UpstreamNetwork?) {
        synchronized(lifecycleLock) {
            if ((!starting.get() && !running.get()) || tunDescriptor == null) return
            val networks: Array<Network> = if (selected == null) {
                emptyArray()
            } else {
                arrayOf(selected.network)
            }
            setUnderlyingNetworks(networks)
        }
    }

    private fun forwardQuery(
        socket: DatagramSocket,
        query: ByteArray,
        question: DnsQuestion,
        upstreamDnsServers: List<InetAddress>,
    ): ByteArray? {
        return DnsUpstreamForwarder.forward(
            socket = socket,
            query = query,
            upstreamDnsServers = upstreamDnsServers.map { InetSocketAddress(it, DNS_PORT) },
            timeoutMillis = DNS_TIMEOUT_MS.toLong(),
        ) ?: DnsMessage.errorResponse(query, question, DNS_RCODE_SERVER_FAILURE)
    }

    private fun startForegroundCompat() {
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
            .setContentText(getString(R.string.vpn_notification_text))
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

    private fun handleStartFailure(error: Exception, startId: Int) {
        val shouldStop = synchronized(lifecycleLock) {
            if (!starting.get() && !running.get()) {
                false
            } else {
                setLastError(error.javaClass.simpleName)
                closeResourcesLocked()
                true
            }
        }
        if (shouldStop) {
            mainHandler.post {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
    }

    private fun closeResources() {
        synchronized(lifecycleLock) {
            closeResourcesLocked()
        }
    }

    private fun closeResourcesLocked() {
        starting.set(false)
        running.set(false)
        startingServiceInstance.set(false)
        activeServiceInstance.set(false)
        setActive(false)

        val callback = networkCallback
        networkCallback = null
        if (callback != null) {
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
                // O callback pode já ter sido removido pelo sistema.
            }
        }
        connectivityManager = null
        networkCallbackThread?.quitSafely()
        networkCallbackThread = null
        synchronized(upstreamLock) {
            availableUpstreams.clear()
            upstream.set(null)
        }

        try {
            dnsSocket?.close()
        } catch (_: Exception) {
            // Encerramento best-effort do socket.
        }
        dnsSocket = null

        try {
            tunDescriptor?.close()
        } catch (_: Exception) {
            // Encerramento best-effort da interface TUN.
        }
        tunDescriptor = null
        worker = null
    }

    companion object {
        const val ACTION_STOP = "br.com.gouveatech.liberta.STOP"
        const val PREFERENCES = "protection"
        const val KEY_ACTIVE = "active"
        const val KEY_LAST_ERROR = "last_error_class"

        private val activeServiceInstance = AtomicBoolean(false)
        private val startingServiceInstance = AtomicBoolean(false)

        fun isRunningNow(): Boolean = activeServiceInstance.get()

        fun isStartingNow(): Boolean = startingServiceInstance.get()

        private const val TUN_ADDRESS = "10.111.0.2"
        private const val TUN_DNS = "10.111.0.1"
        private const val TUN_ADDRESS_IPV6 = "fd66:6d69:7373::2"
        private const val TUN_DNS_IPV6 = "fd66:6d69:7373::1"
        private const val DNS_TIMEOUT_MS = 2000
        private const val DNS_PORT = 53
        private const val NOTIFICATION_CHANNEL = "dns-protection"
        private const val NOTIFICATION_ID = 1001
        private const val DNS_RCODE_NAME_ERROR = 3
        private const val DNS_RCODE_SERVER_FAILURE = 2

    }
}
