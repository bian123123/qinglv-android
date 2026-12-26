package com.qinglv.health.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.data.UpdateState
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.AvatarBadge
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale

@Composable
fun ProfileScreen(
    uiState: HealthUiState,
    onEditProfile: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenReminders: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectWeightUnit: (WeightUnit) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    val goals = uiState.goals
    val unit = uiState.weightUnit
    val activeRemindersCount = uiState.reminders.count { it.enabled }
    val totalWorkoutMinutes = uiState.allWorkouts.sumOf { it.durationMinutes }
    val totalRecords = uiState.allWeights.size + uiState.allWorkouts.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Page Header
        item {
            Column {
                Text(
                    text = "PROFILE · 轻律我的",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = QingLvColors.VioletPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "我的",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
            }
        }

        // Signature Plum Profile Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                QingLvColors.PlumHeroStart,
                                QingLvColors.PlumHeroMid,
                                QingLvColors.PlumHeroEnd
                            )
                        )
                    )
                    .bounceClickable(pressedScale = 0.985f, onClick = onEditProfile)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val center = Offset(x = size.width * 0.88f, y = size.height * 0.28f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.045f),
                        radius = size.minDimension * 0.52f,
                        center = center,
                        style = Stroke(width = 40.dp.toPx())
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(
                            avatarId = goals.avatarId,
                            size = 64.dp,
                            borderColor = Color.White.copy(alpha = 0.35f)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = goals.nickname,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.totalLoggedDays > 0) {
                                    "已坚持记录 ${uiState.totalLoggedDays} 天 · 每天好一点"
                                } else {
                                    "点击更换头像与昵称 · 开启轻律生活"
                                },
                                fontSize = 12.sp,
                                color = QingLvColors.HeroSubtext
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "编辑资料",
                                tint = QingLvColors.LimeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Body summary pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroProfilePill(
                            label = "身高",
                            value = "${String.format(Locale.US, "%.0f", goals.heightCm)} cm",
                            modifier = Modifier.weight(1f)
                        )
                        HeroProfilePill(
                            label = "目标体重",
                            value = WeightConverter.formatWithUnit(goals.targetWeightKg, unit),
                            modifier = Modifier.weight(1f)
                        )
                        HeroProfilePill(
                            label = "BMI",
                            value = uiState.bmi?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Cumulative Stats Card
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStatItem(value = "${uiState.streakDays}", label = "连续打卡")
                    ProfileStatItem(value = "${uiState.totalLoggedDays}", label = "累计天数")
                    ProfileStatItem(value = "$totalWorkoutMinutes", label = "运动分钟")
                    ProfileStatItem(value = "$totalRecords", label = "体态/运动")
                }
            }
        }

        // Quick Appearance & Weight Unit Card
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
                            WeightUnit.entries.forEach { wUnit ->
                                SoftChip(
                                    label = wUnit.label,
                                    selected = wUnit == goals.weightUnit,
                                    onClick = { onSelectWeightUnit(wUnit) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Settings & Tools Menu Card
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
                    ProfileMenuRow(
                        icon = Icons.Rounded.Flag,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "我的健康目标",
                        subtitle = "热量 ${goals.dailyCalorieTarget} kcal · 运动 ${goals.dailyExerciseMinutesTarget} 分 · 饮水 ${goals.dailyWaterCupsTarget} 杯",
                        onClick = onOpenGoals
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    ProfileMenuRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = QingLvColors.MintSoft,
                        iconTint = QingLvColors.MintInk,
                        title = "定时健康提醒",
                        subtitle = if (activeRemindersCount > 0) "已开启 $activeRemindersCount 项日常提醒" else "称重、饮水与晚间复盘通知",
                        onClick = onOpenReminders
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    ProfileMenuRow(
                        icon = Icons.Rounded.Upload,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "导出本地 JSON 备份",
                        subtitle = "保存全部历史记录到手机文件",
                        onClick = onExportBackup
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    ProfileMenuRow(
                        icon = Icons.Rounded.Download,
                        iconBg = QingLvColors.PeachSoft,
                        iconTint = QingLvColors.PeachInk,
                        title = "从备份恢复数据",
                        subtitle = "换机或重装后一键导入恢复",
                        onClick = onImportBackup
                    )
                    HorizontalDivider(color = QingLvColors.DividerLight)

                    // Check Update Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .bounceClickable(
                                enabled = uiState.updateState !is UpdateState.Checking,
                                pressedScale = 0.98f,
                                onClick = onCheckUpdate
                            )
                            .padding(vertical = 13.dp),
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

        // Subtle Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "轻律 QingLv · v${BuildConfig.VERSION_NAME}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.InkMuted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "纯本地离线存储，温柔守护你的健康隐私",
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun HeroProfilePill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.11f))
            .padding(vertical = 10.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontFeatureSettings = "tnum"
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = QingLvColors.HeroSubtext
        )
    }
}

@Composable
private fun ProfileStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary,
                fontFeatureSettings = "tnum"
            )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = QingLvColors.InkMuted
        )
    }
}

@Composable
private fun ProfileMenuRow(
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
