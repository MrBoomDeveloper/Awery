package com.mrboomdev.awery.data.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.mrboomdev.awery.core.Awery
import com.mrboomdev.awery.core.context
import com.mrboomdev.awery.core.utils.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val PREFS_NAME = "AwerySecure"
private const val KEY_ALIAS = "awery_secure_values"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val IV_LENGTH = 12
private const val GCM_TAG_LENGTH = 128

private fun getOrCreateKey(): SecretKey {
    val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey?.also {
        return it
    }

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(
        KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
    )

    return generator.generateKey()
}

private fun securePreferences() =
    Awery.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

actual fun saveSecureString(key: String, value: String) {
    if(value.isEmpty()) {
        removeSecureString(key)
        return
    }

    try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())

        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + encrypted

        securePreferences()
            .edit()
            .putString(key, Base64.encodeToString(combined, Base64.NO_WRAP))
            .commit()
    } catch(t: Throwable) {
        Log.e("SecureToken", "Failed to save secure value!", t)
    }
}

actual fun readSecureString(key: String): String? {
    val encoded = try {
        securePreferences().getString(key, null)
    } catch(t: Throwable) {
        Log.e("SecureToken", "Failed to read secure value!", t)
        null
    } ?: return null

    return try {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if(combined.size <= IV_LENGTH) return null

        val iv = combined.copyOfRange(0, IV_LENGTH)
        val encrypted = combined.copyOfRange(IV_LENGTH, combined.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))

        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    } catch(t: Throwable) {
        Log.e("SecureToken", "Failed to decrypt secure value!", t)
        null
    }
}

actual fun removeSecureString(key: String) {
    try {
        securePreferences().edit().remove(key).commit()
    } catch(t: Throwable) {
        Log.e("SecureToken", "Failed to remove secure value!", t)
    }
}
