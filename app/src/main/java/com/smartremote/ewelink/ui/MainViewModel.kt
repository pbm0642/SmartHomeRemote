package com.smartremote.ewelink.ui

import android.app.Application
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartremote.ewelink.data.AppPreferences
import com.smartremote.ewelink.data.CloudConfig
import com.smartremote.ewelink.data.ControlMode
import com.smartremote.ewelink.data.DeviceIconType
import com.smartremote.ewelink.data.RemoteTransportMode
import com.smartremote.ewelink.data.SmartDevice
import com.smartremote.ewelink.data.TvDevice
import com.smartremote.ewelink.ewelink.DiscoveredEwelinkDevice
import com.smartremote.ewelink.ewelink.EwelinkCloudClient
import com.smartremote.ewelink.ewelink.EwelinkLanClient
import com.smartremote.ewelink.remote.BytelloLanClient
import com.smartremote.ewelink.remote.BytelloNsdScanner
import com.smartremote.ewelink.remote.BytelloPinDecoder
import com.smartremote.ewelink.remote.CvteIrTransmitter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    REMOTE
}

enum class HomeTab {
    DEVICES,
    LAN,
    MINE
}

enum class RemoteKeyAction(val label: String, val irCode: Int, val androidKeyCode: Int) {
    POWER("电源", CvteIrTransmitter.IR_CODE_POWER, KeyEvent.KEYCODE_POWER),
    INPUT("信号源", CvteIrTransmitter.IR_CODE_INPUT, KeyEvent.KEYCODE_TV_INPUT),
    MUTE("静音", CvteIrTransmitter.IR_CODE_MUTE, KeyEvent.KEYCODE_VOLUME_MUTE),
    UP("上", CvteIrTransmitter.IR_CODE_UP, KeyEvent.KEYCODE_DPAD_UP),
    DOWN("下", CvteIrTransmitter.IR_CODE_DOWN, KeyEvent.KEYCODE_DPAD_DOWN),
    LEFT("左", CvteIrTransmitter.IR_CODE_LEFT, KeyEvent.KEYCODE_DPAD_LEFT),
    RIGHT("右", CvteIrTransmitter.IR_CODE_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT),
    OK("确定", CvteIrTransmitter.IR_CODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER),
    HOME("主页", CvteIrTransmitter.IR_CODE_HOME, KeyEvent.KEYCODE_HOME),
    BACK("返回", CvteIrTransmitter.IR_CODE_BACK, KeyEvent.KEYCODE_BACK),
    MENU("菜单", CvteIrTransmitter.IR_CODE_MENU, KeyEvent.KEYCODE_MENU),
    VOL_UP("音量+", CvteIrTransmitter.IR_CODE_V_ADD, KeyEvent.KEYCODE_VOLUME_UP),
    VOL_DOWN("音量-", CvteIrTransmitter.IR_CODE_V_SUB, KeyEvent.KEYCODE_VOLUME_DOWN)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = AppPreferences(application)
    private val cloudClient = EwelinkCloudClient()
    private val lanClient = EwelinkLanClient(application)
    private val tvLanClient = BytelloLanClient()
    private val tvScanner = BytelloNsdScanner(application)

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _currentTab = MutableStateFlow(HomeTab.DEVICES)
    val currentTab: StateFlow<HomeTab> = _currentTab.asStateFlow()

    private val _devices = MutableStateFlow(prefs.loadDevices())
    val devices: StateFlow<List<SmartDevice>> = _devices.asStateFlow()

    private val _cloudConfig = MutableStateFlow(prefs.loadCloudConfig())
    val cloudConfig: StateFlow<CloudConfig> = _cloudConfig.asStateFlow()

    private val _controlMode = MutableStateFlow(prefs.loadControlMode())
    val controlMode: StateFlow<ControlMode> = _controlMode.asStateFlow()

    private val _remoteMode = MutableStateFlow(prefs.loadRemoteTransportMode())
    val remoteMode: StateFlow<RemoteTransportMode> = _remoteMode.asStateFlow()

    private val _lastTv = MutableStateFlow(prefs.loadLastTv())
    val lastTv: StateFlow<TvDevice?> = _lastTv.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val discoveredEwelink: StateFlow<List<DiscoveredEwelinkDevice>> = lanClient.discovered
    val isScanningEwelink: StateFlow<Boolean> = lanClient.isScanning
    val discoveredTvs: StateFlow<List<TvDevice>> = tvScanner.devices
    val isScanningTvs: StateFlow<Boolean> = tvScanner.isScanning
    val tvConnected: StateFlow<Boolean> = tvLanClient.isConnected
    val tvStatusText: StateFlow<String> = tvLanClient.statusText
    val connectedTv: StateFlow<TvDevice?> = tvLanClient.connectedTv

    val hasIrEmitter: Boolean = CvteIrTransmitter.hasIrEmitter(application)

    init {
        viewModelScope.launch {
            lanClient.discovered.collect { foundList ->
                if (foundList.isEmpty()) return@collect
                val updated = _devices.value.map { existing ->
                    val match = foundList.firstOrNull { it.deviceId == existing.deviceId }
                    if (match != null) {
                        existing.copy(lanIp = match.ip, lanPort = match.port)
                    } else {
                        existing
                    }
                }
                if (updated != _devices.value) {
                    _devices.value = updated
                    prefs.saveDevices(updated)
                }
            }
        }
        startLanDiscovery()
    }

    override fun onCleared() {
        super.onCleared()
        lanClient.stopScan()
        tvScanner.stopScan()
        tvLanClient.disconnect()
    }

    fun selectTab(tab: HomeTab) {
        _currentTab.value = tab
    }

    fun openRemoteScreen() {
        _currentScreen.value = AppScreen.REMOTE
    }

    fun returnToEwelinkHome() {
        _currentScreen.value = AppScreen.HOME
    }

    fun cycleControlMode() {
        val next = when (_controlMode.value) {
            ControlMode.AUTO -> ControlMode.LAN_ONLY
            ControlMode.LAN_ONLY -> ControlMode.CLOUD_ONLY
            ControlMode.CLOUD_ONLY -> ControlMode.AUTO
        }
        setControlMode(next)
    }

    fun setControlMode(mode: ControlMode) {
        _controlMode.value = mode
        prefs.saveControlMode(mode)
        notify("易微联控制模式已切换为：${mode.label}")
    }

    fun setRemoteTransportMode(mode: RemoteTransportMode) {
        _remoteMode.value = mode
        prefs.saveRemoteTransportMode(mode)
        if (mode == RemoteTransportMode.LAN && !tvConnected.value) {
            val saved = _lastTv.value
            if (saved != null) {
                tvLanClient.connect(saved)
            } else {
                tvScanner.startScan()
            }
        }
    }

    fun startLanDiscovery() {
        lanClient.startScan()
        tvScanner.startScan()
    }

    fun startTvScan() {
        tvScanner.startScan()
    }

    fun connectTv(tv: TvDevice) {
        _lastTv.value = tv
        prefs.saveLastTv(tv)
        tvLanClient.connect(tv)
        setRemoteTransportMode(RemoteTransportMode.LAN)
    }

    fun connectTvByPinOrIp(input: String): Boolean {
        val endpoint = BytelloPinDecoder.parseInput(input)
        if (endpoint == null) {
            notify("格式无效，请输入 6 位连接码或 192.168.x.x[:端口]")
            return false
        }
        val tv = TvDevice(
            name = "电视 (${endpoint.ip})",
            ip = endpoint.ip,
            wsPort = endpoint.port
        )
        connectTv(tv)
        return true
    }

    fun disconnectTv() {
        tvLanClient.disconnect()
    }

    fun sendRemoteKey(action: RemoteKeyAction) {
        viewModelScope.launch {
            if (_remoteMode.value == RemoteTransportMode.IR) {
                val res = CvteIrTransmitter.sendKey(getApplication(), action.irCode)
                res.onFailure { notify(it.message ?: "红外发送失败") }
            } else {
                if (!tvConnected.value) {
                    val saved = _lastTv.value
                    if (saved != null) {
                        tvLanClient.connect(saved)
                    }
                    notify("请先在底部「连接电视」选择或配对同一 Wi-Fi 下的电视")
                    return@launch
                }
                val ok = tvLanClient.sendKey(action.androidKeyCode)
                if (!ok) {
                    notify("LAN 指令发送失败，请重连电视")
                }
            }
        }
    }

    fun sendTvMouseMove(dx: Float, dy: Float) {
        if (_remoteMode.value == RemoteTransportMode.LAN && tvConnected.value) {
            tvLanClient.sendMouseMove(dx, dy)
        }
    }

    fun sendTvMouseClick() {
        if (_remoteMode.value == RemoteTransportMode.LAN && tvConnected.value) {
            tvLanClient.sendMouseClick()
        }
    }

    fun prepareOAuthLoginUrl(
        appId: String,
        appSecret: String,
        redirectUrl: String,
        region: String
    ): String? {
        val cleanAppId = appId.trim()
        val cleanSecret = appSecret.trim()
        val cleanRedirect = redirectUrl.trim()
        if (cleanAppId.isEmpty() || cleanSecret.isEmpty()) {
            notify("请先填写 AppID 和 AppSecret")
            return null
        }
        if (!cleanRedirect.startsWith("http://") && !cleanRedirect.startsWith("https://")) {
            notify("跳转地址须与控制台一致（如 http://127.0.0.1:8000/redirectUrl）")
            return null
        }
        val updated = _cloudConfig.value.copy(
            region = region,
            appId = cleanAppId,
            appSecret = cleanSecret,
            redirectUrl = cleanRedirect
        )
        _cloudConfig.value = updated
        prefs.saveCloudConfig(updated)
        return cloudClient.buildOAuthLoginUrl(cleanAppId, cleanSecret, cleanRedirect)
    }

    fun completeOAuthLogin(
        code: String,
        callbackRegion: String?,
        appId: String,
        appSecret: String,
        redirectUrl: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val targetRegion = callbackRegion?.takeIf { it.isNotBlank() } ?: _cloudConfig.value.region
            val res = cloudClient.exchangeOAuthToken(
                region = targetRegion,
                code = code,
                redirectUrl = redirectUrl,
                appId = appId,
                appSecret = appSecret
            )
            res.onSuccess { result ->
                _cloudConfig.value = result.config
                prefs.saveCloudConfig(result.config)
                syncDevicesInternal(result.config)
            }.onFailure { err ->
                notify(err.message ?: "OAuth 授权失败")
            }
            _isBusy.value = false
        }
    }

    fun loginEwelinkOAuthDirect(
        account: String,
        countryCode: String,
        password: String,
        appId: String,
        appSecret: String,
        redirectUrl: String,
        region: String
    ) {
        val cleanAppId = appId.trim()
        val cleanSecret = appSecret.trim()
        val cleanRedirect = redirectUrl.trim()
        val cleanAccount = account.trim()
        val cleanCode = countryCode.trim().ifEmpty { "+86" }
        val savedDraft = _cloudConfig.value.copy(
            region = region,
            account = cleanAccount,
            countryCode = cleanCode,
            appId = cleanAppId,
            appSecret = cleanSecret,
            redirectUrl = cleanRedirect
        )
        _cloudConfig.value = savedDraft
        prefs.saveCloudConfig(savedDraft)

        viewModelScope.launch {
            _isBusy.value = true
            val res = cloudClient.loginWithOAuthCredentials(
                account = cleanAccount,
                countryCode = cleanCode,
                password = password,
                appId = cleanAppId,
                appSecret = cleanSecret,
                redirectUrl = cleanRedirect
            )
            res.onSuccess { result ->
                _cloudConfig.value = result.config
                prefs.saveCloudConfig(result.config)
                syncDevicesInternal(result.config)
            }.onFailure { err ->
                notify(err.message ?: "OAuth 登录失败")
            }
            _isBusy.value = false
        }
    }

    fun loginEwelink(
        region: String,
        account: String,
        countryCode: String,
        password: String,
        appId: String,
        appSecret: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val loginRes = cloudClient.login(
                region = region,
                account = account,
                countryCode = countryCode,
                password = password,
                appId = appId,
                appSecret = appSecret
            )
            loginRes.onSuccess { result ->
                _cloudConfig.value = result.config
                prefs.saveCloudConfig(result.config)
                syncDevicesInternal(result.config)
                notify("易微联登录成功，已同步设备")
            }.onFailure { err ->
                notify(err.message ?: "登录失败")
            }
            _isBusy.value = false
        }
    }

    fun syncCloudDevices() {
        viewModelScope.launch {
            _isBusy.value = true
            syncDevicesInternal(_cloudConfig.value)
            _isBusy.value = false
        }
    }

    private suspend fun syncDevicesInternal(config: CloudConfig) {
        val res = cloudClient.fetchDevices(config)
        res.onSuccess { cloudList ->
            val oldById = _devices.value.associateBy { it.deviceId }
            val lanById = discoveredEwelink.value.associateBy { it.deviceId }
            val merged = cloudList.map { item ->
                val old = oldById[item.deviceId]
                val lan = lanById[item.deviceId]
                item.copy(
                    lanIp = lan?.ip ?: old?.lanIp,
                    lanPort = lan?.port ?: old?.lanPort ?: 8081,
                    deviceKey = item.deviceKey.ifBlank { old?.deviceKey.orEmpty() }
                )
            }
            // Keep any manual LAN-only devices that are not in cloud list
            val cloudIds = merged.map { it.deviceId }.toSet()
            val manualOnly = _devices.value.filter { it.deviceId !in cloudIds }
            val finalList = merged + manualOnly
            _devices.value = finalList
            prefs.saveDevices(finalList)
            if (config.apiKey.isBlank()) {
                val firstApiKey = cloudList.firstOrNull { it.apiKey.isNotBlank() }?.apiKey
                if (!firstApiKey.isNullOrBlank()) {
                    val updatedCfg = _cloudConfig.value.copy(apiKey = firstApiKey)
                    _cloudConfig.value = updatedCfg
                    prefs.saveCloudConfig(updatedCfg)
                }
            }
            notify("已同步 ${cloudList.size} 台易微联设备")
        }.onFailure { err ->
            notify(err.message ?: "同步设备失败")
        }
    }

    fun logoutEwelink() {
        val current = _cloudConfig.value
        val cleared = current.copy(accessToken = "", refreshToken = "", apiKey = "")
        _cloudConfig.value = cleared
        prefs.saveCloudConfig(cleared)
        notify("已退出云端登录（已缓存的 LAN 设备与 deviceKey 保留）")
    }

    fun toggleSmartDevice(device: SmartDevice, channelIndex: Int? = null) {
        val targetOn = if (channelIndex != null && channelIndex in device.channels.indices) {
            !device.channels[channelIndex]
        } else {
            !device.displayOn
        }

        viewModelScope.launch {
            val mode = _controlMode.value
            val hasLanIp = !device.lanIp.isNullOrBlank()
            val cfg = _cloudConfig.value

            val result: Result<Unit> = when (mode) {
                ControlMode.LAN_ONLY -> {
                    lanClient.setSwitch(device, targetOn, channelIndex, cfg.apiKey)
                }
                ControlMode.CLOUD_ONLY -> {
                    cloudClient.setDeviceSwitch(cfg, device, targetOn, channelIndex)
                }
                ControlMode.AUTO -> {
                    if (hasLanIp) {
                        val lanRes = lanClient.setSwitch(device, targetOn, channelIndex, cfg.apiKey)
                        if (lanRes.isSuccess || !cfg.isLoggedIn) {
                            lanRes
                        } else {
                            cloudClient.setDeviceSwitch(cfg, device, targetOn, channelIndex)
                        }
                    } else if (cfg.isLoggedIn) {
                        cloudClient.setDeviceSwitch(cfg, device, targetOn, channelIndex)
                    } else {
                        Result.failure(IllegalStateException("无局域网 IP 且未登录云端，请先扫描或登录"))
                    }
                }
            }

            result.onSuccess {
                val updated = _devices.value.map { item ->
                    if (item.deviceId != device.deviceId) {
                        item
                    } else if (channelIndex != null && channelIndex in item.channels.indices) {
                        val nextCh = item.channels.toMutableList()
                        nextCh[channelIndex] = targetOn
                        item.copy(channels = nextCh, isOn = nextCh.any { it })
                    } else if (item.channels.isNotEmpty()) {
                        val nextCh = List(item.channels.size) { targetOn }
                        item.copy(channels = nextCh, isOn = targetOn)
                    } else {
                        item.copy(isOn = targetOn)
                    }
                }
                _devices.value = updated
                prefs.saveDevices(updated)
            }.onFailure { err ->
                notify(err.message ?: "控制失败")
            }
        }
    }

    fun addOrUpdateManualDevice(
        deviceId: String,
        name: String,
        lanIp: String,
        deviceKey: String,
        iconType: DeviceIconType,
        channelCount: Int
    ) {
        val cleanId = deviceId.trim()
        if (cleanId.isEmpty()) {
            notify("设备 ID 不能为空")
            return
        }
        val existing = _devices.value.firstOrNull { it.deviceId == cleanId }
        val channels = if (channelCount > 1) {
            existing?.channels?.takeIf { it.size == channelCount } ?: List(channelCount) { false }
        } else {
            emptyList()
        }
        val newItem = SmartDevice(
            deviceId = cleanId,
            name = name.trim().ifEmpty { cleanId },
            deviceKey = deviceKey.trim(),
            apiKey = existing?.apiKey.orEmpty(),
            isOn = existing?.isOn ?: false,
            channels = channels,
            onlineCloud = existing?.onlineCloud ?: false,
            lanIp = lanIp.trim().ifEmpty { existing?.lanIp },
            lanPort = existing?.lanPort ?: 8081,
            iconType = iconType
        )
        val list = _devices.value.toMutableList()
        val idx = list.indexOfFirst { it.deviceId == cleanId }
        if (idx >= 0) list[idx] = newItem else list.add(newItem)
        _devices.value = list
        prefs.saveDevices(list)
        notify("已保存设备：${newItem.name}")
    }

    fun removeDevice(deviceId: String) {
        val list = _devices.value.filterNot { it.deviceId == deviceId }
        _devices.value = list
        prefs.saveDevices(list)
        notify("已删除设备")
    }

    fun exportDevicesJson(): String = prefs.exportDevicesJson(_devices.value)

    fun importDevicesJson(json: String) {
        val parsed = prefs.importDevicesJson(json)
        if (parsed.isEmpty()) {
            notify("导入失败：未识别到有效设备 JSON")
            return
        }
        _devices.value = parsed
        prefs.saveDevices(parsed)
        notify("成功导入 ${parsed.size} 台设备")
    }

    fun notify(message: String) {
        _toastMessage.tryEmit(message)
    }
}
