package com.qinglv.health.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.qinglv.health.data.MealDefaultMode
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val MAX_QUICK_LOG_IMAGES = 4

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalAiQuickLogSheet(
    defaultDate: LocalDate,
    userWeightKg: Float?,
    weightUnit: WeightUnit,
    defaultMealMode: MealDefaultMode = MealDefaultMode.AUTO,
    waterCupMl: Int = 250,
    onCommitTasks: (List<AiQuickLogTask>) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var attachedImages by remember { mutableStateOf<List<Pair<Bitmap, String>>>(emptyList()) }
    var encodingImages by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<AiQuickLogResult?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val busy = loading || encodingImages
    val hasImages = attachedImages.isNotEmpty()
    val target = AiAssistantStore.resolveTarget(context, needsVision = hasImages)
    val isConfigured = target != null && target.apiKey.isNotBlank()
    val canParse = !busy && (input.isNotBlank() || hasImages)

    val quickExamples = remember {
        listOf(
            "今天早上吃了一个面包和一杯牛奶",
            "中午慢跑30分钟，喝了2杯水",
            "今早称重62.5kg，午餐鸡胸肉沙拉"
        )
    }

    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isEmpty() || busy) return@rememberLauncherForActivityResult
        val remaining = (MAX_QUICK_LOG_IMAGES - attachedImages.size).coerceAtLeast(0)
        if (remaining == 0) return@rememberLauncherForActivityResult
        val picked = uris.take(remaining)
        encodingImages = true
        errorMsg = null
        result = null
        scope.launch {
            val maxSide = AiAssistantStore.load(context).limits.maxImageSizePx
            val newlyDecoded = mutableListOf<Pair<Bitmap, String>>()
            var failedCount = 0
            try {
                withContext(Dispatchers.IO) {
                    for (uri in picked) {
                        try {
                            newlyDecoded += encodeImageUriToJpegBase64(context, uri, maxSide = maxSide)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            failedCount++
                        }
                    }
                }
                if (newlyDecoded.isNotEmpty()) {
                    attachedImages = (attachedImages + newlyDecoded).take(MAX_QUICK_LOG_IMAGES)
                }
                if (failedCount > 0) {
                    errorMsg = if (newlyDecoded.isEmpty()) {
                        "图片读取失败，请确认图片已下载或尝试 JPG、PNG、WebP"
                    } else {
                        "有 $failedCount 张图片无法读取，已保留其余图片"
                    }
                } else if (uris.size > remaining) {
                    errorMsg = "最多支持同时上传 $MAX_QUICK_LOG_IMAGES 张图片，已自动截取前 $MAX_QUICK_LOG_IMAGES 张"
                }
            } finally {
                encodingImages = false
            }
        }
    }

    fun runParse() {
        val activeTarget = AiAssistantStore.resolveTarget(context, needsVision = attachedImages.isNotEmpty()) ?: return
        val text = input.trim()
        val images = attachedImages.map { it.second }
        if ((text.isEmpty() && images.isEmpty()) || busy) return
        loading = true
        errorMsg = null
        scope.launch {
            val res = DeepSeekClient.parseQuickLog(
                target = activeTarget,
                input = text,
                defaultDate = defaultDate,
                defaultMealType = defaultMealTypeForNow(defaultMealMode),
                userWeightKg = userWeightKg,
                imagesBase64Jpeg = images,
                waterCupMl = waterCupMl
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
                        text = "一句话或传图识别饮食、运动、体重或饮水",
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
                        text = "配置 DeepSeek 或任意 OpenAI 兼容模型的 API Key 后，即可用自然语言或图片一键批量记账。",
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
                    text = if (hasImages) "可补充说明（如份量、日期、餐次），也可直接点击识别…"
                    else "说说今天吃了什么、运动了多久、称重或喝水…\n也可直接上传餐食、体重秤或运动截图",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = QingLvColors.InkMuted.copy(alpha = 0.72f)
                )
            }
            BasicTextField(
                value = input,
                onValueChange = { input = it.take(300) },
                enabled = !busy,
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

        Spacer(modifier = Modifier.height(10.dp))

        // Multi-photo attachment strip (up to 4 images)
        if (attachedImages.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(QingLvColors.VioletSoft)
                        .bounceClickable(enabled = !busy, pressedScale = 0.96f) {
                            multiImagePicker.launch("image/*")
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (encodingImages) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = QingLvColors.VioletPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "上传图片",
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = if (encodingImages) "处理图片中…" else "上传图片",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                }
                Text(
                    text = "支持多选（最多 $MAX_QUICK_LOG_IMAGES 张）· 餐食 / 体重秤 / 运动截图",
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    attachedImages.forEachIndexed { idx, (bitmap, _) ->
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(14.dp))
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "已选图片 ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.58f))
                                    .bounceClickable(enabled = !busy, pressedScale = 0.9f) {
                                        attachedImages = attachedImages.filterIndexed { i, _ -> i != idx }
                                        result = null
                                        errorMsg = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "移除图片",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    if (attachedImages.size < MAX_QUICK_LOG_IMAGES) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(QingLvColors.InputSurface)
                                .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(14.dp))
                                .bounceClickable(enabled = !busy, pressedScale = 0.95f) {
                                    multiImagePicker.launch("image/*")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (encodingImages) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = QingLvColors.VioletPrimary
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = "继续添加图片",
                                        tint = QingLvColors.VioletPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${attachedImages.size}/$MAX_QUICK_LOG_IMAGES",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = QingLvColors.InkMuted
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "已选 ${attachedImages.size} / $MAX_QUICK_LOG_IMAGES 张图片 · 识别时将连同文字发送给视觉模型",
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted
                )
            }
        }

        if (result == null && attachedImages.isEmpty()) {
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
                            .bounceClickable(enabled = !busy, pressedScale = 0.96f) {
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
                            waterCupMl = waterCupMl,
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
                        if (canParse) QingLvColors.LimeAccent
                        else QingLvColors.InputSurface
                    )
                    .bounceClickable(enabled = canParse, pressedScale = 0.97f) {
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
                            text = if (hasImages) "正在识别图片与健康记录…" else "正在智能拆解并估算热量…",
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
                            tint = if (canParse) QingLvColors.InkOnLime else QingLvColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "智能识别",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canParse) QingLvColors.InkOnLime else QingLvColors.InkMuted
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
    waterCupMl: Int,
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
            subtitle = "$dateLabel · 约 ${task.cups * waterCupMl} ml",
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
