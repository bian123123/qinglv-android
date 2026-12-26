package com.qinglv.health.data

import android.content.Context
import java.io.File

/**
 * Device-local app-lock preference. Keep it in noBackupFilesDir so a restore
 * onto a different phone cannot enable a lock configured on the old phone.
 * Presence of the marker means enabled; file creation/unlink is atomic.
 */
object PrivacySettings {
    private const val MARKER = "qinglv-privacy-lock"
    const val LOCK_AFTER_MS: Long = 30_000L

    private fun marker(context: Context) = File(context.applicationContext.noBackupFilesDir, MARKER)

    fun isEnabled(context: Context): Boolean = marker(context).exists()

    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        val file = marker(context)
        if (enabled) {
            if (!file.exists()) check(file.createNewFile()) { "无法启用本机应用锁" }
        } else if (file.exists()) {
            check(file.delete()) { "无法关闭本机应用锁" }
        }
    }
}
