package com.qinglv.health.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.DeepSeekSettings
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors

@Composable
fun SettingsScreen(
    uiState: HealthUiState,
    deepSeekKeyVersion: Int = 0,
    onBack: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectWeightUnit: (WeightUnit) -> Unit,
    onOpenDeepSeek: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenReminders: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRecoverBackup: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    val context = LocalContext.current
    val goals = uiState.goals
    val activeRemindersCount = uiState.reminders.count { it.enabled }
    val deepSeekKey = DeepSeekSettings.getApiKey(context).takeIf { deepSeekKeyVersion >= 0 }.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Secondary Page Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .bounceClickable(pressedScale = 0.90f, onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = QingLvColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "设置",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
            }
        }

        // Interaction & Haptics Section
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QingLvColors.VioletSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "触感震动反馈",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (goals.hapticsEnabled) "已开启 · 点击按钮、滑动图表与跟练切换轻震" else "已关闭 · 静音无震动交互",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                    com.qinglv.health.ui.components.SoftSwitch(
                        checked = goals.hapticsEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                }
            }
        }

        // Appearance & Unit Section
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Text(
                            text = "外观主题",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                SoftChip(
                                    label = mode.label,
                                    selected = mode == goals.themeMode,
                                    onClick = { onSelectThemeMode(mode) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = QingLvColors.DividerLight)

                    Column {
                        Text(
                            text = "全局体重单位",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WeightUnit.entries.forEach { unit ->
                                SoftChip(
                                    label = unit.label,
                                    selected = unit == goals.weightUnit,
                                    onClick = { onSelectWeightUnit(unit) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Privacy, Reminders & Data Backup Section
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SettingsRow(
                        icon = Icons.Rounded.AutoAwesome,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "DeepSeek 智能估算",
                        subtitle = if (deepSeekKey.isNotBlank()) {
                            "已配置 · ${DeepSeekSettings.maskedKey(deepSeekKey)}（仅存本机）"
                        } else {
                            "填入自己的 API Key，饮食页可 AI 算热量"
                        },
                        onClick = onOpenDeepSeek
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "隐私与安全",
                        subtitle = "指纹 / 设备锁、后台界面遮罩",
                        onClick = onOpenPrivacy
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    SettingsRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = QingLvColors.MintSoft,
                        iconTint = QingLvColors.MintInk,
                        title = "定时健康提醒",
                        subtitle = if (activeRemindersCount > 0) "已开启 $activeRemindersCount 项日常提醒" else "称重、饮水与晚间复盘通知",
                        onClick = onOpenReminders
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    SettingsRow(
                        icon = Icons.Rounded.Upload,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "导出备份",
                        subtitle = "支持明文 JSON 或加密备份文件",
                        onClick = onExportBackup
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    SettingsRow(
                        icon = Icons.Rounded.Download,
                        iconBg = QingLvColors.PeachSoft,
                        iconTint = QingLvColors.PeachInk,
                        title = "恢复数据",
                        subtitle = "导入前自动预览校验并保留快照",
                        onClick = onImportBackup
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    SettingsRow(
                        icon = Icons.Rounded.History,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "恢复前自动快照",
                        subtitle = "误恢复时可回退至上次导入前状态",
                        onClick = onRecoverBackup
                    )
                }
            }
        }

        // Version & Update Section
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .bounceClickable(
                            enabled = uiState.updateState !is UpdateState.Checking,
                            pressedScale = 0.98f,
                            onClick = onCheckUpdate
                        )
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QingLvColors.VioletSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "检查新版本",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = "当前版本 v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                    if (uiState.updateState is UpdateState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = QingLvColors.VioletPrimary
                        )
                    } else {
                        Text(
                            text = if (uiState.updateState is UpdateState.UpToDate) "已是最新" else "检查",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = QingLvColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .bounceClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = QingLvColors.InkMuted
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = QingLvColors.InkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
