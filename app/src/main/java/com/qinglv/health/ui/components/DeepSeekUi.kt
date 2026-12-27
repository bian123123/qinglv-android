package com.qinglv.health.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AiMealEstimate
import com.qinglv.health.data.DeepSeekClient
import com.qinglv.health.data.DeepSeekSettings
import com.qinglv.health.data.MealType
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch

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

/**
 * Bottom sheet allowing natural-language meal calorie & macro estimation via DeepSeek.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMealEstimateSheet(
    initialMealType: MealType,
    onAddMeal: (MealType, String, Int, Int, Int, Int) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var mealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var description by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var estimate by remember { mutableStateOf<AiMealEstimate?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val configured = remember { DeepSeekSettings.isConfigured(context) }

    fun runEstimate() {
        val currentKey = DeepSeekSettings.getApiKey(context)
        if (currentKey.isBlank()) {
            errorMessage = "尚未配置 DeepSeek API Key"
            return
        }
        if (description.isBlank() || loading) return
        focusManager.clearFocus()
        loading = true
        errorMessage = null
        estimate = null
        scope.launch {
            val result = DeepSeekClient.estimateMeal(
                apiKey = currentKey,
                mealDescription = description,
                model = DeepSeekSettings.getModel(context)
            )
            loading = false
            result.onSuccess { estimate = it }
                .onFailure { errorMessage = it.message ?: "估算失败，请稍后重试" }
        }
    }

    QingLvBottomSheet(onDismissRequest = { if (!loading) onDismiss() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Text(
                    text = "DeepSeek 估算热量",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary
                )
            }
            SoftTextAction(
                text = if (configured) "管理 Key" else "去配置 Key",
                containerColor = QingLvColors.InputSurface,
                contentColor = QingLvColors.VioletPrimary,
                fontSize = 12.sp,
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "用日常口语描述吃了什么，AI 自动估算热量与营养素（仅供参考）",
            fontSize = 12.sp,
            color = QingLvColors.InkMuted
        )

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
                            text = "Key 仅存本机，随时可修改或删除",
                            fontSize = 12.sp,
                            color = QingLvColors.InkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SoftTextAction(
                        text = "立即配置",
                        containerColor = QingLvColors.VioletPrimary,
                        contentColor = QingLvColors.OnVioletPrimary,
                        fontSize = 12.sp,
                        onClick = onOpenSettings
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MealType.entries.forEach { t ->
                SoftChip(
                    label = t.label,
                    selected = mealType == t,
                    onClick = { mealType = t }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        SoftInputField(
            value = description,
            onValueChange = { description = it.take(120) },
            label = "描述这一餐吃了什么",
            placeholder = "例如：一碗番茄鸡蛋面加一个卤蛋",
            enabled = !loading,
            showClearButton = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { runEstimate() })
        )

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
                        .bounceClickable(enabled = !loading, pressedScale = 0.94f) {
                            description = sample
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

        Spacer(modifier = Modifier.height(16.dp))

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
                Text(
                    text = "DeepSeek 正在估算热量与营养素…",
                    fontSize = 13.sp,
                    color = QingLvColors.InkSecondary
                )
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

        estimate?.let { result ->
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
                            Text(
                                text = result.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary
                            )
                            Text(
                                text = "AI 估算结果 · 可在保存后继续微调",
                                fontSize = 11.sp,
                                color = QingLvColors.InkMuted
                            )
                        }
                        Text(
                            text = "${result.calories} kcal",
                            style = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.VioletPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MacroEstimatePill("蛋白", "${result.proteinG}g", Modifier.weight(1f))
                        MacroEstimatePill("碳水", "${result.carbsG}g", Modifier.weight(1f))
                        MacroEstimatePill("脂肪", "${result.fatG}g", Modifier.weight(1f))
                    }

                    if (result.note.isNotBlank()) {
                        Text(
                            text = "说明：${result.note}",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = QingLvColors.InkSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            PrimaryLimeButton(
                text = "添加到${mealType.label} (+${result.calories} kcal)",
                onClick = {
                    onAddMeal(
                        mealType,
                        result.name,
                        result.calories,
                        result.proteinG,
                        result.carbsG,
                        result.fatG
                    )
                    onDismiss()
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SoftSecondaryButton(
                text = "重新估算",
                onClick = { runEstimate() },
                modifier = Modifier.fillMaxWidth()
            )
        } ?: run {
            PrimaryLimeButton(
                text = if (loading) "估算中…" else "开始估算热量",
                enabled = !loading && description.isNotBlank(),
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

@Composable
private fun MacroEstimatePill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(QingLvColors.InputSurface)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary,
                fontFeatureSettings = "tnum"
            )
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = QingLvColors.InkMuted
        )
    }
}
