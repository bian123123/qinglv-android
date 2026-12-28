package com.qinglv.health.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AppUpdateInfo
import com.qinglv.health.data.UpdateState
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale

@Composable
fun AppUpdateSheet(
    updateState: UpdateState,
    onStartDownload: (AppUpdateInfo) -> Unit,
    onRetryInstall: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val info = when (updateState) {
        is UpdateState.Available -> updateState.info
        is UpdateState.Downloading -> updateState.info
        is UpdateState.ReadyToInstall -> updateState.info
        is UpdateState.Error -> updateState.info ?: return
        else -> return
    }

    val isDownloading = updateState is UpdateState.Downloading
    val sizeMb = if (info.sizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", info.sizeBytes / (1024f * 1024f))
    } else {
        ""
    }

    QingLvBottomSheet(
        onDismissRequest = { if (!isDownloading) onDismiss() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(QingLvColors.PlumHeroStart)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "NEW v${info.versionName}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.LimeAccent
                )
            }
            if (sizeMb.isNotBlank()) {
                Text(
                    text = "安装包 $sizeMb",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "发现轻律新版本",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )

        if (info.releaseNotes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.InputSurface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                info.releaseNotes.forEach { line ->
                    Text(
                        text = "• $line",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = QingLvColors.InkSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        when (updateState) {
            is UpdateState.Available -> {
                PrimaryLimeButton(
                    text = "立即下载并安装",
                    onClick = { onStartDownload(info) }
                )
            }

            is UpdateState.Downloading -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "正在下载并校验安装包...",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = "${updateState.progressPercent}%",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.VioletPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SoftProgressBar(
                        progress = updateState.progressPercent / 100f,
                        height = 10.dp,
                        color = QingLvColors.VioletPrimary,
                        trackColor = QingLvColors.VioletSoft
                    )
                }
            }

            is UpdateState.ReadyToInstall -> {
                if (updateState.needsPermissionHint) {
                    Text(
                        text = "请在系统设置中允许「轻律」安装应用，授权后返回点击下方按钮即可安装。",
                        fontSize = 12.sp,
                        color = QingLvColors.PeachInk,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                PrimaryLimeButton(
                    text = if (updateState.needsPermissionHint) "已授权，立即安装" else "立即安装 v${info.versionName}",
                    onClick = onRetryInstall
                )
            }

            is UpdateState.Error -> {
                Text(
                    text = updateState.message,
                    fontSize = 13.sp,
                    color = QingLvColors.PeachInk,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                PrimaryLimeButton(
                    text = "重新下载",
                    onClick = { onStartDownload(info) }
                )
            }

            else -> Unit
        }

        if (!isDownloading) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SoftTextAction(
                    text = "在浏览器打开下载页",
                    contentColor = QingLvColors.VioletPrimary,
                    fontSize = 13.sp,
                    horizontalPadding = 8.dp,
                    onClick = { onOpenInBrowser(info.downloadPageUrl) }
                )
                SoftTextAction(
                    text = "稍后再说",
                    contentColor = QingLvColors.InkMuted,
                    fontSize = 13.sp,
                    horizontalPadding = 8.dp,
                    onClick = onDismiss
                )
            }
        }
    }
}
