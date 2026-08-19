package com.rotate.suggestion

import android.content.Context
import android.provider.Settings

object RotationUtils {

    private const val ACCELEROMETER_ROTATE = "accelerometer_rotate"

    fun isAutoRotateEnabled(context: Context): Boolean {
        return Settings.System.getInt(
            context.contentResolver,
            ACCELEROMETER_ROTATE,
            0
        ) == 1
    }

    fun getCurrentRotation(context: Context): Int {
        return try {
            Settings.System.getInt(
                context.contentResolver,
                "user_rotation"
            )
        } catch (e: Settings.SettingNotFoundException) {
            0
        }
    }
}
