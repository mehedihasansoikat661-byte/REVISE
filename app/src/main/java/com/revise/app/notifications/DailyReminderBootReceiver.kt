package com.revise.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("revise_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("daily_reminder_enabled", false)) {
            val hour = prefs.getInt("daily_reminder_hour", 20)
            val minute = prefs.getInt("daily_reminder_minute", 0)
            DailyReminderReceiver.schedule(context, hour, minute)
        }
    }
}
