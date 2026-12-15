package com.smartremote.ewelink.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartremote.ewelink.data.ControlMode
import com.smartremote.ewelink.data.DeviceIconType
import com.smartremote.ewelink.ewelink.DiscoveredEwelinkDevice
import com.smartremote.ewelink.ui.theme.EwelinkBg
import com.smartremote.ewelink.ui.theme.EwelinkBgTop
import com.smartremote.ewelink.ui.theme.EwelinkBlue
import com.smartremote.ewelink.ui.theme.EwelinkCard
import com.smartremote.ewelink.ui.theme.EwelinkTextPrimary
import com.smartremote.ewelink.ui.theme.EwelinkTextSecondary
import com.smartremote.ewelink.ui.theme.RemoteGreen

@Composable
fun LanScreen(viewModel: MainViewModel) {
    val controlMode by viewModel.controlMode.collectAsState()
    val discoveredEwelink by viewModel.discoveredEwelink.collectAsState()
    val discoveredTvs by viewModel.discoveredTvs.collectAsState()
    val isScanningEwelink by viewModel.isScanningEwelink.collectAsState()
    val isScanningTvs by viewModel.isScanningTvs.collectAsState()
    val savedDevices by viewModel.devices.collectAsState()

    var pendingAdd by remember { mutableStateOf<DiscoveredEwelinkDevice?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(EwelinkBgTop, EwelinkBg, EwelinkBg)))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "局域网与模式切换",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = EwelinkTextPrimary,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { viewModel.startLanDiscovery() },
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isScanningEwelink || isScanningTvs) "扫描中..." else "扫描局域网", fontSize = 12.sp)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode selector card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "易微联控制通道",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EwelinkTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "在家可切到「仅 LAN」或「自动」直连设备 8081 端口，不依赖外网延迟更低；出门时自动或手动切回云端。",
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ControlMode.entries.forEach { mode ->
                                val selected = controlMode == mode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) EwelinkBlue else Color(0xFFF3F6FB),
                                    border = if (selected) null else BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.setControlMode(mode) }
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) Color.White else EwelinkTextPrimary,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Discovered eWeLink devices
            item {
                Text(
                    text = "发现的易微联 LAN 设备 (_ewelink._tcp) · ${discoveredEwelink.size} 台",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = EwelinkTextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (discoveredEwelink.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                    ) {
                        Text(
                            text = "暂未发现局域网设备。请确保手机与设备连接同一 Wi-Fi，且设备支持易微联 LAN 模式。",
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(discoveredEwelink, key = { it.deviceId }) { item ->
                    val saved = savedDevices.firstOrNull { it.deviceId == item.deviceId }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = RemoteGreen,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = saved?.name ?: "易微联设备 ${item.deviceId}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = EwelinkTextPrimary
                                )
                                Text(
                                    text = "ID: ${item.deviceId} · ${item.ip}:${item.port}",
                                    fontSize = 12.sp,
                                    color = EwelinkTextSecondary
                                )
                            }
                            Button(
                                onClick = { pendingAdd = item },
                                colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue)
                            ) {
                                Text(if (saved != null) "编辑/Key" else "添加", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Discovered Bytello TVs
            item {
                Text(
                    text = "发现的局域网电视 (_share._tcp) · ${discoveredTvs.size} 台",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = EwelinkTextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (discoveredTvs.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                    ) {
                        Text(
                            text = "暂未发现局域网电视。点击首页「电视遥控器」可使用手机红外遥控，或在遥控器界面点「连接电视」手动输入 PIN 码或 IP。",
                            fontSize = 12.sp,
                            color = EwelinkTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(discoveredTvs, key = { "${it.ip}:${it.wsPort}" }) { tv ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EwelinkCard)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = EwelinkBlue,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tv.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = EwelinkTextPrimary
                                )
                                Text(
                                    text = "${tv.ip}:${tv.wsPort}",
                                    fontSize = 12.sp,
                                    color = EwelinkTextSecondary
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.connectTv(tv)
                                    viewModel.openRemoteScreen()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EwelinkBlue)
                            ) {
                                Text("连接遥控", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    pendingAdd?.let { found ->
        val existing = savedDevices.firstOrNull { it.deviceId == found.deviceId }
        val prefill = existing ?: com.smartremote.ewelink.data.SmartDevice(
            deviceId = found.deviceId,
            name = "设备 ${found.deviceId.takeLast(4)}",
            lanIp = found.ip,
            lanPort = found.port,
            iconType = DeviceIconType.SWITCH
        )
        DeviceEditDialog(
            initial = prefill,
            onDismiss = { pendingAdd = null },
            onSave = { id, name, ip, key, icon, chCount ->
                viewModel.addOrUpdateManualDevice(
                    deviceId = id,
                    name = name,
                    lanIp = ip.ifBlank { found.ip },
                    deviceKey = key,
                    iconType = icon,
                    channelCount = chCount
                )
                pendingAdd = null
            }
        )
    }
}
