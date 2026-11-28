package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.net.SocketFactory

data class DiscoveredLanDevice(
    val ip: String,
    val devicePort: Int = 37777,
    val rtspPort: Int = 554,
    val httpPort: Int = 80,
    val label: String,
    val discoveryMethod: String,
    val supportsDahuaTcp: Boolean = false,
    val supportsRtsp: Boolean = false,
    val supportsHttp: Boolean = false
)

data class LanScanState(
    val isScanning: Boolean = false,
    val progressFraction: Float = 0f,
    val scannedSubnet: String? = null,
    val devices: List<DiscoveredLanDevice> = emptyList(),
    val statusMessage: String? = null
)

/**
 * Discovers Dahua DVRs, NVRs, and RTSP cameras on the active local Wi-Fi/Ethernet network
 * using Dahua DHDiscover UDP broadcast (37810), ONVIF WS-Discovery (3702), and fast
 * bounded TCP probing on ports 37777, 554, and 80.
 */
object LocalNetworkScanner {

    private const val DAHUA_DISCOVERY_PORT = 37810
    private const val ONVIF_DISCOVERY_PORT = 3702
    private const val TCP_TIMEOUT_MS = 320

    internal data class LocalLanTarget(
        val localIp: String,
        val subnetPrefix: String,
        val broadcastIp: String,
        val socketFactory: SocketFactory?
    )

    fun scanLocalNetwork(context: Context): Flow<LanScanState> = channelFlow {
        val target = resolveLocalLanTarget(context)
        if (target == null) {
            send(
                LanScanState(
                    isScanning = false,
                    progressFraction = 0f,
                    scannedSubnet = null,
                    devices = emptyList(),
                    statusMessage = "No local Wi-Fi or Ethernet network detected. Connect to your DVR/NVR's Wi-Fi network to scan, or enter an IP/DDNS manually."
                )
            )
            awaitClose { }
            return@channelFlow
        }

        val subnetDisplay = "${target.subnetPrefix}.0/24"
        val foundMap = ConcurrentHashMap<String, DiscoveredLanDevice>()
        val scannedCount = AtomicInteger(0)
        val totalHosts = 253

        suspend fun emitCurrent(scanning: Boolean, status: String? = null) {
            val sorted = foundMap.values.sortedWith(
                compareByDescending<DiscoveredLanDevice> { it.supportsDahuaTcp }
                    .thenByDescending { it.supportsRtsp }
                    .thenBy { ipLastOctet(it.ip) }
            )
            send(
                LanScanState(
                    isScanning = scanning,
                    progressFraction = if (scanning) (scannedCount.get().toFloat() / totalHosts).coerceIn(0.05f, 0.99f) else 1f,
                    scannedSubnet = subnetDisplay,
                    devices = sorted,
                    statusMessage = status
                )
            )
        }

        emitCurrent(scanning = true, status = "Scanning $subnetDisplay for Dahua NVR/DVR & RTSP devices...")

        // 1. Run Dahua UDP 37810 + ONVIF WS-Discovery 3702 concurrently with subnet TCP scan
        val udpJob = launch(Dispatchers.IO) {
            probeDahuaUdpDiscovery(target.broadcastIp) { discovered ->
                mergeDevice(foundMap, discovered)
            }
        }
        val onvifJob = launch(Dispatchers.IO) {
            probeOnvifDiscovery { discovered ->
                mergeDevice(foundMap, discovered)
            }
        }

        // 2. Bounded parallel /24 subnet TCP scan on Dahua (37777) & RTSP (554)
        val semaphore = Semaphore(32)
        val hostJobs = (1..254).mapNotNull { octet ->
            val candidateIp = "${target.subnetPrefix}.$octet"
            if (candidateIp == target.localIp) return@mapNotNull null
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val dahuaOpen = isPortOpen(candidateIp, 37777, TCP_TIMEOUT_MS, target.socketFactory)
                    val rtspOpen = isPortOpen(candidateIp, 554, TCP_TIMEOUT_MS, target.socketFactory)

                    if (dahuaOpen || rtspOpen) {
                        val httpOpen = isPortOpen(candidateIp, 80, TCP_TIMEOUT_MS, target.socketFactory)
                        val methodParts = buildList {
                            if (dahuaOpen) add("37777")
                            if (rtspOpen) add("RTSP 554")
                            if (httpOpen) add("HTTP 80")
                        }
                        val label = when {
                            dahuaOpen -> "Dahua NVR / DVR ($candidateIp)"
                            else -> "RTSP Camera / NVR ($candidateIp)"
                        }
                        val discovered = DiscoveredLanDevice(
                            ip = candidateIp,
                            devicePort = if (dahuaOpen) 37777 else 554,
                            rtspPort = 554,
                            httpPort = 80,
                            label = label,
                            discoveryMethod = "LAN Ports: ${methodParts.joinToString(", ")}",
                            supportsDahuaTcp = dahuaOpen,
                            supportsRtsp = rtspOpen,
                            supportsHttp = httpOpen
                        )
                        mergeDevice(foundMap, discovered)
                        emitCurrent(
                            scanning = true,
                            status = "Scanning $subnetDisplay • Found ${foundMap.size} device(s)..."
                        )
                    }

                    val done = scannedCount.incrementAndGet()
                    if (done % 32 == 0) {
                        emitCurrent(
                            scanning = true,
                            status = "Scanning $subnetDisplay ($done/$totalHosts)..."
                        )
                    }
                }
            }
        }

        hostJobs.awaitAll()
        udpJob.join()
        onvifJob.join()

        val finalStatus = if (foundMap.isEmpty()) {
            "No NVR/DVR found on $subnetDisplay (ports 37777/554). Verify DVR is powered on or enter its IP manually."
        } else {
            "Found ${foundMap.size} device(s) on $subnetDisplay. Tap a device below to fill and save."
        }
        emitCurrent(scanning = false, status = finalStatus)
        awaitClose { }
    }.flowOn(Dispatchers.IO)

    private fun mergeDevice(
        map: ConcurrentHashMap<String, DiscoveredLanDevice>,
        incoming: DiscoveredLanDevice
    ) {
        map.compute(incoming.ip) { _, existing ->
            if (existing == null) {
                incoming
            } else {
                existing.copy(
                    devicePort = if (existing.supportsDahuaTcp || incoming.supportsDahuaTcp) 37777 else incoming.devicePort,
                    label = if (incoming.label.contains("Dahua", ignoreCase = true) && !existing.label.contains("Dahua", ignoreCase = true)) {
                        incoming.label
                    } else if (existing.label.startsWith("Dahua NVR / DVR") && !incoming.label.startsWith("Dahua NVR / DVR")) {
                        incoming.label
                    } else {
                        existing.label
                    },
                    discoveryMethod = if (existing.discoveryMethod == incoming.discoveryMethod) {
                        existing.discoveryMethod
                    } else {
                        "${existing.discoveryMethod} • ${incoming.discoveryMethod}"
                    },
                    supportsDahuaTcp = existing.supportsDahuaTcp || incoming.supportsDahuaTcp,
                    supportsRtsp = existing.supportsRtsp || incoming.supportsRtsp,
                    supportsHttp = existing.supportsHttp || incoming.supportsHttp
                )
            }
        }
    }

    private fun resolveLocalLanTarget(context: Context): LocalLanTarget? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm != null) {
            runCatching {
                val networks = cm.allNetworks
                val preferred = networks.firstOrNull { net ->
                    val caps = cm.getNetworkCapabilities(net) ?: return@firstOrNull false
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                }
                if (preferred != null) {
                    val props = cm.getLinkProperties(preferred)
                    val ipv4 = props?.linkAddresses
                        ?.mapNotNull { it.address as? Inet4Address }
                        ?.firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
                    if (ipv4 != null) {
                        val ip = ipv4.hostAddress.orEmpty()
                        val prefix = ip.substringBeforeLast('.')
                        if (prefix.count { it == '.' } == 2) {
                            return LocalLanTarget(
                                localIp = ip,
                                subnetPrefix = prefix,
                                broadcastIp = "$prefix.255",
                                socketFactory = preferred.socketFactory
                            )
                        }
                    }
                }
            }
        }

        // Fallback via NetworkInterface (e.g. emulator eth0 / wlan0)
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        val prefix = ip.substringBeforeLast('.')
                        if (prefix.count { it == '.' } == 2) {
                            return@runCatching LocalLanTarget(
                                localIp = ip,
                                subnetPrefix = prefix,
                                broadcastIp = "$prefix.255",
                                socketFactory = null
                            )
                        }
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun isPortOpen(
        host: String,
        port: Int,
        timeoutMs: Int,
        socketFactory: SocketFactory?
    ): Boolean {
        return try {
            val socket = socketFactory?.createSocket() ?: Socket()
            socket.use { sock ->
                sock.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun probeDahuaUdpDiscovery(
        broadcastIp: String,
        onFound: (DiscoveredLanDevice) -> Unit
    ) {
        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 1300
                val payload = buildDahuaDiscoverPacket()
                listOf("255.255.255.255", broadcastIp).distinct().forEach { addr ->
                    runCatching {
                        val targetAddr = InetAddress.getByName(addr)
                        socket.send(DatagramPacket(payload, payload.size, targetAddr, DAHUA_DISCOVERY_PORT))
                    }
                }

                val deadline = System.currentTimeMillis() + 1400L
                val buf = ByteArray(4096)
                while (System.currentTimeMillis() < deadline) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(packet)
                        val senderIp = packet.address?.hostAddress ?: continue
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val parsed = parseDahuaDiscoveryJson(senderIp, text)
                        onFound(parsed)
                    } catch (_: Exception) {
                        break
                    }
                }
            }
        }
    }

    private fun probeOnvifDiscovery(onFound: (DiscoveredLanDevice) -> Unit) {
        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 1100
                val probeXml = """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <e:Envelope xmlns:e="http://www.w3.org/2003/05/soap-envelope"
                        xmlns:w="http://schemas.xmlsoap.org/ws/2004/08/addressing"
                        xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery"
                        xmlns:dn="http://www.onvif.org/ver10/network/wsdl">
                        <e:Header>
                            <w:MessageID>uuid:${java.util.UUID.randomUUID()}</w:MessageID>
                            <w:To e:mustUnderstand="true">urn:schemas-xmlsoap-org:ws:2005:04:discovery</w:To>
                            <w:Action a:mustUnderstand="true" xmlns:a="http://schemas.xmlsoap.org/ws/2004/08/addressing">http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</w:Action>
                        </e:Header>
                        <e:Body>
                            <d:Probe><d:Types>dn:NetworkVideoTransmitter</d:Types></d:Probe>
                        </e:Body>
                    </e:Envelope>
                """.trimIndent().toByteArray(Charsets.UTF_8)

                val multicastAddr = InetAddress.getByName("239.255.255.250")
                socket.send(DatagramPacket(probeXml, probeXml.size, multicastAddr, ONVIF_DISCOVERY_PORT))

                val deadline = System.currentTimeMillis() + 1200L
                val buf = ByteArray(4096)
                while (System.currentTimeMillis() < deadline) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(packet)
                        val senderIp = packet.address?.hostAddress ?: continue
                        val body = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val isDahua = body.contains("Dahua", ignoreCase = true)
                        onFound(
                            DiscoveredLanDevice(
                                ip = senderIp,
                                devicePort = if (isDahua) 37777 else 554,
                                rtspPort = 554,
                                httpPort = 80,
                                label = if (isDahua) "Dahua ONVIF NVR ($senderIp)" else "ONVIF Camera / NVR ($senderIp)",
                                discoveryMethod = "ONVIF Discovery",
                                supportsDahuaTcp = isDahua,
                                supportsRtsp = true
                            )
                        )
                    } catch (_: Exception) {
                        break
                    }
                }
            }
        }
    }

    internal fun buildDahuaDiscoverPacket(): ByteArray {
        val jsonBytes = """{"method":"DHDiscover.search","params":{"mac":"","uni":1}}""".toByteArray(Charsets.UTF_8)
        val header = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN)
        header.put(0x20.toByte())
        header.put(0x00.toByte())
        header.put(0x00.toByte())
        header.put(0x00.toByte())
        header.put("DHIP".toByteArray(Charsets.US_ASCII))
        header.putInt(0)
        header.putInt(0)
        header.putInt(jsonBytes.size)
        header.putInt(0)
        header.putInt(jsonBytes.size)
        header.putInt(0)
        return header.array() + jsonBytes
    }

    internal fun parseDahuaDiscoveryJson(senderIp: String, rawPayload: String): DiscoveredLanDevice {
        val deviceType = Regex(""""DeviceType"\s*:\s*"([^"]+)"""").find(rawPayload)?.groupValues?.getOrNull(1)
        val tcpPort = Regex(""""Port"\s*:\s*(\d+)""").find(rawPayload)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 37777
        val httpPort = Regex(""""HttpPort"\s*:\s*(\d+)""").find(rawPayload)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 80
        val label = if (!deviceType.isNullOrBlank()) "$deviceType ($senderIp)" else "Dahua NVR / DVR ($senderIp)"

        return DiscoveredLanDevice(
            ip = senderIp,
            devicePort = tcpPort,
            rtspPort = 554,
            httpPort = httpPort,
            label = label,
            discoveryMethod = "Dahua UDP 37810",
            supportsDahuaTcp = true,
            supportsRtsp = true,
            supportsHttp = true
        )
    }

    private fun ipLastOctet(ip: String): Int {
        return ip.substringAfterLast('.').toIntOrNull() ?: 999
    }
}
