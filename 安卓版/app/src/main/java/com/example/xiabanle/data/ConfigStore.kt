package com.example.xiabanle.data

import android.content.Context
import com.example.xiabanle.model.AppConfig
import com.example.xiabanle.model.normalizeThemeId

/** 用 SharedPreferences 保存配置（JSON 字符串），逻辑与 Windows 版 config.json 一致。 */
class ConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("xiabanle_prefs", Context.MODE_PRIVATE)

    companion object {
        // 1=旧版（weekdays 存 UI 索引 0=周日，且默认错成周日~周四）
        // 2=新版（weekdays 存 Calendar.DAY_OF_WEEK，1=周日，默认周一~周五）
        private const val CONFIG_VERSION = 2
    }

    fun load(): AppConfig = try {
        val raw = prefs.getString("config", null)
        if (raw.isNullOrBlank()) AppConfig()
        else {
            val c = AppConfig()
            val o = org.json.JSONObject(raw)
            val storedVersion = o.optInt("config_version", 1)
            // 旧版 weekdays 存的是 UI 索引（0=周日…6=周六），与 Calendar 值天然错位；
            // 且无论默认值还是用户手动选过的，都不可靠，统一重置为周一~周五。
            val weekdays = if (storedVersion < CONFIG_VERSION) {
                c.weekdays
            } else {
                o.optJSONArray("weekdays")?.let { arr ->
                    (0 until arr.length()).map { arr.optInt(it) }.toSet()
                }?.filter { it in 1..7 }?.toSet()?.ifEmpty { c.weekdays } ?: c.weekdays
            }
            c.copy(
                cityId = o.optString("city_id", c.cityId),
                cityName = o.optString("city_name", c.cityName),
                lineId = o.optString("line_id", c.lineId),
                lineName = o.optString("line_name", c.lineName),
                directionName = o.optString("direction_name", c.directionName),
                stationId = o.optString("station_id", c.stationId),
                stationName = o.optString("station_name", c.stationName),
                targetOrder = o.optInt("target_order", c.targetOrder),
                lat = o.optDouble("lat", c.lat),
                lng = o.optDouble("lng", c.lng),
                destination = o.optString("destination", c.destination),
                launchTime = o.optString("launch_time", c.launchTime),
                startTime = o.optString("start_time", c.startTime),
                endTime = o.optString("end_time", c.endTime),
                weekdays = weekdays,
                alertMinutes = o.optInt("alert_minutes", c.alertMinutes),
                pollSeconds = o.optInt("poll_seconds", c.pollSeconds),
                sound = o.optBoolean("sound", c.sound),
                soundType = o.optString("sound_type", c.soundType),
                selectedBusId = o.optString("selected_bus_id", c.selectedBusId),
                autoStart = o.optBoolean("auto_start", c.autoStart),
                theme = normalizeThemeId(o.optString("theme", c.theme)),
            )
        }
    } catch (_: Exception) {
        AppConfig()
    }

    fun save(config: AppConfig) {
        val o = org.json.JSONObject().apply {
            put("city_id", config.cityId)
            put("city_name", config.cityName)
            put("line_id", config.lineId)
            put("line_name", config.lineName)
            put("direction_name", config.directionName)
            put("station_id", config.stationId)
            put("station_name", config.stationName)
            put("target_order", config.targetOrder)
            put("lat", config.lat)
            put("lng", config.lng)
            put("destination", config.destination)
            put("launch_time", config.launchTime)
            put("start_time", config.startTime)
            put("end_time", config.endTime)
            put("config_version", CONFIG_VERSION)
            put("weekdays", org.json.JSONArray(config.weekdays.sorted()))
            put("alert_minutes", config.alertMinutes)
            put("poll_seconds", config.pollSeconds)
            put("sound", config.sound)
            put("sound_type", config.soundType)
            put("selected_bus_id", config.selectedBusId)
            put("auto_start", config.autoStart)
            put("theme", config.theme)
        }
        prefs.edit().putString("config", o.toString()).apply()
    }
}
