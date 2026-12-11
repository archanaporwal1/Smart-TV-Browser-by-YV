package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest

class PinSecurityManager(context: Context) {

    private val appContext = context.applicationContext

    private val fallbackPrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(
            "yv_tv_browser_secure_pins_fallback",
            Context.MODE_PRIVATE
        )
    }

    private val prefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                "yv_tv_browser_secure_pins",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Throwable) {
            fallbackPrefs
        }
    }

    private fun safeGetString(key: String): String? {
        return runCatching { prefs.getString(key, null) }
            .getOrElse { fallbackPrefs.getString(key, null) }
    }

    private fun safePutString(key: String, value: String) {
        val written = runCatching { prefs.edit().putString(key, value).apply() }.isSuccess
        if (!written) {
            fallbackPrefs.edit().putString(key, value).apply()
        }
    }

    private fun safeRemove(key: String) {
        runCatching { prefs.edit().remove(key).apply() }
        fallbackPrefs.edit().remove(key).apply()
    }

    fun hasIncognitoPin(): Boolean = !safeGetString(KEY_INCOGNITO_PIN_HASH).isNullOrEmpty()

    fun hasKidsPin(): Boolean = !safeGetString(KEY_KIDS_PIN_HASH).isNullOrEmpty()

    fun setIncognitoPin(pin: String) {
        if (pin.length != 4) return
        safePutString(KEY_INCOGNITO_PIN_HASH, hashPin(pin))
    }

    fun clearIncognitoPin() {
        safeRemove(KEY_INCOGNITO_PIN_HASH)
    }

    fun verifyIncognitoPin(pin: String): Boolean {
        val saved = safeGetString(KEY_INCOGNITO_PIN_HASH) ?: return true
        return saved == hashPin(pin)
    }

    fun setKidsPin(pin: String) {
        if (pin.length != 4) return
        safePutString(KEY_KIDS_PIN_HASH, hashPin(pin))
    }

    fun verifyKidsPin(pin: String): Boolean {
        val saved = safeGetString(KEY_KIDS_PIN_HASH) ?: return false
        return saved == hashPin(pin)
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("yv_tv_pin_salt_$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_INCOGNITO_PIN_HASH = "incognito_pin_hash"
        private const val KEY_KIDS_PIN_HASH = "kids_pin_hash"
    }
}
