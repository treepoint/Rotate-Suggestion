package com.rotate.suggestion

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout

class OverlayService : Service() {
    companion object {
        private const val TAG = "OverlayService"
    }

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private var overlayLayoutParams = WindowManager.LayoutParams()
    private var isShowing = false

    private var iconColor: Int = Color.WHITE
    private var iconColorMix: Int = 127
    private var bgColor: Int = Color.BLACK
    private var bgColorMix: Int = 127
    private var iconSize: Int = 32
    private var iconOpacity: Int = 204
    private var iconBgPadding: Int = 12
    private var iconOffset: Int = 80
    private var iconStyle: Int = 0

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(1, createNotification())
    }

    private var currentOrientation = -1
    private var isLandscape = false

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "SHOW" -> {
                val prefs = getSharedPreferences("settings", MODE_PRIVATE)
       iconOffset = prefs.getInt("overlay_icon_offset", 80)
                currentOrientation = intent.getIntExtra("orientation", -1)
                val forcePortrait = intent.getBooleanExtra("force_portrait", false)
                isLandscape = if (forcePortrait) false else (currentOrientation != 90 && currentOrientation != 270)
                showOverlay()
            }
            "HIDE" -> {
                hideOverlay()
                stopForeground(true)
                stopSelf()
            }
            "UPDATE_APPEARANCE" -> {
                loadAppearanceSettings()
                if (isShowing) applyAppearanceToView()
            }
        }
        return START_STICKY
    }

    private fun showOverlay() {
        if (isShowing) return

        overlayLayoutParams = WindowManager.LayoutParams().apply {
            width = WindowManager.LayoutParams.WRAP_CONTENT
            height = WindowManager.LayoutParams.WRAP_CONTENT
            type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            format = PixelFormat.TRANSLUCENT
            gravity = Gravity.BOTTOM or (if (isLandscape) Gravity.END else Gravity.START)
            val offsetPx = (iconOffset * resources.displayMetrics.density).toInt()
            x = offsetPx
            y = offsetPx
        }

        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_view, null).apply {
            setOnClickListener {
                rotateToNextOrientation()
                hideOverlay()
            }
        }

        loadAppearanceSettings()

        windowManager.addView(overlayView, overlayLayoutParams)
        isShowing = true
        applyAppearanceToView()
    }

  private fun loadAppearanceSettings() {
        val prefs = getSharedPreferences("settings", Service.MODE_PRIVATE)
        iconColor = prefs.getInt("overlay_icon_color", Color.WHITE)
        iconColorMix = prefs.getInt("overlay_icon_color_mix", 127)
        bgColor = prefs.getInt("overlay_bg_color", Color.BLACK)
        bgColorMix = prefs.getInt("overlay_bg_color_mix", 127)
        iconSize = prefs.getInt("overlay_icon_size", 32)
        iconOpacity = prefs.getInt("overlay_icon_opacity", 204)
        iconBgPadding = prefs.getInt("overlay_icon_padding", 12)
        iconOffset = prefs.getInt("overlay_icon_offset", 80)
        iconStyle = prefs.getInt("overlay_icon_style", 0)
        if (isShowing) {
            applyAppearanceToView()
            updatePosition()
        }
    }

    private fun updatePosition() {
        val offsetPx = (iconOffset * resources.displayMetrics.density).toInt()
        overlayLayoutParams.x = offsetPx
        overlayLayoutParams.y = offsetPx
        windowManager.updateViewLayout(overlayView, overlayLayoutParams)
    }

    private fun applyAppearanceToView() {
        val background = overlayView.findViewById<LinearLayout>(R.id.overlayBackground)
        val rotationIcon = overlayView.findViewById<ImageView>(R.id.rotationIcon)

        val iconRes = when (iconStyle) {
            0 -> R.drawable.ic_rotate_1
            1 -> R.drawable.ic_rotate_2
            2 -> R.drawable.ic_rotate_3
            3 -> R.drawable.ic_rotate_4
            4 -> R.drawable.ic_rotate_5
            5 -> R.drawable.ic_rotate_6
            6 -> R.drawable.ic_rotate_7
            7 -> R.drawable.ic_rotate_8
            8 -> R.drawable.ic_rotate_9
            9 -> R.drawable.ic_rotate_10
            10 -> R.drawable.ic_rotate_11
            11 -> R.drawable.ic_rotate_12
            else -> R.drawable.ic_rotate_1
        }
        rotationIcon.setImageResource(iconRes)

        val iconMixedR = if (iconColorMix <= 127) {
            (Color.red(iconColor) * iconColorMix / 127).toInt()
        } else {
            (Color.red(iconColor) + (255 - Color.red(iconColor)) * (iconColorMix - 127) / 128).toInt()
        }
        val iconMixedG = if (iconColorMix <= 127) {
            (Color.green(iconColor) * iconColorMix / 127).toInt()
        } else {
            (Color.green(iconColor) + (255 - Color.green(iconColor)) * (iconColorMix - 127) / 128).toInt()
        }
        val iconMixedB = if (iconColorMix <= 127) {
            (Color.blue(iconColor) * iconColorMix / 127).toInt()
        } else {
            (Color.blue(iconColor) + (255 - Color.blue(iconColor)) * (iconColorMix - 127) / 128).toInt()
        }

        val bgMixedR = if (bgColorMix <= 127) {
            (Color.red(bgColor) * bgColorMix / 127).toInt()
        } else {
            (Color.red(bgColor) + (255 - Color.red(bgColor)) * (bgColorMix - 127) / 128).toInt()
        }
        val bgMixedG = if (bgColorMix <= 127) {
            (Color.green(bgColor) * bgColorMix / 127).toInt()
        } else {
            (Color.green(bgColor) + (255 - Color.green(bgColor)) * (bgColorMix - 127) / 128).toInt()
        }
        val bgMixedB = if (bgColorMix <= 127) {
            (Color.blue(bgColor) * bgColorMix / 127).toInt()
        } else {
            (Color.blue(bgColor) + (255 - Color.blue(bgColor)) * (bgColorMix - 127) / 128).toInt()
        }

        val bgAlpha = iconOpacity
        val bgColorWithAlpha = Color.argb(bgAlpha, bgMixedR, bgMixedG, bgMixedB)

        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(bgColorWithAlpha)
        }
        background.background = drawable
        background.setPadding(iconBgPadding, iconBgPadding, iconBgPadding, iconBgPadding)

        val iconColorWithOpacity = Color.argb(iconOpacity, iconMixedR, iconMixedG, iconMixedB)
        rotationIcon.setColorFilter(iconColorWithOpacity, android.graphics.PorterDuff.Mode.SRC_IN)

        val sizePx = (iconSize * resources.displayMetrics.density).toInt()
        val params = LinearLayout.LayoutParams(sizePx, sizePx)
        rotationIcon.layoutParams = params
    }

    private fun hideOverlay() {
        if (!isShowing) return

        if (::overlayView.isInitialized && overlayView.isAttachedToWindow) {
            windowManager.removeView(overlayView)
        }
        isShowing = false
    }

    private fun rotateToNextOrientation() {
        SurfaceRotation.setRotationToPhysical(this)

        try {
            @Suppress("DEPRECATION")
            val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(50)
                }
            }
        } catch (e: Exception) {
            LogUtil.w(TAG, "Vibration failed", e)
        }
    }

    private fun createNotification(): Notification {
        val channelId = "rotate_suggestion_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Rotate Suggestion Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows rotation suggestion icon"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        return android.app.Notification.Builder(this, channelId)
            .setContentTitle("Rotate Suggestion")
            .setContentText("Service is running")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        cleanupOverlay()
    }

    override fun onDestroy() {
        super.onDestroy()
        cleanupOverlay()
    }

    private fun cleanupOverlay() {
        if (::overlayView.isInitialized && overlayView.isAttachedToWindow) {
            windowManager.removeView(overlayView)
        }
        isShowing = false
    }
}
