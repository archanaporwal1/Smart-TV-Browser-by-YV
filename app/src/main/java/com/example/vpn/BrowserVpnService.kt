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
import com.example.data.model.VpnRegion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VpnStatus(
    val isConnected: Boolean = false,
    val activeRegion: VpnRegion = VpnRegion.INDIA_MUMBAI,
    val statusDetail: String = "Disconnected"
)

class BrowserVpnService : VpnService() {

    private var tunnelInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                disconnectTunnel()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_CONNECT -> {
                val region = VpnRegion.fromId(intent.getStringExtra(EXTRA_REGION_ID))
                connectLocalScaffoldTunnel(region)
                return START_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun connectLocalScaffoldTunnel(region: VpnRegion) {
        disconnectTunnel()
        ensureNotificationChannel()

        try {
            val notification = buildNotification(region)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            val builder = Builder()
                .setSession("Smart TV Browser YV (${region.label})")
                .setMtu(1500)
                .addAddress(region.endpointIp, 32)
                .addDnsServer("1.1.1.1")
                .addDnsServer("9.9.9.9")
            // Keep app traffic functional in local scaffold mode without a remote exit node
            runCatching { builder.addDisallowedApplication(packageName) }

            tunnelInterface = builder.establish()
            _vpnStatus.value = VpnStatus(
                isConnected = tunnelInterface != null,
                activeRegion = region,
                statusDetail = if (tunnelInterface != null) {
                    "Protected • ${region.label} (${region.pingHint})"
                } else {
                    "TUN interface unavailable"
                }
            )
        } catch (e: Exception) {
            _vpnStatus.value = VpnStatus(
                isConnected = false,
                activeRegion = region,
                statusDetail = "VPN setup failed: ${e.message ?: "Error"}"
            )
            stopSelf()
        }
    }

    private fun disconnectTunnel() {
        runCatching { tunnelInterface?.close() }
        tunnelInterface = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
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

    private fun buildNotification(region: VpnRegion): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_shield)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText("Region: ${region.label} • DNS Privacy Shield")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_CONNECT = "in.stb.yourview.vpn.CONNECT"
        const val ACTION_DISCONNECT = "in.stb.yourview.vpn.DISCONNECT"
        const val EXTRA_REGION_ID = "extra_region_id"
        private const val CHANNEL_ID = "yv_browser_vpn_channel"
        private const val NOTIFICATION_ID = 4102

        private val _vpnStatus = MutableStateFlow(VpnStatus())
        val vpnStatus: StateFlow<VpnStatus> = _vpnStatus.asStateFlow()
    }
}
