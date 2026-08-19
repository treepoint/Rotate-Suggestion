package com.rotate.suggestion

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings

class RotationMonitorService : Service(), SensorEventListener {

    private var notificationStarted = false
    private var mainActivityVisible = false
    private var foregroundPackageKnown = false

    private val handler = Handler(Looper.getMainLooper())
    private var autoRotateEnabled = false
    private var overlayVisible = false
    private var lastPhysicalOrientation = -1
    private var overlayVisibleDuration = 1000L
    private val DEBOUNCE_MS = 250L
    private lateinit var sensorManager: SensorManager
    private var sensorListenerRegistered = false
    private var initialized = false

    private fun init() {
        if (initialized) return
        initialized = true
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        val durationTenths = prefs.getInt("overlay_visible_duration", 10)
        overlayVisibleDuration = durationTenths * 100L

        autoRotateEnabled = RotationUtils.isAutoRotateEnabled(this)
        registerScreenReceiver()
        registerSettingsObserver()
        registerSensorListener()
        AppStatus.monitorServiceRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        init()
        when (intent?.action) {
            "ACTION_MAIN_ACTIVITY_VISIBLE" -> {
                mainActivityVisible = true
                handler.post { ensureOverlayVisible() }
            }
            "ACTION_MAIN_ACTIVITY_HIDDEN" -> {
                mainActivityVisible = false
                pendingPhysicalOrientation = -1
                handler.post { cancelOverlayTimeout() }
            }
            "STOP" -> {
                stopForeground(true)
                stopSelf()
            }
            "START_SERVICE" -> {
                if (intent?.getBooleanExtra("main_activity_visible", false) == true) {
                    mainActivityVisible = true
                }
                if (mainActivityVisible && !autoRotateEnabled) {
                    handler.post { ensureOverlayVisible() }
                }
            }
        }

        if (intent != null && intent.hasExtra("overlay_visible_duration")) {
            val durationFromIntent = intent.getIntExtra("overlay_visible_duration", 10)
            overlayVisibleDuration = durationFromIntent * 100L
            prefs.edit().putInt("overlay_visible_duration", durationFromIntent).apply()
        }
        if (!notificationStarted) {
            startForegroundService()
        }
        return START_STICKY
    }

    private fun startForegroundService() {
        if (notificationStarted) return
        notificationStarted = true

        val channelId = "rotate_monitor_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Rotation Monitor Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors device rotation"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Rotate Suggestion")
            .setContentText("Monitoring rotation")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()

        try {
            startForeground(2, notification)
        } catch (e: Exception) {
            LogUtil.w(TAG, "Error starting foreground service", e)
        }

    }

     override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private var pendingPhysicalOrientation = -1
    private val rotationCheckRunnable = Runnable { checkAndShowOrHideOverlay() }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]

        var physicalOrientation = -1
        if (y > 3) {
            physicalOrientation = 0
        } else if (x < -3) {
            physicalOrientation = 90
        } else if (y < -3) {
            physicalOrientation = 180
        } else if (x > 3) {
            physicalOrientation = 270
        }

        if (physicalOrientation != lastPhysicalOrientation && physicalOrientation != -1) {
            SurfaceRotation.lastPhysicalRotation = physicalOrientation
            lastPhysicalOrientation = physicalOrientation
            handler.removeCallbacks(rotationCheckRunnable)
            pendingPhysicalOrientation = physicalOrientation
            handler.postDelayed(rotationCheckRunnable, DEBOUNCE_MS)
        }
    }

    private fun checkAndShowOrHideOverlay() {
        if (pendingPhysicalOrientation == -1) return
        if (autoRotateEnabled) {
            pendingPhysicalOrientation = -1
            if (overlayVisible) hideOverlay()
            return
        }

        val currentScreenRotation = getScreenRotation()
        val physicalDegrees = physicalOrientationToDegrees(pendingPhysicalOrientation)

        if (mainActivityVisible) {
            ensureOverlayVisible()
        } else if (physicalDegrees != currentScreenRotation) {
            showOverlayForRotation()
        } else if (overlayVisible) {
            hideOverlay()
        }
        pendingPhysicalOrientation = -1
    }

    override fun onUnbind(intent: Intent?): Boolean {
        try {
            unregisterReceiver(screenReceiver)
            unregisterSensorListener()
        } catch (e: Exception) {
            LogUtil.w(TAG, "Error unregistering", e)
        }
        return true
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        try {
            registerScreenReceiver()
            registerSensorListener()
        } catch (e: Exception) {
            LogUtil.w(TAG, "Error re-registering listeners", e)
        }
    }

    override fun onDestroy() {
        try {
            unregisterSensorListener()
            unregisterReceiver(screenReceiver)
            settingsObserver?.let { contentResolver.unregisterContentObserver(it) }
        } catch (e: Exception) {
            LogUtil.w(TAG, "Error cleaning up", e)
        }
        handler.removeCallbacksAndMessages(null)
        AppStatus.monitorServiceRunning = false

        val overlayManager = OverlayManager(this)
        if (overlayManager.isOverlayEnabled) {
            overlayManager.hideOverlay()
        }

        try {
            stopForeground(true)
            getSystemService(NotificationManager::class.java).cancel(2)
        } catch (e: Exception) {
            LogUtil.w(TAG, "Error stopping foreground", e)
        }

        super.onDestroy()
    }

    private fun registerSensorListener() {
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer != null && !sensorListenerRegistered) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
            sensorListenerRegistered = true
        }
    }

    private fun unregisterSensorListener() {
        if (sensorListenerRegistered) {
            sensorManager.unregisterListener(this)
            sensorListenerRegistered = false
        }
    }

     private fun cancelOverlayTimeout() {
        handler.removeCallbacks(rotationCheckRunnable)
        if (overlayVisible) {
            val overlayManager = OverlayManager(this)
            overlayManager.hideOverlay()
            overlayVisible = false
        }
    }

    private fun getScreenRotation(): Int {
        return try {
            Settings.System.getInt(
                contentResolver,
                "user_rotation"
            ) * 90
        } catch (e: Settings.SettingNotFoundException) {
            0
        }
    }

    private fun physicalOrientationToDegrees(orientation: Int): Int {
        return when (orientation) {
            0 -> 0
            90 -> 90
            180 -> 180
            270 -> 270
            else -> -1
        }
    }

    private fun showOverlayForRotation() {
        val overlayManager = OverlayManager(this)
        if (!overlayManager.isOverlayEnabled) return

        if (mainActivityVisible) return

        LogUtil.d(TAG, "showOverlayForRotation: mainActivityVisible=$mainActivityVisible, foregroundPackageKnown=$foregroundPackageKnown, currentForegroundPackage=${BlacklistAccessibilityService.currentForegroundPackage}")

        if (isInBlacklist()) return

        handler.removeCallbacksAndMessages(null)

        val orientation = SurfaceRotation.lastPhysicalRotation
        handler.post {
            val showIntent = Intent(this, OverlayService::class.java).apply {
                action = "SHOW"
                putExtra("orientation", orientation)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(showIntent)
            } else {
                startService(showIntent)
            }
            overlayVisible = true
        }

        handler.postDelayed({
            if (overlayVisible) {
                overlayManager.hideOverlay()
                overlayVisible = false
            }
        }, overlayVisibleDuration)
    }

    private fun hideOverlay() {
        val overlayManager = OverlayManager(this)
        overlayManager.hideOverlay()
        overlayVisible = false
    }

    private fun ensureOverlayVisible() {
        val overlayManager = OverlayManager(this)
        if (!overlayManager.isOverlayEnabled) return
        if (autoRotateEnabled) {
            if (overlayVisible) hideOverlay()
            return
        }

        LogUtil.d(TAG, "ensureOverlayVisible: mainActivityVisible=$mainActivityVisible, autoRotateEnabled=$autoRotateEnabled, foregroundPackageKnown=$foregroundPackageKnown, currentForegroundPackage=${BlacklistAccessibilityService.currentForegroundPackage}")

        if (isInBlacklist()) {
            if (overlayVisible) hideOverlay()
            return
        }

        handler.removeCallbacksAndMessages(null)

        handler.post {
            if (!overlayVisible) {
                val showIntent = Intent(this, OverlayService::class.java).apply {
                    action = "SHOW"
                    putExtra("orientation", SurfaceRotation.lastPhysicalRotation)
                    putExtra("force_portrait", mainActivityVisible)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(showIntent)
                } else {
                    startService(showIntent)
                }
                overlayVisible = true
            }
        }
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(BlacklistAccessibilityService.ACTION_FOREGROUND_PACKAGE_CHANGED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(screenReceiver, filter)
            }
        } catch (e: Exception) {
            LogUtil.w(TAG, "Error registering screen receiver", e)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BlacklistAccessibilityService.ACTION_FOREGROUND_PACKAGE_CHANGED -> {
                    LogUtil.d(TAG, "Foreground package changed broadcast received")
                    foregroundPackageKnown = true
                    handler.post {
                        if (autoRotateEnabled && overlayVisible) {
                            hideOverlay()
                        } else if (!autoRotateEnabled) {
                            if (isInBlacklist()) {
                                if (overlayVisible) hideOverlay()
                            } else {
                                if (mainActivityVisible && !overlayVisible) {
                                    ensureOverlayVisible()
                                }
                            }
                        }
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    handler.post {
                        registerSensorListener()
                        lastPhysicalOrientation = -1
                        if (autoRotateEnabled) {
                            hideOverlay()
                        } else if (mainActivityVisible) {
                            ensureOverlayVisible()
                        }
                    }
                    handler.postDelayed({
                        lastPhysicalOrientation = -1
                    }, 1000)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    handler.post {
                        unregisterSensorListener()
                        if (overlayVisible) {
                            hideOverlay()
                        }
                    }
                }
            }
        }
    }

    private var settingsObserver: ContentObserver? = null

    private fun registerSettingsObserver() {
        settingsObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                try {
                    val newState = Settings.System.getInt(
                        contentResolver,
                        "accelerometer_rotate",
                        0
                    ) == 1

                    if (newState != autoRotateEnabled) {
                        autoRotateEnabled = newState
                        handler.post {
                            if (autoRotateEnabled) {
                                hideOverlay()
                            }
                        }
                    }
                } catch (e: Exception) {
                    LogUtil.w(TAG, "Error checking auto-rotate state", e)
                }
            }
        }

        contentResolver.registerContentObserver(
            Settings.System.getUriFor("accelerometer_rotate"),
            false,
            settingsObserver!!
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private val prefs
        get() = getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun isInBlacklist(): Boolean {
        val foregroundApp = BlacklistAccessibilityService.currentForegroundPackage
        if (foregroundApp.isNullOrEmpty()) {
            LogUtil.d(TAG, "No foreground package yet, not checking blacklist")
            return false
        }
        val inBlacklist = BlacklistManager.isInBlacklist(this, foregroundApp)
        LogUtil.d(TAG, "Foreground: $foregroundApp, In blacklist: $inBlacklist")
        return inBlacklist
    }

    companion object {
        private const val TAG = "RotationMonitor"
    }
}
