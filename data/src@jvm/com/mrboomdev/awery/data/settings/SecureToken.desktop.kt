package com.mrboomdev.awery.data.settings

import java.util.prefs.Preferences

private const val SECURE_PREFIX = "secure_"

private fun securePreferences(): Preferences =
    Preferences.userNodeForPackage(AwerySettings::class.java)

actual fun saveSecureString(key: String, value: String) {
    val preferences = securePreferences()

    if(value.isEmpty()) {
        preferences.remove(SECURE_PREFIX + key)
    } else {
        preferences.put(SECURE_PREFIX + key, value)
    }
}

actual fun readSecureString(key: String): String? =
    securePreferences().get(SECURE_PREFIX + key, null)

actual fun removeSecureString(key: String) {
    securePreferences().remove(SECURE_PREFIX + key)
}
