package com.example.xiabanle.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.xiabanle.data.BusApi
import com.example.xiabanle.data.ConfigStore
import com.example.xiabanle.model.AppConfig
import com.example.xiabanle.model.BusSnapshot
import com.example.xiabanle.model.CityOption
import com.example.xiabanle.model.LineOption
import com.example.xiabanle.model.MonitorState
import com.example.xiabanle.model.Station
import com.example.xiabanle.model.normalizeThemeId
import com.example.xiabanle.service.AlarmScheduler
import com.example.xiabanle.service.MonitorHub
import com.example.xiabanle.service.ReminderService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppViewModel(private val context: Context) : ViewModel() {

    val appContext: Context = context.applicationContext
    private val configStore = ConfigStore(context)

    private val _config = MutableStateFlow(configStore.load())
    val config: StateFlow<AppConfig> = _config

    val snapshot: StateFlow<BusSnapshot> = MonitorHub.snapshot

    private val _cities = MutableStateFlow<List<CityOption>>(emptyList())
    val cities: StateFlow<List<CityOption>> = _cities

    private val _lines = MutableStateFlow<List<LineOption>>(emptyList())
    val lines: StateFlow<List<LineOption>> = _lines

    private val _stations = MutableStateFlow<List<Station>>(emptyList())
    val stations: StateFlow<List<Station>> = _stations

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning

    init {
        viewModelScope.launch {
            try { _cities.value = BusApi.getCities(_config.value) } catch (_: Exception) {}
        }
        // 进入时拉一次实时数据作为预览（后台监控运行时由服务更新状态，不打扰）
        if (!_serviceRunning.value) refresh()
    }

    fun notify(text: String) { _message.value = text }
    fun consumeMessage() { _message.value = null }

    /** 单参数重载，方便 trailing lambda 写法。 */
    fun updateConfig(transform: (AppConfig) -> AppConfig) = updateConfig(transform, true)

    fun updateConfig(transform: (AppConfig) -> AppConfig, restartService: Boolean) {
        val next = transform(_config.value)
        _config.value = next
        configStore.save(next)
        AlarmScheduler.schedule(context)
        if (restartService && _serviceRunning.value) {
            ReminderService.stop(context)
            ReminderService.start(context)
        }
    }

    fun setServiceState(running: Boolean) { _serviceRunning.value = running }

    /**
     * 切换界面风格。
     *
     * 仅影响配色，不影响后台监控，因此不重启提醒服务。
     *
     * @param theme 界面风格标识（neon / sakura / mint / mono / cute），非法值回落到默认风格。
     */
    fun setTheme(theme: String) {
        val normalized = normalizeThemeId(theme)
        if (_config.value.theme == normalized) return
        updateConfig({ it.copy(theme = normalized) }, restartService = false)
    }

    fun refresh() {
        viewModelScope.launch {
            _busy.value = true
            try {
                val buses = BusApi.getRealtime(_config.value)
                MonitorHub.update(
                    MonitorHub.snapshot.value.copy(
                        buses = buses,
                        state = MonitorState.PREVIEW,
                        lastUpdate = nowText(),
                        now = nowText(),
                        message = "手动刷新 · ${buses.size} 辆车",
                    )
                )
            } catch (e: Exception) {
                notify("刷新失败：${e.message ?: "未知错误"}")
            } finally {
                _busy.value = false
            }
        }
    }

    fun searchCities(keyword: String) {
        viewModelScope.launch {
            try { _cities.value = BusApi.getCities(_config.value, keyword) } catch (_: Exception) {}
        }
    }

    fun searchLines(keyword: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                _lines.value = BusApi.searchLines(_config.value, keyword)
                if (_lines.value.isEmpty()) notify("没找到匹配的线路")
            } catch (e: Exception) {
                notify("搜索失败：${e.message ?: "未知错误"}")
            } finally {
                _busy.value = false
            }
        }
    }

    fun loadStations(lineId: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                _stations.value = BusApi.getStations(_config.value, lineId)
            } catch (e: Exception) {
                notify("站点加载失败：${e.message ?: "未知错误"}")
            } finally {
                _busy.value = false
            }
        }
    }

    fun testAlert() { ReminderService.testAlert(context) }

    private fun nowText(): String =
        java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(context.applicationContext) as T
    }
}
