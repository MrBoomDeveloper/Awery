package com.mrboomdev.awery.android

import android.content.DesktopSharedPreferences

actual object AndroidUtils {
    private val prefs = mutableMapOf<String, SharedPreferences>()

    actual fun getSharedPreferences(name: String): SharedPreferences {
        return synchronized(prefs) {
            prefs.getOrPut(name) { DesktopSharedPreferences(name) }
        }
    }

    actual fun createPreferenceScreen(name: String): PreferenceScreen {
        return PreferenceScreen()
    }
}
