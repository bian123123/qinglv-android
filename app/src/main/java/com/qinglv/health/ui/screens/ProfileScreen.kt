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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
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
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.AvatarBadge
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale

@Composable
fun ProfileScreen(
    uiState: HealthUiState,
    onEditProfile: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val goals = uiState.goals
    val unit = uiState.weightUnit
    val activeRemindersCount = uiState.reminders.count { it.enabled }
    val totalWorkoutMinutes = uiState.allWorkouts.sumOf { it.durationMinutes }
    val totalRecords = uiState.allWeights.size + uiState.allWorkouts.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = mainTabBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Page Header
        item {
            Text(
                text = "我的",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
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
                            val profileTags = buildList {
                                if (goals.gender != com.qinglv.health.data.Gender.UNSPECIFIED) {
                                    add(goals.gender.label)
                                }
                                uiState.ageYears?.let { add("${it}岁") }
                            }
                            Text(
                                text = buildString {
                                    if (profileTags.isNotEmpty()) {
                                        append(profileTags.joinToString(" · "))
                                        append(" · ")
                                    }
                                    if (uiState.totalLoggedDays > 0) {
                                        append("已坚持记录 ${uiState.totalLoggedDays} 天")
                                    } else {
                                        append("点击更换头像与昵称")
                                    }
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
                            label = uiState.bmi?.let { "BMI · ${com.qinglv.health.data.BodyMetrics.bmiShortStatus(it)}" } ?: "BMI",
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

        // Core Menu Card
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
                    val goalsSubtitle = buildString {
                        append("热量 ${goals.dailyCalorieTarget} kcal · 运动 ${goals.dailyExerciseMinutesTarget} 分 · 饮水 ${goals.dailyWaterCupsTarget} 杯")
                        val bmrVal = uiState.bmr
                        val tdeeVal = uiState.tdee
                        if (bmrVal != null && tdeeVal != null) {
                            append("\n基础代谢 $bmrVal · 日耗约 $tdeeVal kcal")
                        }
                    }
                    ProfileMenuRow(
                        icon = Icons.Rounded.Flag,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "我的健康目标与档案",
                        subtitle = goalsSubtitle,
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
                        icon = Icons.Rounded.Settings,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "设置",
                        subtitle = "触感震动、外观主题、单位、隐私锁与数据备份",
                        onClick = onOpenSettings
                    )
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
                    text = "健康记录存于本机 · AI 估算需联网",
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
