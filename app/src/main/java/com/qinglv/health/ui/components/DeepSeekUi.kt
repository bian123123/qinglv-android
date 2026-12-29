package com.qinglv.health.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AiAssistantStore
import com.qinglv.health.data.AiMealEstimate
import com.qinglv.health.data.DeepSeekClient
import com.qinglv.health.data.DeepSeekSettings
import com.qinglv.health.data.MealType
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.time.LocalDate
import kotlinx.coroutines.CancellationException

/**
 * Dialog for configuring the user's local-only DeepSeek API Key.
 */
@Composable
fun DeepSeekSettingsDialog(
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var apiKey by remember { mutableStateOf(DeepSeekSettings.getApiKey(context)) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    QingLvDialog(
        onDismissRequest = { if (!testing) onDismiss() },
        title = "DeepSeek 智能估算",
        confirmText = "保存配置",
        confirmEnabled = !testing,
        dismissText = "取消",
        dismissEnabled = !testing,
        onConfirm = {
            val cleaned = apiKey.trim()
            DeepSeekSettings.setApiKey(context, cleaned)
            onSaved(
                if (cleaned.isEmpty()) "已清除 DeepSeek API Key"
                else "DeepSeek API Key 已保存到本机"
            )
            onDismiss()
        }
    ) {
        Text(
            text = "填入你自己的 DeepSeek API Key 后，可在饮食记录中用自然语言一键估算热量和三大营养素。",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = QingLvColors.InkSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftInputField(
                value = apiKey,
                onValueChange = {
                    apiKey = it.trim()
                    statusText = null
                },
                label = "API Key（sk-...）",
                placeholder = "sk-...",
                enabled = !testing,
                leadingIcon = Icons.Rounded.Key,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.weight(1f)
            )
            SoftIconButton(
                icon = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (showKey) "隐藏 Key" else "显示 Key",
                tint = QingLvColors.InkSecondary,
                containerColor = QingLvColors.InputSurface,
                touchSize = 44.dp,
                iconSize = 19.dp,
                onClick = { showKey = !showKey }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftTextAction(
                text = if (testing) "测试中…" else "测试连接",
                enabled = !testing && apiKey.isNotBlank(),
                containerColor = QingLvColors.VioletSoft,
                contentColor = QingLvColors.VioletPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                onClick = {
                    focusManager.clearFocus()
                    testing = true
                    statusText = null
                    scope.launch {
                        val result = DeepSeekClient.testConnection(apiKey)
                        testing = false
                        result.onSuccess { msg ->
                            statusText = msg
                            statusIsError = false
                        }.onFailure { err ->
                            statusText = err.message ?: "连接失败"
                            statusIsError = true
                        }
                    }
                }
            )
            if (apiKey.isNotBlank()) {
                SoftTextAction(
                    text = "清空 Key",
                    enabled = !testing,
                    containerColor = QingLvColors.InputSurface,
                    contentColor = QingLvColors.InkMuted,
                    fontSize = 12.sp,
                    onClick = {
                        apiKey = ""
                        statusText = null
                    }
                )
            }
        }

        if (testing) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = QingLvColors.VioletPrimary
                )
                Text("正在连接 DeepSeek…", fontSize = 12.sp, color = QingLvColors.InkMuted)
            }
        }

        statusText?.let { msg ->
            Text(
                text = msg,
                fontSize = 12.sp,
                color = if (statusIsError) QingLvColors.PeachInk else QingLvColors.MintInk
            )
        }

        Text(
            text = "隐私说明：Key 仅存储在当前手机本地，不会随 JSON 备份导出，也不会上传给第三方。估算时仅将输入的食物描述发往 DeepSeek 官方接口。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = QingLvColors.InkMuted
        )
    }
}

@Composable
private fun AiPhotoScanOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aiPhotoScan")
    val scanColor = QingLvColors.LimeAccent
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aiPhotoScanPosition"
    )
    Canvas(modifier = modifier) {
        val y = size.height * progress
        val band = 10.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    scanColor.copy(alpha = 0.38f),
                    Color.Transparent
                ),
                startY = y - band,
                endY = y + band
            )
        )
        drawLine(
            color = scanColor.copy(alpha = 0.95f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.2.dp.toPx()
        )
    }
}

/**
 * Bottom sheet allowing natural-language meal calorie & macro estimation via DeepSeek.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMealEstimateSheet(
    initialMealType: MealType,
    onAddMeal: (MealType, String, Int, Int, Int, Int) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    recordDate: LocalDate? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var mealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var description by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var encodingImage by remember { mutableStateOf(false) }
    var selectedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedImageBase64 by remember { mutableStateOf<String?>(null) }
    var estimate by remember { mutableStateOf<AiMealEstimate?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val busy = loading || encodingImage
    val activeTarget = AiAssistantStore.resolveTarget(context, needsVision = !selectedImageBase64.isNullOrBlank())
    val configured = activeTarget != null
    val hasPreviewImage = selectedImageBitmap != null
    val loadingMessages = remember(hasPreviewImage) {
        if (hasPreviewImage) {
            listOf("正在识别食物图片…", "正在拆分食材与份量…", "正在估算热量与营养素…")
        } else {
            listOf("正在理解餐食描述…", "正在估算热量与营养素…", "正在核对蛋白、碳水与脂肪…")
        }
    }
    var loadingStage by remember(hasPreviewImage) { mutableStateOf(0) }
    LaunchedEffect(loading, loadingMessages) {
        loadingStage = 0
        if (loading) {
            while (true) {
                delay(760)
                loadingStage = (loadingStage + 1).coerceAtMost(loadingMessages.lastIndex)
            }
        }
    }

    fun invalidateEstimate() {
        estimate = null
        errorMessage = null
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && !busy) {
            encodingImage = true
            selectedImageBitmap = null
            selectedImageBase64 = null
            invalidateEstimate()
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
                } catch (e: SecurityException) {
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

    val canEstimate = !busy &&
        (description.isNotBlank() || !selectedImageBase64.isNullOrBlank())

    fun runEstimate() {
        val hasImg = !selectedImageBase64.isNullOrBlank()
        val target = AiAssistantStore.resolveTarget(context, needsVision = hasImg)
        if (target == null) {
            errorMessage = "尚未配置默认模型或 API Key，请先前往 AI 辅助设置"
            return
        }
        if (AiAssistantStore.isDailyLimitReached(context)) {
            val limit = AiAssistantStore.load(context).limits.dailyRequestLimit
            errorMessage = "已达今日最大调用上限（$limit 次），可在设置 → AI 辅助中调整"
            return
        }
        if (loading || encodingImage || !canEstimate) return
        focusManager.clearFocus()
        loading = true
        errorMessage = null
        estimate = null
        scope.launch {
            AiAssistantStore.incrementTodayUsage(context)
            val result = DeepSeekClient.estimateMeal(
                target = target,
                mealDescription = description,
                imageBase64Jpeg = selectedImageBase64
            )
            loading = false
            result.onSuccess { estimate = it }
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
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(QingLvColors.VioletSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI 估算",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
                Text(
                    text = buildString {
                        if (activeTarget != null) {
                            append("${activeTarget.providerName} · ${activeTarget.modelDisplayName}")
                        } else if (recordDate != null) {
                            append(dietRecordDateLabel(recordDate))
                        } else {
                            append("输入文字或食物照片")
                        }
                        append(" · 仅供参考")
                    },
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SoftTextAction(
                text = "切换模型",
                containerColor = QingLvColors.InputSurface,
                contentColor = QingLvColors.InkSecondary,
                fontSize = 11.sp,
                onClick = onOpenSettings
            )
        }

        if (!configured) {
            Spacer(modifier = Modifier.height(14.dp))
            CleanCard(
                cornerRadius = 18.dp,
                containerColor = QingLvColors.VioletSoft.copy(alpha = 0.65f),
                borderColor = QingLvColors.VioletPrimary.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "还未配置 API Key",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = "前往设置配置后即可使用（仅存本机）",
                            fontSize = 12.sp,
                            color = QingLvColors.InkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SoftTextAction(
                        text = "去配置",
                        containerColor = QingLvColors.VioletPrimary,
                        contentColor = QingLvColors.OnVioletPrimary,
                        fontSize = 12.sp,
                        onClick = onOpenSettings
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "开始估算后，所选照片和文字将发送给 AI 服务；不会自动保存为饮食记录。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = QingLvColors.InkSecondary
        )
        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MealType.entries.forEach { t ->
                SoftChip(
                    label = t.label,
                    selected = mealType == t,
                    onClick = { if (!busy) mealType = t }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Photo upload / thumbnail preview area
        val previewBitmap = selectedImageBitmap
        if (previewBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(QingLvColors.InputSurface)
                    .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "已选食物图片",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (loading) {
                        AiPhotoScanOverlay(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(QingLvColors.InkPrimary.copy(alpha = 0.72f))
                            .bounceClickable(enabled = !busy, pressedScale = 0.88f) {
                                selectedImageBitmap = null
                                selectedImageBase64 = null
                                invalidateEstimate()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "移除图片",
                            tint = QingLvColors.CardSurface,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "已附加食物照片",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "可补充份量文字让估算更准确",
                        fontSize = 11.sp,
                        color = QingLvColors.InkMuted
                    )
                }
                SoftTextAction(
                    text = "更换",
                    enabled = !busy,
                    containerColor = QingLvColors.VioletSoft,
                    contentColor = QingLvColors.VioletPrimary,
                    fontSize = 12.sp,
                    horizontalPadding = 12.dp,
                    verticalPadding = 6.dp,
                    onClick = { imagePickerLauncher.launch("image/*") }
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(QingLvColors.VioletSoft.copy(alpha = 0.55f))
                    .border(
                        1.dp,
                        QingLvColors.VioletPrimary.copy(alpha = 0.24f),
                        RoundedCornerShape(14.dp)
                    )
                    .bounceClickable(enabled = !busy, pressedScale = 0.98f) {
                        imagePickerLauncher.launch("image/*")
                    }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (encodingImage) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = QingLvColors.VioletPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "正在处理图片…",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "上传食物图片识别热量",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QingLvColors.VioletPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        SoftInputField(
            value = description,
            onValueChange = {
                val next = it.take(120)
                if (next != description) {
                    description = next
                    invalidateEstimate()
                }
            },
            label = if (previewBitmap != null) "补充说明（可选）" else "描述这一餐吃了什么",
            placeholder = if (previewBitmap != null) "例如：少油、半碗米饭" else "例如：一碗番茄鸡蛋面加一个卤蛋",
            enabled = !busy,
            showClearButton = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { runEstimate() })
        )

        if (previewBitmap == null) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "一杯冰美式+全麦三明治",
                    "一碗牛肉面加卤蛋",
                    "半份麻辣烫不喝汤",
                    "鸡胸肉沙拉配糙米饭"
                ).forEach { sample ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(QingLvColors.InputSurface)
                            .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(10.dp))
                            .bounceClickable(enabled = !busy, pressedScale = 0.94f) {
                                if (description != sample) {
                                    description = sample
                                    invalidateEstimate()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = sample,
                            fontSize = 11.sp,
                            color = QingLvColors.InkSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (loading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(QingLvColors.InputSurface)
                    .padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.2.dp,
                    color = QingLvColors.VioletPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                AnimatedContent(
                    targetState = loadingMessages[loadingStage],
                    transitionSpec = {
                        (fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 3 })
                            .togetherWith(
                                fadeOut(tween(120)) +
                                    slideOutVertically(tween(150)) { -it / 3 }
                            )
                    },
                    label = "aiEstimateStage"
                ) { stageMessage ->
                    Text(
                        text = stageMessage,
                        fontSize = 13.sp,
                        color = QingLvColors.InkSecondary
                    )
                }
            }
        }

        errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = err,
                fontSize = 12.sp,
                color = QingLvColors.PeachInk
            )
        }

        AnimatedContent(
            targetState = estimate,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = {
                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(290, easing = FastOutSlowInEasing)) { it / 4 })
                    .togetherWith(
                        fadeOut(tween(140)) +
                            slideOutVertically(tween(180)) { -it / 6 }
                    )
            },
            label = "aiEstimateReveal"
        ) { result ->
            if (result != null) {
                var name by remember(result) { mutableStateOf(result.name) }
                var portion by remember(result) { mutableStateOf("1") }
                var calories by remember(result) { mutableStateOf(result.calories.toString()) }
                var protein by remember(result) { mutableStateOf(result.proteinG.toString()) }
                var carbs by remember(result) { mutableStateOf(result.carbsG.toString()) }
                var fat by remember(result) { mutableStateOf(result.fatG.toString()) }
                val multiplier = portion.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.01..10.0 }
                fun scaled(text: String, limit: Int): Int? {
                    val perPortion = text.toIntOrNull()?.takeIf { it in 0..limit } ?: return null
                    val amount = multiplier ?: return null
                    return (perPortion * amount).roundToInt().takeIf { it in 0..limit }
                }
                val finalCalories = scaled(calories, 100_000)
                val finalProtein = scaled(protein, 10_000)
                val finalCarbs = scaled(carbs, 10_000)
                val finalFat = scaled(fat, 10_000)
                val valid = name.isNotBlank() && finalCalories != null && finalProtein != null &&
                    finalCarbs != null && finalFat != null

                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    CleanCard(
                        cornerRadius = 20.dp,
                        borderColor = QingLvColors.VioletPrimary.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("确认估算结果", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                                        color = QingLvColors.InkPrimary)
                                    Text("保存前可以调整食物与份量", fontSize = 12.sp, color = QingLvColors.InkSecondary)
                                }
                                if (finalCalories != null) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        AnimatedNumberText(
                                            value = finalCalories.toFloat(),
                                            fontSize = 20.sp,
                                            color = QingLvColors.VioletPrimary,
                                            format = { it.roundToInt().toString() }
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "kcal",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = QingLvColors.VioletPrimary,
                                            modifier = Modifier.padding(bottom = 3.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "— kcal",
                                        style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                            color = QingLvColors.VioletPrimary, fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                            SoftInputField(
                                value = name, onValueChange = { name = it.take(80) }, label = "食物名称",
                                enabled = !busy, isError = name.isBlank()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoftInputField(
                                    value = portion, onValueChange = { portion = it.take(8) }, label = "份量倍率",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f), enabled = !busy, isError = multiplier == null
                                )
                                SoftInputField(
                                    value = calories, onValueChange = { calories = it.take(6) }, label = "每份热量(kcal)",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f), enabled = !busy, isError = finalCalories == null
                                )
                            }
                            Text("1 份代表 AI 估算的原始份量；半份填 0.5，营养值也会同时换算。",
                                fontSize = 12.sp, lineHeight = 18.sp, color = QingLvColors.InkSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoftInputField(value = protein, onValueChange = { protein = it.take(5) },
                                    label = "蛋白(g)", modifier = Modifier.weight(1f), enabled = !busy,
                                    isError = finalProtein == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                SoftInputField(value = carbs, onValueChange = { carbs = it.take(5) },
                                    label = "碳水(g)", modifier = Modifier.weight(1f), enabled = !busy,
                                    isError = finalCarbs == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                SoftInputField(value = fat, onValueChange = { fat = it.take(5) },
                                    label = "脂肪(g)", modifier = Modifier.weight(1f), enabled = !busy,
                                    isError = finalFat == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            }
                            if (valid) {
                                AnimatedCounterText(
                                    text = "本次记录：蛋白 ${finalProtein}g · 碳水 ${finalCarbs}g · 脂肪 ${finalFat}g",
                                    fontSize = 12.sp,
                                    color = QingLvColors.InkSecondary,
                                    fontWeight = FontWeight.Normal
                                )
                            } else {
                                Text("请输入有效份量及非负整数营养值", fontSize = 12.sp, color = QingLvColors.PeachInk)
                            }
                            if (result.note.isNotBlank()) {
                                Text("说明：${result.note}", fontSize = 12.sp, lineHeight = 18.sp,
                                    color = QingLvColors.InkSecondary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(16.dp))
                                .background(QingLvColors.InputSurface)
                                .border(1.dp, QingLvColors.CardHairline, RoundedCornerShape(16.dp))
                                .bounceClickable(enabled = !busy, pressedScale = 0.96f) { runEstimate() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("重新估算", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(
                            modifier = Modifier.weight(1.35f).height(48.dp).clip(RoundedCornerShape(16.dp))
                                .background(if (valid && !busy) QingLvColors.LimeAccent else QingLvColors.DividerLight)
                                .bounceClickable(enabled = valid && !busy, pressedScale = 0.96f) {
                                    if (!valid) return@bounceClickable
                                    val suffix = if (multiplier != 1.0) " ×${portion.trim()}份" else ""
                                    onAddMeal(mealType, name.trim() + suffix, finalCalories!!,
                                        finalProtein!!, finalCarbs!!, finalFat!!)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("添加到${mealType.label}", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                color = if (valid && !busy) QingLvColors.InkOnLime else QingLvColors.InkMuted,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                PrimaryLimeButton(
                    text = if (loading) "估算中…" else "开始估算热量",
                    enabled = canEstimate,
                    onClick = {
                        if (!DeepSeekSettings.isConfigured(context)) {
                            onOpenSettings()
                        } else {
                            runEstimate()
                        }
                    }
                )
            }
        }
    }
}
