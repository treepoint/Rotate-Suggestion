package com.rotate.suggestion

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast

object SurfaceRotation {

    const val ROTATION_0 = 0
    const val ROTATION_90 = 90
    const val ROTATION_180 = 180
    const val ROTATION_270 = 270

    private const val TAG = "SurfaceRotation"

    @Volatile
    var lastPhysicalRotation: Int? = null

    fun setRotation(context: Context, rotation: Int) {
        // Mapping is inverted intentionally: 90°→3, 270°→1.
        // Without this inversion the screen rotation is mirrored relative to physical device orientation.
        val rotationIndex = when (rotation) {
            ROTATION_0 -> 0
            ROTATION_90 -> 3
            ROTATION_180 -> 2
            ROTATION_270 -> 1
            else -> 0
        }

        var success = false

        // Method 1: SurfaceControl.setDisplayRotation (hidden API, no permission needed)
        success = try {
            setRotationSurfaceControl(context, rotation)
        } catch (e: Exception) {
            LogUtil.w(TAG, "SurfaceControl method failed", e)
            false
        }

        // Method 2: Settings.System.putInt (works on non-Xiaomi devices)
        if (!success) {
            try {
                android.provider.Settings.System.putInt(
                    context.contentResolver,
                    "user_rotation",
                    rotationIndex
                )
                success = true
            } catch (e: Exception) {
                LogUtil.w(TAG, "Direct write failed", e)
            }
        }

        if (!success) {
            LogUtil.w(TAG, "Rotation failed via all methods")
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(context, "Failed to rotate screen. Check permissions.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setRotationSurfaceControl(context: Context, rotation: Int): Boolean {
        try {
            val surfaceControlClass = Class.forName("android.view.SurfaceControl")
            val setDisplayRotationMethod = surfaceControlClass.getDeclaredMethod(
                "setDisplayRotation",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            )
            setDisplayRotationMethod.invoke(null, 0, rotation)
            return true
        } catch (e: Exception) {
            LogUtil.w(TAG, "SurfaceControl method failed", e)
            return false
        }
    }

    fun setRotationToPhysical(context: Context) {
        val last = lastPhysicalRotation
        if (last == null) return

        val rotation = when (last) {
            0 -> ROTATION_0
            90 -> ROTATION_90
            180 -> ROTATION_180
            270 -> ROTATION_270
            else -> ROTATION_0
        }

        setRotation(context, rotation)
    }
}
