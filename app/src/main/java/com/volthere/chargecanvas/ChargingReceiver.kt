package com.volthere.chargecanvas

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/** Opens the dashboard when a charger is connected, with a notification fallback. */
class ChargingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && !isCharging(context)) return
        val dashboard = Intent(context, ChargingDashboardActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(ChargingDashboardActivity.EXTRA_OPENED_BY_CHARGER, true)
        }
        // Physical power connection is a user-visible event. Some Android/OEM policies may
        // still deny a background activity launch; the notification below remains usable then.
        runCatching { context.startActivity(dashboard) }
        postFallbackNotification(context, dashboard)
    }

    private fun isCharging(context: Context): Boolean {
        val sticky = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = sticky?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
        return status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
            status == android.os.BatteryManager.BATTERY_STATUS_FULL
    }

    private fun postFallbackNotification(context: Context, dashboard: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channelId = "charging_dashboard"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(
                channelId, "Charging dashboard", NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Fallback entry point when Android blocks auto-open." })
        }
        val pending = PendingIntent.getActivity(context, 10, dashboard,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = android.app.Notification.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Charging dashboard")
            .setContentText("Tap to view live charging details")
            .setContentIntent(pending)
            .setVisibility(android.app.Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .build()
        manager.notify(10, notification)
    }
}
