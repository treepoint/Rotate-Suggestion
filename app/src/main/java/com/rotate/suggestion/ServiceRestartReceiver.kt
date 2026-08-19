package com.rotate.suggestion

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class ServiceRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "android.intent.action.BOOT_COMPLETED",
            "android.intent.action.USER_PRESENT",
            "com.rotate.suggestion.RESTART_SERVICES" -> {
                restartAllServices(context)
            }
        }
    }

    private fun restartAllServices(context: Context) {
        val autoStart = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getBoolean(MainActivity.PREF_AUTO_START, false)
        if (!autoStart) return

        val overlayIntent = Intent(context, OverlayService::class.java)
        overlayIntent.action = "SHOW"
        ContextCompat.startForegroundService(context, overlayIntent)

        val monitorIntent = Intent(context, RotationMonitorService::class.java)
        ContextCompat.startForegroundService(context, monitorIntent)
    }
}
