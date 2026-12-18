package com.smartremote.ewelink.ewelink

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.smartremote.ewelink.data.SmartDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class DiscoveredEwelinkDevice(
    val deviceId: String,
    val ip: String,
    val port: Int,
    val encrypted: Boolean,
    val rawData: String,
    val iv: String,
    val deviceType: String
)

class EwelinkLanClient(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .build()

    private val _discovered = MutableStateFlow<List<DiscoveredEwelinkDevice>>(emptyList())
    val discovered: StateFlow<List<DiscoveredEwelinkDevice>> = _discovered.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var multicastLock: WifiManager.MulticastLock? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val resolveQueue = ConcurrentLinkedQueue<NsdServiceInfo>()
    private val resolving = AtomicBoolean(false)

    fun startScan() {
        stopScan()
        resolveQueue.clear()
        resolving.set(false)

        runCatching {
            multicastLock = wifiManager.createMulticastLock("ewelink_mdns").apply {
                setReferenceCounted(false)
                acquire()
            }
        }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _isScanning.value = true
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                resolveQueue.add(serviceInfo)
                drainResolveQueue()
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                // Keep cached LAN IP until next refresh so temporary mDNS drops do not hide devices
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _isScanning.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isScanning.value = false
            }
        }

        discoveryListener = listener
        runCatching {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _isScanning.value = false
        }
    }

    fun stopScan() {
        discoveryListener?.let { listener ->
            runCatching { nsdManager.stopServiceDiscovery(listener) }
        }
        discoveryListener = null
        _isScanning.value = false
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
        multicastLock = null
    }

    @Suppress("DEPRECATION")
    private fun drainResolveQueue() {
        if (!resolving.compareAndSet(false, true)) return
        val next = resolveQueue.poll()
        if (next == null) {
            resolving.set(false)
            return
        }

        runCatching {
            nsdManager.resolveService(next, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    resolving.set(false)
                    drainResolveQueue()
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    val found = parseDiscovered(serviceInfo)
                    if (found != null) {
                        val current = _discovered.value.toMutableList()
                        val idx = current.indexOfFirst { it.deviceId == found.deviceId }
                        if (idx >= 0) current[idx] = found else current.add(found)
                        _discovered.value = current
                    }
                    resolving.set(false)
                    drainResolveQueue()
                }
            })
        }.onFailure {
            resolving.set(false)
            drainResolveQueue()
        }
    }

    private fun parseDiscovered(info: NsdServiceInfo): DiscoveredEwelinkDevice? {
        val ip = info.host?.hostAddress ?: return null
        val attrs = info.attributes ?: emptyMap()
        fun attr(key: String): String = attrs[key]?.toString(Charsets.UTF_8)?.trim() ?: ""

        val deviceId = attr("id").ifBlank {
            info.serviceName.removePrefix("eWeLink_").trim()
        }
        if (deviceId.isBlank()) return null

        val dataJoined = buildString {
            for (k in listOf("data1", "data2", "data3", "data4")) {
                append(attr(k))
            }
        }

        return DiscoveredEwelinkDevice(
            deviceId = deviceId,
            ip = ip,
            port = info.port.takeIf { it > 0 } ?: 8081,
            encrypted = attr("encrypt").equals("true", ignoreCase = true),
            rawData = dataJoined,
            iv = attr("iv"),
            deviceType = attr("type")
        )
    }

    suspend fun setSwitch(
        device: SmartDevice,
        targetOn: Boolean,
        channelIndex: Int? = null,
        selfApiKey: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val ip = device.lanIp?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("未发现设备局域网 IP，请先在局域网页面扫描")

            val stateStr = if (targetOn) "on" else "off"
            val isMulti = device.channels.isNotEmpty() || channelIndex != null
            val endpoint = if (isMulti) "switches" else "switch"

            val dataJson = if (isMulti) {
                val idx = channelIndex ?: 0
                val switchesArr = JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("switch", stateStr)
                            put("outlet", idx)
                        }
                    )
                }
                JSONObject().put("switches", switchesArr).toString()
            } else {
                JSONObject().put("switch", stateStr).toString()
            }

            val seq = System.currentTimeMillis().toString()
            val bodyJson = JSONObject().apply {
                put("sequence", seq)
                put("deviceid", device.deviceId)
                put("selfApikey", selfApiKey.ifBlank { device.apiKey.ifBlank { device.deviceId } })
                if (device.deviceKey.isNotBlank()) {
                    val enc = EwelinkLanCrypto.encrypt(dataJson, device.deviceKey)
                    put("encrypt", true)
                    put("iv", enc.ivBase64)
                    put("data", enc.dataBase64)
                } else {
                    put("encrypt", false)
                    put("data", JSONObject(dataJson))
                }
            }

            val url = "http://$ip:${device.lanPort}/zeroconf/$endpoint"
            val req = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val respText = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("LAN 请求失败 (${resp.code})")
                }
                if (respText.isNotBlank()) {
                    val obj = runCatching { JSONObject(respText) }.getOrNull()
                    val err = obj?.optInt("error", 0) ?: 0
                    if (err != 0) {
                        val hint = if (err == 403) "（请检查 deviceKey 是否正确）" else ""
                        throw IllegalStateException("设备返回错误 $err$hint")
                    }
                }
            }
        }
    }

    companion object {
        private const val SERVICE_TYPE = "_ewelink._tcp."
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
