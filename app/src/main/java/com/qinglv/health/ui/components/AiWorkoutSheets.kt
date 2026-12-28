package com.qinglv.health.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AiAssistantStore
import com.qinglv.health.data.AiGuidedExerciseItem
import com.qinglv.health.data.AiWorkoutEstimate
import com.qinglv.health.data.AiWorkoutPlanSuggestion
import com.qinglv.health.data.DeepSeekClient
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private val planScenarioPresets = listOf(
    "久坐肩颈腰背放松，8分钟左右",
    "睡前温和拉伸，助眠不剧烈",
    "今天吃多了，12分钟燃脂出汗",
    "核心稳定强化，保护腰椎",
    "膝盖友好低冲击全身唤醒"
)

private val quickWorkoutExamples = listOf(
    "晚饭后快走 35 分钟",
    "打羽毛球 1 小时",
    "跳绳 15 分钟中间休息两次",
    "居家舒缓瑜伽 25 分钟"
)

@Composable
private fun AiWorkoutConfigBanner(
    configured: Boolean,
    modelLabel: String?,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (configured) QingLvColors.VioletSoft else QingLvColors.PeachSoft)
            .bounceClickable(pressedScale = 0.98f, onClick = onOpenSettings)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (configured) Icons.Rounded.AutoAwesome else Icons.Rounded.Settings,
            contentDescription = null,
            tint = if (configured) QingLvColors.VioletPrimary else QingLvColors.PeachInk,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (configured) "当前模型：${modelLabel.orEmpty()}" else "尚未配置 AI 模型或 API Key，点此前往设置",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (configured) QingLvColors.VioletPrimary else QingLvColors.PeachInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (configured) "切换" else "去配置",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (configured) QingLvColors.VioletPrimary else QingLvColors.PeachInk
        )
    }
}

@Composable
private fun AiErrorBanner(message: String?) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = expandVertically(QingLvMotion.size()) + fadeIn(tween(160)),
        exit = shrinkVertically(QingLvMotion.size()) + fadeOut(tween(120))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(QingLvColors.PeachSoft)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.orEmpty(),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = QingLvColors.PeachInk
            )
        }
    }
}

/**
 * AI Guided Workout Plan Generator Sheet.
 * Generates a curated sequence from the built-in guided exercise catalog with custom work/rest durations.
 */
@Composable
fun AiWorkoutPlanSheet(
    uiState: HealthUiState,
    onApplyPlan: (items: List<AiGuidedExerciseItem>, savePlanName: String?, startNow: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val activeTarget = remember { AiAssistantStore.resolveTarget(context, needsVision = false) }
    var goalText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var suggestion by remember { mutableStateOf<AiWorkoutPlanSuggestion?>(null) }

    val presetById = remember { HealthPresets.guidedExercises.associateBy { it.id } }

    fun buildContextSummary(): String = buildList {
        uiState.bmi?.let { add("BMI ${String.format(Locale.US, "%.1f", it)}") }
        if (uiState.totalCaloriesIn > 0) {
            add("今日饮食摄入 ${uiState.totalCaloriesIn}/${uiState.goals.dailyCalorieTarget} kcal")
        }
        add("今日已运动 ${uiState.totalExerciseMinutes}/${uiState.goals.dailyExerciseMinutesTarget} 分钟")
        if (uiState.dayStatus.moodTags.isNotEmpty()) {
            add("今日状态：${uiState.dayStatus.moodTags.joinToString("、")}")
        }
    }.joinToString("；")

    fun runGenerate() {
        val target = AiAssistantStore.resolveTarget(context, needsVision = false)
        if (target == null) {
            errorMessage = "尚未配置默认模型或 API Key，请先前往 AI 辅助设置"
            return
        }
        if (AiAssistantStore.isDailyLimitReached(context)) {
            val limit = AiAssistantStore.load(context).limits.dailyRequestLimit
            errorMessage = "已达今日最大调用上限（$limit 次），可在设置 → AI 辅助中调整"
            return
        }
        if (loading || goalText.isBlank()) return
        focusManager.clearFocus()
        loading = true
        errorMessage = null
        suggestion = null
        scope.launch {
            AiAssistantStore.incrementTodayUsage(context)
            val result = DeepSeekClient.generateWorkoutPlan(
                target = target,
                userGoal = goalText,
                availableExercises = HealthPresets.guidedExercises,
                contextSummary = buildContextSummary()
            )
            loading = false
            result.onSuccess { suggestion = it }
                .onFailure { errorMessage = it.message ?: "编排失败，请稍后重试" }
        }
    }

    QingLvBottomSheet(onDismissRequest = { if (!loading) onDismiss() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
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
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI 智能编排",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = "结合当日状态，从动作库定制专属跟练方案",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AiWorkoutConfigBanner(
            configured = activeTarget != null,
            modelLabel = activeTarget?.let { "${it.providerName} · ${it.modelId}" },
            onOpenSettings = onOpenSettings
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "快捷场景",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = QingLvColors.InkSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(planScenarioPresets) { preset ->
                val selected = goalText == preset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) QingLvColors.VioletSoft else QingLvColors.InputSurface)
                        .border(
                            1.dp,
                            if (selected) QingLvColors.VioletPrimary.copy(alpha = 0.45f) else QingLvColors.CardHairline,
                            RoundedCornerShape(50)
                        )
                        .bounceClickable(enabled = !loading, pressedScale = 0.94f) {
                            goalText = preset
                            errorMessage = null
                        }
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = preset,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SoftInputField(
            value = goalText,
            onValueChange = {
                goalText = it.take(120)
                errorMessage = null
            },
            label = "训练需求",
            placeholder = "例如：只有 10 分钟，想出点汗但不想跳"
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (!loading && goalText.isNotBlank() && activeTarget != null) QingLvColors.PlumHeroStart
                    else QingLvColors.InputSurface
                )
                .bounceClickable(
                    enabled = !loading && goalText.isNotBlank() && activeTarget != null,
                    pressedScale = 0.97f,
                    onClick = ::runGenerate
                ),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = QingLvColors.VioletPrimary
                    )
                    Text(
                        text = "AI 正在编排动作...",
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
                        tint = if (goalText.isNotBlank() && activeTarget != null) QingLvColors.LimeAccent else QingLvColors.InkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (suggestion == null) "生成跟练方案" else "重新生成",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (goalText.isNotBlank() && activeTarget != null) Color.White else QingLvColors.InkMuted
                    )
                }
            }
        }

        AiErrorBanner(errorMessage)

        val plan = suggestion
        AnimatedVisibility(
            visible = plan != null,
            enter = expandVertically(QingLvMotion.size()) + fadeIn(tween(200)),
            exit = shrinkVertically(QingLvMotion.size()) + fadeOut(tween(120))
        ) {
            if (plan != null) {
                val totalSeconds = plan.items.sumOf { it.workSeconds + it.restSeconds }
                val totalMinutes = ((totalSeconds + 30) / 60).coerceAtLeast(1)
                val estKcal = plan.items.sumOf { item ->
                    val cat = presetById[item.id]?.category ?: WorkoutCategory.CARDIO
                    (item.workSeconds / 60.0) * cat.kcalPerMin
                }.roundToInt()

                Column(modifier = Modifier.padding(top = 16.dp)) {
                    CleanCard(
                        cornerRadius = 20.dp,
                        containerColor = QingLvColors.InputSurface.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = plan.planName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = QingLvColors.InkPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${plan.items.size}项 · ${totalMinutes}分 · ${estKcal}千卡",
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = QingLvColors.VioletPrimary,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            if (plan.summary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = plan.summary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = QingLvColors.InkSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            plan.items.forEachIndexed { idx, item ->
                                val ex = presetById[item.id] ?: return@forEachIndexed
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = QingLvColors.DividerLight,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ExercisePoseBadge(
                                        exerciseId = ex.id,
                                        tint = QingLvColors.VioletPrimary,
                                        containerColor = QingLvColors.VioletSoft,
                                        size = 34.dp,
                                        cornerRadius = 10.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ex.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = QingLvColors.InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = ex.posture,
                                            fontSize = 11.sp,
                                            color = QingLvColors.InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${item.workSeconds}s / 休${item.restSeconds}s",
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = QingLvColors.InkSecondary,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SoftSecondaryButton(
                            text = "应用到清单",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onApplyPlan(plan.items, null, false)
                                onDismiss()
                            }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            PrimaryLimeButton(
                                text = "保存并开练",
                                onClick = {
                                    onApplyPlan(plan.items, plan.planName, true)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * AI Quick Workout Logger Sheet.
 * Supports both natural language descriptions and workout screenshots (watch, Keep, WeChat Steps, etc.).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiWorkoutEstimateSheet(
    recordDate: LocalDate,
    userWeightKg: Float?,
    onAddWorkout: (title: String, category: WorkoutCategory, durationMinutes: Int, caloriesBurned: Int, note: String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var description by remember { mutableStateOf("") }
    var selectedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedImageBase64 by remember { mutableStateOf<String?>(null) }
    var encodingImage by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var estimate by remember { mutableStateOf<AiWorkoutEstimate?>(null) }

    // Editable fields once estimate arrives
    var editTitle by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf(WorkoutCategory.CARDIO) }
    var editMinutes by remember { mutableStateOf("") }
    var editCalories by remember { mutableStateOf("") }

    val busy = loading || encodingImage
    val hasImage = !selectedImageBase64.isNullOrBlank()
    val activeTarget = AiAssistantStore.resolveTarget(context, needsVision = hasImage)

    fun applyEstimateToEditors(est: AiWorkoutEstimate) {
        estimate = est
        editTitle = est.title
        editCategory = est.category
        editMinutes = est.durationMinutes.toString()
        editCalories = est.caloriesBurned.toString()
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && !busy) {
            encodingImage = true
            selectedImageBitmap = null
            selectedImageBase64 = null
            estimate = null
            errorMessage = null
            scope.launch {
                try {
                    val maxSide = AiAssistantStore.load(context).limits.maxImageSizePx
                    val encoded = withContext(Dispatchers.IO) {
                        encodeImageUriToJpegBase64(context, uri, maxSide = maxSide)
                    }
                    selectedImageBitmap = encoded.first
                    selectedImageBase64 = encoded.second
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: SecurityException) {
                    errorMessage = "没有读取此图片的权限，请重新选择"
                } catch (e: IllegalArgumentException) {
                    errorMessage = e.message ?: "无法识别图片，请换一张图片"
                } catch (e: Exception) {
                    errorMessage = if (e is java.io.IOException && e.message?.any { it.code > 127 } == true)
                        e.message else "无法读取图片，请确认图片已下载，或尝试 JPG、PNG、WebP"
                } finally {
                    encodingImage = false
                }
            }
        }
    }

    val canEstimate = !busy && activeTarget != null && (description.isNotBlank() || hasImage)

    fun runEstimate() {
        val target = AiAssistantStore.resolveTarget(context, needsVision = hasImage)
        if (target == null) {
            errorMessage = "尚未配置默认模型或 API Key，请先前往 AI 辅助设置"
            return
        }
        if (AiAssistantStore.isDailyLimitReached(context)) {
            val limit = AiAssistantStore.load(context).limits.dailyRequestLimit
            errorMessage = "已达今日最大调用上限（$limit 次），可在设置 → AI 辅助中调整"
            return
        }
        if (!canEstimate) return
        focusManager.clearFocus()
        loading = true
        errorMessage = null
        estimate = null
        scope.launch {
            AiAssistantStore.incrementTodayUsage(context)
            val result = DeepSeekClient.estimateWorkout(
                target = target,
                workoutDescription = description,
                imageBase64Jpeg = selectedImageBase64,
                userWeightKg = userWeightKg
            )
            loading = false
            result.onSuccess { applyEstimateToEditors(it) }
                .onFailure { errorMessage = it.message ?: "估算失败，请稍后重试" }
        }
    }

    QingLvBottomSheet(onDismissRequest = { if (!busy) onDismiss() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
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
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI 速记运动",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = "一句话描述或上传运动截图，自动估算热量消耗",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }

        RecordDateHint(recordDate)
        Spacer(modifier = Modifier.height(12.dp))

        AiWorkoutConfigBanner(
            configured = activeTarget != null,
            modelLabel = activeTarget?.let { "${it.providerName} · ${it.modelId}" },
            onOpenSettings = onOpenSettings
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Screenshot picker
        if (selectedImageBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(QingLvColors.InputSurface)
            ) {
                Image(
                    bitmap = selectedImageBitmap!!.asImageBitmap(),
                    contentDescription = "已选运动截图",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .bounceClickable(enabled = !busy, pressedScale = 0.9f) {
                            selectedImageBitmap = null
                            selectedImageBase64 = null
                            estimate = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "移除图片",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.InputSurface)
                    .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(16.dp))
                    .bounceClickable(enabled = !busy, pressedScale = 0.98f) {
                        imagePickerLauncher.launch("image/*")
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(QingLvColors.CardSurface),
                    contentAlignment = Alignment.Center
                ) {
                    if (encodingImage) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = QingLvColors.VioletPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (encodingImage) "正在处理图片..." else "上传运动记录截图（可选）",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "支持手表、Keep、微信运动、跑步机屏幕等",
                        fontSize = 11.sp,
                        color = QingLvColors.InkMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickWorkoutExamples) { sample ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(enabled = !busy, pressedScale = 0.94f) {
                            description = sample
                            errorMessage = null
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = sample,
                        fontSize = 12.sp,
                        color = QingLvColors.InkSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        SoftInputField(
            value = description,
            onValueChange = {
                description = it.take(160)
                errorMessage = null
            },
            label = "运动描述",
            placeholder = "例如：晚饭后快走 45 分钟，中间爬了一段坡"
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (canEstimate) QingLvColors.PlumHeroStart else QingLvColors.InputSurface)
                .bounceClickable(enabled = canEstimate, pressedScale = 0.97f, onClick = ::runEstimate),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = QingLvColors.VioletPrimary
                    )
                    Text(
                        text = "正在估算消耗...",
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
                        tint = if (canEstimate) QingLvColors.LimeAccent else QingLvColors.InkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (estimate == null) "AI 估算消耗" else "重新估算",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (canEstimate) Color.White else QingLvColors.InkMuted
                    )
                }
            }
        }

        AiErrorBanner(errorMessage)

        val currentEstimate = estimate
        AnimatedVisibility(
            visible = currentEstimate != null,
            enter = expandVertically(QingLvMotion.size()) + fadeIn(tween(200)),
            exit = shrinkVertically(QingLvMotion.size()) + fadeOut(tween(120))
        ) {
            if (currentEstimate != null) {
                val parsedMinutes = editMinutes.toIntOrNull()?.coerceIn(1, 600)
                val parsedCalories = editCalories.toIntOrNull()?.coerceIn(0, 5000)
                val canSave = editTitle.isNotBlank() && parsedMinutes != null && parsedCalories != null

                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CleanCard(
                        cornerRadius = 20.dp,
                        containerColor = QingLvColors.InputSurface.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentEstimate.note.isNotBlank()) {
                                Text(
                                    text = "AI 估算依据：${currentEstimate.note}",
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = QingLvColors.VioletPrimary
                                )
                            }
                            SoftInputField(
                                value = editTitle,
                                onValueChange = { editTitle = it.take(30) },
                                label = "运动名称"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WorkoutCategory.entries.forEach { cat ->
                                    SoftChip(
                                        label = cat.label,
                                        selected = editCategory == cat,
                                        onClick = { editCategory = cat }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SoftInputField(
                                    value = editMinutes,
                                    onValueChange = { editMinutes = it.filter(Char::isDigit).take(3) },
                                    label = "时长（分钟）",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                SoftInputField(
                                    value = editCalories,
                                    onValueChange = { editCalories = it.filter(Char::isDigit).take(4) },
                                    label = "消耗（千卡）",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    PrimaryLimeButton(
                        text = "确认记录",
                        enabled = canSave,
                        onClick = {
                            if (parsedMinutes != null && parsedCalories != null && editTitle.isNotBlank()) {
                                onAddWorkout(
                                    editTitle.trim(),
                                    editCategory,
                                    parsedMinutes,
                                    parsedCalories,
                                    currentEstimate.note
                                )
                                onDismiss()
                            }
                        }
                    )
                }
            }
        }
    }
}
