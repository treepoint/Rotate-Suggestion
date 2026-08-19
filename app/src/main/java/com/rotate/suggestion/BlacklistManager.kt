package com.rotate.suggestion

import android.content.Context
import android.content.SharedPreferences

object BlacklistManager {

    private const val PREFS_NAME = "settings"
    private const val KEY_BLACKLIST = "blacklist_packages"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getBlacklist(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_BLACKLIST, emptySet()) ?: emptySet()
    }

    fun isInBlacklist(context: Context, packageName: String): Boolean {
        return getBlacklist(context).contains(packageName)
    }

    fun addToBlacklist(context: Context, packageName: String) {
        val current = getBlacklist(context).toMutableSet()
        current.add(packageName)
        getPrefs(context).edit().putStringSet(KEY_BLACKLIST, current).apply()
    }

    fun removeFromBlacklist(context: Context, packageName: String) {
        val current = getBlacklist(context).toMutableSet()
        current.remove(packageName)
        getPrefs(context).edit().putStringSet(KEY_BLACKLIST, current).apply()
    }

    fun clearBlacklist(context: Context) {
        getPrefs(context).edit().remove(KEY_BLACKLIST).apply()
    }
}
