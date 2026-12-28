package com.qinglv.health

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.BackupPreview
import com.qinglv.health.data.EncryptedBackup
import com.qinglv.health.ui.components.BackupPasswordDialog
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun QingLvBackupDialogs(
    showBackupChoice: Boolean,
    onShowBackupChoiceChange: (Boolean) -> Unit,
    showExportPassword: Boolean,
    onShowExportPasswordChange: (Boolean) -> Unit,
    pendingEncryptedImport: String?,
    onPendingEncryptedImportChange: (String?) -> Unit,
    pendingImport: Pair<String, BackupPreview>?,
    onPendingImportChange: (Pair<String, BackupPreview>?) -> Unit,
    backupBusy: Boolean,
    onBackupBusyChange: (Boolean) -> Unit,
    backupError: String?,
    onBackupErrorChange: (String?) -> Unit,
    workoutSessionActive: Boolean,
    onPrepareExport: (String?) -> Unit,
    onPreviewImport: (String) -> Unit,
    onImportBackup: (String, (Boolean) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    if (showBackupChoice) com.qinglv.health.ui.components.QingLvDialog(
        onDismissRequest = { if (!backupBusy) onShowBackupChoiceChange(false) },
        title = "选择备份方式",
        confirmText = "加密备份",
        confirmEnabled = !backupBusy,
        onConfirm = {
            onShowBackupChoiceChange(false); onBackupErrorChange(null); onShowExportPasswordChange(true)
        },
        dismissText = "普通备份",
        dismissEnabled = !backupBusy,
        onDismissAction = { onPrepareExport(null) }
    ) {
        Text(
            "备份包含体重、饮食及其他健康信息。普通备份可直接阅读；加密备份需要密码才能恢复，请妥善保管密码。",
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = QingLvColors.InkSecondary
        )
    }
    if (showExportPassword) BackupPasswordDialog(
        isExport = true, error = backupError, busy = backupBusy,
        onConfirm = { onPrepareExport(it) },
        onDismiss = { if (!backupBusy) { onShowExportPasswordChange(false); onBackupErrorChange(null) } }
    )
    pendingEncryptedImport?.let { encrypted ->
        BackupPasswordDialog(
            isExport = false, error = backupError, busy = backupBusy,
            onDismiss = { if (!backupBusy) { onPendingEncryptedImportChange(null); onBackupErrorChange(null) } },
            onConfirm = { password ->
                if (!backupBusy) {
                    onBackupBusyChange(true)
                    onBackupErrorChange(null)
                    scope.launch {
                        val decrypted = withContext(Dispatchers.IO) {
                            runCatching {
                                val chars = password.toCharArray()
                                try { EncryptedBackup.decrypt(encrypted, chars) }
                                finally { chars.fill('\u0000') }
                            }
                        }
                        onBackupBusyChange(false)
                        decrypted.onSuccess {
                            onPendingEncryptedImportChange(null)
                            onPreviewImport(it)
                        }.onFailure { onBackupErrorChange("密码错误或备份损坏，现有数据未修改") }
                    }
                }
            }
        )
    }
    pendingImport?.let { (json, preview) ->
        com.qinglv.health.ui.components.QingLvDialog(
            onDismissRequest = { if (!backupBusy) onPendingImportChange(null) },
            title = "确认恢复健康记录？",
            confirmText = if (backupBusy) "恢复中…" else "确认恢复",
            confirmEnabled = !backupBusy,
            dismissText = "取消",
            dismissEnabled = !backupBusy,
            onConfirm = {
                if (workoutSessionActive) {
                    onShowMessage("请先结束当前运动，再恢复数据")
                } else {
                    onBackupBusyChange(true)
                    onImportBackup(json) { ok ->
                        onBackupBusyChange(false)
                        onPendingImportChange(null)
                        onShowMessage(if (ok) "数据已成功恢复" else "恢复失败，未覆盖原数据")
                    }
                }
            }
        ) {
            Text(
                preview.summary + "\n\n恢复会替换此备份包含的记录类型。恢复前会自动保留现有数据的本地快照。",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = QingLvColors.InkSecondary
            )
        }
    }
}
