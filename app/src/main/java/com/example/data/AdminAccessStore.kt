package com.example.data

import android.content.Context
import java.security.MessageDigest

interface AdminAccessStore {
    fun hasPin(): Boolean
    fun verifyPin(pin: String): Boolean
    fun savePin(pin: String)
    fun clearPin()
    fun isLocked(): Boolean
    fun setLocked(locked: Boolean)
}

class SharedPrefsAdminAccessStore(
    context: Context,
    private val userId: String
) : AdminAccessStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private fun pinKey() = "admin_pin_hash_$userId"
    private fun lockedKey() = "admin_locked_$userId"

    override fun hasPin(): Boolean = !prefs.getString(pinKey(), null).isNullOrBlank()

    override fun verifyPin(pin: String): Boolean {
        val savedHash = prefs.getString(pinKey(), null) ?: return true
        return savedHash == hashPin(userId, pin.trim())
    }

    override fun savePin(pin: String) {
        val clean = pin.trim()
        require(clean.length in 4..6 && clean.all(Char::isDigit)) {
            "El PIN debe tener entre 4 y 6 dígitos."
        }
        prefs.edit().putString(pinKey(), hashPin(userId, clean)).apply()
    }

    override fun clearPin() {
        prefs.edit()
            .remove(pinKey())
            .putBoolean(lockedKey(), false)
            .apply()
    }

    override fun isLocked(): Boolean {
        return hasPin() && prefs.getBoolean(lockedKey(), false)
    }

    override fun setLocked(locked: Boolean) {
        prefs.edit().putBoolean(lockedKey(), locked && hasPin()).apply()
    }

    companion object {
        private const val PREFS_NAME = "futsalhg_admin_access"

        internal fun hashPin(userId: String, pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("futsalhg_sub9:$userId:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
