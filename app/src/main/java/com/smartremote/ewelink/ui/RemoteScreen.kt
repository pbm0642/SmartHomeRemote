package com.smartremote.ewelink.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartremote.ewelink.data.RemoteTransportMode
import com.smartremote.ewelink.ui.theme.EwelinkBlue
import com.smartremote.ewelink.ui.theme.EwelinkTextPrimary
import com.smartremote.ewelink.ui.theme.EwelinkTextSecondary
import com.smartremote.ewelink.ui.theme.RemoteGreen
import com.smartremote.ewelink.ui.theme.RemoteKeyWhite
import com.smartremote.ewelink.ui.theme.RemotePowerRed
import com.smartremote.ewelink.ui.theme.RemoteSurface

@Composable
fun RemoteScreen(viewModel: MainViewModel) {
    val remoteMode by viewModel.remoteMode.collectAsState()
    val tvConnected by viewModel.tvConnected.collectAsState()
    val tvStatusText by viewModel.tvStatusText.collectAsState()
    val discoveredTvs by viewModel.discoveredTvs.collectAsState()
    val isScanningTvs by viewModel.isScanningTvs.collectAsState()

    var useTouchpad by remember { mutableStateOf(false) }
    var showTvConnectDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    fun pressKey(action: RemoteKeyAction) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        viewModel.sendRemoteKey(action)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemoteSurface)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar: Back to eWeLink + IR/LAN switch + Key/Touchpad switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RemoteKeyWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.clickable { viewModel.returnToEwelinkHome() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回易微联",
                        tint = EwelinkBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "返回易微联",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = EwelinkBlue
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // IR / LAN switcher pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RemoteKeyWhite,
                shadowElevation = 2.dp
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    val isIr = remoteMode == RemoteTransportMode.IR
                    ModeChip(
                        label = "IR 红外",
                        active = isIr,
                        activeColor = RemoteGreen,
                        onClick = {
                            useTouchpad = false
                            viewModel.setRemoteTransportMode(RemoteTransportMode.IR)
                        }
                    )
                    ModeChip(
                        label = "LAN",
                        active = !isIr,
                        activeColor = EwelinkBlue,
                        onClick = { viewModel.setRemoteTransportMode(RemoteTransportMode.LAN) }
                    )
                }
            }

            if (remoteMode == RemoteTransportMode.LAN) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (useTouchpad) EwelinkBlue else RemoteKeyWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { useTouchpad = !useTouchpad }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = "触控板切换",
                            tint = if (useTouchpad) Color.White else Color(0xFF6B7280),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Connection status pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFEAEFF6),
            modifier = Modifier.clickable {
                if (remoteMode == RemoteTransportMode.LAN) {
                    viewModel.startTvScan()
                    showTvConnectDialog = true
                }
            }
        ) {
            val text = if (remoteMode == RemoteTransportMode.IR) {
                if (viewModel.hasIrEmitter) "红外遥控模式 (CVTE 38kHz) · 即按即用"
                else "当前设备无红外发射器 · 请切换右上角 LAN 模式"
            } else {
                "$tvStatusText（点击配置/切换电视）"
            }
            Text(
                text = text,
                fontSize = 11.sp,
                color = if (remoteMode == RemoteTransportMode.LAN && tvConnected) RemoteGreen else EwelinkTextSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.weight(0.5f))

        // Row 1: Power | Input | Mute
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RemotePillButton(
                icon = Icons.Rounded.PowerSettingsNew,
                tint = RemotePowerRed,
                label = "电源",
                onClick = { pressKey(RemoteKeyAction.POWER) }
            )
            RemotePillButton(
                icon = Icons.AutoMirrored.Rounded.Input,
                tint = Color(0xFF6B7280),
                label = "信号源",
                onClick = { pressKey(RemoteKeyAction.INPUT) }
            )
            RemotePillButton(
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                tint = Color(0xFF6B7280),
                label = "静音",
                onClick = { pressKey(RemoteKeyAction.MUTE) }
            )
        }

        Spacer(modifier = Modifier.weight(0.6f))

        // Center: Large circular D-Pad OR Touchpad (in LAN mode)
        if (remoteMode == RemoteTransportMode.LAN && useTouchpad) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RemoteKeyWhite,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            viewModel.sendTvMouseMove(dragAmount.x * 2.2f, dragAmount.y * 2.2f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.sendTvMouseClick()
                            }
                        )
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "LAN 触控板 · 滑动移动光标，轻点确认",
                            fontSize = 13.sp,
                            color = EwelinkTextSecondary
                        )
                    }
                }
            }
        } else {
            DpadWheel(
                onUp = { pressKey(RemoteKeyAction.UP) },
                onDown = { pressKey(RemoteKeyAction.DOWN) },
                onLeft = { pressKey(RemoteKeyAction.LEFT) },
                onRight = { pressKey(RemoteKeyAction.RIGHT) },
                onOk = { pressKey(RemoteKeyAction.OK) }
            )
        }

        Spacer(modifier = Modifier.weight(0.6f))

        // Row 2: Home | Back | Vol+
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RemotePillButton(
                icon = Icons.Rounded.Home,
                tint = Color(0xFF6B7280),
                label = "主页",
                onClick = { pressKey(RemoteKeyAction.HOME) }
            )
            RemotePillButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                tint = Color(0xFF6B7280),
                label = "返回",
                onClick = { pressKey(RemoteKeyAction.BACK) }
            )
            RemotePillButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                tint = Color(0xFF6B7280),
                label = "音量+",
                onClick = { pressKey(RemoteKeyAction.VOL_UP) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Row 3: Menu | Connect TV (LAN) | Vol-
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RemotePillButton(
                icon = Icons.Rounded.Menu,
                tint = Color(0xFF6B7280),
                label = "菜单",
                onClick = { pressKey(RemoteKeyAction.MENU) }
            )
            RemotePillButton(
                icon = Icons.Rounded.Cast,
                tint = if (tvConnected) RemoteGreen else EwelinkBlue,
                label = "连接电视",
                onClick = {
                    viewModel.startTvScan()
                    showTvConnectDialog = true
                }
            )
            RemotePillButton(
                icon = Icons.AutoMirrored.Rounded.VolumeDown,
                tint = Color(0xFF6B7280),
                label = "音量-",
                onClick = { pressKey(RemoteKeyAction.VOL_DOWN) }
            )
        }

        Spacer(modifier = Modifier.weight(0.4f))
    }

    if (showTvConnectDialog) {
        TvConnectDialog(
            discoveredTvs = discoveredTvs,
            isScanning = isScanningTvs,
            tvConnected = tvConnected,
            onRefresh = { viewModel.startTvScan() },
            onSelectTv = { tv ->
                viewModel.connectTv(tv)
                showTvConnectDialog = false
            },
            onConnectPinOrIp = { input ->
                if (viewModel.connectTvByPinOrIp(input)) {
                    showTvConnectDialog = false
                }
            },
            onDisconnect = {
                viewModel.disconnectTv()
                showTvConnectDialog = false
            },
            onDismiss = { showTvConnectDialog = false }
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) activeColor.copy(alpha = 0.14f) else Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) activeColor else EwelinkTextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun RemotePillButton(
    icon: ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RemoteKeyWhite,
            shadowElevation = 4.dp,
            modifier = Modifier
                .width(96.dp)
                .height(54.dp)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = EwelinkTextSecondary
        )
    }
}

@Composable
private fun DpadWheel(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(252.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(RemoteKeyWhite),
        contentAlignment = Alignment.Center
    ) {
        // Up
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(92.dp, 68.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onUp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "上",
                tint = Color(0xFF6B7280),
                modifier = Modifier.size(32.dp)
            )
        }

        // Down
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(92.dp, 68.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onDown),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "下",
                tint = Color(0xFF6B7280),
                modifier = Modifier.size(32.dp)
            )
        }

        // Left
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(68.dp, 92.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onLeft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = "左",
                tint = Color(0xFF6B7280),
                modifier = Modifier.size(32.dp)
            )
        }

        // Right
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(68.dp, 92.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onRight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowRight,
                contentDescription = "右",
                tint = Color(0xFF6B7280),
                modifier = Modifier.size(32.dp)
            )
        }

        // Center OK button
        Surface(
            shape = CircleShape,
            color = Color(0xFFFAFBFD),
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, Color(0xFFEAEFF5)),
            modifier = Modifier
                .size(94.dp)
                .clickable(onClick = onOk)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "OK",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF4B5563)
                )
            }
        }
    }
}

@Composable
private fun TvConnectDialog(
    discoveredTvs: List<com.smartremote.ewelink.data.TvDevice>,
    isScanning: Boolean,
    tvConnected: Boolean,
    onRefresh: () -> Unit,
    onSelectTv: (com.smartremote.ewelink.data.TvDevice) -> Unit,
    onConnectPinOrIp: (String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("局域网连接电视 (Bytello LAN)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isScanning) "正在搜索同一 Wi-Fi 下的电视..." else "局域网扫描结果",
                        fontSize = 13.sp,
                        color = EwelinkTextSecondary
                    )
                    TextButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("重新扫描", fontSize = 12.sp)
                    }
                }

                if (discoveredTvs.isEmpty()) {
                    Text(
                        text = "暂未扫描到 _share._tcp 设备。可下方输入电视端显示的 6 位连接码或局域网 IP。",
                        fontSize = 12.sp,
                        color = EwelinkTextSecondary
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(140.dp)) {
                        items(discoveredTvs) { tv ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF3F6FB),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable { onSelectTv(tv) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Tv, contentDescription = null, tint = EwelinkBlue)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(tv.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        Text("${tv.ip}:${tv.wsPort}", fontSize = 11.sp, color = EwelinkTextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("6位连接码 或 IP:端口 (如 192.168.1.20)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConnectPinOrIp(input) },
                enabled = input.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue)
            ) {
                Text("连接")
            }
        },
        dismissButton = {
            Row {
                if (tvConnected) {
                    TextButton(onClick = onDisconnect) {
                        Text("断开", color = RemotePowerRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("关闭")
                }
            }
        }
    )
}
