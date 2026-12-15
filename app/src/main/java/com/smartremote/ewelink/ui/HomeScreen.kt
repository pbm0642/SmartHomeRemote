package com.smartremote.ewelink.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartremote.ewelink.data.ControlMode
import com.smartremote.ewelink.data.DeviceIconType
import com.smartremote.ewelink.data.RemoteTransportMode
import com.smartremote.ewelink.data.SmartDevice
import com.smartremote.ewelink.ui.theme.EwelinkBg
import com.smartremote.ewelink.ui.theme.EwelinkBgTop
import com.smartremote.ewelink.ui.theme.EwelinkBlue
import com.smartremote.ewelink.ui.theme.EwelinkCard
import com.smartremote.ewelink.ui.theme.EwelinkTextPrimary
import com.smartremote.ewelink.ui.theme.EwelinkTextSecondary
import com.smartremote.ewelink.ui.theme.RemoteGreen

private enum class HomeFilter(val label: String) {
    ALL("全部设备"),
    SMART("智能设备"),
    TV("电视遥控")
}

@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val devices by viewModel.devices.collectAsState()
    val controlMode by viewModel.controlMode.collectAsState()
    val remoteMode by viewModel.remoteMode.collectAsState()
    val tvConnected by viewModel.tvConnected.collectAsState()
    val connectedTv by viewModel.connectedTv.collectAsState()
    val lastTv by viewModel.lastTv.collectAsState()
    val cloudConfig by viewModel.cloudConfig.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    var selectedFilter by remember { mutableStateOf(HomeFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<SmartDevice?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EwelinkBgTop, EwelinkBg, EwelinkBg)
                )
            )
    ) {
        // Top header matching eWeLink Home
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(EwelinkBlue),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "e",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "我的家",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = EwelinkTextPrimary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFDCE7F9)),
                modifier = Modifier.clickable { viewModel.cycleControlMode() }
            ) {
                Text(
                    text = controlMode.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = EwelinkBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = {
                    viewModel.startLanDiscovery()
                    if (cloudConfig.isLoggedIn) {
                        viewModel.syncCloudDevices()
                    } else {
                        viewModel.notify("正在扫描局域网设备...")
                    }
                },
                enabled = !isBusy
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "刷新设备",
                    tint = EwelinkTextPrimary
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(EwelinkBlue)
                    .clickable { showAddDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "添加设备",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Category tabs ("全部设备  智能设备  电视遥控")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            HomeFilter.entries.forEach { filter ->
                val active = selectedFilter == filter
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { selectedFilter = filter }
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = filter.label,
                        fontSize = 15.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) EwelinkTextPrimary else EwelinkTextSecondary
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (active) EwelinkBlue else Color.Transparent)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.TV) {
                item(key = "__tv_remote_card__") {
                    TvRemoteAsEwelinkCard(
                        remoteMode = remoteMode,
                        hasIr = viewModel.hasIrEmitter,
                        tvConnected = tvConnected,
                        tvName = connectedTv?.name ?: lastTv?.name,
                        onOpenRemote = { viewModel.openRemoteScreen() },
                        onQuickPower = { viewModel.sendRemoteKey(RemoteKeyAction.POWER) }
                    )
                }
            }

            if (selectedFilter == HomeFilter.ALL || selectedFilter == HomeFilter.SMART) {
                if (devices.isEmpty()) {
                    item(key = "__empty_hint__") {
                        EmptyDevicesGuideCard(
                            onGoLogin = { viewModel.selectTab(HomeTab.MINE) },
                            onGoLan = { viewModel.selectTab(HomeTab.LAN) },
                            onAddManual = { showAddDialog = true }
                        )
                    }
                } else {
                    items(devices, key = { it.deviceId }) { device ->
                        EwelinkDeviceCard(
                            device = device,
                            controlMode = controlMode,
                            onToggleMain = { viewModel.toggleSmartDevice(device) },
                            onToggleChannel = { idx -> viewModel.toggleSmartDevice(device, idx) },
                            onLongPress = { editingDevice = device }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddDialog) {
        DeviceEditDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { id, name, ip, key, icon, chCount ->
                viewModel.addOrUpdateManualDevice(id, name, ip, key, icon, chCount)
                showAddDialog = false
            }
        )
    }

    editingDevice?.let { dev ->
        DeviceEditDialog(
            initial = dev,
            onDismiss = { editingDevice = null },
            onSave = { id, name, ip, key, icon, chCount ->
                viewModel.addOrUpdateManualDevice(id, name, ip, key, icon, chCount)
                editingDevice = null
            },
            onDelete = {
                viewModel.removeDevice(dev.deviceId)
                editingDevice = null
            }
        )
    }
}

@Composable
private fun TvRemoteAsEwelinkCard(
    remoteMode: RemoteTransportMode,
    hasIr: Boolean,
    tvConnected: Boolean,
    tvName: String?,
    onOpenRemote: () -> Unit,
    onQuickPower: () -> Unit
) {
    val badgeText = if (remoteMode == RemoteTransportMode.IR) "IR" else "LAN"
    val subtitle = when {
        remoteMode == RemoteTransportMode.LAN && tvConnected ->
            "Wi-Fi 已连接 · ${tvName ?: "电视"}"
        remoteMode == RemoteTransportMode.LAN ->
            "LAN 待连接 · 点击进入配对遥控"
        hasIr ->
            "点击进入遥控器 · 红外直控就绪"
        else ->
            "点击进入遥控器 · 请切到 LAN 模式"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenRemote),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EwelinkCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Top-right badge just like eWeLink card corner icon
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (remoteMode == RemoteTransportMode.IR) Color(0xFFEAF7EE) else Color(0xFFEBF2FE),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (remoteMode == RemoteTransportMode.IR) RemoteGreen else EwelinkBlue,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tv,
                        contentDescription = null,
                        tint = EwelinkBlue,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "电视遥控器",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = EwelinkTextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.SettingsRemote,
                            contentDescription = null,
                            tint = EwelinkBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = EwelinkTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                PowerCircleButton(
                    isOn = tvConnected,
                    onClick = onQuickPower
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EwelinkDeviceCard(
    device: SmartDevice,
    controlMode: ControlMode,
    onToggleMain: () -> Unit,
    onToggleChannel: (Int) -> Unit,
    onLongPress: () -> Unit
) {
    val isOn = device.displayOn
    val hasLan = !device.lanIp.isNullOrBlank()
    val badgeLabel = when {
        controlMode == ControlMode.LAN_ONLY || (controlMode == ControlMode.AUTO && hasLan) -> "LAN"
        device.onlineCloud -> "云端"
        else -> "离线"
    }
    val badgeColor = when (badgeLabel) {
        "LAN" -> RemoteGreen
        "云端" -> EwelinkBlue
        else -> EwelinkTextSecondary
    }
    val subText = buildString {
        if (hasLan) append("LAN: ${device.lanIp}") else append("ID: ${device.deviceId}")
        if (device.deviceKey.isBlank()) append(" · 未填 Key")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onToggleMain,
                onLongClick = onLongPress
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EwelinkCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeColor.copy(alpha = 0.1f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
            ) {
                Text(
                    text = badgeLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (device.iconType) {
                            DeviceIconType.LIGHT -> Icons.Outlined.Lightbulb
                            DeviceIconType.SOCKET -> Icons.Outlined.Power
                            DeviceIconType.SWITCH -> Icons.Outlined.ToggleOn
                            DeviceIconType.GENERIC -> Icons.Rounded.DevicesOther
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isOn) EwelinkBlue else Color(0xFF7CA9EE),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = EwelinkTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subText,
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    PowerCircleButton(isOn = isOn, onClick = onToggleMain)
                }

                if (device.isMultiChannel) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        device.channels.forEachIndexed { idx, chOn ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (chOn) EwelinkBlue else Color(0xFFF1F5F9),
                                modifier = Modifier.clickable { onToggleChannel(idx) }
                            ) {
                                Text(
                                    text = "通道 ${idx + 1}",
                                    fontSize = 12.sp,
                                    color = if (chOn) Color.White else EwelinkTextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerCircleButton(isOn: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (isOn) EwelinkBlue else Color.White,
        border = BorderStroke(1.5.dp, if (isOn) EwelinkBlue else Color(0xFF9EC0F8)),
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = "开关",
                tint = if (isOn) Color.White else EwelinkBlue,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun EmptyDevicesGuideCard(
    onGoLogin: () -> Unit,
    onGoLan: () -> Unit,
    onAddManual: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EwelinkCard)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "还没有易微联智能设备",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = EwelinkTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "你可以登录易微联账号自动同步全部设备和局域网 deviceKey，也可以直接扫描同一 Wi-Fi 下的设备或手动添加。",
                fontSize = 13.sp,
                color = EwelinkTextSecondary,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGoLogin,
                    colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("去登录同步", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onGoLan,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("局域网扫描", fontSize = 13.sp)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(
                onClick = onAddManual,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("手动添加局域网设备")
            }
        }
    }
}

@Composable
fun DeviceEditDialog(
    initial: SmartDevice?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, DeviceIconType, Int) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var deviceId by remember { mutableStateOf(initial?.deviceId ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var lanIp by remember { mutableStateOf(initial?.lanIp ?: "") }
    var deviceKey by remember { mutableStateOf(initial?.deviceKey ?: "") }
    var iconType by remember { mutableStateOf(initial?.iconType ?: DeviceIconType.SWITCH) }
    var channelCount by remember {
        mutableIntStateOf(if ((initial?.channels?.size ?: 0) > 1) initial!!.channels.size else 1)
    }
    var iconMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "添加易微联设备" else "编辑设备") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("设备名称（如：吸顶灯）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deviceId,
                    onValueChange = { deviceId = it },
                    label = { Text("Device ID（如 1000xxxxxx）") },
                    enabled = initial == null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lanIp,
                    onValueChange = { lanIp = it },
                    label = { Text("局域网 IP（可选，自动扫描可留空）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deviceKey,
                    onValueChange = { deviceKey = it },
                    label = { Text("LAN deviceKey（UUID，云同步自动填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OutlinedButton(onClick = { iconMenuExpanded = true }) {
                            val label = when (iconType) {
                                DeviceIconType.LIGHT -> "图标: 灯具"
                                DeviceIconType.SOCKET -> "图标: 插座"
                                DeviceIconType.SWITCH -> "图标: 开关"
                                DeviceIconType.GENERIC -> "图标: 通用"
                            }
                            Text(label, fontSize = 12.sp)
                        }
                        DropdownMenu(
                            expanded = iconMenuExpanded,
                            onDismissRequest = { iconMenuExpanded = false }
                        ) {
                            listOf(
                                DeviceIconType.LIGHT to "灯具",
                                DeviceIconType.SOCKET to "插座",
                                DeviceIconType.SWITCH to "开关",
                                DeviceIconType.GENERIC to "通用"
                            ).forEach { (type, title) ->
                                DropdownMenuItem(
                                    text = { Text(title) },
                                    onClick = {
                                        iconType = type
                                        iconMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            channelCount = when (channelCount) {
                                1 -> 2
                                2 -> 3
                                3 -> 4
                                else -> 1
                            }
                        }
                    ) {
                        Text("${channelCount} 路", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(deviceId, name, lanIp, deviceKey, iconType, channelCount) },
                colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue)
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("删除", color = Color(0xFFEF4444))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        }
    )
}
