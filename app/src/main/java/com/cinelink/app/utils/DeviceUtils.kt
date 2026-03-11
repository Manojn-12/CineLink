package com.cinelink.app.utils

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest

object DeviceUtils {
    /**
     * Generates a SHA-256 hash of the ANDROID_ID.
     * This provides a stable, privacy-compliant identifier for the device
     * without requiring dangerous permissions (like READ_PHONE_STATE).
     */
    fun getDeviceHash(context: Context): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown_device_${System.currentTimeMillis()}"

        val bytes = androidId.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.fold("") { str, it -> str + "%02x".format(it) }
    }
}