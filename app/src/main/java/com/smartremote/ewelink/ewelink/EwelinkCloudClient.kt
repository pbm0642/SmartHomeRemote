package com.smartremote.ewelink.ewelink

import android.util.Base64
import com.smartremote.ewelink.data.CloudConfig
import com.smartremote.ewelink.data.DeviceIconType
import com.smartremote.ewelink.data.SmartDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class EwelinkCloudClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val random = SecureRandom()

    data class LoginResult(
        val config: CloudConfig
    )

    fun hostForRegion(region: String): String {
        return when (region.lowercase()) {
            "cn" -> "https://cn-apia.coolkit.cn"
            "as" -> "https://as-apia.coolkit.cc"
            "us" -> "https://us-apia.coolkit.cc"
            "eu" -> "https://eu-apia.coolkit.cc"
            else -> "https://cn-apia.coolkit.cn"
        }
    }

    fun buildOAuthLoginUrl(
        appId: String,
        appSecret: String,
        redirectUrl: String
    ): String {
        val cleanAppId = appId.trim()
        val cleanSecret = appSecret.trim()
        val cleanRedirect = redirectUrl.trim()
        val seq = System.currentTimeMillis().toString()
        val nonce = generateNonce()
        val state = generateNonce()
        val sign = hmacSha256Base64("${cleanAppId}_$seq", cleanSecret)
        val encodedSign = URLEncoder.encode(sign, "UTF-8")
        val encodedRedirect = URLEncoder.encode(cleanRedirect, "UTF-8")
        return "https://c2ccdn.coolkit.cc/oauth/index.html" +
            "?clientId=$cleanAppId" +
            "&seq=$seq" +
            "&authorization=$encodedSign" +
            "&redirectUrl=$encodedRedirect" +
            "&grantType=authorization_code" +
            "&state=$state" +
            "&nonce=$nonce"
    }

    suspend fun exchangeOAuthToken(
        region: String,
        code: String,
        redirectUrl: String,
        appId: String,
        appSecret: String
    ): Result<LoginResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAppId = appId.trim()
            val cleanSecret = appSecret.trim()
            val cleanRedirect = redirectUrl.trim()
            val cleanCode = code.trim()
            if (cleanCode.isEmpty()) {
                throw IllegalArgumentException("未获取到授权码 (code)")
            }

            val body = JSONObject().apply {
                put("code", cleanCode)
                put("redirectUrl", cleanRedirect)
                put("grantType", "authorization_code")
            }.toString()

            val nonce = generateNonce()
            val sign = hmacSha256Base64(body, cleanSecret)
            val url = "${hostForRegion(region)}/v2/user/oauth/token"

            val request = Request.Builder()
                .url(url)
                .addHeader("X-CK-Appid", cleanAppId)
                .addHeader("X-CK-Nonce", nonce)
                .addHeader("Authorization", "Sign $sign")
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .post(body.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrNull()
                    ?: throw IllegalStateException("换取令牌响应异常 (${resp.code})")

                val error = obj.optInt("error", -1)
                val data = obj.optJSONObject("data")
                if (error != 0 || data == null) {
                    val msg = obj.optString("msg", "未知错误")
                    throw IllegalStateException("OAuth 授权失败 [$error]: $msg")
                }

                val accessToken = data.optString("accessToken")
                    .ifBlank { data.optString("at") }
                val refreshToken = data.optString("refreshToken")
                    .ifBlank { data.optString("rt") }
                if (accessToken.isBlank()) {
                    throw IllegalStateException("未获取到 accessToken")
                }

                LoginResult(
                    config = CloudConfig(
                        region = region,
                        account = "OAuth 已授权",
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        appId = cleanAppId,
                        appSecret = cleanSecret,
                        redirectUrl = cleanRedirect
                    )
                )
            }
        }
    }

    suspend fun loginWithOAuthCredentials(
        account: String,
        countryCode: String,
        password: String,
        appId: String,
        appSecret: String,
        redirectUrl: String
    ): Result<LoginResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAppId = appId.trim()
            val cleanSecret = appSecret.trim()
            val cleanRedirect = redirectUrl.trim()
            val cleanAccount = account.trim()
            val cleanCode = countryCode.trim().ifEmpty { "+86" }
            if (cleanAppId.isEmpty() || cleanSecret.isEmpty() || cleanRedirect.isEmpty()) {
                throw IllegalArgumentException("请先填写 APPID、APP SECRET 和跳转地址")
            }
            if (cleanAccount.isEmpty() || password.isEmpty()) {
                throw IllegalArgumentException("请输入易微联手机号/邮箱和密码")
            }

            val seq = System.currentTimeMillis().toString()
            val nonce = generateNonce()
            val state = generateNonce()
            val sign = hmacSha256Base64("${cleanAppId}_$seq", cleanSecret)

            val body = JSONObject().apply {
                put("password", password)
                put("clientId", cleanAppId)
                put("state", state)
                put("redirectUrl", cleanRedirect)
                put("authorization", "Sign $sign")
                put("nonce", nonce)
                put("seq", seq)
                put("grantType", "authorization_code")
                if (cleanAccount.contains("@")) {
                    put("email", cleanAccount)
                } else {
                    val fullPhone = if (cleanAccount.startsWith("+")) cleanAccount else "$cleanCode$cleanAccount"
                    put("phoneNumber", fullPhone)
                }
            }.toString()

            val request = Request.Builder()
                .url("https://apia.coolkit.cn/v2/user/oauth/code")
                .addHeader("X-CK-Appid", cleanAppId)
                .addHeader("X-CK-Nonce", nonce)
                .addHeader("X-CK-Seq", seq)
                .addHeader("Authorization", "Sign $sign")
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .post(body.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val (code, region) = httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrNull()
                    ?: throw IllegalStateException("获取授权码响应异常 (${resp.code})")
                val error = obj.optInt("error", -1)
                val data = obj.optJSONObject("data")
                if (error != 0 || data == null) {
                    val msg = obj.optString("msg", "未知错误")
                    throw IllegalStateException("OAuth 登录失败 [$error]: $msg")
                }
                val authCode = data.optString("code")
                if (authCode.isBlank()) {
                    throw IllegalStateException("未获取到授权码 (code)")
                }
                val authRegion = data.optString("region").ifBlank { "cn" }
                authCode to authRegion
            }

            val tokenResult = exchangeOAuthToken(
                region = region,
                code = code,
                redirectUrl = cleanRedirect,
                appId = cleanAppId,
                appSecret = cleanSecret
            ).getOrThrow()

            LoginResult(
                config = tokenResult.config.copy(
                    account = cleanAccount,
                    countryCode = cleanCode
                )
            )
        }
    }

    suspend fun login(
        region: String,
        account: String,
        countryCode: String,
        password: String,
        appId: String,
        appSecret: String
    ): Result<LoginResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAppId = appId.trim()
            val cleanSecret = appSecret.trim()
            if (cleanAppId.isEmpty() || cleanSecret.isEmpty()) {
                throw IllegalArgumentException(
                    "请先填写易微联开放平台 AppID 和 AppSecret（在 dev.ewelink.cc 免费创建应用获取），或在局域网页面直接通过 LAN 模式控制"
                )
            }
            val cleanAccount = account.trim()
            if (cleanAccount.isEmpty() || password.isEmpty()) {
                throw IllegalArgumentException("请输入易微联账号和密码")
            }

            performLogin(
                region = region,
                account = cleanAccount,
                countryCode = countryCode.trim().ifEmpty { "+86" },
                password = password,
                appId = cleanAppId,
                appSecret = cleanSecret,
                allowRegionRedirect = true
            )
        }
    }

    private fun performLogin(
        region: String,
        account: String,
        countryCode: String,
        password: String,
        appId: String,
        appSecret: String,
        allowRegionRedirect: Boolean
    ): LoginResult {
        val body = JSONObject().apply {
            put("countryCode", countryCode)
            if (account.contains("@")) {
                put("email", account)
            } else {
                put("phoneNumber", account)
            }
            put("password", password)
            put("lang", "zh")
        }.toString()

        val nonce = generateNonce()
        val sign = hmacSha256Base64(body, appSecret)
        val url = "${hostForRegion(region)}/v2/user/login"

        val request = Request.Builder()
            .url(url)
            .addHeader("X-CK-Appid", appId)
            .addHeader("X-CK-Nonce", nonce)
            .addHeader("Authorization", "Sign $sign")
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .post(body.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            val obj = runCatching { JSONObject(raw) }.getOrNull()
                ?: throw IllegalStateException("云端响应异常 (${resp.code})")

            val error = obj.optInt("error", -1)
            val data = obj.optJSONObject("data")

            if (error == 10004 && allowRegionRedirect) {
                val targetRegion = data?.optString("region")?.takeIf { it.isNotBlank() }
                if (targetRegion != null && targetRegion != region) {
                    return performLogin(
                        region = targetRegion,
                        account = account,
                        countryCode = countryCode,
                        password = password,
                        appId = appId,
                        appSecret = appSecret,
                        allowRegionRedirect = false
                    )
                }
            }

            if (error != 0 || data == null) {
                val msg = obj.optString("msg", "未知错误")
                val hint = if (error == 400 || error == 401 || msg.contains("appid", true)) {
                    "（请核对 AppID / AppSecret 是否在 dev.ewelink.cc 有效）"
                } else {
                    ""
                }
                throw IllegalStateException("登录失败 [$error]: $msg$hint")
            }

            val at = data.optString("at")
            val userObj = data.optJSONObject("user")
            val apiKey = userObj?.optString("apikey").orEmpty()
            if (at.isBlank()) {
                throw IllegalStateException("未获取到登录令牌 (at)")
            }

            return LoginResult(
                config = CloudConfig(
                    region = region,
                    account = account,
                    countryCode = countryCode,
                    accessToken = at,
                    apiKey = apiKey,
                    appId = appId,
                    appSecret = appSecret
                )
            )
        }
    }

    suspend fun fetchDevices(config: CloudConfig): Result<List<SmartDevice>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (config.accessToken.isBlank() || config.appId.isBlank()) {
                    throw IllegalStateException("请先登录易微联账号")
                }
                val url = "${hostForRegion(config.region)}/v2/device/thing?num=0"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("X-CK-Appid", config.appId)
                    .addHeader("X-CK-Nonce", generateNonce())
                    .addHeader("Authorization", "Bearer ${config.accessToken}")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val obj = runCatching { JSONObject(raw) }.getOrNull()
                        ?: throw IllegalStateException("拉取设备失败 (${resp.code})")
                    val error = obj.optInt("error", -1)
                    if (error != 0) {
                        throw IllegalStateException(
                            "同步设备失败 [$error]: ${obj.optString("msg", "请重新登录")}"
                        )
                    }
                    val thingList = obj.optJSONObject("data")?.optJSONArray("thingList")
                        ?: JSONArray()

                    buildList {
                        for (i in 0 until thingList.length()) {
                            val wrapper = thingList.optJSONObject(i) ?: continue
                            val item = wrapper.optJSONObject("itemData") ?: continue
                            val deviceId = item.optString("deviceid")
                            if (deviceId.isBlank()) continue

                            val name = item.optString("name", deviceId)
                            val uiid = item.optJSONObject("extra")?.optInt("uiid", 1) ?: 1
                            val params = item.optJSONObject("params")
                            val switchesArr = params?.optJSONArray("switches")
                            val channels = if (switchesArr != null && switchesArr.length() > 0) {
                                val count = channelCountForUiid(item, uiid, switchesArr.length())
                                List(count) { idx ->
                                    switchesArr.optJSONObject(idx)
                                        ?.optString("switch")
                                        .equals("on", ignoreCase = true)
                                }
                            } else {
                                emptyList()
                            }
                            val singleOn = params?.optString("switch")
                                .equals("on", ignoreCase = true)

                            add(
                                SmartDevice(
                                    deviceId = deviceId,
                                    name = name,
                                    deviceKey = item.optString("devicekey", ""),
                                    apiKey = item.optString("apikey", config.apiKey),
                                    isOn = if (channels.isNotEmpty()) channels.any { it } else singleOn,
                                    channels = channels,
                                    onlineCloud = item.optBoolean("online", false),
                                    lanIp = null,
                                    lanPort = 8081,
                                    iconType = inferIconType(name, uiid),
                                    uiid = uiid
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun setDeviceSwitch(
        config: CloudConfig,
        device: SmartDevice,
        targetOn: Boolean,
        channelIndex: Int? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (config.accessToken.isBlank() || config.appId.isBlank()) {
                throw IllegalStateException("未登录易微联云端账号")
            }

            val stateStr = if (targetOn) "on" else "off"
            val useSwitchesArray = device.channels.isNotEmpty() || channelIndex != null
            val paramsObj = if (useSwitchesArray) {
                val idx = channelIndex ?: 0
                val arr = JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("switch", stateStr)
                            put("outlet", idx)
                        }
                    )
                }
                JSONObject().put("switches", arr)
            } else {
                JSONObject().put("switch", stateStr)
            }

            val body = JSONObject().apply {
                put("type", 1)
                put("id", device.deviceId)
                put("params", paramsObj)
            }.toString()

            val url = "${hostForRegion(config.region)}/v2/device/thing/status"
            val request = Request.Builder()
                .url(url)
                .addHeader("X-CK-Appid", config.appId)
                .addHeader("X-CK-Nonce", generateNonce())
                .addHeader("Authorization", "Bearer ${config.accessToken}")
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .post(body.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrNull()
                    ?: throw IllegalStateException("云端控制失败 (${resp.code})")
                val error = obj.optInt("error", -1)
                if (error != 0) {
                    throw IllegalStateException("云端控制失败 [$error]: ${obj.optString("msg")}")
                }
            }
        }
    }

    private fun channelCountForUiid(item: JSONObject, uiid: Int, rawCount: Int): Int {
        return when (uiid) {
            1, 5, 6, 14, 15, 22, 32, 36, 44, 59, 77, 78, 103, 104, 138, 160, 190, 209 -> 1
            2, 7, 139, 141, 161, 210 -> minOf(2, rawCount)
            3, 8, 140, 162, 211 -> minOf(3, rawCount)
            4, 9, 126, 163, 212 -> minOf(4, rawCount)
            else -> {
                val tagChannels = item.optJSONObject("tags")?.optJSONObject("ck_channel_name")
                if (tagChannels != null && tagChannels.length() > 0) {
                    tagChannels.length().coerceIn(1, rawCount)
                } else {
                    rawCount
                }
            }
        }
    }

    private fun inferIconType(name: String, uiid: Int): DeviceIconType {
        return when {
            name.contains("灯") || uiid in setOf(22, 36, 44, 59, 103, 104) -> DeviceIconType.LIGHT
            name.contains("插") || name.contains("网") || uiid in setOf(1, 5, 32) -> DeviceIconType.SOCKET
            name.contains("开关") || name.contains("充") || uiid in setOf(2, 3, 4, 7, 8, 9, 14) -> DeviceIconType.SWITCH
            else -> DeviceIconType.SWITCH
        }
    }

    private fun hmacSha256Base64(data: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val rawHmac = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(rawHmac, Base64.NO_WRAP)
    }

    private fun generateNonce(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        return buildString(8) {
            repeat(8) {
                append(chars[random.nextInt(chars.length)])
            }
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
