package com.smartremote.ewelink.remote

import com.smartremote.ewelink.data.TvDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.util.concurrent.TimeUnit

class BytelloLanClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _statusText = MutableStateFlow("未连接电视")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _connectedTv = MutableStateFlow<TvDevice?>(null)
    val connectedTv: StateFlow<TvDevice?> = _connectedTv.asStateFlow()

    fun connect(tv: TvDevice) {
        disconnect()
        _connectedTv.value = tv
        _statusText.value = "正在连接 ${tv.name} (${tv.ip}:${tv.wsPort})..."

        val request = Request.Builder()
            .url("ws://${tv.ip}:${tv.wsPort}")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _isConnected.value = true
                _statusText.value = "已连接 ${tv.name} (${tv.ip})"
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                // Keep-alive / status messages from TV
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                // Binary response from TV
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                _isConnected.value = false
                _statusText.value = "连接已关闭"
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _isConnected.value = false
                _statusText.value = "未连接电视"
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _isConnected.value = false
                _statusText.value = "连接失败: ${t.message ?: "请检查电视是否在同一 Wi-Fi"}"
            }
        })
    }

    fun disconnect() {
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        _isConnected.value = false
        _statusText.value = "未连接电视"
    }

    fun sendKey(androidKeyCode: Int): Boolean {
        val ws = webSocket ?: return false
        if (!_isConnected.value) return false
        val payload = BytelloProtoEncoder.encodeKeyEvent(androidKeyCode)
        return ws.send(payload.toByteString())
    }

    fun sendMouseMove(dx: Float, dy: Float): Boolean {
        val ws = webSocket ?: return false
        if (!_isConnected.value) return false
        val payload = BytelloProtoEncoder.encodeMouseMove(dx, dy)
        return ws.send(payload.toByteString())
    }

    fun sendMouseClick(): Boolean {
        val ws = webSocket ?: return false
        if (!_isConnected.value) return false
        val payload = BytelloProtoEncoder.encodeMouseClick()
        return ws.send(payload.toByteString())
    }
}
