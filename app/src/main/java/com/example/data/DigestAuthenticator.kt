package com.example.data

import okhttp3.Authenticator
import okhttp3.Credentials
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicInteger

/**
 * OkHttp Authenticator supporting HTTP Digest (MD5 / SHA-256) and Basic auth
 * used by Dahua DVR / NVR HTTP CGI interfaces.
 */
class DigestAuthenticator(
    private val username: String,
    private val password: String
) : Authenticator {

    private val nonceCounter = AtomicInteger(0)
    private val random = SecureRandom()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 3) return null

        val challenges = response.headers("WWW-Authenticate")
        val digestHeader = challenges.firstOrNull { it.startsWith("Digest ", ignoreCase = true) }
        if (digestHeader != null) {
            val params = parseDigestParams(digestHeader.substringAfter(" "))
            val realm = params["realm"] ?: return null
            val nonce = params["nonce"] ?: return null
            val qopRaw = params["qop"]
            val opaque = params["opaque"]
            val algorithm = params["algorithm"] ?: "MD5"

            val method = response.request.method
            val uri = buildRequestUri(response.request)
            val hashAlg = when {
                algorithm.equals("SHA-256", ignoreCase = true) -> "SHA-256"
                else -> "MD5"
            }

            val ha1 = hashHex("$username:$realm:$password", hashAlg)
            val ha2 = hashHex("$method:$uri", hashAlg)

            val qop = selectQop(qopRaw)
            val authHeader = if (qop != null) {
                val nc = String.format("%08x", nonceCounter.incrementAndGet())
                val cnonce = generateCnonce()
                val responseHash = hashHex("$ha1:$nonce:$nc:$cnonce:$qop:$ha2", hashAlg)
                buildString {
                    append("Digest ")
                    append("username=\"").append(username).append("\", ")
                    append("realm=\"").append(realm).append("\", ")
                    append("nonce=\"").append(nonce).append("\", ")
                    append("uri=\"").append(uri).append("\", ")
                    append("algorithm=").append(algorithm).append(", ")
                    append("qop=").append(qop).append(", ")
                    append("nc=").append(nc).append(", ")
                    append("cnonce=\"").append(cnonce).append("\", ")
                    append("response=\"").append(responseHash).append("\"")
                    if (opaque != null) {
                        append(", opaque=\"").append(opaque).append("\"")
                    }
                }
            } else {
                val responseHash = hashHex("$ha1:$nonce:$ha2", hashAlg)
                buildString {
                    append("Digest ")
                    append("username=\"").append(username).append("\", ")
                    append("realm=\"").append(realm).append("\", ")
                    append("nonce=\"").append(nonce).append("\", ")
                    append("uri=\"").append(uri).append("\", ")
                    append("response=\"").append(responseHash).append("\"")
                    if (opaque != null) {
                        append(", opaque=\"").append(opaque).append("\"")
                    }
                }
            }

            return response.request.newBuilder()
                .header("Authorization", authHeader)
                .build()
        }

        val basicHeader = challenges.firstOrNull { it.startsWith("Basic", ignoreCase = true) }
        if (basicHeader != null) {
            return response.request.newBuilder()
                .header("Authorization", Credentials.basic(username, password))
                .build()
        }

        return null
    }

    private fun selectQop(qopHeader: String?): String? {
        if (qopHeader.isNullOrBlank()) return null
        val options = qopHeader.split(",").map { it.trim().lowercase() }
        return if ("auth" in options) "auth" else options.firstOrNull()
    }

    private fun buildRequestUri(request: Request): String {
        val url = request.url
        val path = url.encodedPath
        val query = url.encodedQuery
        return if (query != null) "$path?$query" else path
    }

    private fun generateCnonce(): String {
        val bytes = ByteArray(8)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        fun parseDigestParams(headerValue: String): Map<String, String> {
            val result = mutableMapOf<String, String>()
            val regex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*(?:"([^"]*)"|([^,\s]+))""")
            regex.findAll(headerValue).forEach { match ->
                val key = match.groupValues[1].lowercase()
                val value = match.groupValues[2].ifEmpty { match.groupValues[3] }
                result[key] = value
            }
            return result
        }

        fun hashHex(input: String, algorithm: String = "MD5"): String {
            val digest = MessageDigest.getInstance(algorithm)
            val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
