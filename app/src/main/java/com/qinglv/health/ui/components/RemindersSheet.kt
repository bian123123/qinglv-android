package com.qinglv.health.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.ReminderItem
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersSheet(
    reminders: List<ReminderItem>,
    onUpdateReminder: (ReminderItem) -> Unit,
    onRequestPermissionIfNeeded: () -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    var expandedTimeId by remember { mutableStateOf<String?>(null) }

    QingLvBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "定时健康提醒",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = QingLvColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "在合适的时间温柔提醒，点时间可展开快捷时段",
            fontSize = 13.sp,
            color = QingLvColors.InkMuted
        )
        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            reminders.forEach { item ->
                val timeExpanded = expandedTimeId == item.id
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(QingLvColors.InputSurface)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.InkPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                fontSize = 12.sp,
                                color = QingLvColors.InkMuted
                            )
                        }
                        SoftSwitch(
                            checked = item.enabled,
                            onCheckedChange = { checked ->
                                if (checked) onRequestPermissionIfNeeded()
                                onUpdateReminder(item.copy(enabled = checked))
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(QingLvColors.CardSurface)
                                .bounceClickable(pressedScale = 0.94f) {
                                    expandedTimeId = if (timeExpanded) null else item.id
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.formattedTime,
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QingLvColors.VioletPrimary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (timeExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "展开快捷时间",
                                tint = QingLvColors.InkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftIconButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "早15分钟",
                                tint = QingLvColors.InkSecondary,
                                containerColor = QingLvColors.CardSurface,
                                touchSize = 38.dp,
                                iconSize = 17.dp,
                                onClick = {
                                    val totalMins = (item.hour * 60 + item.minute - 15 + 1440) % 1440
                                    onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                }
                            )
                            SoftIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "晚15分钟",
                                tint = QingLvColors.InkSecondary,
                                containerColor = QingLvColors.CardSurface,
                                touchSize = 38.dp,
                                iconSize = 17.dp,
                                onClick = {
                                    val totalMins = (item.hour * 60 + item.minute + 15) % 1440
                                    onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                }
                            )
                        }
                    }

                    AnimatedVisibility(visible = timeExpanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoftTextAction(
                                    text = "-1 小时",
                                    containerColor = QingLvColors.CardSurface,
                                    contentColor = QingLvColors.InkSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val totalMins = (item.hour * 60 + item.minute - 60 + 1440) % 1440
                                        onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                    }
                                )
                                SoftTextAction(
                                    text = "+1 小时",
                                    containerColor = QingLvColors.CardSurface,
                                    contentColor = QingLvColors.VioletPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val totalMins = (item.hour * 60 + item.minute + 60) % 1440
                                        onUpdateReminder(item.copy(hour = totalMins / 60, minute = totalMins % 60))
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    7 to 30, 8 to 0, 10 to 30, 15 to 0, 18 to 30, 21 to 0
                                ).forEach { (h, m) ->
                                    val active = item.hour == h && item.minute == m
                                    val label = String.format(Locale.US, "%02d:%02d", h, m)
                                    SoftTextAction(
                                        text = label,
                                        containerColor = if (active) QingLvColors.VioletPrimary else QingLvColors.CardSurface,
                                        contentColor = if (active) QingLvColors.OnVioletPrimary else QingLvColors.InkSecondary,
                                        fontSize = 12.sp,
                                        onClick = {
                                            onUpdateReminder(item.copy(hour = h, minute = m))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SoftSecondaryButton(
            text = "发送一条测试通知",
            icon = Icons.Rounded.NotificationsActive,
            onClick = {
                onRequestPermissionIfNeeded()
                onSendTestNotification()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
