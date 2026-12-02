package com.example.xiabanle.model

/** 默认界面风格。 */
const val DEFAULT_THEME_ID = "mono"

/** 全部可用的界面风格标识（与电脑版一一对应）。 */
val THEME_IDS: Set<String> = setOf("neon", "sakura", "mint", "mono", "cute")

/** 校验界面风格标识，非法值回落到默认风格。 */
fun normalizeThemeId(value: String?): String {
    val id = value?.trim()?.lowercase().orEmpty()
    return if (id in THEME_IDS) id else DEFAULT_THEME_ID
}

/** 应用配置，对应 Windows 版 config.json。 */
data class AppConfig(
    val cityId: String = "040",
    val cityName: String = "广州",
    val lineId: String = "020-80300-0",
    val lineName: String = "B30",
    val directionName: String = "开往护林路总站",
    val stationId: String = "020-10044",
    val stationName: String = "广新路",
    val targetOrder: Int = 18,
    val lat: Double = 23.099196,
    val lng: Double = 113.469046,
    val destination: String = "文冲（石化路南）",
    val launchTime: String = "17:30",
    val startTime: String = "17:45",
    val endTime: String = "18:00",
    // Calendar.DAY_OF_WEEK：周日=1，周一=2 … 周六=7；默认周一至周五。
    val weekdays: Set<Int> = setOf(2, 3, 4, 5, 6),
    val alertMinutes: Int = 3,
    val pollSeconds: Int = 30,
    val sound: Boolean = true,
    val soundType: String = "chime", // chime / bell / ding / urgent / system
    val selectedBusId: String = "",   // 空=任意车到站都提醒；非空=只提醒这辆车
    val autoStart: Boolean = true,
    // 界面风格：neon / sakura / mint / mono / cute，与电脑版一一对应
    val theme: String = DEFAULT_THEME_ID,
    val apiBases: List<String> = listOf(
        "https://ts-api.tundrey.com",
        "https://chelaile-api-server.vercel.app",
    ),
)

data class CityOption(
    val cityId: String,
    val cityName: String,
    val pinyin: String = "",
    val hot: Boolean = false,
)

data class LineOption(
    val lineId: String,
    val lineName: String,
    val direction: Int = 0,
    val startSn: String = "",
    val endSn: String = "",
) {
    val label: String get() = "$lineName｜$startSn → $endSn"
}

data class Station(
    val order: Int,
    val stationId: String,
    val name: String,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
)

data class BusInfo(
    val busId: String = "",
    val order: Int = 0,
    val stopsAway: Int = 0,
    val travelTime: Int = -1,
    val etaMinutes: Int? = null,
    val arrivalTime: String = "--:--",
    val capacity: Int = 0,
    val licence: String = "",
)

enum class MonitorState { STANDBY, MONITORING, PREVIEW, ERROR }

data class BusSnapshot(
    val buses: List<BusInfo> = emptyList(),
    val state: MonitorState = MonitorState.STANDBY,
    val error: String? = null,
    val lastUpdate: String? = null,
    val now: String = "",
    val inWindow: Boolean = false,
    val message: String = "",
)

fun timeToMinutes(text: String): Int? {
    val m = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").matchEntire(text) ?: return null
    return m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
}
