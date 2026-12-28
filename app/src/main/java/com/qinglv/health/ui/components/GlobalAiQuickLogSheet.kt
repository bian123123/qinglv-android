package com.qinglv.health.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AiAssistantStore
import com.qinglv.health.data.AiQuickLogResult
import com.qinglv.health.data.AiQuickLogTask
import com.qinglv.health.data.DeepSeekClient
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalAiQuickLogSheet(
    defaultDate: LocalDate,
    userWeightKg: Float?,
    weightUnit: WeightUnit,
    onCommitTasks: (List<AiQuickLogTask>) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val target = remember { AiAssistantStore.resolveTarget(context) }
    val isConfigured = target != null && target.apiKey.isNotBlank()

    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<AiQuickLogResult?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val quickExamples = remember {
        listOf(
            "今天早上吃了一个面包和一杯牛奶",
            "中午慢跑30分钟，喝了2杯水",
            "今早称重62.5kg，午餐鸡胸肉沙拉"
        )
    }

    fun runParse() {
        val activeTarget = target ?: return
        val text = input.trim()
        if (text.isEmpty() || loading) return
        loading = true
        errorMsg = null
        scope.launch {
            val res = DeepSeekClient.parseQuickLog(
                target = activeTarget,
                input = text,
                defaultDate = defaultDate,
                defaultMealType = defaultMealTypeForNow(),
                userWeightKg = userWeightKg
            )
            loading = false
            res.onSuccess { parsed ->
                result = parsed
                selectedIds = parsed.tasks.mapTo(HashSet()) { it.id }
            }.onFailure { err ->
                errorMsg = err.message ?: "识别失败，请稍后重试"
            }
        }
    }

    QingLvBottomSheet(
        onDismissRequest = onDismiss,
        contentHorizontalPadding = 20.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(QingLvColors.VioletSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = "AI 全局速记",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "一句话识别饮食、运动、体重或饮水",
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }
            }
            SoftIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "AI 设置",
                tint = QingLvColors.InkSecondary,
                containerColor = QingLvColors.InputSurface,
                touchSize = 36.dp,
                iconSize = 18.dp,
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!isConfigured) {
            CleanCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "尚未配置 AI 助手",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "配置 DeepSeek 或任意 OpenAI 兼容模型的 API Key 后，即可用自然语言一句话批量记账。",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = QingLvColors.InkSecondary
                    )
                    PrimaryLimeButton(
                        text = "去配置 AI 助手",
                        onClick = onOpenSettings
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            return@QingLvBottomSheet
        }

        // Natural language input box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 86.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(QingLvColors.InputSurface)
                .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (input.isEmpty()) {
                Text(
                    text = "说说今天吃了什么、运动了多久、称重或喝水…\n例如：今天早上吃了一个面包和一杯牛奶",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = QingLvColors.InkMuted.copy(alpha = 0.72f)
                )
            }
            BasicTextField(
                value = input,
                onValueChange = { input = it.take(300) },
                enabled = !loading,
                minLines = 2,
                maxLines = 5,
                cursorBrush = SolidColor(QingLvColors.VioletPrimary),
                textStyle = TextStyle(
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    color = QingLvColors.InkPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (result == null) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickExamples.forEach { sample ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(QingLvColors.VioletSoft.copy(alpha = 0.7f))
                            .bounceClickable(enabled = !loading, pressedScale = 0.96f) {
                                input = sample
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = sample,
                            fontSize = 11.5.sp,
                            color = QingLvColors.VioletPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (errorMsg != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(QingLvColors.PeachSoft)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = errorMsg.orEmpty(),
                    fontSize = 12.5.sp,
                    color = QingLvColors.PeachInk
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Pending tasks preview when parsed
        val parsed = result
        AnimatedVisibility(visible = parsed != null) {
            if (parsed != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = parsed.summary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "已选 ${selectedIds.size}/${parsed.tasks.size}",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.VioletPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    parsed.tasks.forEach { task ->
                        val checked = task.id in selectedIds
                        AiQuickLogTaskCard(
                            task = task,
                            checked = checked,
                            weightUnit = weightUnit,
                            onToggle = {
                                selectedIds = if (checked) selectedIds - task.id else selectedIds + task.id
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        // Bottom actions
        if (parsed == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (input.isNotBlank() && !loading) QingLvColors.LimeAccent
                        else QingLvColors.InputSurface
                    )
                    .bounceClickable(enabled = input.isNotBlank() && !loading, pressedScale = 0.97f) {
                        runParse()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = QingLvColors.VioletPrimary
                        )
                        Text(
                            text = "正在智能拆解并估算热量…",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkSecondary
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (input.isNotBlank()) QingLvColors.InkOnLime else QingLvColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "智能识别",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (input.isNotBlank()) QingLvColors.InkOnLime else QingLvColors.InkMuted
                        )
                    }
                }
            }
        } else {
            val chosenTasks = parsed.tasks.filter { it.id in selectedIds }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(0.9f)) {
                    SoftSecondaryButton(
                        text = if (loading) "识别中…" else "重新识别",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { if (!loading && input.isNotBlank()) runParse() }
                    )
                }
                Box(modifier = Modifier.weight(1.3f)) {
                    PrimaryLimeButton(
                        text = "确认记录 (${chosenTasks.size} 项)",
                        enabled = chosenTasks.isNotEmpty() && !loading,
                        onClick = {
                            onCommitTasks(chosenTasks)
                            onDismiss()
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun AiQuickLogTaskCard(
    task: AiQuickLogTask,
    checked: Boolean,
    weightUnit: WeightUnit,
    onToggle: () -> Unit
) {
    val checkBg by animateColorAsState(
        targetValue = if (checked) QingLvColors.VioletPrimary else Color.Transparent,
        animationSpec = tween(150),
        label = "aiTaskCheckBg"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (checked) QingLvColors.VioletPrimary else QingLvColors.InkMuted.copy(alpha = 0.35f),
        animationSpec = tween(150),
        label = "aiTaskCheckBorder"
    )
    val dateLabel = dietRecordDateLabel(task.date)
    val (icon, iconTint, iconBg, title, subtitle, valueBadge) = when (task) {
        is AiQuickLogTask.Meal -> TaskDisplay(
            icon = Icons.Rounded.Restaurant,
            tint = QingLvColors.PeachInk,
            bg = QingLvColors.PeachSoft,
            title = "${task.mealType.label} · ${task.name}",
            subtitle = buildString {
                append(dateLabel)
                if (task.proteinG > 0 || task.carbsG > 0 || task.fatG > 0) {
                    append(" · 蛋${task.proteinG}g 碳${task.carbsG}g 脂${task.fatG}g")
                } else if (task.note.isNotBlank()) {
                    append(" · ${task.note}")
                }
            },
            badge = "${task.calories} kcal"
        )
        is AiQuickLogTask.Workout -> TaskDisplay(
            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
            tint = QingLvColors.MintInk,
            bg = QingLvColors.MintSoft,
            title = task.title,
            subtitle = "$dateLabel · ${task.category.label} · ${task.durationMinutes} 分钟",
            badge = "-${task.caloriesBurned} kcal"
        )
        is AiQuickLogTask.Weight -> TaskDisplay(
            icon = Icons.Rounded.MonitorWeight,
            tint = QingLvColors.VioletPrimary,
            bg = QingLvColors.VioletSoft,
            title = "体重 · ${WeightConverter.formatWithUnit(task.weightKg, weightUnit)}",
            subtitle = "$dateLabel · ${task.note}",
            badge = "称重"
        )
        is AiQuickLogTask.Water -> TaskDisplay(
            icon = Icons.Rounded.LocalDrink,
            tint = QingLvColors.SkyInk,
            bg = QingLvColors.SkySoft,
            title = "饮水 +${task.cups} 杯",
            subtitle = "$dateLabel · 约 ${task.cups * 250} ml",
            badge = "+${task.cups}杯"
        )
    }

    CleanCard(
        cornerRadius = 18.dp,
        borderColor = if (checked) QingLvColors.VioletPrimary.copy(alpha = 0.28f) else QingLvColors.CardHairline,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(pressedScale = 0.985f, onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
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
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (checked) QingLvColors.InkPrimary else QingLvColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = QingLvColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(QingLvColors.InputSurface)
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = valueBadge,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(1.5.dp, checkBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已选中",
                        tint = QingLvColors.OnVioletPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private data class TaskDisplay(
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val title: String,
    val subtitle: String,
    val badge: String
)
