package com.smartremote.ewelink.remote

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.smartremote.ewelink.data.TvDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

class BytelloNsdScanner(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val _devices = MutableStateFlow<List<TvDevice>>(emptyList())
    val devices: StateFlow<List<TvDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var multicastLock: WifiManager.MulticastLock? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val resolveQueue = ConcurrentLinkedQueue<NsdServiceInfo>()
    private val resolving = AtomicBoolean(false)

    fun startScan() {
        stopScan()
        _devices.value = emptyList()
        resolveQueue.clear()
        resolving.set(false)

        runCatching {
            multicastLock = wifiManager.createMulticastLock("bytello_mdns").apply {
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
                val name = serviceInfo.serviceName
                _devices.value = _devices.value.filterNot { it.name == name }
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
                    val tv = parseResolvedTv(serviceInfo)
                    if (tv != null) {
                        val current = _devices.value.toMutableList()
                        val idx = current.indexOfFirst { it.ip == tv.ip && it.wsPort == tv.wsPort }
                        if (idx >= 0) current[idx] = tv else current.add(tv)
                        _devices.value = current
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

    private fun parseResolvedTv(info: NsdServiceInfo): TvDevice? {
        val attrs = info.attributes ?: emptyMap()
        fun attr(key: String): String? = attrs[key]?.toString(Charsets.UTF_8)?.trim()

        val ip = attr("device_ip")?.takeIf { it.isNotEmpty() }
            ?: info.host?.hostAddress
            ?: return null

        val name = attr("device_name")?.takeIf { it.isNotEmpty() }
            ?: info.serviceName
            ?: "电视大屏"

        val wsPort = attr("websocket_port")?.toIntOrNull()
            ?: info.port.takeIf { it > 0 }
            ?: 8125

        val width = attr("screen_width")?.toIntOrNull() ?: 1920
        val height = attr("screen_height")?.toIntOrNull() ?: 1080
        val mac = attr("device_mac") ?: ""

        return TvDevice(
            name = name,
            ip = ip,
            wsPort = wsPort,
            width = width,
            height = height,
            mac = mac
        )
    }

    companion object {
        private const val SERVICE_TYPE = "_share._tcp."
    }
}
