package com.example.xiabanle.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xiabanle.model.BusInfo
import com.example.xiabanle.model.BusSnapshot
import com.example.xiabanle.model.MonitorState
import com.example.xiabanle.ui.TechColors.Amber
import com.example.xiabanle.ui.TechColors.Background
import com.example.xiabanle.ui.TechColors.Border
import com.example.xiabanle.ui.TechColors.Cyan
import com.example.xiabanle.ui.TechColors.Green
import com.example.xiabanle.ui.TechColors.Panel
import com.example.xiabanle.ui.TechColors.PanelLight
import com.example.xiabanle.ui.TechColors.Purple
import com.example.xiabanle.ui.TechColors.Red
import com.example.xiabanle.ui.TechColors.TextMuted
import com.example.xiabanle.ui.TechColors.TextPrimary
import com.example.xiabanle.ui.TechColors.TextSecondary

@Composable
fun MainScreen(vm: AppViewModel, onOpenSettings: () -> Unit) {
    val config by vm.config.collectAsState()
    val busState by vm.snapshot.collectAsState()
    val busy by vm.busy.collectAsState()
    val running by vm.serviceRunning.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(Background)) {
        TechBackdrop(Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(com.example.xiabanle.R.drawable.ic_logo),
                    contentDescription = "下班咯",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "下班咯",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )
                    Text(
                        "BUS ARRIVAL MONITOR · v1.2",
                        color = TextMuted,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                IconButton(onClick = { vm.refresh() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "刷新", tint = Cyan)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "设置", tint = TextSecondary)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item { StatusHeader(snapshot = busState, config = config, running = running) }
                item { NextBusCard(snapshot = busState, config = config) }
                item {
                    SectionLabel(text = "实时车辆 · LIVE FEED", color = Cyan)
                    Spacer(Modifier.height(8.dp))
                }
                if (busState.buses.isEmpty()) {
                    item { EmptyBusCard(message = busState.message) }
                } else {
                    itemsIndexed(busState.buses) { index, bus ->
                        BusRow(
                            bus = bus,
                            index = index,
                            config = config,
                            selected = config.selectedBusId.isNotBlank() && config.selectedBusId == bus.busId,
                            onClick = {
                                vm.updateConfig { c ->
                                    c.copy(selectedBusId = if (c.selectedBusId == bus.busId) "" else bus.busId)
                                }
                            },
                        )
                    }
                    item {
                        Text(
                            if (config.selectedBusId.isBlank())
                                "提示：点击一辆车可指定只提醒它，默认任意车到站都提醒"
                            else
                                "已指定车辆提醒 · 再次点击该车可取消指定",
                            color = TextMuted,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TechButton(
                                text = if (running) "停止监控" else "开始监控",
                                onClick = {
                                    val svc = com.example.xiabanle.service.ReminderService
                                    if (running) {
                                        svc.stop(vm.appContext)
                                        vm.setServiceState(false)
                                    } else {
                                        svc.start(vm.appContext)
                                        vm.setServiceState(true)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                primary = !running,
                            )
                            TechButton(
                                text = "测试提醒",
                                onClick = { vm.testAlert() },
                                modifier = Modifier.weight(1f),
                                primary = false,
                            )
                        }
                        Text(
                            "自动启动：${config.launchTime} · 监控时段：${config.startTime}–${config.endTime} · ${config.lineName} ${config.stationName} → ${config.destination}",
                            color = TextMuted,
                            fontSize = 10.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusHeader(snapshot: BusSnapshot, config: com.example.xiabanle.model.AppConfig, running: Boolean) {
    val (label, color) = when (snapshot.state) {
        MonitorState.MONITORING -> "监控中" to Green
        MonitorState.PREVIEW -> "预览" to Purple
        MonitorState.ERROR -> "连接异常" to Red
        MonitorState.STANDBY -> if (running) "后台待机" to Amber else "待机" to TextMuted
    }
    val animatedColor by animateColorAsState(color, label = "statusColor")

    TechPanel(glow = animatedColor) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulseDot(color = animatedColor, active = snapshot.state == MonitorState.MONITORING)
                Spacer(Modifier.width(10.dp))
                Text(label, color = animatedColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    snapshot.now.ifBlank { "--:--:--" },
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                snapshot.message.ifBlank { "等待数据…" },
                color = TextSecondary,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatusChip("线路", config.lineName, Cyan, Modifier.weight(1f))
                StatusChip("上车", config.stationName, Purple, Modifier.weight(1f))
                StatusChip("下车", config.destination, Green, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(LocalThemePalette.current.radiusSmall)
    Column(
        modifier = modifier
            .padding(end = 6.dp)
            .clip(shape)
            .background(PanelLight.copy(alpha = 0.6f))
            .border(1.dp, Border.copy(alpha = 0.5f), shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, color = TextMuted, fontSize = 9.sp)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun NextBusCard(snapshot: BusSnapshot, config: com.example.xiabanle.model.AppConfig) {
    val next = snapshot.buses.firstOrNull()
    val urgent = next != null && next.travelTime in 1..(config.alertMinutes * 60)
    val accent = if (urgent) Red else Cyan

    TechPanel(glow = accent) {
        Box(modifier = Modifier.padding(20.dp)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("最近到站", color = TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (urgent) "● 即将到站"
                        else when (snapshot.state) {
                            MonitorState.MONITORING -> "○ 监测中"
                            MonitorState.PREVIEW -> "○ 预览数据"
                            MonitorState.ERROR -> "△ 连接异常"
                            MonitorState.STANDBY -> "○ 待机"
                        },
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (next == null) {
                    Text("--", color = TextMuted, fontSize = 52.sp, fontFamily = FontFamily.Monospace)
                    Text("暂无车辆数据", color = TextMuted, fontSize = 12.sp)
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            next.etaMinutes?.toString() ?: "--",
                            color = accent,
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 56.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("分钟", color = TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 10.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        InfoCell("预计到达", next.arrivalTime, Cyan, Modifier.weight(1f))
                        InfoCell("还有站点", "${next.stopsAway} 站", Purple, Modifier.weight(1f))
                        InfoCell("提醒阈值", "${config.alertMinutes} 分钟", Green, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "方向：${config.directionName}",
                    color = TextMuted,
                    fontSize = 10.sp,
                )
            }
            // 角标装饰
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.08f), RoundedCornerShape(20.dp)),
            )
        }
    }
}

@Composable
private fun InfoCell(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = TextMuted, fontSize = 9.sp)
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BusRow(
    bus: BusInfo,
    index: Int,
    config: com.example.xiabanle.model.AppConfig,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val urgent = bus.travelTime in 1..(config.alertMinutes * 60)
    val accent = when {
        selected -> Green
        urgent -> Red
        index == 0 -> Cyan
        else -> TextSecondary
    }
    val shape = RoundedCornerShape(LocalThemePalette.current.radiusSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) Green.copy(alpha = 0.10f)
                else if (index == 0) PanelLight.copy(alpha = 0.7f)
                else Panel.copy(alpha = 0.6f)
            )
            .border(
                1.dp,
                when {
                    selected -> Green.copy(alpha = 0.7f)
                    urgent -> Red.copy(alpha = 0.5f)
                    else -> Border.copy(alpha = 0.4f)
                },
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "#${index + 1}",
            color = TextMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(26.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text("${bus.etaMinutes ?: "--"} 分钟", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("${bus.arrivalTime} · ${bus.stopsAway} 站", color = TextMuted, fontSize = 10.sp)
        }
        if (selected) {
            Text("✓ 提醒此车", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        } else if (urgent) {
            Text("即将到站", color = Red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyBusCard(message: String) {
    TechPanel {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("⌁", color = Cyan, fontSize = 32.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                message.ifBlank { "暂无车辆数据，正在等待刷新…" },
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
