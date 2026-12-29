package com.mrboomdev.awery.data.settings

/**
 * Stores small secret values (like an auth token).
 * Android implementation encrypts values with a Keystore key.
 * Desktop implementation stores values in preferences.
 */
expect fun saveSecureString(key: String, value: String)

expect fun readSecureString(key: String): String?

expect fun removeSecureString(key: String)
