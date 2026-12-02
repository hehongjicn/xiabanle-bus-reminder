package com.example.xiabanle.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.xiabanle.MainActivity
import com.example.xiabanle.R
import com.example.xiabanle.data.BusApi
import com.example.xiabanle.data.ConfigStore
import com.example.xiabanle.model.AppConfig
import com.example.xiabanle.model.BusInfo
import com.example.xiabanle.model.BusSnapshot
import com.example.xiabanle.model.MonitorState
import com.example.xiabanle.model.timeToMinutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** 监控状态单例，UI 与服务共享。 */
object MonitorHub {
    private val _snapshot = MutableStateFlow(BusSnapshot())
    val snapshot: StateFlow<BusSnapshot> = _snapshot
    fun update(value: BusSnapshot) { _snapshot.value = value }
}

class ReminderService : Service() {

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + job)
    private lateinit var configStore: ConfigStore
    private var alertedBusIds = mutableSetOf<String>()
    private var alertedDate: String = ""
    private var startedAt = 0L

    companion object {
        const val ACTION_START = "com.example.xiabanle.SERVICE_START"
        const val ACTION_STOP = "com.example.xiabanle.SERVICE_STOP"
        const val ACTION_TEST = "com.example.xiabanle.SERVICE_TEST"
        const val CHANNEL_REMINDER = "xiabanle_reminder"
        const val CHANNEL_FOREGROUND = "xiabanle_foreground"

        fun start(context: Context) {
            val intent = Intent(context, ReminderService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ReminderService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }

        fun testAlert(context: Context) {
            val intent = Intent(context, ReminderService::class.java).setAction(ACTION_TEST)
            context.startService(intent)
        }

        fun inWindow(config: AppConfig, now: Calendar = Calendar.getInstance()): Boolean {
            if (now.get(Calendar.DAY_OF_WEEK) !in config.weekdays) return false
            val current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val start = timeToMinutes(config.startTime) ?: return false
            val end = timeToMinutes(config.endTime) ?: return false
            return current in start..end
        }
    }

    override fun onCreate() {
        super.onCreate()
        configStore = ConfigStore(this)
        createChannels()
        startForeground(1001, buildForegroundNotification("后台监控已启动"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TEST -> {
                scope.launch {
                    val cfg = configStore.load()
                    triggerAlert(cfg, test = true)
                }
                return START_STICKY
            }
        }
        if (startedAt == 0L) {
            startedAt = System.currentTimeMillis()
            scope.launch { pollLoop() }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        MonitorHub.update(MonitorHub.snapshot.value.copy(state = MonitorState.STANDBY))
        super.onDestroy()
    }

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FOREGROUND,
                getString(R.string.channel_foreground),
                NotificationManager.IMPORTANCE_LOW,
            )
        )
        // 提示音由 App 自行播放（可切换音色），因此提醒通道不绑定固定声音，避免双重响铃。
        manager.deleteNotificationChannel(CHANNEL_REMINDER)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDER,
                getString(R.string.channel_reminder),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                enableVibration(true)
                setSound(null, null)
            }
        )
    }

    private fun buildForegroundNotification(text: String): android.app.Notification {
        val intent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_FOREGROUND)
            .setSmallIcon(R.drawable.ic_stat_bus)
            .setContentTitle("下班咯 · 后台监控")
            .setContentText(text)
            .setContentIntent(intent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateForeground(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(1001, buildForegroundNotification(text))
    }

    private suspend fun pollLoop() {
        while (scope.isActive) {
            val config = configStore.load()
            val now = Calendar.getInstance()
            val inWindow = inWindow(config, now)
            if (!inWindow) {
                MonitorHub.update(
                    MonitorHub.snapshot.value.copy(
                        state = MonitorState.STANDBY,
                        inWindow = false,
                        buses = emptyList(),
                        now = timeText(now),
                        message = "待机中 · 仅在 ${config.startTime}–${config.endTime} 工作日提醒",
                    )
                )
                updateForeground("待机中 · ${config.startTime} 开始监控")
                delay(60_000)
                continue
            }
            try {
                val buses = BusApi.getRealtime(config)
                val snapshot = BusSnapshot(
                    buses = buses,
                    state = MonitorState.MONITORING,
                    inWindow = true,
                    lastUpdate = timeText(now),
                    now = timeText(now),
                    message = "监控中 · 约 ${config.alertMinutes} 分钟时提醒",
                )
                MonitorHub.update(snapshot)
                updateForeground("监控中 · ${buses.size} 辆车 · ${timeText(now)} 更新")
                checkAlert(config, buses, now)
            } catch (e: Exception) {
                MonitorHub.update(
                    MonitorHub.snapshot.value.copy(
                        state = MonitorState.ERROR,
                        error = e.message ?: "未知错误",
                        now = timeText(now),
                        message = "数据获取失败：${e.message ?: "未知错误"}",
                    )
                )
                updateForeground("数据获取失败，正在重试")
            }
            delay(maxOf(10, minOf(300, config.pollSeconds)) * 1000L)
        }
    }

    private fun checkAlert(config: AppConfig, buses: List<BusInfo>, now: Calendar) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now.time)
        if (alertedDate != today) {
            alertedDate = today
            alertedBusIds.clear()
        }
        val threshold = maxOf(1, config.alertMinutes) * 60
        // 若用户指定了某辆车，只关注这辆车；否则任意车到站都提醒。
        val candidates = if (config.selectedBusId.isBlank()) buses
                         else buses.filter { it.busId == config.selectedBusId }
        for (bus in candidates) {
            val travel = bus.travelTime
            if (travel <= 0 || travel > threshold) continue
            val key = bus.busId.ifBlank { "${travel}-${bus.arrivalTime}" }
            if (alertedBusIds.contains(key)) continue
            alertedBusIds.add(key)
            triggerAlert(config, bus = bus)
            break
        }
    }

    private fun triggerAlert(config: AppConfig, bus: BusInfo? = null, test: Boolean = false) {
        val minutes = bus?.etaMinutes ?: config.alertMinutes
        val arrival = bus?.arrivalTime?.takeIf { it != "--:--" } ?: "预计几分钟后"
        val stops = bus?.stopsAway ?: 0
        val stopText = if (stops > 0) "，还有约 $stops 站" else ""
        val prefix = if (test) "【测试提醒】" else ""
        val message = "${prefix}${config.lineName} 快到「${config.stationName}」了！\n\n" +
            "预计 $minutes 分钟后到站（$arrival）$stopText\n" +
            "方向：${config.directionName}\n" +
            "下车站点：${config.destination}"

        val intent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_stat_bus)
            .setContentTitle("下班咯 · 到站提醒")
            .setContentText(message.replace("\n", " "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(intent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        getSystemService(NotificationManager::class.java).notify(2001, notification)

        if (config.sound) playSound(config.soundType)

        // 短暂持有唤醒锁，保证通知及时送达
        try {
            val pm = getSystemService(PowerManager::class.java)
            val lock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "xiabanle:alert")
            lock?.acquire(3000L)
            lock?.release()
        } catch (_: Exception) {
        }
    }

    private fun playSound(type: String) {
        try {
            if (type == "system") {
                val soundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(applicationContext, soundUri)?.play()
                return
            }
            val resId = when (type) {
                "bell" -> R.raw.sound_bell
                "ding" -> R.raw.sound_ding
                "urgent" -> R.raw.sound_urgent
                else -> R.raw.chime
            }
            val player = android.media.MediaPlayer.create(applicationContext, resId)
            player?.setOnCompletionListener { it.release() }
            player?.start()
        } catch (_: Exception) {
        }
    }
}

private fun timeText(calendar: Calendar): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(calendar.time)
