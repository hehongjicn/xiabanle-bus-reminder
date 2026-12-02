package com.example.xiabanle.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderService.start(context)
        AlarmScheduler.schedule(context)
    }
}
