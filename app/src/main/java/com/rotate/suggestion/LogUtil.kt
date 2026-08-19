package com.rotate.suggestion

import android.util.Log

object LogUtil {

    private const val TAG_PREFIX = "Rotate/"

    fun d(msg: String) {
        if (BuildConfig.DEBUG_BUILD && Log.isLoggable(TAG_PREFIX, Log.DEBUG)) {
            Log.d(TAG_PREFIX, msg)
        }
    }

    fun d(tag: String, msg: String) {
        if (BuildConfig.DEBUG_BUILD && Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, msg)
        }
    }

    fun w(msg: String) {
        if (BuildConfig.DEBUG_BUILD && Log.isLoggable(TAG_PREFIX, Log.WARN)) {
            Log.w(TAG_PREFIX, msg)
        }
    }

    fun w(tag: String, msg: String) {
        if (BuildConfig.DEBUG_BUILD && Log.isLoggable(tag, Log.WARN)) {
            Log.w(tag, msg)
        }
    }

    fun w(msg: String, throwable: Throwable) {
        if (BuildConfig.DEBUG_BUILD && Log.isLoggable(TAG_PREFIX, Log.WARN)) {
            Log.w(TAG_PREFIX, msg, throwable)
        }
    }

    fun w(tag: String, msg: String, throwable: Throwable) {
        if (BuildConfig.DEBUG_BUILD && Log.isLoggable(tag, Log.WARN)) {
            Log.w(tag, msg, throwable)
        }
    }

    fun e(msg: String) {
        Log.e(TAG_PREFIX, msg)
    }

    fun e(tag: String, msg: String) {
        Log.e(tag, msg)
    }

    fun e(msg: String, throwable: Throwable) {
        Log.e(TAG_PREFIX, msg, throwable)
    }

    fun e(tag: String, msg: String, throwable: Throwable) {
        Log.e(tag, msg, throwable)
    }
}
