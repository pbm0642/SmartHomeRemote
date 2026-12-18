package com.smartremote.ewelink.data

enum class ControlMode(val label: String) {
    AUTO("自动"),
    LAN_ONLY("仅 LAN"),
    CLOUD_ONLY("仅云端")
}

enum class RemoteTransportMode(val label: String) {
    IR("红外"),
    LAN("LAN")
}

enum class DeviceIconType {
    LIGHT,
    SOCKET,
    SWITCH,
    GENERIC
}

data class SmartDevice(
    val deviceId: String,
    val name: String,
    val deviceKey: String = "",
    val apiKey: String = "",
    val isOn: Boolean = false,
    val channels: List<Boolean> = emptyList(),
    val onlineCloud: Boolean = false,
    val lanIp: String? = null,
    val lanPort: Int = 8081,
    val iconType: DeviceIconType = DeviceIconType.SWITCH,
    val roomName: String = "全部设备",
    val uiid: Int = 1
) {
    val isMultiChannel: Boolean
        get() = channels.size > 1

    val displayOn: Boolean
        get() = if (isMultiChannel) channels.any { it } else isOn
}

data class TvDevice(
    val name: String,
    val ip: String,
    val wsPort: Int = 8125,
    val width: Int = 1920,
    val height: Int = 1080,
    val mac: String = ""
)

data class CloudConfig(
    val region: String = "cn",
    val account: String = "",
    val countryCode: String = "+86",
    val accessToken: String = "",
    val refreshToken: String = "",
    val apiKey: String = "",
    val appId: String = "",
    val appSecret: String = "",
    val redirectUrl: String = "http://127.0.0.1:8000/redirectUrl"
) {
    val isLoggedIn: Boolean
        get() = accessToken.isNotBlank()
}
