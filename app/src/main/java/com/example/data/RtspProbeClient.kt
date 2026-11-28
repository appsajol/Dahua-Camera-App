package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.SecureRandom
import javax.net.SocketFactory
import android.util.Base64

sealed interface RtspProbeResult {
    data class Reachable(val codecHint: String? = null) : RtspProbeResult
    data object AuthenticationFailed : RtspProbeResult
    data class Unreachable(val reason: String) : RtspProbeResult
}

/**
 * Lightweight RTSP OPTIONS + DESCRIBE handshake client to validate DVR connectivity
 * and credentials across LAN, VPN, and WAN/DDNS networks even when HTTP port 80 is closed.
 */
object RtspProbeClient {

    suspend fun probe(
        host: String,
        port: Int,
        username: String,
        password: String,
        timeoutMs: Int = 5500,
        socketFactory: SocketFactory? = null
    ): RtspProbeResult = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
            .removePrefix("rtsp://")
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")

        val baseUri = "rtsp://$cleanHost:$port/cam/realmonitor?channel=1&subtype=1"

        try {
            val socket = socketFactory?.createSocket() ?: Socket()
            socket.use { sock ->
                sock.soTimeout = timeoutMs
                sock.connect(InetSocketAddress(cleanHost, port), timeoutMs)

                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.ISO_8859_1))
                val input = BufferedInputStream(sock.getInputStream())

                var cseq = 1
                // 1. Send OPTIONS
                sendRtspRequest(writer, "OPTIONS", baseUri, cseq++, null)
                val optionsResp = readRtspResponse(input)
                if (optionsResp == null) {
                    return@withContext RtspProbeResult.Unreachable("No RTSP response from $cleanHost:$port")
                }

                // 2. Send DESCRIBE (first attempt, may trigger 401 challenge)
                sendRtspRequest(writer, "DESCRIBE", baseUri, cseq++, null, acceptSdp = true)
                val describeResp = readRtspResponse(input)
                    ?: return@withContext RtspProbeResult.Unreachable("RTSP DESCRIBE closed by DVR")

                if (describeResp.statusCode == 200) {
                    return@withContext RtspProbeResult.Reachable(parseCodecFromSdp(describeResp.body))
                }

                if (describeResp.statusCode == 401) {
                    val authChallenge = describeResp.headers["www-authenticate"]
                        ?: return@withContext RtspProbeResult.AuthenticationFailed

                    val authHeader = buildRtspAuthHeader(
                        challenge = authChallenge,
                        method = "DESCRIBE",
                        uri = baseUri,
                        username = username,
                        password = password
                    ) ?: return@withContext RtspProbeResult.AuthenticationFailed

                    sendRtspRequest(writer, "DESCRIBE", baseUri, cseq, authHeader, acceptSdp = true)
                    val authedResp = readRtspResponse(input)
                        ?: return@withContext RtspProbeResult.Unreachable("RTSP connection dropped during auth")

                    return@withContext when (authedResp.statusCode) {
                        200 -> RtspProbeResult.Reachable(parseCodecFromSdp(authedResp.body))
                        401, 403 -> RtspProbeResult.AuthenticationFailed
                        404 -> RtspProbeResult.Reachable("RTSP Ready") // Authenticated, channel path may vary
                        else -> RtspProbeResult.Unreachable("RTSP status ${authedResp.statusCode}")
                    }
                }

                // Some DVRs return 404 for unused channel 1 on DESCRIBE yet accept credentials
                if (describeResp.statusCode == 404) {
                    return@withContext RtspProbeResult.Reachable("RTSP Ready")
                }

                RtspProbeResult.Unreachable("Unexpected RTSP status ${describeResp.statusCode}")
            }
        } catch (_: UnknownHostException) {
            RtspProbeResult.Unreachable("Could not resolve host \"$cleanHost\"")
        } catch (_: SocketTimeoutException) {
            RtspProbeResult.Unreachable("Connection timed out on $cleanHost:$port")
        } catch (e: Exception) {
            RtspProbeResult.Unreachable(e.localizedMessage ?: "Network connection failed")
        }
    }

    private fun sendRtspRequest(
        writer: BufferedWriter,
        method: String,
        uri: String,
        cseq: Int,
        authorization: String?,
        acceptSdp: Boolean = false
    ) {
        val sb = StringBuilder()
        sb.append("$method $uri RTSP/1.0\r\n")
        sb.append("CSeq: $cseq\r\n")
        sb.append("User-Agent: CamDeckTV/1.0\r\n")
        if (acceptSdp) {
            sb.append("Accept: application/sdp\r\n")
        }
        if (authorization != null) {
            sb.append("Authorization: $authorization\r\n")
        }
        sb.append("\r\n")
        writer.write(sb.toString())
        writer.flush()
    }

    private data class RtspResponse(
        val statusCode: Int,
        val headers: Map<String, String>,
        val body: String
    )

    private fun readRtspResponse(input: BufferedInputStream): RtspResponse? {
        val headerBytes = ArrayList<Byte>(512)
        var prev3 = 0
        var prev2 = 0
        var prev1 = 0
        while (true) {
            val b = input.read()
            if (b == -1) return null
            headerBytes.add(b.toByte())
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                break
            }
            prev3 = prev2
            prev2 = prev1
            prev1 = b
            if (headerBytes.size > 16384) break
        }

        val headerText = String(headerBytes.toByteArray(), Charsets.ISO_8859_1)
        val lines = headerText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val statusParts = lines.first().split(" ")
        val statusCode = statusParts.getOrNull(1)?.toIntOrNull() ?: return null

        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val line = lines[i]
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().lowercase()
                val value = line.substring(idx + 1).trim()
                headers[key] = value
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 32768) ?: 0
        val body = if (contentLength > 0) {
            val buf = ByteArray(contentLength)
            var totalRead = 0
            while (totalRead < contentLength) {
                val read = input.read(buf, totalRead, contentLength - totalRead)
                if (read <= 0) break
                totalRead += read
            }
            String(buf, 0, totalRead, Charsets.UTF_8)
        } else {
            ""
        }

        return RtspResponse(statusCode, headers, body)
    }

    private fun buildRtspAuthHeader(
        challenge: String,
        method: String,
        uri: String,
        username: String,
        password: String
    ): String? {
        if (challenge.startsWith("Digest ", ignoreCase = true)) {
            val params = DigestAuthenticator.parseDigestParams(challenge.substringAfter(" "))
            val realm = params["realm"] ?: return null
            val nonce = params["nonce"] ?: return null
            val ha1 = DigestAuthenticator.hashHex("$username:$realm:$password", "MD5")
            val ha2 = DigestAuthenticator.hashHex("$method:$uri", "MD5")
            val qopRaw = params["qop"]
            return if (!qopRaw.isNullOrBlank() && qopRaw.contains("auth", ignoreCase = true)) {
                val cnonceBytes = ByteArray(8)
                SecureRandom().nextBytes(cnonceBytes)
                val cnonce = cnonceBytes.joinToString("") { "%02x".format(it) }
                val nc = "00000001"
                val resp = DigestAuthenticator.hashHex("$ha1:$nonce:$nc:$cnonce:auth:$ha2", "MD5")
                "Digest username=\"$username\", realm=\"$realm\", nonce=\"$nonce\", uri=\"$uri\", qop=auth, nc=$nc, cnonce=\"$cnonce\", response=\"$resp\""
            } else {
                val resp = DigestAuthenticator.hashHex("$ha1:$nonce:$ha2", "MD5")
                "Digest username=\"$username\", realm=\"$realm\", nonce=\"$nonce\", uri=\"$uri\", response=\"$resp\""
            }
        } else if (challenge.startsWith("Basic", ignoreCase = true)) {
            val token = Base64.encodeToString("$username:$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            return "Basic $token"
        }
        return null
    }

    private fun parseCodecFromSdp(sdp: String): String? {
        return when {
            sdp.contains("H265", ignoreCase = true) || sdp.contains("HEVC", ignoreCase = true) -> "H.265 / HEVC"
            sdp.contains("H264", ignoreCase = true) -> "H.264"
            else -> null
        }
    }
}
