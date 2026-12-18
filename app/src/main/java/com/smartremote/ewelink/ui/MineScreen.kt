package com.smartremote.ewelink.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartremote.ewelink.ui.theme.EwelinkBg
import com.smartremote.ewelink.ui.theme.EwelinkBgTop
import com.smartremote.ewelink.ui.theme.EwelinkBlue
import com.smartremote.ewelink.ui.theme.EwelinkCard
import com.smartremote.ewelink.ui.theme.EwelinkTextPrimary
import com.smartremote.ewelink.ui.theme.EwelinkTextSecondary
import com.smartremote.ewelink.ui.theme.RemoteGreen
import com.smartremote.ewelink.ui.theme.RemotePowerRed
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun MineScreen(viewModel: MainViewModel) {
    val cloudConfig by viewModel.cloudConfig.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    var region by remember(cloudConfig.region) { mutableStateOf(cloudConfig.region) }
    var countryCode by remember(cloudConfig.countryCode) { mutableStateOf(cloudConfig.countryCode) }
    var account by remember(cloudConfig.account) { mutableStateOf(cloudConfig.account) }
    var password by remember { mutableStateOf("") }
    var appId by remember(cloudConfig.appId) { mutableStateOf(cloudConfig.appId) }
    var appSecret by remember(cloudConfig.appSecret) { mutableStateOf(cloudConfig.appSecret) }
    var redirectUrl by remember(cloudConfig.redirectUrl) { mutableStateOf(cloudConfig.redirectUrl) }
    var regionExpanded by remember { mutableStateOf(false) }
    var showAdvancedCredentials by remember { mutableStateOf(false) }

    var oauthWebUrl by remember { mutableStateOf<String?>(null) }
    var jsonDialogMode by remember { mutableStateOf<String?>(null) } // "export" | "import"
    var jsonText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(EwelinkBgTop, EwelinkBg, EwelinkBg)))
    ) {
        Text(
            text = "账号与设置",
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = EwelinkTextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cloud Account Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "易微联云端账号",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EwelinkTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (cloudConfig.isLoggedIn) "已授权" else "未登录",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (cloudConfig.isLoggedIn) RemoteGreen else EwelinkTextSecondary
                            )
                        }

                        if (cloudConfig.isLoggedIn) {
                            Text(
                                text = "当前状态：${cloudConfig.account.ifBlank { "OAuth 已授权" }}（区域：${cloudConfig.region.uppercase()}），已缓存设备 ${devices.size} 台。",
                                fontSize = 13.sp,
                                color = EwelinkTextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.syncCloudDevices() },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isBusy) "同步中..." else "同步设备与 Key")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.logoutEwelink() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("退出登录")
                                }
                            }
                        } else {
                            Text(
                                text = "直接输入你的易微联手机号/邮箱和密码即可登录并同步所有设备（开放平台凭证已默认配置好）。",
                                fontSize = 12.sp,
                                color = EwelinkTextSecondary,
                                lineHeight = 18.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { regionExpanded = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val label = when (region) {
                                        "cn" -> "中国大陆 (cn)"
                                        "as" -> "亚太 (as)"
                                        "us" -> "北美 (us)"
                                        "eu" -> "欧洲 (eu)"
                                        else -> region
                                    }
                                    Text(label, fontSize = 12.sp)
                                }
                                DropdownMenu(
                                    expanded = regionExpanded,
                                    onDismissRequest = { regionExpanded = false }
                                ) {
                                    listOf(
                                        "cn" to "中国大陆 (cn)",
                                        "as" to "亚太 (as)",
                                        "us" to "北美 (us)",
                                        "eu" to "欧洲 (eu)"
                                    ).forEach { (code, title) ->
                                        DropdownMenuItem(
                                            text = { Text(title) },
                                            onClick = {
                                                region = code
                                                regionExpanded = false
                                            }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = countryCode,
                                    onValueChange = { countryCode = it },
                                    label = { Text("区号") },
                                    singleLine = true,
                                    modifier = Modifier.width(100.dp)
                                )
                            }

                            OutlinedTextField(
                                value = account,
                                onValueChange = { account = it },
                                label = { Text("易微联手机号或邮箱") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("易微联密码") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    viewModel.loginEwelinkOAuthDirect(
                                        account = account,
                                        countryCode = countryCode,
                                        password = password,
                                        appId = appId,
                                        appSecret = appSecret,
                                        redirectUrl = redirectUrl,
                                        region = region
                                    )
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isBusy) "正在登录并同步..." else "登录并同步设备")
                            }

                            TextButton(
                                onClick = { showAdvancedCredentials = !showAdvancedCredentials },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(
                                    text = if (showAdvancedCredentials) {
                                        "高级设置：开放平台凭证（已默认填好） ▲"
                                    } else {
                                        "高级设置：开放平台凭证（已默认填好） ▼"
                                    },
                                    fontSize = 12.sp
                                )
                            }

                            if (showAdvancedCredentials) {
                                OutlinedTextField(
                                    value = appId,
                                    onValueChange = { appId = it },
                                    label = { Text("开发者 APPID") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = appSecret,
                                    onValueChange = { appSecret = it },
                                    label = { Text("开发者 APP SECRET") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = redirectUrl,
                                    onValueChange = { redirectUrl = it },
                                    label = { Text("跳转地址 (须与控制台一致)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedButton(
                                    onClick = {
                                        val url = viewModel.prepareOAuthLoginUrl(
                                            appId = appId,
                                            appSecret = appSecret,
                                            redirectUrl = redirectUrl,
                                            region = region
                                        )
                                        if (url != null) {
                                            oauthWebUrl = url
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("网页授权登录（备用）", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Backup / Restore JSON card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "设备配置备份与导入 (LAN / deviceKey)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EwelinkTextPrimary
                        )
                        Text(
                            text = "如果不想在手机端输入账号，也可以把从别处导出的设备 JSON（含 deviceId 和 deviceKey）直接粘贴导入，即可纯局域网控制。",
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary,
                            lineHeight = 18.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    jsonText = viewModel.exportDevicesJson()
                                    jsonDialogMode = "export"
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导出配置 JSON", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    jsonText = ""
                                    jsonDialogMode = "import"
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导入配置 JSON", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Hardware status card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "本机硬件与协议说明",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EwelinkTextPrimary
                        )
                        Text(
                            text = "• 手机红外发射器：${if (viewModel.hasIrEmitter) "支持 (CVTE 38kHz NEC 0x8890)" else "未检测到（请使用电视 LAN 模式）"}",
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary
                        )
                        Text(
                            text = "• 电视 LAN 协议：_share._tcp mDNS + WebSocket Protobuf",
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary
                        )
                        Text(
                            text = "• 易微联 LAN 协议：_ewelink._tcp mDNS + 8081 AES-CBC",
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    oauthWebUrl?.let { startUrl ->
        OAuthWebViewDialog(
            startUrl = startUrl,
            redirectPrefix = redirectUrl.trim(),
            onDismiss = { oauthWebUrl = null },
            onAuthCode = { code, callbackRegion ->
                oauthWebUrl = null
                viewModel.completeOAuthLogin(
                    code = code,
                    callbackRegion = callbackRegion,
                    appId = appId,
                    appSecret = appSecret,
                    redirectUrl = redirectUrl
                )
            },
            onError = { msg ->
                oauthWebUrl = null
                viewModel.notify(msg)
            }
        )
    }

    if (jsonDialogMode != null) {
        val isImport = jsonDialogMode == "import"
        AlertDialog(
            onDismissRequest = { jsonDialogMode = null },
            title = { Text(if (isImport) "导入设备 JSON" else "导出设备 JSON") },
            text = {
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { if (isImport) jsonText = it },
                    readOnly = !isImport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            },
            confirmButton = {
                if (isImport) {
                    Button(
                        onClick = {
                            viewModel.importDevicesJson(jsonText)
                            jsonDialogMode = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue)
                    ) {
                        Text("确认导入")
                    }
                } else {
                    TextButton(onClick = { jsonDialogMode = null }) {
                        Text("关闭")
                    }
                }
            },
            dismissButton = {
                if (isImport) {
                    TextButton(onClick = { jsonDialogMode = null }) {
                        Text("取消")
                    }
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OAuthWebViewDialog(
    startUrl: String,
    redirectPrefix: String,
    onDismiss: () -> Unit,
    onAuthCode: (code: String, region: String?) -> Unit,
    onError: (String) -> Unit
) {
    val handled = remember(startUrl) { AtomicBoolean(false) }
    var progress by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }

    fun tryHandleRedirect(view: WebView?, url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val cleanPrefix = redirectPrefix.trimEnd('/')
        if (!url.startsWith(cleanPrefix, ignoreCase = true)) return false
        if (!handled.compareAndSet(false, true)) return true

        view?.stopLoading()
        val uri = Uri.parse(url)
        val code = uri.getQueryParameter("code")
        val region = uri.getQueryParameter("region")
        if (!code.isNullOrBlank()) {
            onAuthCode(code, region)
        } else {
            val err = uri.getQueryParameter("error") ?: "授权已取消或未返回授权码"
            onError(err)
        }
        return true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EwelinkBgTop)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "易微联官方授权登录",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EwelinkTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text("关闭")
                    }
                }

                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = EwelinkBlue
                    )
                }

                loadError?.let { msg ->
                    Surface(
                        color = Color(0xFFFEF2F2),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "网页加载异常：$msg（请关闭后使用“OAuth 一键登录（推荐）”）",
                            color = RemotePowerRed,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            WebView(context).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                CookieManager.getInstance().setAcceptCookie(true)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        progress = newProgress
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        return tryHandleRedirect(view, request?.url?.toString())
                                    }

                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: Bitmap?
                                    ) {
                                        loadError = null
                                        tryHandleRedirect(view, url)
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            loadError = error?.description?.toString() ?: "网络连接失败"
                                        }
                                    }
                                }
                                loadUrl(startUrl)
                            }
                        }
                    )
                }
            }
        }
    }
}
