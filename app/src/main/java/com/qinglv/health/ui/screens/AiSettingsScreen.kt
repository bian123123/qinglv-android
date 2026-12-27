package com.qinglv.health.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AiAssistantConfig
import com.qinglv.health.data.AiAssistantStore
import com.qinglv.health.data.AiLimitsConfig
import com.qinglv.health.data.AiModelConfig
import com.qinglv.health.data.AiProviderConfig
import com.qinglv.health.data.AiProviderPresets
import com.qinglv.health.data.DeepSeekClient
import com.qinglv.health.data.DeepSeekSettings
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.QingLvDialog
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftInputField
import com.qinglv.health.ui.components.SoftSwitch
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSettingsScreen(
    onBack: () -> Unit,
    onConfigChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(AiAssistantStore.load(context)) }
    var todayUsage by remember { mutableIntStateOf(AiAssistantStore.getTodayUsageCount(context)) }
    var testing by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var testIsError by remember { mutableStateOf(false) }

    var editingProvider by remember { mutableStateOf<AiProviderConfig?>(null) }
    var addingProvider by remember { mutableStateOf(false) }
    var deletingProvider by remember { mutableStateOf<AiProviderConfig?>(null) }

    // Pair of (providerId, editingModel or null for add)
    var modelEditorTarget by remember { mutableStateOf<Pair<String, AiModelConfig?>?>(null) }

    fun persist(next: AiAssistantConfig, toast: String? = null) {
        // Keep default selection valid if possible
        val validDefault = next.findDefaultPair()
        val normalized = if (validDefault != null) {
            next
        } else {
            val fallbackProvider = next.providers.firstOrNull { it.models.isNotEmpty() }
            if (fallbackProvider != null) {
                next.copy(
                    defaultProviderId = fallbackProvider.id,
                    defaultModelId = fallbackProvider.models.first().id
                )
            } else {
                next.copy(defaultProviderId = "", defaultModelId = "")
            }
        }
        config = normalized
        AiAssistantStore.save(context, normalized)
        testStatus = null
        if (toast != null) onConfigChanged(toast)
    }

    val defaultPair = config.findDefaultPair()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top bar
        item(key = "ai_topbar") {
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
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI 辅助设置",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "配置模型供应商、默认模型与调用限制",
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }
            }
        }

        // 1. Default Model Hero Card
        item(key = "ai_default_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = QingLvColors.LimeAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "当前默认模型",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QingLvColors.HeroSubtext
                            )
                        }

                        val ready = defaultPair != null && defaultPair.first.hasApiKey
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (ready) QingLvColors.LimeAccent.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.12f)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (ready) "已就绪" else "待配置 Key",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ready) QingLvColors.LimeAccent else Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    if (defaultPair != null) {
                        val (provider, model) = defaultPair
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = model.effectiveName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${provider.name} · ${model.modelId}",
                                fontSize = 12.sp,
                                color = QingLvColors.HeroSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val effectiveMaxTokens = model.maxTokens ?: config.limits.defaultMaxTokens
                            HeroMiniTag("最大 $effectiveMaxTokens tokens")
                            HeroMiniTag("温度 ${String.format(Locale.US, "%.1f", model.temperature)}")
                            HeroMiniTag("超时 ${config.limits.requestTimeoutSeconds}s")
                            if (model.supportsVision) HeroMiniTag("支持识图")
                            if (provider.hasApiKey) {
                                HeroMiniTag(DeepSeekSettings.maskedKey(provider.apiKey))
                            }
                        }
                    } else {
                        Text(
                            text = "尚未选择默认模型",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "请在下方添加供应商与模型，并点选一个设为默认使用。",
                            fontSize = 12.sp,
                            color = QingLvColors.HeroSubtext
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val canTest = !testing && defaultPair != null && defaultPair.first.hasApiKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (canTest) QingLvColors.LimeAccent else Color.White.copy(alpha = 0.14f)
                                )
                                .bounceClickable(enabled = canTest, pressedScale = 0.96f) {
                                    val target = AiAssistantStore.resolveTarget(context) ?: return@bounceClickable
                                    testing = true
                                    testStatus = null
                                    scope.launch {
                                        val res = DeepSeekClient.testConnection(target)
                                        testing = false
                                        res.onSuccess { msg ->
                                            testStatus = msg
                                            testIsError = false
                                        }.onFailure { err ->
                                            testStatus = err.message ?: "连接失败"
                                            testIsError = true
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (testing) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = QingLvColors.InkOnLime
                                    )
                                    Text(
                                        text = "测试连接中…",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = QingLvColors.InkOnLime
                                    )
                                }
                            } else {
                                Text(
                                    text = "测试默认模型连接",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canTest) QingLvColors.InkOnLime else Color.White.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }

                    testStatus?.let { msg ->
                        Text(
                            text = msg,
                            fontSize = 12.sp,
                            color = if (testIsError) Color(0xFFFFB4A2) else QingLvColors.LimeAccent
                        )
                    }
                }
            }
        }

        // 2. Providers & Models Header
        item(key = "ai_providers_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "模型供应商与模型",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                    Text(
                        text = "点击任意模型即可设为默认使用（OpenAI 兼容接口）",
                        fontSize = 12.sp,
                        color = QingLvColors.InkMuted
                    )
                }
                SoftTextAction(
                    text = "+ 添加供应商",
                    containerColor = QingLvColors.VioletSoft,
                    contentColor = QingLvColors.VioletPrimary,
                    fontSize = 12.sp,
                    onClick = { addingProvider = true }
                )
            }
        }

        // Provider cards
        items(config.providers, key = { "provider_${it.id}" }) { provider ->
            ProviderConfigCard(
                provider = provider,
                defaultProviderId = config.defaultProviderId,
                defaultModelId = config.defaultModelId,
                defaultMaxTokens = config.limits.defaultMaxTokens,
                onSelectDefault = { model ->
                    persist(
                        config.copy(defaultProviderId = provider.id, defaultModelId = model.id),
                        toast = "已设默认模型：${provider.name} / ${model.effectiveName}"
                    )
                },
                onEditProvider = { editingProvider = provider },
                onDeleteProvider = { deletingProvider = provider },
                onAddModel = { modelEditorTarget = provider.id to null },
                onEditModel = { model -> modelEditorTarget = provider.id to model },
                onDeleteModel = { model ->
                    val updatedProviders = config.providers.map { p ->
                        if (p.id == provider.id) p.copy(models = p.models.filterNot { it.id == model.id }) else p
                    }
                    persist(config.copy(providers = updatedProviders), toast = "已删除模型 ${model.effectiveName}")
                }
            )
        }

        // 3. Global Limits & Safety Card
        item(key = "ai_limits_card") {
            GlobalLimitsCard(
                limits = config.limits,
                todayUsage = todayUsage,
                onUpdateLimits = { updatedLimits ->
                    persist(config.copy(limits = updatedLimits), toast = "AI 限制参数已更新")
                },
                onResetUsage = {
                    AiAssistantStore.resetTodayUsage(context)
                    todayUsage = 0
                    onConfigChanged("已重置今日调用次数")
                }
            )
        }

        // 4. Privacy Note
        item(key = "ai_privacy_note") {
            Text(
                text = "隐私说明：所有供应商接口、模型配置与 API Key 仅存储在当前手机本地，不会随 JSON 备份导出，也不会上传至轻律服务器。",
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = QingLvColors.InkMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    // Add / Edit Provider Dialog
    if (addingProvider || editingProvider != null) {
        ProviderEditDialog(
            initial = editingProvider,
            onDismiss = {
                addingProvider = false
                editingProvider = null
            },
            onSave = { savedProvider ->
                val isNew = editingProvider == null
                val updatedProviders = if (isNew) {
                    config.providers + savedProvider
                } else {
                    config.providers.map { if (it.id == savedProvider.id) savedProvider else it }
                }
                val shouldAutoSelectDefault = config.findDefaultPair() == null && savedProvider.models.isNotEmpty()
                val nextConfig = if (shouldAutoSelectDefault) {
                    config.copy(
                        providers = updatedProviders,
                        defaultProviderId = savedProvider.id,
                        defaultModelId = savedProvider.models.first().id
                    )
                } else {
                    config.copy(providers = updatedProviders)
                }
                persist(nextConfig, toast = if (isNew) "已添加供应商「${savedProvider.name}」" else "已保存供应商配置")
                addingProvider = false
                editingProvider = null
            }
        )
    }

    // Delete Provider Confirmation
    deletingProvider?.let { target ->
        QingLvDialog(
            onDismissRequest = { deletingProvider = null },
            title = "删除供应商「${target.name}」？",
            confirmText = "确认删除",
            dismissText = "取消",
            onConfirm = {
                val updatedProviders = config.providers.filterNot { it.id == target.id }
                persist(config.copy(providers = updatedProviders), toast = "已删除供应商「${target.name}」")
                deletingProvider = null
            }
        ) {
            Text(
                text = "将同时移除该供应商下的 ${target.models.size} 个模型配置与本机 API Key。",
                fontSize = 13.sp,
                color = QingLvColors.InkSecondary
            )
        }
    }

    // Add / Edit Model Dialog
    modelEditorTarget?.let { (providerId, initialModel) ->
        ModelEditDialog(
            initial = initialModel,
            globalDefaultMaxTokens = config.limits.defaultMaxTokens,
            onDismiss = { modelEditorTarget = null },
            onSave = { savedModel ->
                val isNew = initialModel == null
                val updatedProviders = config.providers.map { p ->
                    if (p.id != providerId) p
                    else {
                        val nextModels = if (isNew) {
                            p.models + savedModel
                        } else {
                            p.models.map { if (it.id == savedModel.id) savedModel else it }
                        }
                        p.copy(models = nextModels)
                    }
                }
                val shouldAutoSelectDefault = config.findDefaultPair() == null
                val nextConfig = if (shouldAutoSelectDefault) {
                    config.copy(
                        providers = updatedProviders,
                        defaultProviderId = providerId,
                        defaultModelId = savedModel.id
                    )
                } else {
                    config.copy(providers = updatedProviders)
                }
                persist(nextConfig, toast = if (isNew) "已添加模型 ${savedModel.effectiveName}" else "已更新模型配置")
                modelEditorTarget = null
            }
        )
    }
}

@Composable
private fun HeroMiniTag(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderConfigCard(
    provider: AiProviderConfig,
    defaultProviderId: String,
    defaultModelId: String,
    defaultMaxTokens: Int,
    onSelectDefault: (AiModelConfig) -> Unit,
    onEditProvider: () -> Unit,
    onDeleteProvider: () -> Unit,
    onAddModel: () -> Unit,
    onEditModel: (AiModelConfig) -> Unit,
    onDeleteModel: (AiModelConfig) -> Unit
) {
    CleanCard(
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Provider header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = provider.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (provider.hasApiKey) QingLvColors.MintSoft else QingLvColors.PeachSoft
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (provider.hasApiKey) DeepSeekSettings.maskedKey(provider.apiKey) else "未填 Key",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (provider.hasApiKey) QingLvColors.MintInk else QingLvColors.PeachInk
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = provider.baseUrl.ifBlank { "未填写接口地址" },
                        fontSize = 11.sp,
                        color = QingLvColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SoftIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "编辑供应商",
                    tint = QingLvColors.InkSecondary,
                    containerColor = QingLvColors.InputSurface,
                    touchSize = 34.dp,
                    iconSize = 16.dp,
                    onClick = onEditProvider
                )
                Spacer(modifier = Modifier.width(6.dp))
                SoftIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除供应商",
                    tint = QingLvColors.PeachInk,
                    containerColor = QingLvColors.PeachSoft.copy(alpha = 0.65f),
                    touchSize = 34.dp,
                    iconSize = 16.dp,
                    onClick = onDeleteProvider
                )
            }

            HorizontalDivider(color = QingLvColors.DividerLight)

            if (provider.models.isEmpty()) {
                Text(
                    text = "暂无模型，点击下方添加模型 ID",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                provider.models.forEach { model ->
                    val isDefault = provider.id == defaultProviderId &&
                        (model.id == defaultModelId || model.modelId == defaultModelId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isDefault) QingLvColors.VioletSoft.copy(alpha = 0.75f)
                                else QingLvColors.InputSurface
                            )
                            .border(
                                width = if (isDefault) 1.dp else 0.5.dp,
                                color = if (isDefault) QingLvColors.VioletPrimary.copy(alpha = 0.45f)
                                else QingLvColors.CardHairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .bounceClickable(pressedScale = 0.98f) { onSelectDefault(model) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Radio check indicator
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDefault) QingLvColors.VioletPrimary else Color.Transparent
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isDefault) QingLvColors.VioletPrimary else QingLvColors.InkMuted.copy(alpha = 0.4f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDefault) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "默认模型",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = model.effectiveName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isDefault) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(QingLvColors.VioletPrimary)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "默认",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                if (model.supportsVision) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(QingLvColors.SkySoft)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "识图",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = QingLvColors.SkyInk
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            val maxTok = model.maxTokens ?: defaultMaxTokens
                            Text(
                                text = "${model.modelId} · max $maxTok · T=${String.format(Locale.US, "%.1f", model.temperature)}",
                                fontSize = 11.sp,
                                color = QingLvColors.InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        SoftIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "编辑模型",
                            tint = QingLvColors.InkSecondary,
                            containerColor = Color.Transparent,
                            touchSize = 30.dp,
                            iconSize = 15.dp,
                            onClick = { onEditModel(model) }
                        )
                        SoftIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除模型",
                            tint = QingLvColors.InkMuted,
                            containerColor = Color.Transparent,
                            touchSize = 30.dp,
                            iconSize = 15.dp,
                            onClick = { onDeleteModel(model) }
                        )
                    }
                }
            }

            // Add model button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(QingLvColors.VioletSoft.copy(alpha = 0.55f))
                    .bounceClickable(pressedScale = 0.98f, onClick = onAddModel)
                    .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = QingLvColors.VioletPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "添加模型",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.VioletPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalLimitsCard(
    limits: AiLimitsConfig,
    todayUsage: Int,
    onUpdateLimits: (AiLimitsConfig) -> Unit,
    onResetUsage: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var dailyLimitText by remember(limits.dailyRequestLimit) {
        mutableStateOf(limits.dailyRequestLimit.toString())
    }
    var maxTokensText by remember(limits.defaultMaxTokens) {
        mutableStateOf(limits.defaultMaxTokens.toString())
    }
    var timeoutText by remember(limits.requestTimeoutSeconds) {
        mutableStateOf(limits.requestTimeoutSeconds.toString())
    }

    CleanCard(
        cornerRadius = 24.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QingLvColors.SkySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = QingLvColors.SkyInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "最大限制与用量控制",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = if (limits.dailyRequestLimit > 0) "今日已调用 $todayUsage / ${limits.dailyRequestLimit} 次"
                            else "今日已调用 $todayUsage 次 · 每日次数不限",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                }
                if (todayUsage > 0) {
                    SoftTextAction(
                        text = "重置计数",
                        containerColor = QingLvColors.InputSurface,
                        contentColor = QingLvColors.InkSecondary,
                        fontSize = 11.sp,
                        onClick = onResetUsage
                    )
                }
            }

            HorizontalDivider(color = QingLvColors.DividerLight)

            // Daily request limit
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "每日最大调用次数（0 表示不限制）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.InkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(20 to "20 次", 50 to "50 次", 100 to "100 次", 0 to "不限").forEach { (value, label) ->
                        SoftChip(
                            label = label,
                            selected = limits.dailyRequestLimit == value,
                            onClick = { onUpdateLimits(limits.copy(dailyRequestLimit = value)) }
                        )
                    }
                }
            }

            // Default max tokens
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "默认最大输出 Token (max_tokens)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.InkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(512, 1024, 2048, 4096).forEach { value ->
                        SoftChip(
                            label = "$value",
                            selected = limits.defaultMaxTokens == value,
                            onClick = { onUpdateLimits(limits.copy(defaultMaxTokens = value)) }
                        )
                    }
                }
            }

            // Request timeout
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "单次请求超时上限 (秒)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.InkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 30, 45, 60, 90).forEach { sec ->
                        SoftChip(
                            label = "${sec}s",
                            selected = limits.requestTimeoutSeconds == sec,
                            onClick = { onUpdateLimits(limits.copy(requestTimeoutSeconds = sec)) }
                        )
                    }
                }
            }

            // Max image dimension
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "图片识别最大边长限制（控制识图消耗）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.InkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(768 to "768px 省流", 1024 to "1024px 均衡", 1536 to "1536px 高清").forEach { (px, label) ->
                        SoftChip(
                            label = label,
                            selected = limits.maxImageSizePx == px,
                            onClick = { onUpdateLimits(limits.copy(maxImageSizePx = px)) }
                        )
                    }
                }
            }

            HorizontalDivider(color = QingLvColors.DividerLight)

            // Custom fine-tune row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftInputField(
                    value = dailyLimitText,
                    onValueChange = { dailyLimitText = it.filter(Char::isDigit).take(4) },
                    label = "每日上限",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = maxTokensText,
                    onValueChange = { maxTokensText = it.filter(Char::isDigit).take(5) },
                    label = "最大 Token",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f)
                )
                SoftInputField(
                    value = timeoutText,
                    onValueChange = { timeoutText = it.filter(Char::isDigit).take(3) },
                    label = "超时(秒)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.weight(1f)
                )
            }

            SoftTextAction(
                text = "保存自定义限制数值",
                containerColor = QingLvColors.VioletSoft,
                contentColor = QingLvColors.VioletPrimary,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    focusManager.clearFocus()
                    val nextDaily = dailyLimitText.toIntOrNull()?.coerceIn(0, 10000) ?: limits.dailyRequestLimit
                    val nextTokens = maxTokensText.toIntOrNull()?.coerceIn(128, 16384) ?: limits.defaultMaxTokens
                    val nextTimeout = timeoutText.toIntOrNull()?.coerceIn(10, 180) ?: limits.requestTimeoutSeconds
                    onUpdateLimits(
                        limits.copy(
                            dailyRequestLimit = nextDaily,
                            defaultMaxTokens = nextTokens,
                            requestTimeoutSeconds = nextTimeout
                        )
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderEditDialog(
    initial: AiProviderConfig?,
    onDismiss: () -> Unit,
    onSave: (AiProviderConfig) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var baseUrl by remember(initial) { mutableStateOf(initial?.baseUrl ?: "https://") }
    var apiKey by remember(initial) { mutableStateOf(initial?.apiKey ?: "") }
    var showKey by remember { mutableStateOf(false) }
    var presetModels by remember(initial) { mutableStateOf(initial?.models ?: emptyList()) }

    val canSave = name.isNotBlank() &&
        (baseUrl.trim().startsWith("https://", ignoreCase = true) ||
            baseUrl.trim().startsWith("http://", ignoreCase = true))

    QingLvDialog(
        onDismissRequest = onDismiss,
        title = if (initial == null) "添加模型供应商" else "编辑供应商",
        confirmText = "保存",
        confirmEnabled = canSave,
        dismissText = "取消",
        onConfirm = {
            onSave(
                AiProviderConfig(
                    id = initial?.id ?: UUID.randomUUID().toString(),
                    name = name.trim(),
                    baseUrl = baseUrl.trim().trimEnd('/'),
                    apiKey = apiKey.trim(),
                    models = presetModels
                )
            )
        }
    ) {
        if (initial == null) {
            Text(
                text = "快速填充常见供应商模板（自动带入常用模型）",
                fontSize = 12.sp,
                color = QingLvColors.InkMuted
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiProviderPresets.all.forEach { preset ->
                    SoftChip(
                        label = preset.name,
                        selected = name == preset.name,
                        onClick = {
                            name = preset.name
                            baseUrl = preset.baseUrl
                            presetModels = preset.sampleModels.map {
                                it.copy(id = UUID.randomUUID().toString())
                            }
                        }
                    )
                }
            }
        }

        SoftInputField(
            value = name,
            onValueChange = { name = it.take(32) },
            label = "供应商名称",
            placeholder = "例如 OpenAI / DeepSeek / 自建中转",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        SoftInputField(
            value = baseUrl,
            onValueChange = { baseUrl = it.trim() },
            label = "Base URL（OpenAI 兼容接口）",
            placeholder = "https://api.openai.com/v1",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftInputField(
                value = apiKey,
                onValueChange = { apiKey = it.trim() },
                label = "API Key（仅存本机）",
                placeholder = "sk-...",
                leadingIcon = Icons.Rounded.Key,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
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
    }
}

@Composable
private fun ModelEditDialog(
    initial: AiModelConfig?,
    globalDefaultMaxTokens: Int,
    onDismiss: () -> Unit,
    onSave: (AiModelConfig) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var modelId by remember(initial) { mutableStateOf(initial?.modelId ?: "") }
    var displayName by remember(initial) { mutableStateOf(initial?.displayName ?: "") }
    var supportsVision by remember(initial) { mutableStateOf(initial?.supportsVision ?: false) }
    var disableThinking by remember(initial) { mutableStateOf(initial?.disableThinking ?: false) }
    var maxTokensText by remember(initial) { mutableStateOf(initial?.maxTokens?.toString() ?: "") }
    var tempText by remember(initial) {
        mutableStateOf(String.format(Locale.US, "%.1f", initial?.temperature ?: 0.2f))
    }

    QingLvDialog(
        onDismissRequest = onDismiss,
        title = if (initial == null) "添加模型" else "编辑模型",
        confirmText = "保存",
        confirmEnabled = modelId.trim().isNotEmpty(),
        dismissText = "取消",
        onConfirm = {
            val parsedMaxTokens = maxTokensText.toIntOrNull()?.coerceIn(128, 16384)
            val parsedTemp = tempText.toFloatOrNull()?.coerceIn(0f, 2f) ?: 0.2f
            onSave(
                AiModelConfig(
                    id = initial?.id ?: UUID.randomUUID().toString(),
                    modelId = modelId.trim(),
                    displayName = displayName.trim(),
                    supportsVision = supportsVision,
                    maxTokens = parsedMaxTokens,
                    temperature = parsedTemp,
                    disableThinking = disableThinking
                )
            )
        }
    ) {
        SoftInputField(
            value = modelId,
            onValueChange = { modelId = it.trim() },
            label = "模型 ID（API 实际传参）",
            placeholder = "例如 deepseek-chat / gpt-4o-mini",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next)
        )

        SoftInputField(
            value = displayName,
            onValueChange = { displayName = it.take(36) },
            label = "显示名称（选填）",
            placeholder = "留空则显示模型 ID",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftInputField(
                value = maxTokensText,
                onValueChange = { maxTokensText = it.filter(Char::isDigit).take(5) },
                label = "最大 Token（留空=$globalDefaultMaxTokens）",
                placeholder = "$globalDefaultMaxTokens",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1.2f)
            )
            SoftInputField(
                value = tempText,
                onValueChange = { tempText = it.take(4) },
                label = "温度 (0~2)",
                placeholder = "0.2",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.weight(0.8f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("支持图片识别", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = QingLvColors.InkPrimary)
                Text("开启后可用于饮食拍照算热量", fontSize = 11.sp, color = QingLvColors.InkMuted)
            }
            SoftSwitch(checked = supportsVision, onCheckedChange = { supportsVision = it })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("关闭思考模式", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = QingLvColors.InkPrimary)
                Text("部分推理模型可防思考耗尽 Token", fontSize = 11.sp, color = QingLvColors.InkMuted)
            }
            SoftSwitch(checked = disableThinking, onCheckedChange = { disableThinking = it })
        }
    }
}
