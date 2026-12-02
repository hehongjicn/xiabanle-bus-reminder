package com.example.xiabanle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xiabanle.model.AppConfig
import com.example.xiabanle.model.LineOption
import com.example.xiabanle.model.Station
import com.example.xiabanle.model.timeToMinutes
import com.example.xiabanle.ui.TechColors.Border
import com.example.xiabanle.ui.TechColors.Cyan
import com.example.xiabanle.ui.TechColors.Green
import com.example.xiabanle.ui.TechColors.Panel
import com.example.xiabanle.ui.TechColors.PanelLight
import com.example.xiabanle.ui.TechColors.Purple
import com.example.xiabanle.ui.TechColors.TextMuted
import com.example.xiabanle.ui.TechColors.TextPrimary
import com.example.xiabanle.ui.TechColors.TextSecondary

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val config by vm.config.collectAsState()
    val cities by vm.cities.collectAsState()
    val lines by vm.lines.collectAsState()
    val stations by vm.stations.collectAsState()
    val busy by vm.busy.collectAsState()

    var cityKeyword by remember { mutableStateOf("") }
    var lineKeyword by remember { mutableStateOf("") }
    var showCityPicker by remember { mutableStateOf(false) }
    var showLinePicker by remember { mutableStateOf(false) }
    var showStationPicker by remember { mutableStateOf(false) }
    var showTargetPicker by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(TechColors.Background)) {
        TechBackdrop(Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Cyan)
                }
                Text("系统设置", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                if (busy) Text("···", color = Cyan, fontSize = 20.sp)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    TechPanel(glow = Cyan) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionLabel("线路与站点 · ROUTE", Cyan)

                            // 城市搜索
                            OutlinedTextField(
                                value = cityKeyword,
                                onValueChange = { cityKeyword = it; vm.searchCities(it) },
                                label = { Text("搜索城市（名称或拼音）", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = techTextFieldColors(),
                            )
                            PickerRow(
                                label = "城市",
                                value = "${config.cityName} (${config.cityId})",
                                expanded = showCityPicker,
                                options = cities.map { it.cityName to it.cityId },
                                onExpand = { showCityPicker = it },
                                onSelect = { name, id ->
                                    vm.updateConfig { it.copy(cityName = name, cityId = id) }
                                },
                            )

                            // 线路搜索
                            OutlinedTextField(
                                value = lineKeyword,
                                onValueChange = { lineKeyword = it; vm.searchLines(it) },
                                label = { Text("搜索线路（如 B30 或站名）", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = techTextFieldColors(),
                            )
                            PickerRow(
                                label = "线路方向",
                                value = config.lineName + " " + config.directionName,
                                expanded = showLinePicker,
                                options = lines.map { it.label to it.lineId },
                                onExpand = { showLinePicker = it },
                                onSelect = { _, id ->
                                    val line = lines.find { it.lineId == id }
                                    vm.updateConfig {
                                        it.copy(
                                            lineId = id,
                                            lineName = line?.lineName ?: it.lineName,
                                            directionName = line?.endSn?.let { sn -> "开往$sn" } ?: it.directionName,
                                        )
                                    }
                                    vm.loadStations(id)
                                },
                            )

                            PickerRow(
                                label = "上车站点",
                                value = config.stationName,
                                expanded = showStationPicker,
                                options = stations.map { "${it.order}. ${it.name}" to it },
                                onExpand = { showStationPicker = it },
                                onSelect = { _, st ->
                                    vm.updateConfig {
                                        it.copy(
                                            stationId = st.stationId,
                                            stationName = st.name,
                                            lat = st.lat.takeIf { v -> v != 0.0 } ?: it.lat,
                                            lng = st.lng.takeIf { v -> v != 0.0 } ?: it.lng,
                                        )
                                    }
                                },
                            )

                            PickerRow(
                                label = "目的站（下车）",
                                value = config.destination,
                                expanded = showTargetPicker,
                                options = stations.map { "${it.order}. ${it.name}" to it },
                                onExpand = { showTargetPicker = it },
                                onSelect = { _, st ->
                                    vm.updateConfig { it.copy(destination = st.name, targetOrder = st.order) }
                                },
                                valueOfOption = { it.name },
                            )
                        }
                    }
                }

                item {
                    TechPanel(glow = Purple) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionLabel("时间计划 · SCHEDULE", Purple)
                            TimeWheelField("启动时间", config.launchTime) { v ->
                                vm.updateConfig({ it.copy(launchTime = v) }, restartService = false)
                            }
                            TimeWheelField("监控开始", config.startTime) { v ->
                                vm.updateConfig { it.copy(startTime = v) }
                            }
                            TimeWheelField("监控结束", config.endTime) { v ->
                                vm.updateConfig { it.copy(endTime = v) }
                            }

                            Text("提醒工作日", color = TextSecondary, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val dayNames = listOf("日", "一", "二", "三", "四", "五", "六")
                                dayNames.forEachIndexed { index, name ->
                                    // 索引 0..6 -> Calendar.DAY_OF_WEEK 1..7
                                    val calDay = index + 1
                                    val selected = config.weekdays.contains(calDay)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) Cyan.copy(alpha = 0.2f) else PanelLight)
                                            .border(
                                                1.dp,
                                                if (selected) Cyan else Border,
                                                RoundedCornerShape(9.dp),
                                            )
                                            .clickable {
                                                vm.updateConfig { c ->
                                                    val next = if (selected) c.weekdays - calDay else c.weekdays + calDay
                                                    c.copy(weekdays = next)
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(name, color = if (selected) Cyan else TextMuted, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    TechPanel(glow = Cyan) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionLabel("界面风格 · THEME", Cyan)
                            ThemePicker(
                                current = config.theme,
                                onSelect = { vm.setTheme(it) },
                            )
                        }
                    }
                }

                item {
                    TechPanel(glow = Green) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionLabel("提醒参数 · ALERT", Green)
                            Text("提前提醒：${config.alertMinutes} 分钟", color = TextPrimary, fontSize = 13.sp)
                            Slider(
                                value = config.alertMinutes.toFloat(),
                                valueRange = 1f..15f,
                                steps = 13,
                                onValueChange = { v -> vm.updateConfig { it.copy(alertMinutes = v.toInt()) } },
                                colors = SliderDefaults.colors(thumbColor = Green, activeTrackColor = Green),
                            )
                            Text("轮询间隔：${config.pollSeconds} 秒", color = TextPrimary, fontSize = 13.sp)
                            Slider(
                                value = config.pollSeconds.toFloat(),
                                valueRange = 10f..120f,
                                steps = 21,
                                onValueChange = { v -> vm.updateConfig { it.copy(pollSeconds = v.toInt()) } },
                                colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan),
                            )
                            ToggleRow("提示音", config.sound) { v -> vm.updateConfig { it.copy(sound = v) } }
                            Text("提示音音色", color = TextSecondary, fontSize = 12.sp)
                            val soundOptions = listOf(
                                "默认提示音" to "chime",
                                "清脆铃声" to "bell",
                                "叮咚三连" to "ding",
                                "急促提醒" to "urgent",
                                "系统通知音" to "system",
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(soundOptions.size) { i ->
                                    val (label, value) = soundOptions[i]
                                    val selected = config.soundType == value
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (selected) Green.copy(alpha = 0.2f) else PanelLight)
                                            .border(1.dp, if (selected) Green else Border, RoundedCornerShape(20.dp))
                                            .clickable { vm.updateConfig { it.copy(soundType = value) } }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text(label, color = if (selected) Green else TextMuted, fontSize = 11.sp)
                                    }
                                }
                            }
                            ToggleRow("每天自动启动", config.autoStart) { v ->
                                vm.updateConfig({ it.copy(autoStart = v) }, restartService = false)
                            }
                        }
                    }
                }

                item {
                    Text(
                        "数据来源与声明",
                        color = Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp, top = 12.dp),
                    )
                    Text(
                        "实时公交数据来自「车来了」公开接口，到站时间为估算值，仅供参考，版权归数据提供方所有。本软件仅供个人非商业使用，请遵守相关服务条款。提醒仅在设定时段内触发，同一辆车每天只提醒一次。",
                        color = TextMuted,
                        fontSize = 10.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TechColors.Background,
                checkedTrackColor = Cyan,
                uncheckedTrackColor = PanelLight,
            ),
        )
    }
}

@Composable
private fun TimeWheelField(label: String, value: String, onChange: (String) -> Unit) {
    val parts = value.split(":")
    var hour by remember(value) { mutableIntStateOf(parts.getOrNull(0)?.toIntOrNull() ?: 0) }
    var minute by remember(value) { mutableIntStateOf(parts.getOrNull(1)?.toIntOrNull() ?: 0) }
    // 外部配置变化时同步（例如恢复默认）
    LaunchedEffect(value) {
        val p = value.split(":")
        val h = p.getOrNull(0)?.toIntOrNull()
        val m = p.getOrNull(1)?.toIntOrNull()
        if (h != null && m != null && (h != hour || m != minute)) { hour = h; minute = m }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(72.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(PanelLight.copy(alpha = 0.55f))
                .border(1.dp, Border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            WheelNumber(range = 0..23, value = hour) {
                hour = it
                onChange("%02d:%02d".format(it, minute))
            }
            Text(":", color = Cyan, fontSize = 18.sp, modifier = Modifier.padding(top = 12.dp))
            WheelNumber(range = 0..59, value = minute) {
                minute = it
                onChange("%02d:%02d".format(hour, it))
            }
        }
    }
}

/** 上下滑动的滚轮数字选择器，当前值居中高亮；滑动停止后提交一次。 */
@Composable
private fun WheelNumber(range: IntRange, value: Int, onChange: (Int) -> Unit) {
    val items = remember { (range.first - 2..range.last + 2).toList() }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (value - range.first + 1).coerceAtLeast(0),
    )
    val flingBehavior = rememberSnapFlingBehavior(listState)
    var current by remember { mutableIntStateOf(value) }
    // 滚动中更新当前居中值
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { idx ->
            val v = items.getOrNull(idx + 1) ?: return@collect
            if (v in range) current = v
        }
    }
    // 滑动停止后提交，避免连续保存配置
    LaunchedEffect(listState) {
        var wasScrolling = false
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (wasScrolling && !scrolling && current in range && current != value) onChange(current)
            wasScrolling = scrolling
        }
    }
    Box(
        modifier = Modifier
            .height(76.dp)
            .width(46.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        PanelLight.copy(alpha = 0.15f),
                        Color.Transparent,
                        Color.Transparent,
                        PanelLight.copy(alpha = 0.15f),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        // 中间选中条
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Cyan.copy(alpha = 0.14f))
                .border(1.dp, Cyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
        )
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(items.size) { i ->
                val v = items[i]
                val inRange = v in range
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (inRange) "%02d".format(v) else "",
                        color = if (inRange) Cyan else TextMuted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> PickerRow(
    label: String,
    value: String,
    expanded: Boolean,
    options: List<Pair<String, T>>,
    onExpand: (Boolean) -> Unit,
    onSelect: (String, T) -> Unit,
    valueOfOption: (T) -> String = { "" },
) {
    var open by remember(expanded) { mutableStateOf(expanded) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(PanelLight.copy(alpha = 0.55f))
            .border(1.dp, Border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable { open = true; onExpand(true) }
            .padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(label, color = TextMuted, fontSize = 9.sp)
            Text(value.ifBlank { "点击选择" }, color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false; onExpand(false) },
            modifier = Modifier.background(Panel).heightIn(max = 280.dp),
        ) {
            options.forEach { (labelText, item) ->
                DropdownMenuItem(
                    text = { Text(labelText, color = TextPrimary, fontSize = 12.sp) },
                    onClick = {
                        onSelect(if (valueOfOption(item).isNotBlank()) valueOfOption(item) else labelText, item)
                        open = false
                        onExpand(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun techTextFieldColors() = TextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = Cyan,
    unfocusedLabelColor = TextMuted,
    focusedIndicatorColor = Cyan,
    unfocusedIndicatorColor = Border,
    cursorColor = Cyan,
    focusedContainerColor = PanelLight.copy(alpha = 0.4f),
    unfocusedContainerColor = PanelLight.copy(alpha = 0.4f),
)

/**
 * 界面风格选择器：每张卡片展示该风格的 4 个代表色与名称，选中态高亮描边。
 *
 * @param current 当前生效的风格标识。
 * @param onSelect 点击某张卡片时回调其风格标识。
 */
@Composable
private fun ThemePicker(current: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        THEME_PALETTES.forEach { palette ->
            val selected = palette.id == current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(palette.radiusSmall))
                    .background(if (selected) palette.cyan.copy(alpha = 0.12f) else PanelLight.copy(alpha = 0.45f))
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) palette.cyan else Border,
                        shape = RoundedCornerShape(palette.radiusSmall),
                    )
                    .clickable { onSelect(palette.id) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 代表色预览
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    palette.swatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(swatch)
                                .border(1.dp, palette.border.copy(alpha = 0.8f), RoundedCornerShape(4.dp)),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = palette.name,
                        color = if (selected) palette.cyan else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = palette.description,
                        color = TextMuted,
                        fontSize = 10.sp,
                    )
                }
                if (selected) {
                    Text("✓", color = palette.cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
