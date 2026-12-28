package com.qinglv.health.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.BuildConfig
import com.qinglv.health.data.ProfileMilestones
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.AvatarBadge
import com.qinglv.health.ui.components.AnimatedNumberText
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.components.mainTabBottomPadding
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    uiState: HealthUiState,
    onEditProfile: () -> Unit,
    onOpenBodyDossier: () -> Unit,
    onOpenMilestones: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val goals = uiState.goals
    val unit = uiState.weightUnit
    val activeRemindersCount = uiState.reminders.count { it.enabled }
    val totalWorkoutMinutes = uiState.allWorkouts.sumOf { it.durationMinutes }
    val totalRecords = uiState.allWeights.size + uiState.allWorkouts.size
    val milestoneSnapshot = remember(
        uiState.loggedDates,
        uiState.streakDays,
        uiState.allWeights,
        uiState.allWorkouts,
        uiState.mealRecordDates,
        uiState.allDailyStatuses,
        uiState.goals.targetWeightKg,
        uiState.weightUnit
    ) {
        ProfileMilestones.compute(
            loggedDates = uiState.loggedDates,
            currentStreak = uiState.streakDays,
            allWeights = uiState.allWeights,
            allWorkouts = uiState.allWorkouts,
            mealRecordDates = uiState.mealRecordDates,
            allDailyStatuses = uiState.allDailyStatuses,
            targetWeightKg = uiState.goals.targetWeightKg,
            unit = uiState.weightUnit
        )
    }
    val dossierStatus = buildList {
        uiState.bmi?.let { add("BMI ${String.format(Locale.US, "%.1f", it)}") }
        uiState.bmr?.let { add("BMR $it") }
    }.joinToString(" · ").ifBlank { "待称重" }

    LazyColumn(
        state = listState,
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

        // Redesigned Luminous Profile Hero Card (replaces heavy dark plum-gray card)
        item {
            val isDark = QingLvColors.isDark
            val aura = rememberInfiniteTransition(label = "profileHeroAura")
            val auraDrift by aura.animateFloat(
                initialValue = -1f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(15000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "profileHeroAuraDrift"
            )
            val violetPrimary = QingLvColors.VioletPrimary
            val limeAccent = QingLvColors.LimeAccent
            val heroBgBrush = if (isDark) {
                Brush.linearGradient(
                    listOf(
                        Color(0xFF231D38),
                        Color(0xFF1E1930),
                        Color(0xFF1A2229)
                    )
                )
            } else {
                Brush.linearGradient(
                    listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFF6F3FF),
                        Color(0xFFF2FAEC)
                    )
                )
            }
            val heroBorderColor = violetPrimary.copy(alpha = if (isDark) 0.28f else 0.16f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(heroBgBrush)
                    .border(1.dp, heroBorderColor, RoundedCornerShape(28.dp))
                    .bounceClickable(pressedScale = 0.985f, onClick = onEditProfile)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val drift = auraDrift
                    val violetCenter = Offset(
                        x = size.width * (0.86f - 0.04f * drift),
                        y = size.height * (0.14f + 0.03f * drift)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                violetPrimary.copy(alpha = (if (isDark) 0.22f else 0.14f) + 0.02f * drift),
                                Color.Transparent
                            ),
                            center = violetCenter,
                            radius = size.width * 0.58f
                        ),
                        radius = size.width * 0.58f,
                        center = violetCenter
                    )
                    val mintCenter = Offset(
                        x = size.width * (0.14f + 0.03f * drift),
                        y = size.height * (0.88f - 0.02f * drift)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                limeAccent.copy(alpha = (if (isDark) 0.12f else 0.24f) + 0.02f * drift),
                                Color.Transparent
                            ),
                            center = mintCenter,
                            radius = size.width * 0.54f
                        ),
                        radius = size.width * 0.54f,
                        center = mintCenter
                    )
                    val ringCenter = Offset(
                        x = size.width * (0.90f + 0.03f * drift),
                        y = size.height * (0.24f - 0.02f * drift)
                    )
                    drawCircle(
                        color = violetPrimary.copy(alpha = if (isDark) 0.10f else 0.06f),
                        radius = size.minDimension * 0.44f,
                        center = ringCenter,
                        style = Stroke(width = 1.dp.toPx())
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
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .background(QingLvColors.VioletSoft)
                                .border(1.5.dp, violetPrimary.copy(alpha = 0.24f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AvatarBadge(
                                avatarId = goals.avatarId,
                                size = 58.dp,
                                borderColor = QingLvColors.CardSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = goals.nickname,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(7.dp))
                            val profileTags = buildList {
                                if (goals.gender != com.qinglv.health.data.Gender.UNSPECIFIED) {
                                    add(goals.gender.label)
                                }
                                uiState.ageYears?.let { add("${it}岁") }
                            }
                            val streakChip = when {
                                uiState.streakDays > 0 -> "连续 ${uiState.streakDays} 天"
                                uiState.totalLoggedDays > 0 -> "已记录 ${uiState.totalLoggedDays} 天"
                                else -> null
                            }
                            if (profileTags.isNotEmpty() || streakChip != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (profileTags.isNotEmpty()) {
                                        HeroTagChip(
                                            text = profileTags.joinToString(" · "),
                                            background = QingLvColors.VioletSoft,
                                            contentColor = QingLvColors.VioletPrimary
                                        )
                                    }
                                    if (streakChip != null) {
                                        HeroTagChip(
                                            text = streakChip,
                                            background = QingLvColors.MintSoft,
                                            contentColor = QingLvColors.MintInk,
                                            icon = Icons.Rounded.LocalFireDepartment
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "点击完善头像与昵称",
                                    fontSize = 12.sp,
                                    color = QingLvColors.InkMuted
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(QingLvColors.VioletSoft)
                                .border(1.dp, violetPrimary.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "编辑资料",
                                    tint = QingLvColors.VioletPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "编辑",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.VioletPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Clean frosted summary strip for body metrics (tap to open Body Dossier)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.82f))
                            .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(18.dp))
                            .bounceClickable(pressedScale = 0.985f, onClick = onOpenBodyDossier)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroProfilePill(
                            label = "身高",
                            value = goals.heightCm,
                            suffix = "cm",
                            format = { String.format(Locale.US, "%.0f", it) },
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricDivider()
                        HeroProfilePill(
                            label = "目标体重",
                            value = WeightConverter.kgToDisplay(goals.targetWeightKg, unit),
                            suffix = unit.symbol,
                            format = { String.format(Locale.US, "%.1f", it) },
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricDivider()
                        HeroProfilePill(
                            label = uiState.bmi?.let { "BMI · ${com.qinglv.health.data.BodyMetrics.bmiShortStatus(it)}" } ?: "BMI",
                            value = uiState.bmi,
                            suffix = "",
                            format = { String.format(Locale.US, "%.1f", it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Cumulative Stats Card (Refined 2x2 hairline grid)
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        ProfileStatTile(
                            value = uiState.streakDays,
                            unit = "天",
                            label = "连续打卡",
                            icon = Icons.Rounded.LocalFireDepartment,
                            iconBg = QingLvColors.PeachSoft,
                            iconTint = QingLvColors.PeachInk,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 14.dp)
                                .width(1.dp)
                                .background(QingLvColors.DividerLight)
                        )
                        ProfileStatTile(
                            value = uiState.totalLoggedDays,
                            unit = "天",
                            label = "累计天数",
                            icon = Icons.Rounded.CalendarMonth,
                            iconBg = QingLvColors.VioletSoft,
                            iconTint = QingLvColors.VioletPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        ProfileStatTile(
                            value = totalWorkoutMinutes,
                            unit = "分钟",
                            label = "运动时长",
                            icon = Icons.Rounded.Timer,
                            iconBg = QingLvColors.SkySoft,
                            iconTint = QingLvColors.SkyInk,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 14.dp)
                                .width(1.dp)
                                .background(QingLvColors.DividerLight)
                        )
                        ProfileStatTile(
                            value = totalRecords,
                            unit = "条",
                            label = "累计记录",
                            icon = Icons.Rounded.MonitorWeight,
                            iconBg = QingLvColors.MintSoft,
                            iconTint = QingLvColors.MintInk,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Weekly Overview Card
        item {
            val today = LocalDate.now()
            val recentDays = (6L downTo 0L).map { today.minusDays(it) }
            val weekLoggedCount = recentDays.count { uiState.loggedDates.contains(it.toString()) }
            val latestWeight = uiState.latestWeightKg
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "本周概览",
                            modifier = Modifier.weight(1f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(QingLvColors.VioletSoft)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "已记录 $weekLoggedCount / 7 天",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.VioletPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        recentDays.forEach { date ->
                            val isToday = date == today
                            val isLogged = uiState.loggedDates.contains(date.toString())
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "一二三四五六日"[date.dayOfWeek.value - 1].toString(),
                                    fontSize = 10.sp,
                                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isToday) QingLvColors.VioletPrimary else QingLvColors.InkMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isLogged) QingLvColors.MintSoft else QingLvColors.InputSurface)
                                        .border(
                                            width = if (isToday) 1.5.dp else 1.dp,
                                            color = if (isToday) QingLvColors.VioletPrimary.copy(alpha = 0.72f) else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLogged) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "已记录",
                                            tint = QingLvColors.MintInk,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    } else {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            fontSize = 10.sp,
                                            color = QingLvColors.InkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = QingLvColors.DividerLight, modifier = Modifier.padding(bottom = 12.dp))

                    if (latestWeight != null) {
                        val currentDisplay = WeightConverter.kgToDisplay(latestWeight, unit)
                        val targetDisplay = WeightConverter.kgToDisplay(goals.targetWeightKg, unit)
                        val remainingKg = abs(latestWeight - goals.targetWeightKg)
                        val remainingDisplay = WeightConverter.kgToDisplay(remainingKg, unit)
                        val reached = remainingKg < 0.05f
                        val sortedWeights = uiState.allWeights.sortedBy { it.date }
                        val startWeight = sortedWeights.firstOrNull()?.weightKg ?: latestWeight
                        val totalDelta = abs(startWeight - goals.targetWeightKg)
                        val doneDelta = abs(latestWeight - startWeight)
                        val goalProgress = when {
                            reached || totalDelta < 0.05f -> 1f
                            else -> (doneDelta / totalDelta).coerceIn(0f, 1f)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (reached) "已达成目标体重" else "距目标体重还差 ${String.format(Locale.US, "%.1f", remainingDisplay)} ${unit.symbol}",
                                modifier = Modifier.weight(1f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = QingLvColors.InkPrimary
                            )
                            Text(
                                text = "当前 ${String.format(Locale.US, "%.1f", currentDisplay)} · 目标 ${String.format(Locale.US, "%.1f", targetDisplay)}",
                                fontSize = 11.sp,
                                color = QingLvColors.InkMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SoftProgressBar(
                            progress = goalProgress,
                            height = 7.dp,
                            color = if (reached) QingLvColors.MintInk else QingLvColors.VioletPrimary,
                            trackColor = QingLvColors.InputSurface
                        )
                    } else {
                        Text(
                            text = "记录体重后，这里会显示目标体重进度",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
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
                    ProfileGroupLabel("健康管理")
                    ProfileMenuRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "身体档案",
                        subtitle = "BMI、基础代谢与身体变化基线",
                        status = dossierStatus,
                        statusBg = if (uiState.bmi != null) QingLvColors.SkySoft else QingLvColors.InputSurface,
                        statusTint = if (uiState.bmi != null) QingLvColors.SkyInk else QingLvColors.InkMuted,
                        onClick = onOpenBodyDossier
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    ProfileMenuRow(
                        icon = Icons.Rounded.EmojiEvents,
                        iconBg = QingLvColors.PeachSoft,
                        iconTint = QingLvColors.PeachInk,
                        title = "我的里程碑",
                        subtitle = "成就徽章与个人高光大事记",
                        status = "已解锁 ${milestoneSnapshot.unlockedCount} / ${milestoneSnapshot.totalCount}",
                        statusBg = if (milestoneSnapshot.unlockedCount > 0) QingLvColors.PeachSoft else QingLvColors.InputSurface,
                        statusTint = if (milestoneSnapshot.unlockedCount > 0) QingLvColors.PeachInk else QingLvColors.InkMuted,
                        onClick = onOpenMilestones
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    ProfileMenuRow(
                        icon = Icons.Rounded.Flag,
                        iconBg = QingLvColors.VioletSoft,
                        iconTint = QingLvColors.VioletPrimary,
                        title = "每日健康目标",
                        subtitle = "每日热量、运动与饮水目标",
                        onClick = onOpenGoals
                    )
                    HorizontalDivider(
                        color = QingLvColors.DividerLight,
                        modifier = Modifier.padding(start = 50.dp)
                    )

                    ProfileMenuRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = QingLvColors.MintSoft,
                        iconTint = QingLvColors.MintInk,
                        title = "定时健康提醒",
                        subtitle = "称重、饮水与复盘提醒",
                        status = if (activeRemindersCount > 0) "已开 $activeRemindersCount 项" else "未开启",
                        statusBg = if (activeRemindersCount > 0) QingLvColors.MintSoft else QingLvColors.InputSurface,
                        statusTint = if (activeRemindersCount > 0) QingLvColors.MintInk else QingLvColors.InkMuted,
                        onClick = onOpenReminders
                    )

                    HorizontalDivider(
                        color = QingLvColors.DividerLight.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                    )
                    ProfileGroupLabel("偏好与数据", modifier = Modifier.padding(top = 4.dp))
                    ProfileMenuRow(
                        icon = Icons.Rounded.Settings,
                        iconBg = QingLvColors.SkySoft,
                        iconTint = QingLvColors.SkyInk,
                        title = "设置",
                        subtitle = "主题、单位与数据备份",
                        status = goals.themeMode.label,
                        statusBg = QingLvColors.SkySoft,
                        statusTint = QingLvColors.SkyInk,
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
private fun HeroTagChip(
    text: String,
    background: Color,
    contentColor: Color,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun HeroMetricDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(30.dp)
            .background(QingLvColors.DividerLight)
    )
}

@Composable
private fun HeroProfilePill(
    label: String,
    value: Float?,
    suffix: String,
    format: (Float) -> String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (value == null) {
            Text(
                text = "--",
                style = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    fontFeatureSettings = "tnum"
                )
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedNumberText(
                    value = value,
                    fontSize = 17.sp,
                    color = QingLvColors.InkPrimary,
                    format = format
                )
                if (suffix.isNotEmpty()) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = suffix,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkMuted,
                        modifier = Modifier.padding(bottom = 1.5.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = QingLvColors.InkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileStatTile(
    value: Int,
    unit: String,
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = QingLvColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedNumberText(
                value = value.toFloat(),
                fontSize = 26.sp,
                color = QingLvColors.InkPrimary,
                format = { it.roundToInt().toString() }
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = unit,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = QingLvColors.InkMuted,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
    }
}

@Composable
private fun ProfileGroupLabel(text: String, modifier: Modifier = Modifier) {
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
private fun ProfileMenuRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    status: String? = null,
    statusBg: Color = QingLvColors.VioletSoft,
    statusTint: Color = QingLvColors.VioletPrimary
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (status != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = status,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusTint,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = QingLvColors.InkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
