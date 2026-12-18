package com.smartremote.ewelink.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("smart_home_remote_prefs", Context.MODE_PRIVATE)

    fun loadCloudConfig(): CloudConfig {
        val storedAppId = prefs.getString(KEY_APP_ID, null)?.takeIf { it.isNotBlank() }
        val storedSecret = prefs.getString(KEY_APP_SECRET, null)?.takeIf { it.isNotBlank() }
        val storedRedirect = prefs.getString(KEY_REDIRECT_URL, null)?.takeIf { it.isNotBlank() }
        return CloudConfig(
            region = prefs.getString(KEY_REGION, "cn") ?: "cn",
            account = prefs.getString(KEY_ACCOUNT, "") ?: "",
            countryCode = prefs.getString(KEY_COUNTRY_CODE, "+86") ?: "+86",
            accessToken = prefs.getString(KEY_ACCESS_TOKEN, "") ?: "",
            refreshToken = prefs.getString(KEY_REFRESH_TOKEN, "") ?: "",
            apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
            appId = storedAppId ?: DEFAULT_EWELINK_APP_ID,
            appSecret = storedSecret ?: DEFAULT_EWELINK_APP_SECRET,
            redirectUrl = storedRedirect ?: DEFAULT_EWELINK_REDIRECT_URL
        )
    }

    fun saveCloudConfig(config: CloudConfig) {
        prefs.edit()
            .putString(KEY_REGION, config.region)
            .putString(KEY_ACCOUNT, config.account)
            .putString(KEY_COUNTRY_CODE, config.countryCode)
            .putString(KEY_ACCESS_TOKEN, config.accessToken)
            .putString(KEY_REFRESH_TOKEN, config.refreshToken)
            .putString(KEY_API_KEY, config.apiKey)
            .putString(KEY_APP_ID, config.appId)
            .putString(KEY_APP_SECRET, config.appSecret)
            .putString(KEY_REDIRECT_URL, config.redirectUrl)
            .apply()
    }

    fun loadControlMode(): ControlMode {
        val raw = prefs.getString(KEY_CONTROL_MODE, ControlMode.AUTO.name)
        return ControlMode.entries.firstOrNull { it.name == raw } ?: ControlMode.AUTO
    }

    fun saveControlMode(mode: ControlMode) {
        prefs.edit().putString(KEY_CONTROL_MODE, mode.name).apply()
    }

    fun loadRemoteTransportMode(): RemoteTransportMode {
        val raw = prefs.getString(KEY_REMOTE_MODE, RemoteTransportMode.IR.name)
        return RemoteTransportMode.entries.firstOrNull { it.name == raw } ?: RemoteTransportMode.IR
    }

    fun saveRemoteTransportMode(mode: RemoteTransportMode) {
        prefs.edit().putString(KEY_REMOTE_MODE, mode.name).apply()
    }

    fun loadLastTv(): TvDevice? {
        val raw = prefs.getString(KEY_LAST_TV, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            TvDevice(
                name = obj.optString("name", "客厅电视"),
                ip = obj.getString("ip"),
                wsPort = obj.optInt("wsPort", 8125),
                width = obj.optInt("width", 1920),
                height = obj.optInt("height", 1080),
                mac = obj.optString("mac", "")
            )
        }.getOrNull()
    }

    fun saveLastTv(tv: TvDevice?) {
        if (tv == null) {
            prefs.edit().remove(KEY_LAST_TV).apply()
            return
        }
        val obj = JSONObject().apply {
            put("name", tv.name)
            put("ip", tv.ip)
            put("wsPort", tv.wsPort)
            put("width", tv.width)
            put("height", tv.height)
            put("mac", tv.mac)
        }
        prefs.edit().putString(KEY_LAST_TV, obj.toString()).apply()
    }

    fun loadDevices(): List<SmartDevice> {
        val raw = prefs.getString(KEY_DEVICES_JSON, null) ?: return emptyList()
        return parseDevicesJson(raw)
    }

    fun saveDevices(devices: List<SmartDevice>) {
        prefs.edit().putString(KEY_DEVICES_JSON, serializeDevicesJson(devices)).apply()
    }

    fun exportDevicesJson(devices: List<SmartDevice>): String = serializeDevicesJson(devices)

    fun importDevicesJson(json: String): List<SmartDevice> = parseDevicesJson(json)

    private fun serializeDevicesJson(devices: List<SmartDevice>): String {
        val arr = JSONArray()
        devices.forEach { d ->
            val obj = JSONObject().apply {
                put("deviceId", d.deviceId)
                put("name", d.name)
                put("deviceKey", d.deviceKey)
                put("apiKey", d.apiKey)
                put("isOn", d.isOn)
                put("channels", JSONArray(d.channels))
                put("onlineCloud", d.onlineCloud)
                put("lanIp", d.lanIp ?: JSONObject.NULL)
                put("lanPort", d.lanPort)
                put("iconType", d.iconType.name)
                put("roomName", d.roomName)
                put("uiid", d.uiid)
            }
            arr.put(obj)
        }
        return arr.toString(2)
    }

    private fun parseDevicesJson(raw: String): List<SmartDevice> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val chArr = obj.optJSONArray("channels")
                    val channels = if (chArr != null) {
                        List(chArr.length()) { idx -> chArr.optBoolean(idx, false) }
                    } else {
                        emptyList()
                    }
                    val iconRaw = obj.optString("iconType", DeviceIconType.SWITCH.name)
                    val iconType =
                        DeviceIconType.entries.firstOrNull { it.name == iconRaw }
                            ?: DeviceIconType.SWITCH
                    val ipRaw = obj.optString("lanIp", "").takeIf {
                        it.isNotBlank() && it != "null"
                    }
                    add(
                        SmartDevice(
                            deviceId = obj.getString("deviceId"),
                            name = obj.optString("name", obj.getString("deviceId")),
                            deviceKey = obj.optString("deviceKey", ""),
                            apiKey = obj.optString("apiKey", ""),
                            isOn = obj.optBoolean("isOn", false),
                            channels = channels,
                            onlineCloud = obj.optBoolean("onlineCloud", false),
                            lanIp = ipRaw,
                            lanPort = obj.optInt("lanPort", 8081),
                            iconType = iconType,
                            roomName = obj.optString("roomName", "全部设备"),
                            uiid = obj.optInt("uiid", 1)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_REGION = "cloud_region"
        private const val KEY_ACCOUNT = "cloud_account"
        private const val KEY_COUNTRY_CODE = "cloud_country_code"
        private const val KEY_ACCESS_TOKEN = "cloud_access_token"
        private const val KEY_REFRESH_TOKEN = "cloud_refresh_token"
        private const val KEY_API_KEY = "cloud_api_key"
        private const val KEY_APP_ID = "cloud_app_id"
        private const val KEY_APP_SECRET = "cloud_app_secret"
        private const val KEY_REDIRECT_URL = "cloud_redirect_url"
        private const val KEY_CONTROL_MODE = "control_mode"
        private const val KEY_REMOTE_MODE = "remote_transport_mode"
        private const val KEY_LAST_TV = "last_tv_json"
        private const val KEY_DEVICES_JSON = "devices_json"
    }
}
