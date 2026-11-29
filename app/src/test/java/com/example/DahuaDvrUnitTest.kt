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
            Code=SmartMotionHuman;action=Start;index=0
            Code=SmartMotionVehicle;action=Stop;index=4
            Code=CrossLineDetection;action=Start;index=5
        """.trimIndent()
        assertEquals(setOf(1, 3, 6), DahuaDvrRepository.parseMotionChannelIndexes(attachEventRaw))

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
            onUrls.any { it.contains("Lighting[1][0].Mode=Manual") && it.contains("MiddleLight[0].Light=100") }
        )
        org.junit.Assert.assertTrue(
            onUrls.any { it.contains("Lighting_V2[1][0][0].LightType=WhiteLight") }
        )

        val offUrls = DahuaDvrRepository.buildCameraLightUrls(baseUrl, channel = 2, enabled = false)
        org.junit.Assert.assertTrue(
            offUrls.contains("http://192.168.1.108:80/cgi-bin/coaxControlIO.cgi?action=control&channel=2&info[0].Type=1&info[0].IO=2")
        )
        org.junit.Assert.assertTrue(
            offUrls.any { it.contains("Lighting[1][0].Mode=Off") }
        )
        org.junit.Assert.assertTrue(
            offUrls.any { it.contains("Lighting_V2[1][0][0].LightType=Infrared") }
        )
    }

    @Test
    fun `DahuaLightController buildDynamicSetConfigUrls adapts to Lighting_V2 and VideoInDayNight tables`() {
        val baseUrl = "http://192.168.1.108:80"
        val lightingV2Raw = """
            table.Lighting_V2[1][0][0].Mode=Auto
            table.Lighting_V2[1][0][0].LightType=Infrared
            table.Lighting_V2[1][0][0].MiddleLight[0].Light=50
        """.trimIndent()

        val onUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 2,
            enabled = true
        )
        org.junit.Assert.assertTrue(
            onUrls.any {
                it.contains("Lighting_V2[1][0][0].LightType=WhiteLight") &&
                    it.contains("Lighting_V2[1][0][0].Mode=Manual") &&
                    it.contains("Lighting_V2[1][0][0].MiddleLight[0].Light=100")
            }
        )

        val offUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 2,
            enabled = false
        )
        org.junit.Assert.assertTrue(
            offUrls.any {
                it.contains("Lighting_V2[1][0][0].LightType=Infrared") &&
                    it.contains("Lighting_V2[1][0][0].Mode=Auto")
            }
        )

        val dayNightRaw = """
            table.VideoInDayNight[0][0].Mode=BlackWhite
        """.trimIndent()
        val dayNightOn = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "VideoInDayNight",
            rawBody = dayNightRaw,
            channel = 1,
            enabled = true
        )
        org.junit.Assert.assertTrue(dayNightOn.any { it.contains("VideoInDayNight[0][0].Mode=Color") })
    }

    @Test
    fun `CameraWhistleSchedule handles same-day, overnight wrap, 24h, and disabled windows`() {
        val overnight = com.example.data.CameraWhistleSchedule(
            enabled = true,
            startMinutes = 22 * 60, // 10:00 PM
            endMinutes = 6 * 60     // 06:00 AM
        )
        org.junit.Assert.assertTrue(overnight.isActiveAtMinute(23 * 60))
        org.junit.Assert.assertTrue(overnight.isActiveAtMinute(0))
        org.junit.Assert.assertTrue(overnight.isActiveAtMinute(5 * 60 + 59))
        org.junit.Assert.assertFalse(overnight.isActiveAtMinute(6 * 60))
        org.junit.Assert.assertFalse(overnight.isActiveAtMinute(14 * 60))

        val daytime = com.example.data.CameraWhistleSchedule(
            enabled = true,
            startMinutes = 9 * 60,
            endMinutes = 17 * 60
        )
        org.junit.Assert.assertTrue(daytime.isActiveAtMinute(12 * 60))
        org.junit.Assert.assertFalse(daytime.isActiveAtMinute(18 * 60))

        val alwaysOn = com.example.data.CameraWhistleSchedule(enabled = true, startMinutes = 0, endMinutes = 0)
        org.junit.Assert.assertTrue(alwaysOn.isActiveAtMinute(3 * 60))
        org.junit.Assert.assertTrue(alwaysOn.isActiveAtMinute(15 * 60))

        val disabled = overnight.copy(enabled = false)
        org.junit.Assert.assertFalse(disabled.isActiveAtMinute(23 * 60))

        val settings = com.example.data.AppSettings(
            emergencyWhistleEnabled = true,
            perCameraWhistleSchedules = mapOf(1 to daytime, 2 to disabled)
        )
        org.junit.Assert.assertTrue(settings.shouldTriggerWhistle(1, 12 * 60))
        org.junit.Assert.assertFalse(settings.shouldTriggerWhistle(1, 23 * 60))
        org.junit.Assert.assertFalse(settings.shouldTriggerWhistle(2, 23 * 60))
        org.junit.Assert.assertTrue(settings.shouldTriggerWhistle(3, 14 * 60)) // Default 24h always active
        org.junit.Assert.assertTrue(settings.shouldTriggerWhistle(3, 23 * 60))
    }

    @Test
    fun `EmergencyWhistlePlayer synthesizeWhistlePcm generates loud multi-burst waveform`() {
        val pcm = com.example.ui.audio.EmergencyWhistlePlayer.synthesizeWhistlePcm()
        org.junit.Assert.assertTrue(pcm.size > 44100 * 3)
        val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
        org.junit.Assert.assertTrue("Peak amplitude should be strong (> 20000)", peak > 20000)
    }

    @Test
    fun `DahuaLightController supports Auto WhiteLed IR and Off modes across CGI configs`() {
        val baseUrl = "http://192.168.1.108:80"
        val lightingV2Raw = """
            table.Lighting_V2[0][0][0].Mode=Auto
            table.Lighting_V2[0][0][0].LightType=Infrared
            table.Lighting_V2[0][0][0].MiddleLight[0].Light=80
        """.trimIndent()

        val autoUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 1,
            mode = com.example.data.CameraLightMode.AUTO
        )
        org.junit.Assert.assertTrue(autoUrls.any { it.contains("LightType=SmartLight") && it.contains("Mode=Auto") })

        val offUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 1,
            mode = com.example.data.CameraLightMode.OFF
        )
        org.junit.Assert.assertTrue(offUrls.any { it.contains("Mode=Off") && it.contains("MiddleLight[0].Light=0") })

        val irDynamicUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 1,
            mode = com.example.data.CameraLightMode.IR_NIGHT_VISION
        )
        org.junit.Assert.assertTrue(irDynamicUrls.any { it.contains("LightType=Infrared") && it.contains("Mode=Manual") })

        val irStaticUrls = com.example.data.DahuaLightController.buildStaticLightUrls(
            baseUrl = baseUrl,
            channel = 1,
            mode = com.example.data.CameraLightMode.IR_NIGHT_VISION
        )
        org.junit.Assert.assertTrue(irStaticUrls.any { it.contains("VideoInDayNight[0][0].Mode=BlackWhite") })
        org.junit.Assert.assertTrue(irStaticUrls.any { it.contains("LightType=Infrared") && it.contains("Mode=Manual") })

        val whiteAutoUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 1,
            mode = com.example.data.CameraLightMode.WHITE_LED_AUTO
        )
        org.junit.Assert.assertTrue(whiteAutoUrls.any { it.contains("LightType=WhiteLight") && it.contains("Mode=Auto") })

        val irAutoUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 1,
            mode = com.example.data.CameraLightMode.IR_AUTO
        )
        org.junit.Assert.assertTrue(irAutoUrls.any { it.contains("LightType=Infrared") && it.contains("Mode=Auto") })

        val irDisableUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 1,
            mode = com.example.data.CameraLightMode.IR_DISABLE
        )
        org.junit.Assert.assertTrue(
            irDisableUrls.any {
                it.contains("LightType=Infrared") &&
                    it.contains("Mode=Off") &&
                    it.contains("MiddleLight[0].Light=0")
            }
        )

        val intelligentUrls = com.example.data.DahuaLightController.buildDynamicSetConfigUrls(
            baseUrl = baseUrl,
            configName = "Lighting_V2",
            rawBody = lightingV2Raw,
            channel = 1,
            mode = com.example.data.CameraLightMode.INTELLIGENT
        )
        org.junit.Assert.assertTrue(intelligentUrls.any { it.contains("LightType=SmartLight") })
        org.junit.Assert.assertTrue(
            com.example.data.DahuaLightController.buildStaticLightUrls(
                baseUrl = baseUrl,
                channel = 1,
                mode = com.example.data.CameraLightMode.INTELLIGENT
            ).any { it.contains("LightType=SmartLight") || it.contains("Mode=Smart") }
        )
        org.junit.Assert.assertFalse(com.example.data.AppSettings().pinQuadMenu)
    }

    @Test
    fun `verifyDvrCredentialPassword validates saved DVR password strictly before edit or delete`() {
        org.junit.Assert.assertTrue(
            com.example.ui.components.verifyDvrCredentialPassword("Dahua@2026", "Dahua@2026")
        )
        org.junit.Assert.assertFalse(
            com.example.ui.components.verifyDvrCredentialPassword("wrong", "Dahua@2026")
        )
        org.junit.Assert.assertFalse(
            com.example.ui.components.verifyDvrCredentialPassword("", "Dahua@2026")
        )
        org.junit.Assert.assertTrue(
            com.example.ui.components.verifyDvrCredentialPassword("", "")
        )
    }

    @Test
    fun `AppSettings defaults block general insect motion and apply 60s alert cooldown`() {
        val defaults = com.example.data.AppSettings()
        org.junit.Assert.assertFalse(defaults.detectGeneralMotion)
        org.junit.Assert.assertTrue(defaults.filterBriefGeneralMotion)
        assertEquals(com.example.data.MotionSensitivity.MEDIUM, defaults.motionSensitivity)
        assertEquals(60, defaults.alertCooldownSeconds)
        assertEquals(5, defaults.pollIntervalSeconds)
        org.junit.Assert.assertFalse(defaults.isChannelMotionMuted(1))

        val mutedCh2 = defaults.copy(mutedMotionChannels = setOf(2, 4))
        org.junit.Assert.assertFalse(mutedCh2.isChannelMotionMuted(1))
        org.junit.Assert.assertTrue(mutedCh2.isChannelMotionMuted(2))
        org.junit.Assert.assertTrue(mutedCh2.isChannelMotionMuted(4))
    }

    @Test
    fun `MotionSensitivity maps slider steps, poll confirmation thresholds, and Dahua CGI MotionDetect configs`() {
        assertEquals(
            com.example.data.MotionSensitivity.LOW,
            com.example.data.MotionSensitivity.fromSliderValue(0f)
        )
        assertEquals(
            com.example.data.MotionSensitivity.MEDIUM,
            com.example.data.MotionSensitivity.fromSliderValue(1f)
        )
        assertEquals(
            com.example.data.MotionSensitivity.HIGH,
            com.example.data.MotionSensitivity.fromSliderValue(2f)
        )
        assertEquals(
            com.example.data.MotionSensitivity.LOW,
            com.example.data.MotionSensitivity.fromSliderValue(-1f)
        )
        assertEquals(
            com.example.data.MotionSensitivity.HIGH,
            com.example.data.MotionSensitivity.fromSliderValue(5f)
        )

        // Strict filtering on LOW: 3 polls for general motion, 2 for animal, 1 for human/vehicle
        assertEquals(
            3,
            com.example.data.MotionSensitivity.LOW.requiredPollsFor(
                com.example.data.MotionDetectionCategory.GENERAL,
                filterBriefGeneralMotion = true
            )
        )
        assertEquals(
            2,
            com.example.data.MotionSensitivity.LOW.requiredPollsFor(
                com.example.data.MotionDetectionCategory.ANIMAL,
                filterBriefGeneralMotion = true
            )
        )
        assertEquals(
            1,
            com.example.data.MotionSensitivity.LOW.requiredPollsFor(
                com.example.data.MotionDetectionCategory.HUMAN,
                filterBriefGeneralMotion = true
            )
        )
        assertEquals(
            2,
            com.example.data.MotionSensitivity.MEDIUM.requiredPollsFor(
                com.example.data.MotionDetectionCategory.GENERAL,
                filterBriefGeneralMotion = true
            )
        )
        assertEquals(
            1,
            com.example.data.MotionSensitivity.HIGH.requiredPollsFor(
                com.example.data.MotionDetectionCategory.GENERAL,
                filterBriefGeneralMotion = false
            )
        )

        val rawMotionDetect = """
            table.MotionDetect[0].Enable=true
            table.MotionDetect[0].Level=5
            table.MotionDetect[0].MotionDetectWindow[0].Sensitive=5
            table.MotionDetect[0].MotionDetectWindow[0].Threshold=10
            table.MotionDetect[1].Sensitivity=5
        """.trimIndent()

        val lowUrls = DahuaDvrRepository.buildMotionSensitivityUrls(
            baseUrl = "http://192.168.1.108:80",
            rawMotionDetectConfig = rawMotionDetect,
            sensitivity = com.example.data.MotionSensitivity.LOW
        )
        org.junit.Assert.assertTrue(
            lowUrls.any {
                it.contains("MotionDetect[0].Level=2") &&
                    it.contains("MotionDetect[0].MotionDetectWindow[0].Sensitive=2") &&
                    it.contains("MotionDetect[0].MotionDetectWindow[0].Threshold=35") &&
                    it.contains("MotionDetect[1].Sensitivity=2")
            }
        )
    }
}
