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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.HomeTabPreference
import com.qinglv.health.data.MealDefaultMode
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.WebDavStore
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftSegmentedControl
import com.qinglv.health.ui.components.SoftSwitch
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors

@Composable
fun SettingsScreen(
    uiState: HealthUiState,
    deepSeekKeyVersion: Int = 0,
    webDavVersion: Int = 0,
    onBack: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectWeightUnit: (WeightUnit) -> Unit,
    onOpenRecordHabits: () -> Unit,
    onOpenDeepSeek: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenWebDav: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRecoverBackup: () -> Unit,
    onCheckUpdate: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val goals = uiState.goals
    val activeRemindersCount = uiState.reminders.count { it.enabled }

    LazyColumn(
        state = listState,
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

        // General Preferences Section (Haptics, Appearance, Weight Unit)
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
                    SettingsGroupLabel("偏好体验")
                    SettingsControlRow(
                        icon = Icons.Rounded.Vibration,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "触感震动反馈",
                        subtitle = if (goals.hapticsEnabled) "按钮与切换轻震反馈" else "静音无震动交互",
                        trailing = {
                            SoftSwitch(
                                checked = goals.hapticsEnabled,
                                onCheckedChange = onToggleHaptics
                            )
                        }
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    val themeModes = ThemeMode.entries
                    val themeShortLabels = themeModes.map { mode ->
                        when (mode) {
                            ThemeMode.SYSTEM -> "自动"
                            ThemeMode.LIGHT -> "浅色"
                            ThemeMode.DARK -> "深色"
                        }
                    }
                    SettingsControlRow(
                        icon = Icons.Rounded.Palette,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "外观主题",
                        subtitle = goals.themeMode.label,
                        trailing = {
                            SoftSegmentedControl(
                                labels = themeShortLabels,
                                selectedIndex = themeModes.indexOf(goals.themeMode).coerceAtLeast(0),
                                onSelect = { idx -> onSelectThemeMode(themeModes[idx]) },
                                modifier = Modifier.width(146.dp),
                                height = 34.dp,
                                fontSize = 12.sp
                            )
                        }
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    val weightUnits = WeightUnit.entries
                    SettingsControlRow(
                        icon = Icons.Rounded.MonitorWeight,
                        iconBg = QingLvColors.MintSoft,
                        iconTint = QingLvColors.MintInk,
                        title = "全局体重单位",
                        subtitle = goals.weightUnit.label,
                        trailing = {
                            SoftSegmentedControl(
                                labels = weightUnits.map { it.symbol },
                                selectedIndex = weightUnits.indexOf(goals.weightUnit).coerceAtLeast(0),
                                onSelect = { idx -> onSelectWeightUnit(weightUnits[idx]) },
                                modifier = Modifier.width(102.dp),
                                height = 34.dp,
                                fontSize = 12.sp
                            )
                        }
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )
                    SettingsRow(
                        icon = Icons.Rounded.WaterDrop,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "记录习惯",
                        subtitle = "每杯 ${goals.waterCupMl} ml · 周${if (goals.weekStartsOnMonday) "一" else "日"}开始",
                        onClick = onOpenRecordHabits
                    )
                }
            }
        }

        // Smart Assistant, Privacy & Reminders Section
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
                    SettingsGroupLabel("智能与安全")
                    SettingsRow(
                        icon = Icons.Rounded.AutoAwesome,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "AI 辅助设置",
                        subtitle = if (deepSeekKeyVersion >= 0) {
                            com.qinglv.health.data.AiAssistantStore.summarySubtitle(context)
                        } else {
                            "配置服务与模型"
                        },
                        onClick = onOpenDeepSeek
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        iconBg = QingLvColors.PeachSoft,
                        iconTint = QingLvColors.PeachInk,
                        title = "隐私与安全",
                        subtitle = "指纹 / 设备锁、后台界面遮罩",
                        onClick = onOpenPrivacy
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    SettingsRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = QingLvColors.MintSoft,
                        iconTint = QingLvColors.MintInk,
                        title = "定时健康提醒",
                        subtitle = if (activeRemindersCount > 0) "已开启 $activeRemindersCount 项日常提醒" else "称重、饮水与晚间复盘通知",
                        onClick = onOpenReminders
                    )
                }
            }
        }

        // Data & Backup Section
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
                    SettingsGroupLabel("数据与备份")
                    SettingsRow(
                        icon = Icons.Rounded.CloudSync,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "WebDAV 云同步",
                        subtitle = if (webDavVersion >= 0) WebDavStore.summarySubtitle(context)
                        else "坚果云 / NAS 私有云端备份与多机同步",
                        onClick = onOpenWebDav
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    SettingsRow(
                        icon = Icons.Rounded.Upload,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "导出备份",
                        subtitle = "支持明文 JSON 或加密备份文件",
                        onClick = onExportBackup
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    SettingsRow(
                        icon = Icons.Rounded.Download,
                        iconBg = QingLvColors.PeachSoft,
                        iconTint = QingLvColors.PeachInk,
                        title = "恢复数据",
                        subtitle = "导入前自动预览校验并保留快照",
                        onClick = onImportBackup
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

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
                            color = QingLvColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "当前版本 v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (uiState.updateState is UpdateState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = QingLvColors.VioletPrimary
                        )
                    } else {
                        val isUpToDate = uiState.updateState is UpdateState.UpToDate
                        val hasUpdate = uiState.updateState is UpdateState.Available
                        Text(
                            text = when {
                                hasUpdate -> "有新版本可用"
                                isUpToDate -> "已是最新"
                                else -> "检查"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                hasUpdate -> QingLvColors.PeachInk
                                isUpToDate -> QingLvColors.MintInk
                                else -> QingLvColors.VioletPrimary
                            }
                        )
                        Spacer(modifier = Modifier.width(2.dp))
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
private fun SettingsGroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = QingLvColors.InkMuted
    )
}

@Composable
private fun SettingsControlRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
                color = QingLvColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = QingLvColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        trailing()
    }
}

@Composable
internal fun SettingsChoiceRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
                    color = QingLvColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(9.dp))
        SoftSegmentedControl(
            labels = options,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 50.dp),
            height = 36.dp,
            fontSize = if (options.size >= 5) 10.sp else 12.sp
        )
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
                color = QingLvColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = QingLvColors.InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = QingLvColors.InkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
