package com.qinglv.health.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale

data class WebDavConfig(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val remotePath: String = DEFAULT_REMOTE_PATH,
    val encryptPassword: String = "",
    val lastSyncAt: Long = 0L,
    val lastSyncSummary: String = ""
) {
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()

    companion object {
        const val JIANGUOYUN_URL = "https://dav.jianguoyun.com/dav/"
        const val DEFAULT_REMOTE_PATH = "QingLv/qinglv-backup.json"
    }
}

object WebDavStore {
    private const val PREFS_NAME = "qinglv_webdav_sync"
    private const val KEY_SERVER_URL = "server_url"
    private const val KEY_USERNAME = "username"
    private const val KEY_PASSWORD = "password"
    private const val KEY_REMOTE_PATH = "remote_path"
    private const val KEY_ENCRYPT_PASSWORD = "encrypt_password"
    private const val KEY_LAST_SYNC_AT = "last_sync_at"
    private const val KEY_LAST_SYNC_SUMMARY = "last_sync_summary"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): WebDavConfig {
        val p = prefs(context)
        return WebDavConfig(
            serverUrl = p.getString(KEY_SERVER_URL, "").orEmpty(),
            username = p.getString(KEY_USERNAME, "").orEmpty(),
            password = p.getString(KEY_PASSWORD, "").orEmpty(),
            remotePath = p.getString(KEY_REMOTE_PATH, WebDavConfig.DEFAULT_REMOTE_PATH)
                .orEmpty()
                .ifBlank { WebDavConfig.DEFAULT_REMOTE_PATH },
            encryptPassword = p.getString(KEY_ENCRYPT_PASSWORD, "").orEmpty(),
            lastSyncAt = p.getLong(KEY_LAST_SYNC_AT, 0L),
            lastSyncSummary = p.getString(KEY_LAST_SYNC_SUMMARY, "").orEmpty()
        )
    }

    fun save(context: Context, config: WebDavConfig) {
        prefs(context).edit()
            .putString(KEY_SERVER_URL, config.serverUrl.trim())
            .putString(KEY_USERNAME, config.username.trim())
            .putString(KEY_PASSWORD, config.password)
            .putString(
                KEY_REMOTE_PATH,
                config.remotePath.trim().trimStart('/').ifBlank { WebDavConfig.DEFAULT_REMOTE_PATH }
            )
            .putString(KEY_ENCRYPT_PASSWORD, config.encryptPassword)
            .apply()
    }

    fun recordSync(context: Context, summary: String) {
        prefs(context).edit()
            .putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())
            .putString(KEY_LAST_SYNC_SUMMARY, summary)
            .apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun summarySubtitle(context: Context): String {
        val cfg = load(context)
        if (!cfg.isConfigured) return "坚果云 / NAS 私有云端备份与多机同步"
        return if (cfg.lastSyncAt > 0L) {
            val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
            val timeStr = fmt.format(Date(cfg.lastSyncAt))
            if (cfg.lastSyncSummary.isNotBlank()) "${cfg.lastSyncSummary} · $timeStr" else "已同步 · $timeStr"
        } else {
            "已配置 WebDAV · 点击上传或恢复"
        }
    }
}

object WebDavClient {
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 25_000

    internal fun normalizeServerUrl(raw: String): String {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "请先填写 WebDAV 服务器地址" }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: throw IllegalArgumentException("WebDAV 服务器地址格式无效")
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        require(host.isNotEmpty()) { "WebDAV 服务器地址缺少主机名" }
        if (scheme == "http") {
            require(isPrivateLanHost(host)) { "公网 WebDAV 必须使用 HTTPS 地址以保护账号与健康数据" }
        } else {
            require(scheme == "https") { "WebDAV 地址必须以 https:// 开头（局域网 NAS 可用 http://）" }
        }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    internal fun resolveRemoteUrl(serverUrl: String, remotePath: String): String {
        val base = normalizeServerUrl(serverUrl)
        val cleanSegments = remotePath.trim()
            .trimStart('/')
            .split('/')
            .filter { it.isNotBlank() && it != "." && it != ".." }
        require(cleanSegments.isNotEmpty()) { "请填写有效的远程文件路径（例如 QingLv/qinglv-backup.json）" }
        val encoded = cleanSegments.joinToString("/") { seg ->
            URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }
        return base + encoded
    }

    private fun isPrivateLanHost(host: String): Boolean {
        if (host == "localhost" || host == "127.0.0.1" || host.endsWith(".local")) return true
        if (host.startsWith("192.168.") || host.startsWith("10.")) return true
        val parts = host.split('.')
        if (parts.size == 4 && parts[0] == "172") {
            val second = parts[1].toIntOrNull() ?: return false
            if (second in 16..31) return true
        }
        return false
    }

    private fun basicAuthHeader(username: String, password: String): String {
        val raw = "${username.trim()}:$password".toByteArray(Charsets.UTF_8)
        return "Basic " + Base64.getEncoder().encodeToString(raw)
    }

    suspend fun testConnection(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(config.serverUrl)
            require(config.username.isNotBlank() && config.password.isNotBlank()) { "请填写账号与应用密码" }
            val auth = basicAuthHeader(config.username, config.password)
            val code = requestStatus(base, "OPTIONS", auth)
            when (code) {
                in 200..299, 207 -> "连接成功，WebDAV 服务可用"
                401, 403 -> throw IllegalStateException("认证失败（HTTP $code），请检查账号或应用专用密码")
                405 -> {
                    // Some WebDAV servers reject OPTIONS; verify auth with GET on base
                    val fallback = requestStatus(base, "GET", auth)
                    if (fallback in 200..299 || fallback == 207 || fallback == 404) {
                        "连接成功，WebDAV 服务可用"
                    } else if (fallback == 401 || fallback == 403) {
                        throw IllegalStateException("认证失败（HTTP $fallback），请检查账号或应用专用密码")
                    } else {
                        throw IllegalStateException("服务器返回 HTTP $fallback，请检查 WebDAV 地址")
                    }
                }
                else -> throw IllegalStateException("服务器返回 HTTP $code，请检查 WebDAV 地址")
            }
        }
    }

    suspend fun uploadBackup(config: WebDavConfig, rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetUrl = resolveRemoteUrl(config.serverUrl, config.remotePath)
            require(config.username.isNotBlank() && config.password.isNotBlank()) { "请填写账号与应用密码" }
            val auth = basicAuthHeader(config.username, config.password)

            val payload = if (config.encryptPassword.isNotEmpty()) {
                val pwdChars = config.encryptPassword.toCharArray()
                try {
                    EncryptedBackup.encrypt(rawJson, pwdChars)
                } finally {
                    pwdChars.fill('\u0000')
                }
            } else {
                rawJson
            }

            ensureParentDirectories(config.serverUrl, config.remotePath, auth)

            val bytes = payload.toByteArray(Charsets.UTF_8)
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", auth)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setFixedLengthStreamingMode(bytes.size)
            }
            try {
                conn.outputStream.use { it.write(bytes) }
                val code = conn.responseCode
                when (code) {
                    in 200..299 -> if (config.encryptPassword.isNotEmpty()) "已加密上传" else "已上传至云端"
                    401, 403 -> throw IllegalStateException("认证失败（HTTP $code），请检查账号或应用密码")
                    409 -> throw IllegalStateException("远程目录不存在（HTTP 409），请检查同步路径")
                    507 -> throw IllegalStateException("云端网盘空间不足（HTTP 507）")
                    else -> throw IllegalStateException("上传失败（HTTP $code）")
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun downloadBackup(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetUrl = resolveRemoteUrl(config.serverUrl, config.remotePath)
            require(config.username.isNotBlank() && config.password.isNotBlank()) { "请填写账号与应用密码" }
            val auth = basicAuthHeader(config.username, config.password)

            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Authorization", auth)
            }
            try {
                val code = conn.responseCode
                when (code) {
                    in 200..299 -> {
                        val raw = conn.inputStream.use { input ->
                            val out = ByteArrayOutputStream()
                            val buf = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > EncryptedBackup.MAX_ENVELOPE_BYTES) {
                                    throw IllegalStateException("云端备份文件过大，已中止下载")
                                }
                                out.write(buf, 0, read)
                            }
                            out.toString(Charsets.UTF_8.name())
                        }
                        if (EncryptedBackup.isEncrypted(raw) && config.encryptPassword.isNotEmpty()) {
                            val pwdChars = config.encryptPassword.toCharArray()
                            try {
                                EncryptedBackup.decrypt(raw, pwdChars)
                            } finally {
                                pwdChars.fill('\u0000')
                            }
                        } else {
                            raw
                        }
                    }
                    404 -> throw IllegalStateException("云端暂无备份文件（404），请先执行一次上传")
                    401, 403 -> throw IllegalStateException("认证失败（HTTP $code），请检查账号或应用密码")
                    else -> throw IllegalStateException("下载失败（HTTP $code）")
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun ensureParentDirectories(serverUrl: String, remotePath: String, auth: String) {
        val base = normalizeServerUrl(serverUrl)
        val segments = remotePath.trim()
            .trimStart('/')
            .split('/')
            .filter { it.isNotBlank() && it != "." && it != ".." }
        if (segments.size <= 1) return
        var current = base
        for (i in 0 until segments.size - 1) {
            val encoded = URLEncoder.encode(segments[i], "UTF-8").replace("+", "%20")
            current = "$current$encoded/"
            runCatching { requestStatus(current, "MKCOL", auth) }
        }
    }

    private fun requestStatus(url: String, method: String, auth: String): Int {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", auth)
        }
        return try {
            conn.responseCode
        } finally {
            conn.disconnect()
        }
    }
}
