package com.qinglv.health.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.MilestoneBadge
import com.qinglv.health.data.MilestoneCategory
import com.qinglv.health.data.ProfileMilestones
import com.qinglv.health.data.TimelineHighlight
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors

@Composable
fun MilestonesScreen(
    uiState: HealthUiState,
    onBack: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val snapshot = remember(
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

    val badgesByCategory = remember(snapshot.badges) {
        MilestoneCategory.entries.map { cat ->
            cat to snapshot.badges.filter { it.category == cat }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar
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
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "我的里程碑",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "已解锁 ${snapshot.unlockedCount} / ${snapshot.totalCount} 项成就",
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }
            }
        }

        // Progress Overview Card
        item {
            val ratio = if (snapshot.totalCount > 0) {
                snapshot.unlockedCount.toFloat() / snapshot.totalCount
            } else 0f
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "${snapshot.unlockedCount}",
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = " / ${snapshot.totalCount}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkMuted,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(QingLvColors.VioletSoft)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${(ratio * 100).toInt()}% 完成",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.VioletPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SoftProgressBar(
                        progress = ratio,
                        height = 7.dp,
                        color = QingLvColors.VioletPrimary,
                        trackColor = QingLvColors.InputSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val next = snapshot.nextBadge
                    Text(
                        text = if (next != null) {
                            "下一目标：「${next.title}」· ${next.subtitle}（${next.progressText}）"
                        } else {
                            "全部成就已解锁，感谢一路坚持的自己！"
                        },
                        fontSize = 12.sp,
                        color = QingLvColors.InkSecondary
                    )
                }
            }
        }

        // Badge Wall Cards grouped by category
        badgesByCategory.forEach { (category, list) ->
            item(key = "cat_${category.name}") {
                val unlockedInCat = list.count { it.unlocked }
                val allDone = unlockedInCat == list.size
                CleanCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = category.label,
                                modifier = Modifier.weight(1f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (allDone) QingLvColors.MintSoft else QingLvColors.InputSurface)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "$unlockedInCat / ${list.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (allDone) QingLvColors.MintInk else QingLvColors.InkMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        list.chunked(2).forEachIndexed { rowIdx, pair ->
                            if (rowIdx > 0) Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                pair.forEach { badge ->
                                    MilestoneBadgeItem(
                                        badge = badge,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personal Highlights Timeline Card ("高光大事记")
        item {
            CleanCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "高光大事记",
                            modifier = Modifier.weight(1f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        if (snapshot.highlights.isNotEmpty()) {
                            Text(
                                text = "共 ${snapshot.highlights.size} 个瞬间",
                                fontSize = 12.sp,
                                color = QingLvColors.InkMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    if (snapshot.highlights.isEmpty()) {
                        Text(
                            text = "记下第一笔体重或运动后，这里会自动沉淀你的高光时刻。",
                            fontSize = 13.sp,
                            color = QingLvColors.InkMuted
                        )
                    } else {
                        snapshot.highlights.forEachIndexed { index, highlight ->
                            HighlightTimelineRow(
                                highlight = highlight,
                                isFirst = index == 0,
                                isLast = index == snapshot.highlights.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneBadgeItem(
    badge: MilestoneBadge,
    modifier: Modifier = Modifier
) {
    val (icon, tint, softBg) = categoryVisuals(badge.category)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (badge.unlocked) softBg else Color.Transparent)
                .border(
                    width = 1.dp,
                    color = if (badge.unlocked) tint.copy(alpha = 0.25f) else QingLvColors.DividerLight,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (badge.unlocked) tint else QingLvColors.InkMuted.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = badge.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (badge.unlocked) QingLvColors.InkPrimary else QingLvColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = badge.subtitle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = QingLvColors.InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            if (badge.unlocked) {
                Text(
                    text = badge.unlockedDate?.let { "达成于 $it" } ?: "已达成",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = tint
                )
            } else {
                Text(
                    text = badge.progressText,
                    fontSize = 10.sp,
                    color = QingLvColors.InkMuted
                )
                if (badge.progress > 0f) {
                    Spacer(modifier = Modifier.height(4.dp))
                    SoftProgressBar(
                        progress = badge.progress,
                        height = 3.dp,
                        color = tint.copy(alpha = 0.7f),
                        trackColor = QingLvColors.DividerLight.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightTimelineRow(
    highlight: TimelineHighlight,
    isFirst: Boolean,
    isLast: Boolean
) {
    val (_, tint, _) = categoryVisuals(highlight.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(6.dp)
                    .background(if (isFirst) Color.Transparent else QingLvColors.DividerLight)
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else QingLvColors.DividerLight)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 4.dp else 18.dp)
        ) {
            Text(
                text = highlight.date,
                fontSize = 11.sp,
                color = QingLvColors.InkMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = highlight.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = highlight.detail,
                fontSize = 12.sp,
                color = QingLvColors.InkSecondary
            )
        }
    }
}

@Composable
private fun categoryVisuals(category: MilestoneCategory): Triple<ImageVector, Color, Color> = when (category) {
    MilestoneCategory.STREAK -> Triple(Icons.Rounded.LocalFireDepartment, QingLvColors.PeachInk, QingLvColors.PeachSoft)
    MilestoneCategory.WORKOUT -> Triple(Icons.AutoMirrored.Rounded.DirectionsRun, QingLvColors.SkyInk, QingLvColors.SkySoft)
    MilestoneCategory.BODY -> Triple(Icons.Rounded.MonitorWeight, QingLvColors.VioletPrimary, QingLvColors.VioletSoft)
    MilestoneCategory.HABIT -> Triple(Icons.Rounded.EmojiEvents, QingLvColors.MintInk, QingLvColors.MintSoft)
}
