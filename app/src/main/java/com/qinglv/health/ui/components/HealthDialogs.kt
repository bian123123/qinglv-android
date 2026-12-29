package com.qinglv.health.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.MealEntry
import com.qinglv.health.data.MealType
import com.qinglv.health.data.WeightEntry
import com.qinglv.health.data.WorkoutEntry
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data class QuickHub(val recordDate: LocalDate) : ActiveSheet
    data class WeightEditor(val editing: WeightEntry? = null, val dateOverride: LocalDate? = null) : ActiveSheet
    data class WorkoutEditor(val editing: WorkoutEntry? = null, val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class MealEditor(val editing: MealEntry? = null, val initialMealType: MealType = MealType.LUNCH,
                          val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class FoodSearch(val initialMealType: MealType = MealType.LUNCH, val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class AiMealEstimate(val initialMealType: MealType = MealType.LUNCH, val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data object AiWorkoutPlan : ActiveSheet
    data class AiWorkoutEstimate(val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class GlobalAiQuickLog(val recordDate: LocalDate = LocalDate.now()) : ActiveSheet
    data class DailyStatusEditor(val recordDate: LocalDate) : ActiveSheet
    data object RemindersManager : ActiveSheet
    data object ProfileEditor : ActiveSheet
    data object GoalsSettings : ActiveSheet
}

/** The visible date belongs to the pending record, not whoever last changed the calendar. */
fun recordDateLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String =
    (if (date == today) "今天 · " else "历史日期 · ") + dietRecordDateLabel(date, today)

@Composable
fun RecordDateHint(date: LocalDate?) {
    if (date == null) return
    Spacer(Modifier.height(4.dp))
    Text(
        text = "记录日期：${recordDateLabel(date)}",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = if (date == LocalDate.now()) QingLvColors.InkSecondary else QingLvColors.VioletPrimary
    )
}

@Composable
fun QuickAddHubSheet(
    onDismiss: () -> Unit,
    onSelectWeight: () -> Unit,
    onSelectWorkout: () -> Unit,
    onSelectFoodSearch: () -> Unit,
    onSelectDailyStatus: () -> Unit,
    onAddWaterCup: () -> Unit,
    recordDate: LocalDate = LocalDate.now(),
    waterCupMl: Int = 250
) {
    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "快速记录",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "记录日期：${recordDateLabel(recordDate)}",
            fontSize = 13.sp,
            color = QingLvColors.InkMuted
        )
        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "记录体重",
                subtitle = "微调步进 · 快速打卡",
                icon = Icons.Rounded.MonitorWeight,
                bgColor = QingLvColors.VioletSoft,
                iconTint = QingLvColors.VioletPrimary,
                onClick = onSelectWeight
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "记录运动",
                subtitle = "时长与热量消耗",
                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                bgColor = QingLvColors.MintSoft,
                iconTint = QingLvColors.MintInk,
                onClick = onSelectWorkout
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "搜索记饮食",
                subtitle = "100+ 食物热量库",
                icon = Icons.Rounded.Restaurant,
                bgColor = QingLvColors.PeachSoft,
                iconTint = QingLvColors.PeachInk,
                onClick = onSelectFoodSearch
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "喝水 +1 杯",
                subtitle = "约 ${waterCupMl} ml",
                icon = Icons.Rounded.LocalDrink,
                bgColor = QingLvColors.SkySoft,
                iconTint = QingLvColors.SkyInk,
                onClick = {
                    onAddWaterCup()
                    onDismiss()
                }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(QingLvColors.InputSurface)
                .bounceClickable(pressedScale = 0.97f, onClick = onSelectDailyStatus)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(QingLvColors.VioletSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "记录睡眠、体脂、腰围与状态标签",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = "睡得好 / 聚餐 / 生理期等 · 轻松解释体重波动",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(QingLvColors.InputSurface)
            .bounceClickable(pressedScale = 0.95f, onClick = onClick)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = QingLvColors.InkMuted
        )
    }
}

@Composable
fun PrimaryLimeButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) QingLvColors.LimeAccent else QingLvColors.DividerLight)
            .bounceClickable(enabled = enabled, pressedScale = 0.96f, onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) QingLvColors.InkOnLime else QingLvColors.InkMuted
        )
    }
}
