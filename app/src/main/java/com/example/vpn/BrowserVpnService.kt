package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.MainActivity
import com.example.R
import com.example.adblock.AdBlockerEngine
import com.example.data.local.BrowserPreferences
import com.example.data.model.VpnRegion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.UnknownHostException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.net.SocketFactory

data class VpnStatus(
    val isConnected: Boolean = false,
    val activeRegion: VpnRegion = VpnRegion.ADGUARD_DOH,
    val dnsAdFilterEnabled: Boolean = true,
    val queriesSecured: Long = 0L,
    val domainsBlocked: Long = 0L,
    val lastLatencyMs: Int = 0,
    val lastBlockedDomain: String = "",
    val statusDetail: String = "Disconnected"
)

class BrowserVpnService : VpnService() {

    private var tunnelInterface: ParcelFileDescriptor? = null
    private var readerThread: Thread? = null
    private var workerPool: ExecutorService? = null
    private val isRunning = AtomicBoolean(false)
    private val activeProviderRef = AtomicReference(VpnRegion.ADGUARD_DOH)
    private val dnsFilterRef = AtomicBoolean(true)

    private val queriesSecuredCount = AtomicLong(0L)
    private val domainsBlockedCount = AtomicLong(0L)
    private val lastLatencyRef = AtomicInteger(0)
    private val lastBlockedRef = AtomicReference("")
    private val writeLock = Any()

    private lateinit var adBlockerEngine: AdBlockerEngine
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val dohHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(2500, TimeUnit.MILLISECONDS)
            .writeTimeout(2500, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .dns(ProtectedBootstrapDns())
            .socketFactory(ProtectedSocketFactory(this))
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        adBlockerEngine = AdBlockerEngine(applicationContext)
        serviceScope.launch {
            adBlockerEngine.preload()
            BrowserPreferences(applicationContext).preferencesFlow.collect { prefs ->
                adBlockerEngine.updateConfig(
                    level = prefs.adBlockLevel,
                    cookieBannerBlockEnabled = prefs.cookieBannerBlockEnabled,
                    allowlistedHosts = prefs.allowlistedAdHosts
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                disconnectTunnel()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_FILTER -> {
                val filterEnabled = intent.getBooleanExtra(EXTRA_DNS_FILTER_ENABLED, dnsFilterRef.get())
                dnsFilterRef.set(filterEnabled)
                publishStats(activeProviderRef.get())
                return START_NOT_STICKY
            }
            ACTION_CONNECT -> {
                val provider = VpnRegion.fromId(intent.getStringExtra(EXTRA_REGION_ID))
                val filterEnabled = intent.getBooleanExtra(EXTRA_DNS_FILTER_ENABLED, true)
                dnsFilterRef.set(filterEnabled)
                connectEncryptedDnsTunnel(provider, filterEnabled)
                return START_NOT_STICKY
            }
            else -> {
                disconnectTunnel()
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun connectEncryptedDnsTunnel(provider: VpnRegion, filterEnabled: Boolean) {
        disconnectTunnel()
        ensureNotificationChannel()
        activeProviderRef.set(provider)
        dnsFilterRef.set(filterEnabled)
        queriesSecuredCount.set(0L)
        domainsBlockedCount.set(0L)
        lastLatencyRef.set(0)
        lastBlockedRef.set("")

        try {
            val notification = buildNotification(provider, filterEnabled)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            // Route ONLY our virtual local DNS resolver IP (10.88.0.1/32) through TUN.
            // Normal HTTPS/video traffic flows directly via OS sockets while every DNS query
            // enters TUN -> AdBlock DNS Sinkhole -> Encrypted DoH (RFC 8484).
            val builder = Builder()
                .setSession("Smart TV Browser YV (${provider.label})")
                .setMtu(1500)
                .addAddress(VIRTUAL_CLIENT_IP, 32)
                .addDnsServer(VIRTUAL_DNS_IP)
                .addRoute(VIRTUAL_DNS_IP, 32)

            val established = builder.establish()
            tunnelInterface = established
            if (established != null) {
                isRunning.set(true)
                adBlockerEngine.ensureLoaded()
                startPacketForwarderLoop(established)
                _vpnStatus.value = VpnStatus(
                    isConnected = true,
                    activeRegion = provider,
                    dnsAdFilterEnabled = filterEnabled,
                    statusDetail = "Encrypted DoH Active • ${provider.label}"
                )
            } else {
                disconnectTunnel()
                _vpnStatus.value = VpnStatus(
                    isConnected = false,
                    activeRegion = provider,
                    dnsAdFilterEnabled = filterEnabled,
                    statusDetail = "TUN interface unavailable"
                )
                stopSelf()
            }
        } catch (e: Exception) {
            disconnectTunnel()
            _vpnStatus.value = VpnStatus(
                isConnected = false,
                activeRegion = provider,
                dnsAdFilterEnabled = filterEnabled,
                statusDetail = "VPN setup failed: ${e.message ?: "Error"}"
            )
            stopSelf()
        }
    }

    private fun startPacketForwarderLoop(tunFd: ParcelFileDescriptor) {
        val pool = Executors.newFixedThreadPool(8)
        workerPool = pool

        val thread = Thread({
            val input = FileInputStream(tunFd.fileDescriptor)
            val output = FileOutputStream(tunFd.fileDescriptor)
            val buffer = ByteArray(32767)

            while (isRunning.get() && !Thread.currentThread().isInterrupted) {
                val readBytes = try {
                    input.read(buffer)
                } catch (_: Exception) {
                    break
                }
                if (readBytes <= 0) {
                    if (readBytes < 0) break
                    continue
                }
                val packetCopy = buffer.copyOf(readBytes)
                val parsed = DnsPacketCodec.parseIpv4UdpDns(packetCopy, readBytes) ?: continue
                if (!pool.isShutdown) {
                    runCatching {
                        pool.execute {
                            handleDnsPacket(parsed, output)
                        }
                    }
                }
            }
        }, "yv-doh-tun-reader").apply {
            isDaemon = true
            start()
        }
        readerThread = thread
    }

    private fun handleDnsPacket(parsed: ParsedUdpDnsPacket, output: FileOutputStream) {
        if (!isRunning.get()) return
        val provider = activeProviderRef.get()
        val filterEnabled = dnsFilterRef.get()
        val isBootstrapHost = VpnDohBootstrap.isDohBootstrapHost(parsed.queryDomain)

        val dnsReplyPayload: ByteArray = if (!isBootstrapHost && filterEnabled && adBlockerEngine.shouldBlockDnsDomain(parsed.queryDomain)) {
            domainsBlockedCount.incrementAndGet()
            queriesSecuredCount.incrementAndGet()
            lastBlockedRef.set(parsed.queryDomain)
            DnsPacketCodec.buildSinkholeDnsResponse(parsed.dnsPayload, parsed.qType)
        } else {
            val startNs = System.nanoTime()
            val upstream = if (isBootstrapHost) {
                resolveViaProtectedUdp(parsed.dnsPayload, provider)
            } else {
                resolveViaDohOrProtectedUdp(parsed.dnsPayload, provider)
            }
            if (upstream != null) {
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                lastLatencyRef.set(elapsedMs)
                queriesSecuredCount.incrementAndGet()
                upstream
            } else {
                DnsPacketCodec.buildServfailDnsResponse(parsed.dnsPayload)
            }
        }

        if (dnsReplyPayload.isEmpty() || !isRunning.get()) return
        val ipv4Response = DnsPacketCodec.buildIpv4UdpResponse(
            srcIp = parsed.dstIp,
            dstIp = parsed.srcIp,
            srcPort = parsed.dstPort,
            dstPort = parsed.srcPort,
            dnsResponse = dnsReplyPayload
        )
        synchronized(writeLock) {
            if (isRunning.get()) {
                runCatching { output.write(ipv4Response) }
            }
        }
        publishStats(provider)
    }

    private fun resolveViaDohOrProtectedUdp(dnsQuery: ByteArray, provider: VpnRegion): ByteArray? {
        // 1. Primary: Encrypted DNS-over-HTTPS (RFC 8484) via protect()ed OkHttp sockets
        val dohBytes = runCatching {
            val req = Request.Builder()
                .url(provider.dohUrl)
                .header("Accept", DOH_MIME)
                .header("Cache-Control", "no-store")
                .post(dnsQuery.toRequestBody(DOH_MEDIA_TYPE))
                .build()
            dohHttpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.bytes()?.takeIf { it.size >= 12 }
                } else {
                    null
                }
            }
        }.getOrNull()
        if (dohBytes != null) return dohBytes

        // 2. Fallback: Protected UDP DNS to provider IP if DoH is unreachable (e.g., captive portal)
        return resolveViaProtectedUdp(dnsQuery, provider)
    }

    private fun resolveViaProtectedUdp(dnsQuery: ByteArray, provider: VpnRegion): ByteArray? {
        return runCatching {
            DatagramSocket().use { socket ->
                protect(socket)
                socket.soTimeout = 1800
                val dest = InetAddress.getByName(provider.fallbackDnsIp)
                socket.send(DatagramPacket(dnsQuery, dnsQuery.size, dest, 53))
                val recvBuf = ByteArray(2048)
                val reply = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(reply)
                recvBuf.copyOf(reply.length).takeIf { it.size >= 12 }
            }
        }.getOrNull()
    }

    private fun publishStats(provider: VpnRegion) {
        val secured = queriesSecuredCount.get()
        val blocked = domainsBlockedCount.get()
        val latency = lastLatencyRef.get()
        val detail = buildString {
            append("Encrypted DoH • ${provider.label}")
            if (latency > 0) append(" • ${latency} ms")
        }
        _vpnStatus.value = VpnStatus(
            isConnected = isRunning.get(),
            activeRegion = provider,
            dnsAdFilterEnabled = dnsFilterRef.get(),
            queriesSecured = secured,
            domainsBlocked = blocked,
            lastLatencyMs = latency,
            lastBlockedDomain = lastBlockedRef.get(),
            statusDetail = detail
        )
    }

    private fun disconnectTunnel() {
        isRunning.set(false)
        runCatching { readerThread?.interrupt() }
        readerThread = null
        runCatching { workerPool?.shutdownNow() }
        workerPool = null
        runCatching { tunnelInterface?.close() }
        tunnelInterface = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        _vpnStatus.value = _vpnStatus.value.copy(
            isConnected = false,
            statusDetail = "Disconnected"
        )
    }

    override fun onRevoke() {
        disconnectTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        disconnectTunnel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_service_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(provider: VpnRegion, filterEnabled: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val filterLabel = if (filterEnabled) "Ad-Sinkhole ON" else "DoH Only"
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_shield)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText("${provider.label} • $filterLabel")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    private inner class ProtectedBootstrapDns : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val bootstrapIps = VpnDohBootstrap.lookupBootstrapIps(hostname)
            if (bootstrapIps.isNotEmpty()) {
                return bootstrapIps.mapNotNull { ip -> runCatching { InetAddress.getByName(ip) }.getOrNull() }
                    .ifEmpty { throw UnknownHostException("Unable to parse bootstrap IP for $hostname") }
            }

            val queryPayload = DnsPacketCodec.buildDnsQueryPayload(
                txId = (System.nanoTime() and 0xFFFFL).toInt(),
                domain = hostname,
                qType = 1
            )
            val reply = resolveViaProtectedUdp(queryPayload, activeProviderRef.get())
            val resolved = reply?.let { DnsPacketCodec.extractARecordBytes(it) }
                ?.mapNotNull { rawIp -> runCatching { InetAddress.getByAddress(hostname, rawIp) }.getOrNull() }
                .orEmpty()
            if (resolved.isNotEmpty()) {
                return resolved
            }

            return Dns.SYSTEM.lookup(hostname)
        }
    }

    private class ProtectedSocketFactory(
        private val vpnService: VpnService
    ) : SocketFactory() {

        private fun resolveHostAddress(host: String?, port: Int): InetSocketAddress {
            val bootstrapIp = VpnDohBootstrap.lookupBootstrapIps(host).firstOrNull()
            return if (bootstrapIp != null) {
                InetSocketAddress(InetAddress.getByName(bootstrapIp), port)
            } else {
                InetSocketAddress(host, port)
            }
        }

        override fun createSocket(): Socket {
            return Socket().also { vpnService.protect(it) }
        }

        override fun createSocket(host: String?, port: Int): Socket {
            val socket = createSocket()
            socket.connect(resolveHostAddress(host, port), 2500)
            return socket
        }

        override fun createSocket(
            host: String?,
            port: Int,
            localHost: InetAddress?,
            localPort: Int
        ): Socket {
            val socket = createSocket()
            if (localHost != null) {
                socket.bind(InetSocketAddress(localHost, localPort))
            }
            socket.connect(resolveHostAddress(host, port), 2500)
            return socket
        }

        override fun createSocket(host: InetAddress?, port: Int): Socket {
            val socket = createSocket()
            socket.connect(InetSocketAddress(host, port), 2500)
            return socket
        }

        override fun createSocket(
            address: InetAddress?,
            port: Int,
            localAddress: InetAddress?,
            localPort: Int
        ): Socket {
            val socket = createSocket()
            if (localAddress != null) {
                socket.bind(InetSocketAddress(localAddress, localPort))
            }
            socket.connect(InetSocketAddress(address, port), 2500)
            return socket
        }
    }

    companion object {
        const val ACTION_CONNECT = "in.stb.yourview.vpn.CONNECT"
        const val ACTION_DISCONNECT = "in.stb.yourview.vpn.DISCONNECT"
        const val ACTION_UPDATE_FILTER = "in.stb.yourview.vpn.UPDATE_FILTER"
        const val EXTRA_REGION_ID = "extra_region_id"
        const val EXTRA_DNS_FILTER_ENABLED = "extra_dns_filter_enabled"

        const val VIRTUAL_DNS_IP = "10.88.0.1"
        const val VIRTUAL_CLIENT_IP = "10.88.0.2"
        private const val DOH_MIME = "application/dns-message"
        private val DOH_MEDIA_TYPE = DOH_MIME.toMediaType()
        private const val CHANNEL_ID = "yv_browser_vpn_channel"
        private const val NOTIFICATION_ID = 4102

        private val _vpnStatus = MutableStateFlow(VpnStatus())
        val vpnStatus: StateFlow<VpnStatus> = _vpnStatus.asStateFlow()
    }
}
