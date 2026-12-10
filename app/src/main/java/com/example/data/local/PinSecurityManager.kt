package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest

class PinSecurityManager(context: Context) {

    private val prefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context.applicationContext,
                "yv_tv_browser_secure_pins",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback for test environments without AndroidKeyStore hardware backing
            context.applicationContext.getSharedPreferences(
                "yv_tv_browser_secure_pins_fallback",
                Context.MODE_PRIVATE
            )
        }
    }

    fun hasIncognitoPin(): Boolean = !prefs.getString(KEY_INCOGNITO_PIN_HASH, null).isNullOrEmpty()

    fun hasKidsPin(): Boolean = !prefs.getString(KEY_KIDS_PIN_HASH, null).isNullOrEmpty()

    fun setIncognitoPin(pin: String) {
        if (pin.length != 4) return
        prefs.edit().putString(KEY_INCOGNITO_PIN_HASH, hashPin(pin)).apply()
    }

    fun clearIncognitoPin() {
        prefs.edit().remove(KEY_INCOGNITO_PIN_HASH).apply()
    }

    fun verifyIncognitoPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_INCOGNITO_PIN_HASH, null) ?: return true
        return saved == hashPin(pin)
    }

    fun setKidsPin(pin: String) {
        if (pin.length != 4) return
        prefs.edit().putString(KEY_KIDS_PIN_HASH, hashPin(pin)).apply()
    }

    fun verifyKidsPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_KIDS_PIN_HASH, null) ?: return false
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
