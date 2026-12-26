package com.qinglv.health.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val downloadPageUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val releaseNotes: List<String>
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: AppUpdateInfo) : UpdateState
    data class Downloading(val info: AppUpdateInfo, val progressPercent: Int) : UpdateState
    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFile: File,
        val needsPermissionHint: Boolean = false
    ) : UpdateState
    data class Error(val message: String, val info: AppUpdateInfo? = null) : UpdateState
}

object AppUpdater {
    private const val MANIFEST_URL = "https://bian123123.github.io/foxmart-downloads/versions.json"
    private const val APP_KEY = "qinglv"

    suspend fun checkForUpdate(currentVersionCode: Int): Result<AppUpdateInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("$MANIFEST_URL?t=${System.currentTimeMillis()}")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    instanceFollowRedirects = true
                    setRequestProperty("Cache-Control", "no-cache")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("检查更新失败 (HTTP $code)")
                    }
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val root = JSONObject(body)
                    val appObj = root.optJSONObject(APP_KEY) ?: return@runCatching null

                    val remoteCode = appObj.optInt("versionCode", 0)
                    if (remoteCode <= currentVersionCode) {
                        return@runCatching null
                    }

                    val notesArr = appObj.optJSONArray("releaseNotes")
                    val notes = mutableListOf<String>()
                    if (notesArr != null) {
                        for (i in 0 until notesArr.length()) {
                            notes += notesArr.optString(i)
                        }
                    }

                    AppUpdateInfo(
                        versionCode = remoteCode,
                        versionName = appObj.optString("versionName", ""),
                        apkUrl = appObj.optString("apkUrl", ""),
                        downloadPageUrl = appObj.optString(
                            "downloadPageUrl",
                            "https://bian123123.github.io/foxmart-downloads/"
                        ),
                        sizeBytes = appObj.optLong("sizeBytes", 0L),
                        sha256 = appObj.optString("sha256", "").trim().lowercase(),
                        releaseNotes = notes
                    )
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun downloadAndVerifyApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean up any older cached APKs
            updatesDir.listFiles()?.forEach { it.delete() }

            val targetFile = File(updatesDir, "QingLv-${info.versionName}.apk")
            val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("下载失败 (HTTP $code)")
                }
                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: info.sizeBytes
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                var lastReportedPct = -1

                conn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReportedPct) {
                                    lastReportedPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }

                onProgress(100)

                if (info.sha256.isNotBlank()) {
                    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualHash.equals(info.sha256, ignoreCase = true)) {
                        targetFile.delete()
                        error("安装包校验失败（SHA-256 不匹配），请重试")
                    }
                }

                targetFile
            } finally {
                conn.disconnect()
            }
        }
    }

    /**
     * Launches the Android package installer for [apkFile].
     * Returns true if the installer was launched, or false if the user must first grant
     * "Install unknown apps" permission (settings screen will be opened automatically).
     */
    fun triggerInstall(context: Context, apkFile: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    fun openInBrowser(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
