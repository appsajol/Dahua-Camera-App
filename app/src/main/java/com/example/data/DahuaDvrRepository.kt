package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

class DvrUnreachableException(message: String) : IllegalStateException(message)

class DahuaDvrRepository {

    fun createAuthenticatedHttpClient(config: DvrConnectionConfig, appContext: Context? = null): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(4500, TimeUnit.MILLISECONDS)
            .readTimeout(5500, TimeUnit.MILLISECONDS)
            .authenticator(DigestAuthenticator(config.username, config.password))

        val preferredFactory = appContext?.let { NetworkHelper.findPreferredSocketFactory(it, config.host) }
        if (preferredFactory != null) {
            builder.socketFactory(preferredFactory)
        }
        return builder.build()
    }

    suspend fun connect(config: DvrConnectionConfig, appContext: Context? = null): Result<DvrSession> = withContext(Dispatchers.IO) {
        val cleanHost = NetworkHelper.cleanHost(config.host)
        if (cleanHost.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a DVR IP address or domain."))
        }
        if (config.devicePort !in 1..65535) {
            return@withContext Result.failure(IllegalArgumentException("Port must be between 1 and 65535."))
        }
        if (config.effectiveRtspPort !in 1..65535) {
            return@withContext Result.failure(IllegalArgumentException("RTSP port must be between 1 and 65535."))
        }
        if (config.httpPort !in 1..65535) {
            return@withContext Result.failure(IllegalArgumentException("HTTP port must be between 1 and 65535."))
        }
        if (config.username.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a DVR username."))
        }

        val preferredFactory = appContext?.let { NetworkHelper.findPreferredSocketFactory(it, cleanHost) }
        val httpClient = createAuthenticatedHttpClient(config, appContext)
        val baseUrl = config.buildHttpBaseUrl()

        // Run HTTP CGI discovery, RTSP handshake probe, and optional Dahua TCP port probe in parallel
        coroutineScope {
            val httpProbeDeferred = async { probeHttpCgi(httpClient, baseUrl) }
            val rtspProbeDeferred = async {
                RtspProbeClient.probe(
                    host = cleanHost,
                    port = config.effectiveRtspPort,
                    username = config.username,
                    password = config.password,
                    socketFactory = preferredFactory
                )
            }
            val dvrTcpPortReachableDeferred = async {
                if (config.addMode == AddDeviceMode.IP_DOMAIN) {
                    isTcpPortOpen(cleanHost, config.devicePort, socketFactory = preferredFactory)
                } else {
                    false
                }
            }

            val httpResult = httpProbeDeferred.await()
            val rtspResult = rtspProbeDeferred.await()
            val dvrTcpPortOpen = dvrTcpPortReachableDeferred.await()

            // If authentication explicitly failed on either HTTP or RTSP, surface clear auth error
            if (httpResult is HttpProbeResult.AuthFailed || rtspResult is RtspProbeResult.AuthenticationFailed) {
                return@coroutineScope Result.failure(
                    SecurityException("Authentication failed (401). Verify your DVR username and password.")
                )
            }

            // If RTSP is unreachable and HTTP is also unreachable, give helpful cross-network diagnostic
            if (rtspResult is RtspProbeResult.Unreachable && httpResult !is HttpProbeResult.Success) {
                val hint = NetworkHelper.buildUnreachableDiagnostic(
                    context = appContext,
                    host = cleanHost,
                    devicePort = config.devicePort,
                    rtspPort = config.effectiveRtspPort,
                    dvrTcpPortOpen = dvrTcpPortOpen,
                    rawReason = rtspResult.reason
                )
                return@coroutineScope Result.failure(DvrUnreachableException(hint))
            }

            val httpSuccess = httpResult as? HttpProbeResult.Success
            val channelTitles = httpSuccess?.channelTitles ?: emptyMap()
            val detectedCount = when {
                config.channelCountOverride > 0 -> config.channelCountOverride
                channelTitles.isNotEmpty() -> channelTitles.keys.maxOrNull() ?: 8
                else -> 8
            }.coerceIn(1, 32)

            val channels = (1..detectedCount).map { ch ->
                val title = channelTitles[ch]?.takeIf { it.isNotBlank() } ?: "Camera ${ch.toString().padStart(2, '0')}"
                CameraChannel(
                    channelNumber = ch,
                    name = title,
                    mainStreamUrl = config.buildRtspUrl(ch, StreamQuality.MAIN),
                    subStreamUrl = config.buildRtspUrl(ch, StreamQuality.SUB),
                    snapshotUrl = if (httpSuccess != null) "$baseUrl/cgi-bin/snapshot.cgi?channel=$ch" else null,
                    isOnline = true,
                    supportsPtz = httpSuccess != null
                )
            }

            val codecLabel = (rtspResult as? RtspProbeResult.Reachable)?.codecHint
            val deviceModel = when {
                httpSuccess?.deviceType != null -> httpSuccess.deviceType
                codecLabel != null -> "Dahua DVR ($codecLabel)"
                else -> "Dahua DVR (RTSP)"
            }

            val session = DvrSession(
                config = config,
                deviceModel = deviceModel,
                serialNumber = httpSuccess?.serialNumber,
                httpApiAvailable = httpSuccess != null,
                connectionMode = if (httpSuccess != null) ConnectionMode.HTTP_AND_RTSP else ConnectionMode.RTSP_ONLY,
                channels = channels
            )

            Result.success(session)
        }
    }

    fun buildOfflineSession(config: DvrConnectionConfig): DvrSession {
        val count = (if (config.channelCountOverride > 0) config.channelCountOverride else 8).coerceIn(1, 32)
        val channels = (1..count).map { ch ->
            CameraChannel(
                channelNumber = ch,
                name = "Camera ${ch.toString().padStart(2, '0')}",
                mainStreamUrl = config.buildRtspUrl(ch, StreamQuality.MAIN),
                subStreamUrl = config.buildRtspUrl(ch, StreamQuality.SUB),
                snapshotUrl = null,
                isOnline = false,
                supportsPtz = false
            )
        }
        return DvrSession(
            config = config,
            deviceModel = "Offline • Pending Network",
            serialNumber = null,
            httpApiAvailable = false,
            connectionMode = ConnectionMode.RTSP_ONLY,
            channels = channels,
            isOfflineFallback = true
        )
    }

    suspend fun refreshSession(session: DvrSession, appContext: Context? = null): Result<DvrSession> = withContext(Dispatchers.IO) {
        if (session.isOfflineFallback || !session.httpApiAvailable) {
            return@withContext connect(session.config, appContext)
        }
        val httpClient = createAuthenticatedHttpClient(session.config, appContext)
        val baseUrl = session.config.buildHttpBaseUrl()
        when (val result = probeHttpCgi(httpClient, baseUrl)) {
            is HttpProbeResult.Success -> {
                val count = when {
                    session.config.channelCountOverride > 0 -> session.config.channelCountOverride
                    result.channelTitles.isNotEmpty() -> result.channelTitles.keys.maxOrNull() ?: session.channels.size
                    else -> session.channels.size
                }.coerceIn(1, 32)
                val updated = (1..count).map { ch ->
                    val name = result.channelTitles[ch]?.takeIf { it.isNotBlank() }
                        ?: "Camera ${ch.toString().padStart(2, '0')}"
                    CameraChannel(
                        channelNumber = ch,
                        name = name,
                        mainStreamUrl = session.config.buildRtspUrl(ch, StreamQuality.MAIN),
                        subStreamUrl = session.config.buildRtspUrl(ch, StreamQuality.SUB),
                        snapshotUrl = "$baseUrl/cgi-bin/snapshot.cgi?channel=$ch",
                        isOnline = true,
                        supportsPtz = true
                    )
                }
                Result.success(session.copy(channels = updated, isOfflineFallback = false))
            }
            is HttpProbeResult.AuthFailed -> Result.failure(SecurityException("DVR HTTP authentication failed."))
            is HttpProbeResult.Unavailable -> Result.success(session)
        }
    }

    suspend fun sendPtzCommand(
        session: DvrSession,
        channel: Int,
        command: PtzCommand,
        start: Boolean,
        appContext: Context? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (!session.httpApiAvailable) return@withContext false
        val action = if (start) "start" else "stop"
        val url = "${session.config.buildHttpBaseUrl()}/cgi-bin/ptz.cgi?action=$action&channel=$channel&code=${command.code}&arg1=0&arg2=3&arg3=0"
        val client = createAuthenticatedHttpClient(session.config, appContext)
        val request = Request.Builder().url(url).get().build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun setCameraLight(
        session: DvrSession,
        channel: Int,
        enabled: Boolean,
        appContext: Context? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (session.config.host.isBlank()) return@withContext false
        val client = createAuthenticatedHttpClient(session.config, appContext)
            .newBuilder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(2500, TimeUnit.MILLISECONDS)
            .build()
        val baseUrl = session.config.buildHttpBaseUrl()
        val candidateUrls = buildCameraLightUrls(baseUrl = baseUrl, channel = channel, enabled = enabled)

        for (url in candidateUrls) {
            val request = Request.Builder().url(url).get().build()
            val accepted = try {
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    resp.isSuccessful && !body.contains("Error", ignoreCase = true)
                }
            } catch (_: Exception) {
                false
            }
            if (accepted) return@withContext true
        }
        false
    }

    suspend fun pollActiveMotionChannels(
        client: OkHttpClient,
        config: DvrConnectionConfig
    ): Result<Set<Int>> = withContext(Dispatchers.IO) {
        val baseUrl = config.buildHttpBaseUrl()
        val primaryUrl = "$baseUrl/cgi-bin/eventManager.cgi?action=getEventIndexes&code=VideoMotion"
        val primaryResult = executeMotionPollRequest(client, primaryUrl)
        if (primaryResult.isSuccess) {
            return@withContext primaryResult
        }
        val primaryError = primaryResult.exceptionOrNull()
        if (primaryError is SecurityException) {
            return@withContext primaryResult
        }
        val fallbackUrl = "$baseUrl/cgi-bin/eventManager.cgi?action=getEventIndexes&code=All"
        val fallbackResult = executeMotionPollRequest(client, fallbackUrl)
        if (fallbackResult.isSuccess) fallbackResult else primaryResult
    }

    private fun executeMotionPollRequest(
        client: OkHttpClient,
        url: String
    ): Result<Set<Int>> {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { resp ->
                when {
                    resp.code == 401 || resp.code == 403 -> {
                        Result.failure(SecurityException("DVR HTTP authentication failed (${resp.code})"))
                    }
                    resp.isSuccessful -> {
                        val body = resp.body?.string().orEmpty()
                        Result.success(parseMotionChannelIndexes(body))
                    }
                    else -> {
                        Result.failure(IllegalStateException("Motion poll returned HTTP ${resp.code}"))
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private sealed interface HttpProbeResult {
        data class Success(
            val deviceType: String?,
            val serialNumber: String?,
            val channelTitles: Map<Int, String>
        ) : HttpProbeResult

        data object AuthFailed : HttpProbeResult
        data object Unavailable : HttpProbeResult
    }

    private fun probeHttpCgi(client: OkHttpClient, baseUrl: String): HttpProbeResult {
        return try {
            val titleReq = Request.Builder()
                .url("$baseUrl/cgi-bin/configManager.cgi?action=getConfig&name=ChannelTitle")
                .get()
                .build()

            var channelTitles: Map<Int, String> = emptyMap()
            client.newCall(titleReq).execute().use { resp ->
                if (resp.code == 401 || resp.code == 403) return HttpProbeResult.AuthFailed
                if (!resp.isSuccessful) return HttpProbeResult.Unavailable
                val body = resp.body?.string().orEmpty()
                channelTitles = parseChannelTitles(body)
            }

            val deviceType = fetchSimpleValue(client, "$baseUrl/cgi-bin/magicBox.cgi?action=getDeviceType", "type")
            val serial = fetchSimpleValue(client, "$baseUrl/cgi-bin/magicBox.cgi?action=getSystemInfo", "serialNumber")

            HttpProbeResult.Success(
                deviceType = deviceType,
                serialNumber = serial,
                channelTitles = channelTitles
            )
        } catch (_: Exception) {
            HttpProbeResult.Unavailable
        }
    }

    private fun fetchSimpleValue(client: OkHttpClient, url: String, keyPrefix: String): String? {
        return try {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                body.lineSequence()
                    .firstOrNull { it.startsWith("$keyPrefix=", ignoreCase = true) }
                    ?.substringAfter("=")
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isTcpPortOpen(
        host: String,
        port: Int,
        timeoutMs: Int = 3500,
        socketFactory: SocketFactory? = null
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

    companion object {
        /**
         * Parses Dahua CGI key-value output like:
         * table.ChannelTitle[0].Name=Front Gate
         * table.ChannelTitle[1].Name=Driveway
         */
        fun parseChannelTitles(raw: String): Map<Int, String> {
            val result = sortedMapOf<Int, String>()
            val regex = Regex("""ChannelTitle\[(\d+)]\.Name\s*=\s*(.*)""")
            raw.lineSequence().forEach { line ->
                val match = regex.find(line.trim())
                if (match != null) {
                    val zeroBasedIndex = match.groupValues[1].toIntOrNull() ?: return@forEach
                    val name = match.groupValues[2].trim()
                    result[zeroBasedIndex + 1] = name
                }
            }
            return result
        }

        /**
         * Parses Dahua CGI eventManager getEventIndexes output:
         * channels[0]=0
         * channels[1]=2
         * Or event stream lines like:
         * Code=VideoMotion;action=Start;index=0
         * Returns 1-based camera channel numbers.
         */
        fun parseMotionChannelIndexes(raw: String): Set<Int> {
            val channels = sortedSetOf<Int>()
            val indexLineRegex = Regex("""channels\[\d+]\s*=\s*(\d+)""")
            val eventLineRegex = Regex("""Code\s*=\s*VideoMotion\s*;\s*action\s*=\s*Start\s*;\s*index\s*=\s*(\d+)""", RegexOption.IGNORE_CASE)

            raw.lineSequence().forEach { line ->
                val trimmed = line.trim()
                indexLineRegex.find(trimmed)?.let { match ->
                    val zeroBased = match.groupValues[1].toIntOrNull()
                    if (zeroBased != null) channels.add(zeroBased + 1)
                }
                eventLineRegex.find(trimmed)?.let { match ->
                    val zeroBased = match.groupValues[1].toIntOrNull()
                    if (zeroBased != null) channels.add(zeroBased + 1)
                }
            }
            return channels
        }

        /**
         * Builds ordered Dahua HTTP CGI candidate URLs to turn a camera's white light /
         * motion illuminator ON or OFF across HDCVI XVR (coaxControlIO) and IP/NVR (Lighting / Lighting_V2) models.
         */
        fun buildCameraLightUrls(baseUrl: String, channel: Int, enabled: Boolean): List<String> {
            val zeroBased = (channel - 1).coerceAtLeast(0)
            return if (enabled) {
                listOf(
                    "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=1",
                    "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$zeroBased&info[0].Type=1&info[0].IO=1",
                    "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Manual&Lighting[$zeroBased][0].MiddleLight[0].Light=100",
                    "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].Mode=ForceOn"
                )
            } else {
                listOf(
                    "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=2",
                    "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=0",
                    "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$zeroBased&info[0].Type=1&info[0].IO=2",
                    "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Off",
                    "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].Mode=Off"
                )
            }
        }
    }
}
