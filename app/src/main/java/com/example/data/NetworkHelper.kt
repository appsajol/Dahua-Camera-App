package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import javax.net.SocketFactory

object NetworkHelper {

    fun cleanHost(rawHost: String): String {
        return rawHost.trim()
            .removePrefix("rtsp://")
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .trim()
    }

    fun isPrivateLanHost(rawHost: String): Boolean {
        val host = cleanHost(rawHost).lowercase()
        if (host.endsWith(".local")) return true
        val parts = host.split(".")
        if (parts.size != 4) return false
        val first = parts[0].toIntOrNull() ?: return false
        val second = parts[1].toIntOrNull() ?: return false
        val third = parts[2].toIntOrNull() ?: return false
        val fourth = parts[3].toIntOrNull() ?: return false
        if (listOf(first, second, third, fourth).any { it !in 0..255 }) return false

        return when {
            first == 10 -> true
            first == 192 && second == 168 -> true
            first == 172 && second in 16..31 -> true
            first == 169 && second == 254 -> true
            first == 127 -> true
            else -> false
        }
    }

    /**
     * On Android devices with both Mobile Data and a local/camera Wi-Fi network (often without internet),
     * default sockets route over Cellular and time out on 192.168.x.x.
     * When targeting a private LAN IP, prefer an active Wi-Fi, Ethernet, or VPN network's SocketFactory.
     */
    fun findPreferredSocketFactory(context: Context, host: String): SocketFactory? {
        if (!isPrivateLanHost(host)) return null
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        return runCatching {
            val networks = cm.allNetworks
            val preferred = networks.firstOrNull { net ->
                val caps = cm.getNetworkCapabilities(net) ?: return@firstOrNull false
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            } ?: networks.firstOrNull { net ->
                val caps = cm.getNetworkCapabilities(net) ?: return@firstOrNull false
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            }
            preferred?.socketFactory
        }.getOrNull()
    }

    fun hasLocalOrVpnTransport(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        return runCatching {
            cm.allNetworks.any { net ->
                val caps = cm.getNetworkCapabilities(net) ?: return@any false
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            }
        }.getOrDefault(true)
    }

    fun buildUnreachableDiagnostic(
        context: Context?,
        host: String,
        devicePort: Int,
        rtspPort: Int,
        dvrTcpPortOpen: Boolean,
        rawReason: String
    ): String {
        val clean = cleanHost(host)
        if (dvrTcpPortOpen) {
            return "Dahua port $devicePort is open on $clean, but RTSP port $rtspPort is closed. Forward RTSP $rtspPort or adjust it in Stream & Network Options."
        }
        if (context != null && isPrivateLanHost(clean) && !hasLocalOrVpnTransport(context)) {
            return "$rawReason. \"$clean\" is a private LAN IP, and no local Wi-Fi or VPN network is active on this device. Connect to your DVR's Wi-Fi/VPN, use a public DDNS host, or tap Save Offline to add it to My Device."
        }
        return "$rawReason. Verify IP/domain, port forwarding (Port $devicePort / RTSP $rtspPort), or tap Save Offline to add it to My Device."
    }
}
