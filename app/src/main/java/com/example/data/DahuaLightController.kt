package com.example.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

object DahuaLightController {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val CONFIG_NAMES = listOf(
        "Lighting_V2",
        "Lighting",
        "VideoInIllumination",
        "VideoInDayNight",
        "WhiteLight",
        "CoaxLight"
    )

    fun setCameraLight(
        client: OkHttpClient,
        config: DvrConnectionConfig,
        channel: Int,
        enabled: Boolean
    ): Boolean {
        return setCameraLightMode(
            client = client,
            config = config,
            channel = channel,
            mode = if (enabled) CameraLightMode.WHITE_LED_ON else CameraLightMode.IR_NIGHT_VISION
        )
    }

    fun setCameraLightMode(
        client: OkHttpClient,
        config: DvrConnectionConfig,
        channel: Int,
        mode: CameraLightMode
    ): Boolean {
        val baseUrl = config.buildHttpBaseUrl()

        // 1. Dynamic CGI getConfig probe -> exact setConfig matching this DVR's schema
        for (configName in CONFIG_NAMES) {
            val getUrl = "$baseUrl/cgi-bin/configManager.cgi?action=getConfig&name=$configName"
            val rawConfig = executeGet(client, getUrl) ?: continue
            val dynamicUrls = buildDynamicSetConfigUrls(
                baseUrl = baseUrl,
                configName = configName,
                rawBody = rawConfig,
                channel = channel,
                mode = mode
            )
            for (url in dynamicUrls) {
                if (executeGet(client, url) != null) {
                    return true
                }
            }
        }

        // 2. Direct CGI fallbacks (coaxControlIO + common Lighting / DayNight profiles)
        for (url in buildStaticLightUrls(baseUrl, channel, mode)) {
            if (executeGet(client, url) != null) {
                return true
            }
        }

        // 3. Modern Dahua XVR/NVR Web3.0 /RPC2 JSON-RPC fallback
        return tryRpc2LightControl(
            client = client,
            baseUrl = baseUrl,
            username = config.username,
            password = config.password,
            channel = channel,
            mode = mode
        )
    }

    internal fun buildDynamicSetConfigUrls(
        baseUrl: String,
        configName: String,
        rawBody: String,
        channel: Int,
        enabled: Boolean
    ): List<String> = buildDynamicSetConfigUrls(
        baseUrl = baseUrl,
        configName = configName,
        rawBody = rawBody,
        channel = channel,
        mode = if (enabled) CameraLightMode.WHITE_LED_ON else CameraLightMode.IR_NIGHT_VISION
    )

    internal fun buildDynamicSetConfigUrls(
        baseUrl: String,
        configName: String,
        rawBody: String,
        channel: Int,
        mode: CameraLightMode
    ): List<String> {
        val zeroBased = (channel - 1).coerceAtLeast(0)
        // Match lines like table.Lighting_V2[0][1][0].LightType=Infrared
        val chRegex = Regex("""table\.($configName\[(?:$zeroBased|$channel)][^\.=]*)\.([^\s=]+)=""")
        val prefixProps = linkedMapOf<String, MutableSet<String>>()
        rawBody.lineSequence().forEach { line ->
            val match = chRegex.find(line.trim()) ?: return@forEach
            val path = match.groupValues[1]
            val prop = match.groupValues[2]
            prefixProps.getOrPut(path) { linkedSetOf() }.add(prop)
        }
        if (prefixProps.isEmpty()) return emptyList()

        val urls = mutableListOf<String>()

        fun buildBatchUrl(paramBuilder: (path: String, props: Set<String>) -> List<String>): String? {
            val pairs = mutableListOf<String>()
            prefixProps.forEach { (path, props) ->
                pairs += paramBuilder(path, props)
            }
            if (pairs.isEmpty()) return null
            return "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&${pairs.joinToString("&")}"
        }

        val hasLightType = prefixProps.values.any { "LightType" in it }
        val hasMode = prefixProps.values.any { "Mode" in it }
        val hasWorkMode = prefixProps.values.any { "WorkMode" in it }
        val hasEnable = prefixProps.values.any { "Enable" in it }
        val hasMiddleLight = prefixProps.values.any { props -> props.any { it.contains("MiddleLight") } }

        if (configName.equals("VideoInDayNight", ignoreCase = true) && hasMode) {
            val modes = when (mode) {
                CameraLightMode.WHITE_LED_ON -> listOf("Color", "WhiteLight")
                CameraLightMode.IR_NIGHT_VISION -> listOf("BlackWhite", "Infrared")
                CameraLightMode.INTELLIGENT, CameraLightMode.AUTO -> listOf("Auto")
                CameraLightMode.OFF -> listOf("Color", "Off")
            }
            modes.forEach { modeVal ->
                buildBatchUrl { path, props ->
                    if ("Mode" in props) listOf("$path.Mode=$modeVal") else emptyList()
                }?.let(urls::add)
            }
        }

        if (hasLightType) {
            val lightTypes = when (mode) {
                CameraLightMode.WHITE_LED_ON -> listOf("WhiteLight")
                CameraLightMode.IR_NIGHT_VISION -> listOf("Infrared")
                CameraLightMode.INTELLIGENT -> listOf("SmartLight", "Mix", "DoubleLight", "Infrared")
                CameraLightMode.AUTO -> listOf("SmartLight", "Infrared", "Auto")
                CameraLightMode.OFF -> listOf("Infrared")
            }
            val targetModes = when (mode) {
                CameraLightMode.WHITE_LED_ON -> listOf("Manual", "ForceOn", "Auto")
                CameraLightMode.IR_NIGHT_VISION -> listOf("Manual", "Auto", "ForceOn")
                CameraLightMode.INTELLIGENT -> listOf("Auto", "Smart", "Intelligent")
                CameraLightMode.AUTO -> listOf("Auto")
                CameraLightMode.OFF -> listOf("Off")
            }
            if (hasMode) {
                lightTypes.forEach { lightType ->
                    targetModes.forEach { modeVal ->
                        buildBatchUrl { path, props ->
                            buildList {
                                if ("LightType" in props) add("$path.LightType=$lightType")
                                if ("Mode" in props) add("$path.Mode=$modeVal")
                                if (hasMiddleLight && props.any { it.contains("MiddleLight") }) {
                                    when (mode) {
                                        CameraLightMode.WHITE_LED_ON -> add("$path.MiddleLight[0].Light=100")
                                        CameraLightMode.OFF -> add("$path.MiddleLight[0].Light=0")
                                        else -> {}
                                    }
                                }
                            }
                        }?.let(urls::add)
                    }
                }
            }
            lightTypes.forEach { lightType ->
                buildBatchUrl { path, props ->
                    if ("LightType" in props) listOf("$path.LightType=$lightType") else emptyList()
                }?.let(urls::add)
            }
        }

        if (hasMode && !configName.equals("VideoInDayNight", ignoreCase = true)) {
            val modes = when (mode) {
                CameraLightMode.WHITE_LED_ON -> listOf("Manual", "ForceOn", "WhiteLight", "On")
                CameraLightMode.IR_NIGHT_VISION -> listOf("Manual", "Infrared", "Auto", "ForceOn")
                CameraLightMode.INTELLIGENT -> listOf("Smart", "Auto", "Intelligent")
                CameraLightMode.AUTO -> listOf("Auto", "Smart")
                CameraLightMode.OFF -> listOf("Off")
            }
            modes.forEach { modeVal ->
                buildBatchUrl { path, props ->
                    buildList {
                        if ("Mode" in props) add("$path.Mode=$modeVal")
                        if (hasMiddleLight && props.any { it.contains("MiddleLight") }) {
                            when (mode) {
                                CameraLightMode.WHITE_LED_ON -> add("$path.MiddleLight[0].Light=100")
                                CameraLightMode.OFF -> add("$path.MiddleLight[0].Light=0")
                                else -> {}
                            }
                        }
                    }
                }?.let(urls::add)
            }
        }

        if (hasWorkMode || hasEnable) {
            val workModes = when (mode) {
                CameraLightMode.WHITE_LED_ON -> listOf("Manual", "ForceOn", "WhiteLight")
                CameraLightMode.IR_NIGHT_VISION -> listOf("Infrared", "Off", "Manual")
                CameraLightMode.INTELLIGENT -> listOf("Smart", "Auto")
                CameraLightMode.AUTO -> listOf("Auto")
                CameraLightMode.OFF -> listOf("Off")
            }
            val enableVal = if (mode == CameraLightMode.OFF) "false" else "true"
            workModes.forEach { wm ->
                buildBatchUrl { path, props ->
                    buildList {
                        if ("WorkMode" in props) add("$path.WorkMode=$wm")
                        if ("Enable" in props) add("$path.Enable=$enableVal")
                    }
                }?.let(urls::add)
            }
        }

        return urls.distinct()
    }

    internal fun buildStaticLightUrls(
        baseUrl: String,
        channel: Int,
        enabled: Boolean
    ): List<String> = buildStaticLightUrls(
        baseUrl = baseUrl,
        channel = channel,
        mode = if (enabled) CameraLightMode.WHITE_LED_ON else CameraLightMode.IR_NIGHT_VISION
    )

    internal fun buildStaticLightUrls(
        baseUrl: String,
        channel: Int,
        mode: CameraLightMode
    ): List<String> {
        val zeroBased = (channel - 1).coerceAtLeast(0)
        return when (mode) {
            CameraLightMode.WHITE_LED_ON -> listOf(
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=1",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$zeroBased&info[0].Type=1&info[0].IO=1",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=2&info[0].IO=1",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].LightType=WhiteLight&Lighting_V2[$zeroBased][0][0].Mode=Manual&Lighting_V2[$zeroBased][1][0].LightType=WhiteLight&Lighting_V2[$zeroBased][1][0].Mode=Manual&Lighting_V2[$zeroBased][2][0].LightType=WhiteLight&Lighting_V2[$zeroBased][2][0].Mode=Manual",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].Mode=ForceOn&Lighting_V2[$zeroBased][1][0].Mode=ForceOn",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Manual&Lighting[$zeroBased][1].Mode=Manual&Lighting[$zeroBased][2].Mode=Manual",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Manual&Lighting[$zeroBased][0].MiddleLight[0].Light=100",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&VideoInDayNight[$zeroBased][0].Mode=Color&VideoInDayNight[$zeroBased][1].Mode=Color",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&WhiteLight[$zeroBased].WorkMode=Manual"
            )

            CameraLightMode.IR_NIGHT_VISION -> listOf(
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=2",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=0",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$zeroBased&info[0].Type=1&info[0].IO=2",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=2&info[0].IO=2",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].LightType=Infrared&Lighting_V2[$zeroBased][0][0].Mode=Auto&Lighting_V2[$zeroBased][1][0].LightType=Infrared&Lighting_V2[$zeroBased][1][0].Mode=Auto&Lighting_V2[$zeroBased][2][0].LightType=Infrared&Lighting_V2[$zeroBased][2][0].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].LightType=Infrared&Lighting_V2[$zeroBased][0][0].Mode=Manual&Lighting_V2[$zeroBased][1][0].LightType=Infrared&Lighting_V2[$zeroBased][1][0].Mode=Manual",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&VideoInDayNight[$zeroBased][0].Mode=BlackWhite&VideoInDayNight[$zeroBased][1].Mode=BlackWhite",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Off&Lighting[$zeroBased][1].Mode=Off&Lighting[$zeroBased][2].Mode=Off",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&WhiteLight[$zeroBased].WorkMode=Off"
            )

            CameraLightMode.INTELLIGENT -> listOf(
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].LightType=SmartLight&Lighting_V2[$zeroBased][0][0].Mode=Auto&Lighting_V2[$zeroBased][1][0].LightType=SmartLight&Lighting_V2[$zeroBased][1][0].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].LightType=Mix&Lighting_V2[$zeroBased][0][0].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Smart&Lighting[$zeroBased][1].Mode=Smart",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Auto&Lighting[$zeroBased][1].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&VideoInDayNight[$zeroBased][0].Mode=Auto&VideoInDayNight[$zeroBased][1].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&WhiteLight[$zeroBased].WorkMode=Smart",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=0"
            )

            CameraLightMode.AUTO -> listOf(
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].LightType=SmartLight&Lighting_V2[$zeroBased][0][0].Mode=Auto&Lighting_V2[$zeroBased][1][0].LightType=SmartLight&Lighting_V2[$zeroBased][1][0].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].LightType=Infrared&Lighting_V2[$zeroBased][0][0].Mode=Auto&Lighting_V2[$zeroBased][1][0].LightType=Infrared&Lighting_V2[$zeroBased][1][0].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Auto&Lighting[$zeroBased][1].Mode=Auto&Lighting[$zeroBased][2].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&VideoInDayNight[$zeroBased][0].Mode=Auto&VideoInDayNight[$zeroBased][1].Mode=Auto",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&WhiteLight[$zeroBased].WorkMode=Auto",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=0"
            )

            CameraLightMode.OFF -> listOf(
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting_V2[$zeroBased][0][0].Mode=Off&Lighting_V2[$zeroBased][1][0].Mode=Off&Lighting_V2[$zeroBased][2][0].Mode=Off",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&Lighting[$zeroBased][0].Mode=Off&Lighting[$zeroBased][1].Mode=Off&Lighting[$zeroBased][2].Mode=Off",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&VideoInDayNight[$zeroBased][0].Mode=Color&VideoInDayNight[$zeroBased][1].Mode=Color",
                "$baseUrl/cgi-bin/configManager.cgi?action=setConfig&WhiteLight[$zeroBased].WorkMode=Off",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=2",
                "$baseUrl/cgi-bin/coaxControlIO.cgi?action=control&channel=$channel&info[0].Type=1&info[0].IO=0"
            )
        }
    }

    private fun tryRpc2LightControl(
        client: OkHttpClient,
        baseUrl: String,
        username: String,
        password: String,
        channel: Int,
        mode: CameraLightMode
    ): Boolean {
        val loginUrl = "$baseUrl/RPC2_Login"
        val rpcUrl = "$baseUrl/RPC2"
        val challengeReq = JSONObject().apply {
            put("method", "global.login")
            put("params", JSONObject().apply {
                put("userName", username)
                put("password", "")
                put("clientType", "Web3.0")
            })
            put("id", 1)
        }
        val challengeResp = executePostJson(client, loginUrl, challengeReq) ?: return false
        val sessionId = challengeResp.optInt("session", 0)
        val params = challengeResp.optJSONObject("params") ?: return false
        val realm = params.optString("realm")
        val random = params.optString("random")
        if (sessionId == 0 || realm.isEmpty() || random.isEmpty()) return false

        val passHash = md5Upper("$username:$realm:$password")
        val finalHash = md5Upper("$username:$random:$passHash")
        val authReq = JSONObject().apply {
            put("method", "global.login")
            put("params", JSONObject().apply {
                put("userName", username)
                put("password", finalHash)
                put("clientType", "Web3.0")
                put("authorityType", "Default")
            })
            put("id", 2)
            put("session", sessionId)
        }
        val authResp = executePostJson(client, loginUrl, authReq)
        if (authResp?.optBoolean("result", false) != true) return false

        return try {
            val zeroBased = (channel - 1).coerceAtLeast(0)
            var requestId = 3

            // 1) Try RPC2 coaxControlIO.control for direct ON/OFF/IR commands
            if (mode != CameraLightMode.AUTO && mode != CameraLightMode.INTELLIGENT) {
                val ioCandidates = when (mode) {
                    CameraLightMode.WHITE_LED_ON -> listOf(1)
                    CameraLightMode.IR_NIGHT_VISION, CameraLightMode.OFF -> listOf(2, 0)
                    CameraLightMode.AUTO, CameraLightMode.INTELLIGENT -> emptyList()
                }
                val chCandidates = listOf(zeroBased, channel)
                for (ch in chCandidates) {
                    for (io in ioCandidates) {
                        val coaxReq = JSONObject().apply {
                            put("method", "coaxControlIO.control")
                            put("params", JSONObject().apply {
                                put("channel", ch)
                                put("info", JSONArray().put(JSONObject().apply {
                                    put("Type", 1)
                                    put("IO", io)
                                }))
                            })
                            put("id", requestId++)
                            put("session", sessionId)
                        }
                        val coaxResp = executePostJson(client, rpcUrl, coaxReq)
                        if (coaxResp?.optBoolean("result", false) == true && mode == CameraLightMode.WHITE_LED_ON) {
                            return true
                        }
                    }
                }
            }

            // 2) Try RPC2 configManager.getConfig -> setConfig on Lighting_V2 / Lighting / VideoInDayNight
            for (cfgName in listOf("Lighting_V2", "Lighting", "VideoInDayNight")) {
                val getReq = JSONObject().apply {
                    put("method", "configManager.getConfig")
                    put("params", JSONObject().put("name", cfgName))
                    put("id", requestId++)
                    put("session", sessionId)
                }
                val getResp = executePostJson(client, rpcUrl, getReq) ?: continue
                if (!getResp.optBoolean("result", false)) continue
                val table = getResp.optJSONObject("params")?.optJSONArray("table") ?: continue
                if (zeroBased >= table.length()) continue

                val channelNode = table.opt(zeroBased)
                val updated = updateRpc2LightingNode(channelNode, cfgName, mode)
                if (updated) {
                    val setReq = JSONObject().apply {
                        put("method", "configManager.setConfig")
                        put("params", JSONObject().apply {
                            put("name", cfgName)
                            put("table", table)
                            put("options", JSONArray())
                        })
                        put("id", requestId++)
                        put("session", sessionId)
                    }
                    val setResp = executePostJson(client, rpcUrl, setReq)
                    if (setResp?.optBoolean("result", false) == true) {
                        return true
                    }
                }
            }
            false
        } finally {
            val logoutReq = JSONObject().apply {
                put("method", "global.logout")
                put("params", JSONObject())
                put("id", 99)
                put("session", sessionId)
            }
            executePostJson(client, rpcUrl, logoutReq)
        }
    }

    private fun updateRpc2LightingNode(node: Any?, configName: String, mode: CameraLightMode): Boolean {
        return when (node) {
            is JSONArray -> {
                var modified = false
                for (i in 0 until node.length()) {
                    if (updateRpc2LightingNode(node.opt(i), configName, mode)) {
                        modified = true
                    }
                }
                modified
            }
            is JSONObject -> {
                var modified = false
                if (configName == "VideoInDayNight" && node.has("Mode")) {
                    val dayNightMode = when (mode) {
                        CameraLightMode.WHITE_LED_ON, CameraLightMode.OFF -> "Color"
                        CameraLightMode.IR_NIGHT_VISION -> "BlackWhite"
                        CameraLightMode.INTELLIGENT, CameraLightMode.AUTO -> "Auto"
                    }
                    node.put("Mode", dayNightMode)
                    modified = true
                } else {
                    if (node.has("LightType")) {
                        val lightType = when (mode) {
                            CameraLightMode.WHITE_LED_ON -> "WhiteLight"
                            CameraLightMode.IR_NIGHT_VISION, CameraLightMode.OFF -> "Infrared"
                            CameraLightMode.INTELLIGENT, CameraLightMode.AUTO -> "SmartLight"
                        }
                        node.put("LightType", lightType)
                        modified = true
                    }
                    if (node.has("Mode")) {
                        val targetMode = when (mode) {
                            CameraLightMode.WHITE_LED_ON -> "Manual"
                            CameraLightMode.IR_NIGHT_VISION -> if (node.has("LightType")) "Manual" else "Auto"
                            CameraLightMode.INTELLIGENT, CameraLightMode.AUTO -> "Auto"
                            CameraLightMode.OFF -> "Off"
                        }
                        node.put("Mode", targetMode)
                        modified = true
                    }
                }
                modified
            }
            else -> false
        }
    }

    private fun executeGet(client: OkHttpClient, url: String): String? {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful && !body.contains("Error", ignoreCase = true)) {
                    body
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun executePostJson(client: OkHttpClient, url: String, payload: JSONObject): JSONObject? {
        val body = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder().url(url).post(body).build()
        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null else JSONObject(raw)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun md5Upper(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02X".format(it) }
    }
}
