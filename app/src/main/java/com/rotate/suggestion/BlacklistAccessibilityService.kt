package com.rotate.suggestion

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.content.Intent

class BlacklistAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "BlacklistA11y"
        @Volatile
        var currentForegroundPackage: String? = null
        @Volatile
        var foregroundPackageKnown = false
        const val ACTION_FOREGROUND_PACKAGE_CHANGED = "com.rotate.suggestion.FOREGROUND_PACKAGE_CHANGED"
    }

    private var currentPackage: String? = null

    override fun onServiceConnected() {
        LogUtil.d(TAG, "Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val packageName = event.packageName?.toString() ?: return
        if (packageName in IgnoredPackages.PACKAGES) {
            LogUtil.d(TAG, "Ignoring package: $packageName")
            return
        }
        handleForegroundPackage(packageName)
    }

    private fun handleForegroundPackage(packageName: String) {
        if (packageName == currentPackage) {
            return
        }

        currentPackage = packageName
        currentForegroundPackage = packageName
        LogUtil.d(TAG, "Foreground package changed: $packageName")

        foregroundPackageKnown = true
        sendBroadcast(Intent(ACTION_FOREGROUND_PACKAGE_CHANGED).apply {
            setPackage("com.rotate.suggestion")
            putExtra("foreground_package", packageName)
        })
    }

    override fun onInterrupt() {
        LogUtil.d(TAG, "Accessibility service interrupted")
    }
}
