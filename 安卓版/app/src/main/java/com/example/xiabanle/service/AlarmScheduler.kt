package com.example.xiabanle.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.xiabanle.data.ConfigStore
import com.example.xiabanle.model.timeToMinutes
import java.util.Calendar

/** 按配置的启动时间，每天定时拉起后台监控（对应 Windows 版计划任务）。 */
object AlarmScheduler {

    private const val REQUEST_CODE = 2026

    fun schedule(context: Context) {
        val config = ConfigStore(context).load()
        cancel(context)
        if (!config.autoStart) return
        val minutes = timeToMinutes(config.launchTime) ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.xiabanle.START_MONITOR"
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutes / 60)
            set(Calendar.MINUTE, minutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        try {
            val manager = context.getSystemService(AlarmManager::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                !manager.canScheduleExactAlarms()
            ) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pending)
            } else {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pending)
            }
        } catch (_: Exception) {
            val manager = context.getSystemService(AlarmManager::class.java)
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pending)
        }
    }

    fun cancel(context: Context) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.xiabanle.START_MONITOR"
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        context.getSystemService(AlarmManager::class.java).cancel(pending)
    }
}
