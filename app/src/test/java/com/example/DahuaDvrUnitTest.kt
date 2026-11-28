package com.example

import com.example.data.DahuaDvrRepository
import com.example.data.DigestAuthenticator
import com.example.data.DvrConnectionConfig
import com.example.data.StreamQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class DahuaDvrUnitTest {

    @Test
    fun `buildRtspUrl formats IPv4 and DDNS hosts with credentials and stream subtype`() {
        val lanConfig = DvrConnectionConfig(
            host = "192.168.1.108",
            rtspPort = 554,
            username = "admin",
            password = "p@ss:word"
        )
        assertEquals(
            "rtsp://admin:p%40ss%3Aword@192.168.1.108:554/cam/realmonitor?channel=3&subtype=0",
            lanConfig.buildRtspUrl(channel = 3, quality = StreamQuality.MAIN)
        )

        val wanConfig = DvrConnectionConfig(
            host = "office-cam.ddns.net",
            rtspPort = 1554,
            username = "viewer",
            password = "secret"
        )
        assertEquals(
            "rtsp://viewer:secret@office-cam.ddns.net:1554/cam/realmonitor?channel=1&subtype=1",
            wanConfig.buildRtspUrl(channel = 1, quality = StreamQuality.SUB)
        )
    }

    @Test
    fun `buildRtspUrl brackets IPv6 addresses`() {
        val ipv6Config = DvrConnectionConfig(
            host = "2001:db8::1",
            rtspPort = 554,
            username = "admin",
            password = "123"
        )
        assertEquals(
            "rtsp://admin:123@[2001:db8::1]:554/cam/realmonitor?channel=2&subtype=1",
            ipv6Config.buildRtspUrl(channel = 2, quality = StreamQuality.SUB)
        )
    }

    @Test
    fun `parseChannelTitles parses Dahua CGI response into 1-based channel map`() {
        val raw = """
            table.ChannelTitle[0].Name=Front Gate
            table.ChannelTitle[1].Name=Loading Bay
            table.ChannelTitle[3].Name=Parking Lot
        """.trimIndent()

        val parsed = DahuaDvrRepository.parseChannelTitles(raw)
        assertEquals(mapOf(1 to "Front Gate", 2 to "Loading Bay", 4 to "Parking Lot"), parsed)
    }

    @Test
    fun `parseDigestParams extracts realm nonce qop and algorithm`() {
        val header = """realm="Login to 4K09F2", qop="auth", nonce="123456abcdef", algorithm=MD5"""
        val params = DigestAuthenticator.parseDigestParams(header)
        assertEquals("Login to 4K09F2", params["realm"])
        assertEquals("auth", params["qop"])
        assertEquals("123456abcdef", params["nonce"])
        assertEquals("MD5", params["algorithm"])
    }

    @Test
    fun `parseMotionChannelIndexes extracts 1-based channels from Dahua event responses`() {
        val getIndexesRaw = """
            channels[0]=0
            channels[1]=3
        """.trimIndent()
        assertEquals(setOf(1, 4), DahuaDvrRepository.parseMotionChannelIndexes(getIndexesRaw))

        val attachEventRaw = """
            Code=VideoMotion;action=Start;index=2
            Code=VideoMotion;action=Stop;index=1
        """.trimIndent()
        assertEquals(setOf(3), DahuaDvrRepository.parseMotionChannelIndexes(attachEventRaw))

        assertEquals(emptySet<Int>(), DahuaDvrRepository.parseMotionChannelIndexes("Error"))
    }

    @Test
    fun `effectiveVolumeFor respects mute, per-channel gain, and 200 percent boost clamp`() {
        val settings = com.example.data.AppSettings(
            masterVolume = 1.2f,
            isMuted = false,
            perChannelVolume = mapOf(2 to 1.8f, 3 to 2.5f)
        )
        assertEquals(1.2f, settings.effectiveVolumeFor(1), 0.001f)
        assertEquals(1.8f, settings.effectiveVolumeFor(2), 0.001f)
        assertEquals(2.0f, settings.effectiveVolumeFor(3), 0.001f)

        val muted = settings.copy(isMuted = true)
        assertEquals(0f, muted.effectiveVolumeFor(2), 0.001f)
    }

    @Test
    fun `effectiveRtspPort uses rtspPort in IP_DOMAIN mode and devicePort in RTSP_DIRECT mode`() {
        val ipDomain = DvrConnectionConfig(
            addMode = com.example.data.AddDeviceMode.IP_DOMAIN,
            host = "192.168.1.108",
            devicePort = 37777,
            rtspPort = 554,
            username = "admin",
            password = "pw"
        )
        assertEquals(554, ipDomain.effectiveRtspPort)
        assertEquals(
            "rtsp://admin:pw@192.168.1.108:554/cam/realmonitor?channel=1&subtype=0",
            ipDomain.buildRtspUrl(1, StreamQuality.MAIN)
        )

        val rtspDirect = DvrConnectionConfig(
            addMode = com.example.data.AddDeviceMode.RTSP_DIRECT,
            host = "mydvr.ddns.net",
            devicePort = 1554,
            rtspPort = 554,
            username = "admin",
            password = "pw"
        )
        assertEquals(1554, rtspDirect.effectiveRtspPort)
        assertEquals(
            "rtsp://admin:pw@mydvr.ddns.net:1554/cam/realmonitor?channel=2&subtype=1",
            rtspDirect.buildRtspUrl(2, StreamQuality.SUB)
        )
    }

    @Test
    fun `isPrivateLanHost distinguishes RFC1918 LAN IPs from public DDNS hosts`() {
        org.junit.Assert.assertTrue(com.example.data.NetworkHelper.isPrivateLanHost("192.168.1.100"))
        org.junit.Assert.assertTrue(com.example.data.NetworkHelper.isPrivateLanHost("10.0.0.5"))
        org.junit.Assert.assertTrue(com.example.data.NetworkHelper.isPrivateLanHost("172.16.4.10"))
        org.junit.Assert.assertFalse(com.example.data.NetworkHelper.isPrivateLanHost("office-cam.ddns.net"))
        org.junit.Assert.assertFalse(com.example.data.NetworkHelper.isPrivateLanHost("203.0.113.10"))
    }

    @Test
    fun `buildOfflineSession creates offline session with configured channel count`() {
        val repo = DahuaDvrRepository()
        val config = DvrConnectionConfig(
            label = "Home",
            host = "192.168.1.100",
            devicePort = 37777,
            channelCountOverride = 4
        )
        val session = repo.buildOfflineSession(config)
        org.junit.Assert.assertTrue(session.isOfflineFallback)
        assertEquals(4, session.channels.size)
        org.junit.Assert.assertFalse(session.channels.first().isOnline)
    }

    @Test
    fun `SecureCredentialCipher envelope roundtrips IV and ciphertext parts safely`() {
        val envelope = com.example.data.SecureCredentialCipher.buildEnvelope("ivBase64==", "cipherBase64==")
        assertEquals("enc:v1:ivBase64==:cipherBase64==", envelope)
        val parsed = com.example.data.SecureCredentialCipher.parseEnvelope(envelope)
        assertEquals("ivBase64==" to "cipherBase64==", parsed)
        org.junit.Assert.assertNull(com.example.data.SecureCredentialCipher.parseEnvelope("legacyPlaintext"))
        org.junit.Assert.assertNull(com.example.data.SecureCredentialCipher.parseEnvelope("enc:v1:malformed"))
    }

    @Test
    fun `LocalNetworkScanner builds DHIP discovery packet and parses NVR response`() {
        val packet = com.example.data.LocalNetworkScanner.buildDahuaDiscoverPacket()
        val magic = String(packet.sliceArray(4 until 8), Charsets.US_ASCII)
        assertEquals("DHIP", magic)
        org.junit.Assert.assertTrue(String(packet, Charsets.UTF_8).contains("DHDiscover.search"))

        val sampleJson = """{"method":"client.notifyDevInfo","params":{"DeviceType":"NVR4108HS-8P-4KS2","Port":37777,"HttpPort":8080}}"""
        val device = com.example.data.LocalNetworkScanner.parseDahuaDiscoveryJson("192.168.1.108", sampleJson)
        assertEquals("192.168.1.108", device.ip)
        assertEquals(37777, device.devicePort)
        assertEquals(8080, device.httpPort)
        assertEquals("NVR4108HS-8P-4KS2 (192.168.1.108)", device.label)
        org.junit.Assert.assertTrue(device.supportsDahuaTcp)
    }

    @Test
    fun `buildCameraLightUrls generates Dahua coaxControlIO and Lighting CGI URLs for on and off`() {
        val baseUrl = "http://192.168.1.108:80"
        val onUrls = DahuaDvrRepository.buildCameraLightUrls(baseUrl, channel = 2, enabled = true)
        org.junit.Assert.assertTrue(
            onUrls.contains("http://192.168.1.108:80/cgi-bin/coaxControlIO.cgi?action=control&channel=2&info[0].Type=1&info[0].IO=1")
        )
        org.junit.Assert.assertTrue(
            onUrls.contains("http://192.168.1.108:80/cgi-bin/configManager.cgi?action=setConfig&Lighting[1][0].Mode=Manual&Lighting[1][0].MiddleLight[0].Light=100")
        )

        val offUrls = DahuaDvrRepository.buildCameraLightUrls(baseUrl, channel = 2, enabled = false)
        org.junit.Assert.assertTrue(
            offUrls.contains("http://192.168.1.108:80/cgi-bin/coaxControlIO.cgi?action=control&channel=2&info[0].Type=1&info[0].IO=2")
        )
        org.junit.Assert.assertTrue(
            offUrls.contains("http://192.168.1.108:80/cgi-bin/configManager.cgi?action=setConfig&Lighting[1][0].Mode=Off")
        )
    }
}
