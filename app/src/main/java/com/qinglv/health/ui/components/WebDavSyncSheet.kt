package com.qinglv.health.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.EncryptedBackup
import com.qinglv.health.data.WebDavClient
import com.qinglv.health.data.WebDavConfig
import com.qinglv.health.data.WebDavStore
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch

@Composable
fun WebDavSyncSheet(
    onExportJson: suspend () -> String,
    onDownloadedJson: (String) -> Unit,
    onConfigUpdated: () -> Unit,
    onInfoMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initial = remember { WebDavStore.load(context) }

    var serverUrl by remember { mutableStateOf(initial.serverUrl) }
    var username by remember { mutableStateOf(initial.username) }
    var password by remember { mutableStateOf(initial.password) }
    var remotePath by remember { mutableStateOf(initial.remotePath) }
    var encryptPassword by remember { mutableStateOf(initial.encryptPassword) }
    var showPassword by remember { mutableStateOf(false) }
    var showEncryptPassword by remember { mutableStateOf(false) }

    var busyAction by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun currentConfig(): WebDavConfig = WebDavConfig(
        serverUrl = serverUrl.trim(),
        username = username.trim(),
        password = password,
        remotePath = remotePath.trim().trimStart('/').ifBlank { WebDavConfig.DEFAULT_REMOTE_PATH },
        encryptPassword = encryptPassword
    )

    val busy = busyAction != null
    val canOperate = !busy && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()
    val encryptInvalid = encryptPassword.isNotEmpty() && encryptPassword.length < EncryptedBackup.MIN_PASSWORD_LENGTH

    QingLvBottomSheet(
        onDismissRequest = onDismiss,
        contentHorizontalPadding = 20.dp
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(QingLvColors.VioletSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudSync,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WebDAV 云同步",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = "同步到你自己的坚果云 / NAS，不同账号与路径互不干扰",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick preset chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isJgy = serverUrl.contains("jianguoyun.com", ignoreCase = true)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isJgy) QingLvColors.VioletSoft else QingLvColors.InputSurface)
                    .bounceClickable(enabled = !busy, pressedScale = 0.96f) {
                        serverUrl = WebDavConfig.JIANGUOYUN_URL
                        statusMessage = null
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "填入坚果云地址",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isJgy) QingLvColors.VioletPrimary else QingLvColors.InkSecondary
                )
            }
            if (initial.isConfigured) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(enabled = !busy, pressedScale = 0.96f) {
                            WebDavStore.clear(context)
                            serverUrl = ""
                            username = ""
                            password = ""
                            remotePath = WebDavConfig.DEFAULT_REMOTE_PATH
                            encryptPassword = ""
                            statusMessage = true to "已清除本机 WebDAV 配置"
                            onConfigUpdated()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "清除配置",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = QingLvColors.InkMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Form fields
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftInputField(
                value = serverUrl,
                onValueChange = { serverUrl = it.take(240) },
                label = "服务器地址（HTTPS 或局域网 NAS）",
                placeholder = WebDavConfig.JIANGUOYUN_URL,
                enabled = !busy
            )
            SoftInputField(
                value = username,
                onValueChange = { username = it.take(120) },
                label = "账号 / 邮箱",
                placeholder = "例如坚果云登录邮箱",
                enabled = !busy
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftInputField(
                    value = password,
                    onValueChange = { password = it.take(160) },
                    label = "应用专用密码",
                    placeholder = "坚果云请在安全选项中生成应用密码",
                    enabled = !busy,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
                SoftIconButton(
                    icon = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (showPassword) "隐藏密码" else "显示密码",
                    tint = QingLvColors.InkSecondary,
                    containerColor = QingLvColors.InputSurface,
                    touchSize = 44.dp,
                    iconSize = 20.dp,
                    onClick = { showPassword = !showPassword }
                )
            }
            SoftInputField(
                value = remotePath,
                onValueChange = { remotePath = it.take(160) },
                label = "远程同步路径（多用户共用网盘时修改此处即可隔离）",
                placeholder = WebDavConfig.DEFAULT_REMOTE_PATH,
                enabled = !busy
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftInputField(
                    value = encryptPassword,
                    onValueChange = { encryptPassword = it.take(64) },
                    label = "端到端加密密码（可选，≥8 位）",
                    placeholder = "留空则明文同步；填写后先 AES-256 加密再上传",
                    enabled = !busy,
                    isError = encryptInvalid,
                    visualTransformation = if (showEncryptPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
                SoftIconButton(
                    icon = if (showEncryptPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (showEncryptPassword) "隐藏加密密码" else "显示加密密码",
                    tint = QingLvColors.InkSecondary,
                    containerColor = QingLvColors.InputSurface,
                    touchSize = 44.dp,
                    iconSize = 20.dp,
                    onClick = { showEncryptPassword = !showEncryptPassword }
                )
            }
        }

        if (encryptInvalid) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "加密密码需至少 ${EncryptedBackup.MIN_PASSWORD_LENGTH} 位，或留空关闭加密",
                fontSize = 11.5.sp,
                color = QingLvColors.PeachInk
            )
        }

        if (statusMessage != null) {
            val (ok, msg) = statusMessage!!
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (ok) QingLvColors.MintSoft else QingLvColors.PeachSoft)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = msg,
                    fontSize = 12.5.sp,
                    color = if (ok) QingLvColors.MintInk else QingLvColors.PeachInk
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Row 1: Test & Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(QingLvColors.InputSurface)
                    .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(14.dp))
                    .bounceClickable(enabled = canOperate, pressedScale = 0.96f) {
                        val cfg = currentConfig()
                        busyAction = "正在测试连接…"
                        statusMessage = null
                        scope.launch {
                            val res = WebDavClient.testConnection(cfg)
                            busyAction = null
                            res.onSuccess { msg ->
                                WebDavStore.save(context, cfg)
                                onConfigUpdated()
                                statusMessage = true to "$msg（配置已保存）"
                            }.onFailure { err ->
                                statusMessage = false to (err.message ?: "连接失败，请检查配置")
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "测试并保存",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canOperate) QingLvColors.InkPrimary else QingLvColors.InkMuted
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (canOperate && !encryptInvalid) QingLvColors.VioletSoft else QingLvColors.InputSurface)
                    .bounceClickable(enabled = canOperate && !encryptInvalid, pressedScale = 0.96f) {
                        val cfg = currentConfig()
                        WebDavStore.save(context, cfg)
                        onConfigUpdated()
                        statusMessage = true to "配置已保存到本机"
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "仅保存配置",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canOperate && !encryptInvalid) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 2: Upload & Download
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (canOperate && !encryptInvalid) QingLvColors.LimeAccent else QingLvColors.DividerLight)
                    .bounceClickable(enabled = canOperate && !encryptInvalid, pressedScale = 0.96f) {
                        val cfg = currentConfig()
                        WebDavStore.save(context, cfg)
                        onConfigUpdated()
                        busyAction = "正在上传至云端…"
                        statusMessage = null
                        scope.launch {
                            val rawJson = runCatching { onExportJson() }.getOrElse {
                                busyAction = null
                                statusMessage = false to "导出本地数据失败"
                                return@launch
                            }
                            val res = WebDavClient.uploadBackup(cfg, rawJson)
                            busyAction = null
                            res.onSuccess { summary ->
                                WebDavStore.recordSync(context, summary)
                                onConfigUpdated()
                                statusMessage = true to "$summary（${cfg.remotePath}）"
                                onInfoMessage("WebDAV $summary")
                            }.onFailure { err ->
                                statusMessage = false to (err.message ?: "上传失败，请稍后重试")
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (busyAction?.contains("上传") == true) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = QingLvColors.InkOnLime
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = if (canOperate && !encryptInvalid) QingLvColors.InkOnLime else QingLvColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "上传到云端",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canOperate && !encryptInvalid) QingLvColors.InkOnLime else QingLvColors.InkMuted
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (canOperate) QingLvColors.PlumHeroStart else QingLvColors.DividerLight)
                    .bounceClickable(enabled = canOperate, pressedScale = 0.96f) {
                        val cfg = currentConfig()
                        WebDavStore.save(context, cfg)
                        onConfigUpdated()
                        busyAction = "正在拉取云端备份…"
                        statusMessage = null
                        scope.launch {
                            val res = WebDavClient.downloadBackup(cfg)
                            busyAction = null
                            res.onSuccess { json ->
                                WebDavStore.recordSync(context, "已拉取云端备份")
                                onConfigUpdated()
                                onDownloadedJson(json)
                            }.onFailure { err ->
                                statusMessage = false to (err.message ?: "拉取失败，请检查网络或加密密码")
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (busyAction?.contains("拉取") == true) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = QingLvColors.LimeAccent
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = if (canOperate) QingLvColors.LimeAccent else QingLvColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "从云端恢复",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canOperate) QingLvColors.LimeAccent else QingLvColors.InkMuted
                        )
                    }
                }
            }
        }

        if (busyAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = busyAction.orEmpty(),
                fontSize = 11.5.sp,
                color = QingLvColors.InkMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "隐私提示：账号与密码仅存于本机，不会写入备份文件；从云端恢复前会先展示数据预览并自动保留本机快照。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = QingLvColors.InkMuted
        )
    }
}
