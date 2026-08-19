package com.rotate.suggestion

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

class OverlayManager(private val context: Context) {

    val isOverlayEnabled: Boolean
        get() {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else {
                true
            }
        }

    fun showOverlay() {
        val intent = Intent(context, OverlayService::class.java)
        intent.action = "SHOW"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun hideOverlay() {
        val intent = Intent(context, OverlayService::class.java)
        intent.action = "HIDE"
        context.startService(intent)
    }
}
