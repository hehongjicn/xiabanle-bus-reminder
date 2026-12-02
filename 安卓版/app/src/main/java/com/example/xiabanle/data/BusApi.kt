package com.example.xiabanle.data

import com.example.xiabanle.model.AppConfig
import com.example.xiabanle.model.BusInfo
import com.example.xiabanle.model.CityOption
import com.example.xiabanle.model.LineOption
import com.example.xiabanle.model.Station
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 车来了实时数据接口，依次尝试主备地址。 */
object BusApi {

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")

    private fun requestJson(path: String, bases: List<String>): JSONObject? {
        var lastError: Exception? = null
        for (base in bases) {
            val url = "${base.trimEnd('/')}$path"
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 12_000
                conn.readTimeout = 12_000
                conn.requestMethod = "GET"
                conn.setRequestProperty("User-Agent", "Xiabanle-Android/1.0")
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = BufferedReader(InputStreamReader(stream, "UTF-8")).use { it.readText() }
                return JSONObject(text)
            } catch (e: Exception) {
                lastError = e
            } finally {
                conn?.disconnect()
            }
        }
        throw lastError ?: RuntimeException("接口请求失败")
    }

    suspend fun getCities(config: AppConfig, keyword: String = ""): List<CityOption> = withContext(Dispatchers.IO) {
        val data = requestJson("/v1/cities?hot_only=false", config.apiBases)
        val arr = data?.optJSONArray("cities") ?: return@withContext emptyList<CityOption>()
        val kw = keyword.trim().lowercase()
        val result = mutableListOf<CityOption>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val name = item.optString("cityName", "")
            val pinyin = item.optString("pinyin", "")
            if (kw.isNotBlank() && !name.lowercase().contains(kw) && !pinyin.lowercase().contains(kw)) continue
            result.add(
                CityOption(
                    cityId = item.optString("cityId", ""),
                    cityName = name,
                    pinyin = pinyin,
                    hot = item.optBoolean("hot", false),
                )
            )
        }
        result.sortBy { it.pinyin }
        result.take(30)
    }

    suspend fun searchLines(config: AppConfig, keyword: String): List<LineOption> = withContext(Dispatchers.IO) {
        if (keyword.isBlank()) return@withContext emptyList()
        val data = requestJson(
            "/v1/search?city_id=${encode(config.cityId)}&keyword=${encode(keyword)}",
            config.apiBases,
        ) ?: return@withContext emptyList()
        val arr = data.optJSONArray("lines") ?: return@withContext emptyList()
        val result = mutableListOf<LineOption>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val name = item.optString("name").ifBlank { item.optString("lineNo") }
            val dirs = item.optJSONArray("directions")
            if (dirs == null || dirs.length() == 0) {
                val id = item.optString("lineId", "")
                if (id.isNotBlank()) result.add(LineOption(id, name))
                continue
            }
            for (j in 0 until dirs.length()) {
                val d = dirs.optJSONObject(j) ?: continue
                val id = d.optString("lineId", "")
                if (id.isBlank()) continue
                result.add(
                    LineOption(
                        lineId = id,
                        lineName = name,
                        direction = d.optInt("direction", 0),
                        startSn = d.optString("startSn", ""),
                        endSn = d.optString("endSn", ""),
                    )
                )
            }
        }
        result.take(30)
    }

    suspend fun getStations(config: AppConfig, lineId: String): List<Station> = withContext(Dispatchers.IO) {
        if (lineId.isBlank()) return@withContext emptyList()
        val data = requestJson(
            "/v1/lines/detail?city_id=${encode(config.cityId)}&line_id=${encode(lineId)}",
            config.apiBases,
        ) ?: return@withContext emptyList()
        val arr = data.optJSONArray("stations") ?: return@withContext emptyList()
        val result = mutableListOf<Station>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            result.add(
                Station(
                    order = item.optInt("order", 0),
                    stationId = item.optString("sId", ""),
                    name = item.optString("sn", ""),
                    lat = item.optDouble("wgsLat", 0.0),
                    lng = item.optDouble("wgsLng", 0.0),
                )
            )
        }
        result.sortBy { it.order }
        result
    }

    suspend fun getRealtime(config: AppConfig): List<BusInfo> = withContext(Dispatchers.IO) {
        val path = "/v1/lines/realtime?" +
            "city_id=${encode(config.cityId)}" +
            "&line_id=${encode(config.lineId)}" +
            "&target_order=${config.targetOrder}" +
            "&station_id=${encode(config.stationId)}" +
            "&lat=${config.lat}&lng=${config.lng}"
        val data = requestJson(path, config.apiBases)
            ?: throw RuntimeException("实时数据接口请求失败")
        if (!data.has("buses")) throw RuntimeException("实时数据格式异常")
        val arr = data.optJSONArray("buses") ?: return@withContext emptyList()
        val result = mutableListOf<BusInfo>()
        for (i in 0 until arr.length()) {
            val bus = arr.optJSONObject(i) ?: continue
            val order = bus.optInt("order", 0)
            if (order > config.targetOrder) continue
            val eta = bus.optJSONObject("eta")
            val travel = eta?.optInt("travelTime", -1) ?: -1
            if (travel == 0) continue
            val arrivalMs = eta?.optLong("arrivalTime", -1L) ?: -1L
            val display = eta?.optString("displayTime", "") ?: ""
            val arrival = if (display.isNotBlank()) display
            else if (arrivalMs > 0) {
                val s = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                s.format(java.util.Date(arrivalMs))
            } else "--:--"
            val etaMinutes = if (travel > 0) maxOf(1, Math.round(travel / 60.0).toInt()) else null
            result.add(
                BusInfo(
                    busId = bus.optString("busId", ""),
                    order = order,
                    stopsAway = maxOf(0, config.targetOrder - order),
                    travelTime = travel,
                    etaMinutes = etaMinutes,
                    arrivalTime = arrival,
                    capacity = bus.optInt("capacity", 0),
                    licence = bus.optString("licence", ""),
                )
            )
        }
        result.sortBy { if (it.travelTime > 0) it.travelTime else Int.MAX_VALUE }
        result.take(5)
    }
}
