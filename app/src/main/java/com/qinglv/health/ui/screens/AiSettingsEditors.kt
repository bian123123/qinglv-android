package com.qinglv.health.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AiAssistantConfig
import com.qinglv.health.data.AiLimitsConfig
import com.qinglv.health.data.AiModelConfig
import com.qinglv.health.data.AiProviderConfig
import com.qinglv.health.data.AiProviderPreset
import com.qinglv.health.data.AiRemoteModel
import com.qinglv.health.data.DeepSeekClient
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.PrimaryLimeButton
import com.qinglv.health.ui.components.QingLvBottomSheet
import com.qinglv.health.ui.components.QingLvDialog
import com.qinglv.health.ui.components.SoftChip
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftInputField
import com.qinglv.health.ui.components.SoftSwitch
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch

@Composable
internal fun ManageService(
    provider: AiProviderConfig,
    config: AiAssistantConfig,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onModel: (AiModelConfig?) -> Unit,
    onSelect: (AiModelConfig) -> Unit,
    onRemove: (AiAssistantConfig, Boolean) -> Unit,
    onAddModels: (List<AiModelConfig>) -> Unit = {}
) {
    var removeModel by remember { mutableStateOf<AiModelConfig?>(null) }
    var removeService by remember { mutableStateOf(false) }
    var loadingModels by remember { mutableStateOf(false) }
    var remoteModels by remember { mutableStateOf<List<AiRemoteModel>>(emptyList()) }
    var showModelPicker by remember { mutableStateOf(false) }
    var modelListError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val current = config.findDefaultPair()

    fun fetchProviderModels() {
        if (loadingModels) return
        if (!provider.hasApiKey) {
            modelListError = "请先填写 API Key 后再获取模型列表"
            return
        }
        loadingModels = true
        modelListError = null
        scope.launch {
            DeepSeekClient.fetchModels(provider.baseUrl, provider.apiKey, provider.name)
                .onSuccess { models ->
                    remoteModels = models
                    showModelPicker = true
                }
                .onFailure { modelListError = it.message ?: "获取模型列表失败" }
            loadingModels = false
        }
    }

    SheetHeading(provider.name, onBack)
    CleanCard {
        SettingsRow(
            Icons.Rounded.Key, if (provider.hasApiKey) "已填写 API Key" else "填写 API Key",
            provider.baseUrl, action = "编辑", onClick = onEdit
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("模型列表", Modifier.weight(1f), color = QingLvColors.InkPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        SoftTextAction(
            if (loadingModels) "获取中…" else "获取模型",
            { fetchProviderModels() },
            enabled = !loadingModels,
            containerColor = QingLvColors.SkySoft,
            contentColor = QingLvColors.SkyInk,
            horizontalPadding = 8.dp
        )
        Spacer(Modifier.size(4.dp))
        SoftTextAction(
            "＋ 添加模型",
            { onModel(null) },
            containerColor = QingLvColors.VioletSoft,
            horizontalPadding = 8.dp
        )
    }
    if (loadingModels) AiHint("正在向 ${provider.name} 请求可用模型列表…")
    modelListError?.let { AiHint(it, true) }
    if (provider.models.isEmpty()) AiHint("还没有模型，可自动获取或手动添加服务商提供的模型 ID。")
    provider.models.forEach { model ->
        val active = current?.first?.id == provider.id && current.second.id == model.id
        CleanCard {
            Column(Modifier.padding(14.dp)) {
                Text(model.effectiveName, fontSize = 16.sp, color = QingLvColors.InkPrimary, fontWeight = FontWeight.Bold)
                AiHint(model.modelId + if (model.supportsVision) " · 支持识图" else " · 文字")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (active) {
                        Text("当前默认", color = QingLvColors.VioletPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    } else {
                        SoftTextAction("设为默认", { onSelect(model) }, containerColor = QingLvColors.VioletSoft)
                    }
                    Spacer(Modifier.weight(1f))
                    SoftIconButton(Icons.Rounded.Edit, "编辑${model.effectiveName}", { onModel(model) })
                    SoftIconButton(Icons.Rounded.DeleteOutline, "删除${model.effectiveName}", { removeModel = model })
                }
            }
        }
    }
    SoftTextAction("删除此服务", { removeService = true }, Modifier.fillMaxWidth(), contentColor = QingLvColors.PeachInk)
    if (removeService || removeModel != null) {
        val next = if (removeService) config.withProviders(config.providers.filterNot { it.id == provider.id })
        else config.saveProvider(provider.copy(models = provider.models.filterNot { it.id == removeModel?.id }))
        val fallback = next.findDefaultPair()
        val effect = when {
            fallback?.first?.id == current?.first?.id && fallback?.second?.id == current?.second?.id -> ""
            fallback == null -> "删除后将没有默认模型。"
            else -> "默认模型将切换为 ${fallback.first.name} 的 ${fallback.second.effectiveName}。"
        }
        fun cancel() {
            removeService = false
            removeModel = null
        }
        QingLvDialog(
            onDismissRequest = ::cancel, title = if (removeService) "删除服务？" else "删除模型？",
            confirmText = "删除", confirmDestructive = true,
            onConfirm = {
                onRemove(next, removeService)
                cancel()
            }
        ) {
            AiHint(
                if (removeService) "将移除 ${provider.name} 的本机密钥和 ${provider.models.size} 个模型。$effect"
                else "将移除 ${removeModel?.effectiveName}。$effect"
            )
        }
    }
    if (showModelPicker) {
        RemoteModelPickerSheet(
            providerName = provider.name,
            remoteModels = remoteModels,
            existingModelIds = provider.models.map { it.modelId }.toSet(),
            onDismiss = { showModelPicker = false },
            onConfirm = { added ->
                showModelPicker = false
                onAddModels(added)
            }
        )
    }
}

private fun inferVisionSupport(modelId: String): Boolean {
    val id = modelId.lowercase()
    return listOf(
        "vision", "vl", "gpt-4o", "gpt-4.1", "gemini", "glm-4v",
        "omni", "claude-3", "claude-4", "deepseek-flash"
    ).any { id.contains(it) }
}

@Composable
private fun RemoteModelPickerSheet(
    providerName: String,
    remoteModels: List<AiRemoteModel>,
    existingModelIds: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<AiModelConfig>) -> Unit
) {
    var selectedIds by remember(remoteModels) { mutableStateOf(emptySet<String>()) }
    val available = remoteModels.filter { it.id !in existingModelIds }
    val allSelected = available.isNotEmpty() && available.all { it.id in selectedIds }

    QingLvBottomSheet(
        onDismissRequest = onDismiss,
        contentHorizontalPadding = 20.dp
    ) {
        SheetHeading("获取模型列表", onDismiss)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AiHint("$providerName · 共 ${remoteModels.size} 个模型，勾选后添加到我的模型")
            }
            SoftTextAction(
                if (allSelected) "取消全选" else "全选",
                {
                    selectedIds = if (allSelected) emptySet() else available.map { it.id }.toSet()
                },
                enabled = available.isNotEmpty(),
                containerColor = QingLvColors.VioletSoft,
                horizontalPadding = 8.dp
            )
        }
        Spacer(Modifier.size(8.dp))
        CleanCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                remoteModels.forEachIndexed { idx, model ->
                    val existing = model.id in existingModelIds
                    val selected = model.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .bounceClickable(enabled = !existing, pressedScale = 0.98f) {
                                if (!existing) {
                                    selectedIds = if (selected) selectedIds - model.id else selectedIds + model.id
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (existing) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(QingLvColors.MintSoft)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "已添加",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = QingLvColors.MintInk
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) QingLvColors.VioletPrimary else Color.Transparent)
                                    .border(
                                        1.5.dp,
                                        if (selected) QingLvColors.VioletPrimary else QingLvColors.DividerLight,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "已选择",
                                        tint = QingLvColors.OnVioletPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = model.id,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (existing) QingLvColors.InkMuted else QingLvColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (model.ownedBy.isNotBlank()) {
                                Text(
                                    text = "由 ${model.ownedBy} 提供",
                                    fontSize = 11.sp,
                                    color = QingLvColors.InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (idx < remoteModels.lastIndex) {
                        HorizontalDivider(
                            color = QingLvColors.DividerLight,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.size(10.dp))
        AiHint("识图能力会根据模型名称自动判断，添加后可在模型编辑中修改。")
        Spacer(Modifier.size(14.dp))
        PrimaryLimeButton(
            text = if (selectedIds.isEmpty()) "请选择要添加的模型" else "添加所选（${selectedIds.size}）",
            enabled = selectedIds.isNotEmpty()
        ) {
            val models = remoteModels
                .filter { it.id in selectedIds }
                .map { model ->
                    AiModelConfig(
                        modelId = model.id,
                        supportsVision = inferVisionSupport(model.id)
                    )
                }
            onConfirm(models)
        }
        Spacer(Modifier.size(4.dp))
    }
}

@Composable
internal fun ServiceEditor(
    initial: AiProviderConfig?,
    preset: AiProviderPreset?,
    useModel: AiModelConfig?,
    needsDefault: Boolean,
    hasSelection: Boolean,
    onBack: () -> Unit,
    onSave: (AiProviderConfig, AiModelConfig?) -> Unit
) {
    val template = remember {
        initial ?: AiProviderConfig(
            name = preset?.name.orEmpty(), baseUrl = preset?.baseUrl.orEmpty(), models = preset?.sampleModels.orEmpty()
        )
    }
    val custom = preset?.sampleModels?.isEmpty() == true
    var name by remember { mutableStateOf(if (custom) "" else template.name) }
    var url by remember { mutableStateOf(template.baseUrl) }
    var modelId by remember { mutableStateOf("") }
    var vision by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(custom) }
    var makeDefault by remember { mutableStateOf(needsDefault && initial == null) }
    var attempted by remember { mutableStateOf(false) }
    val endpoint = url.trim().trimEnd('/')
    val changed = endpoint != template.baseUrl.trim().trimEnd('/')
    // Neither share a key across endpoints nor put it in saved instance state.
    var secret by remember(endpoint) { mutableStateOf(if (changed) "" else template.apiKey) }
    var visible by remember(endpoint) { mutableStateOf(false) }
    val requireKey = useModel != null || (changed && template.hasApiKey)
    val problem = when {
        name.isBlank() -> "请填写服务名称"
        !validAiEndpoint(endpoint) -> "请填写完整的接口地址，例如 https://example.com/v1"
        requireKey && secret.isBlank() -> "请填写此服务的 API Key"
        secret.trim().any { it.isWhitespace() } -> "密钥中不能包含空白字符"
        else -> null
    }
    val setDefault = makeDefault && secret.isNotBlank() && (template.models.isNotEmpty() || modelId.isNotBlank())
    SheetHeading(when {
        custom -> "自定义服务"
        initial == null -> "添加 ${template.name}"
        useModel != null -> "填写 API Key"
        else -> "编辑服务"
    }, onBack)
    if (!custom) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
            if (!details) AiHint(url)
            if (useModel != null) AiHint("默认模型 · ${useModel.effectiveName}")
            else if (preset != null) AiHint("预设模型 · " + template.models.joinToString("、") { it.effectiveName })
        }
        SoftTextAction(if (details) "收起服务信息" else "修改名称和接口地址", { details = !details }, horizontalPadding = 0.dp)
    }
    if (details) {
        SoftInputField(name, { name = it.take(32) }, "服务名称", "例如 我的 AI 服务", isError = attempted && name.isBlank())
        SoftInputField(
            url, { url = it.trim() }, "接口地址（Base URL）", "https://example.com/v1",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            isError = attempted && !validAiEndpoint(endpoint)
        )
        if (changed && template.hasApiKey) AiHint("地址已更改，请重新填写对应密钥。取消可保留原配置。")
    }
    if (endpoint.startsWith("http://")) AiHint("HTTP 会明文传输密钥和请求内容，建议使用 HTTPS。", true)
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SoftInputField(
            secret, { secret = it.trim() }, "API Key（密钥）", "粘贴服务商提供的密钥",
            modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            isError = attempted && requireKey && secret.isBlank()
        )
        SoftIconButton(
            if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            if (visible) "隐藏密钥" else "显示密钥", { visible = !visible }, containerColor = QingLvColors.InputSurface
        )
    }
    AiHint("可在服务商控制台创建密钥。密钥仅保存在本机。")
    if (custom) {
        SoftInputField(modelId, { modelId = it.trim() }, "模型 ID（可稍后添加）", "填写接口使用的模型名称")
        if (modelId.isNotBlank()) ToggleRow("支持图片识别", vision) { vision = it }
    }
    if (hasSelection && initial == null && (template.models.isNotEmpty() || modelId.isNotBlank()) && secret.isNotBlank()) {
        ToggleRow("设为默认 · " + (template.models.firstOrNull()?.effectiveName ?: modelId), makeDefault) { makeDefault = it }
    }
    if (attempted && problem != null) AiHint(problem, true)
    PrimaryLimeButton(when {
        useModel != null || setDefault -> "保存并使用"
        initial == null && secret.isBlank() -> "先保存服务"
        else -> "保存"
    }) {
        attempted = true
        if (problem == null) {
            val models = if (custom && modelId.isNotBlank()) {
                listOf(AiModelConfig(modelId = modelId, supportsVision = vision))
            } else template.models
            val provider = template.copy(name = name.trim(), baseUrl = endpoint, apiKey = secret.trim(), models = models)
            onSave(provider, useModel ?: models.firstOrNull()?.takeIf { setDefault })
        }
    }
}

@Composable
internal fun ModelEditor(
    provider: AiProviderConfig,
    initial: AiModelConfig?,
    globalTokens: Int,
    onBack: () -> Unit,
    onSave: (AiModelConfig) -> Unit
) {
    val base = remember { initial ?: AiModelConfig(modelId = "") }
    var modelId by remember { mutableStateOf(base.modelId) }
    var name by remember { mutableStateOf(base.displayName) }
    var vision by remember { mutableStateOf(base.supportsVision) }
    var noThinking by remember { mutableStateOf(base.disableThinking) }
    var tokens by remember { mutableStateOf(base.maxTokens?.toString().orEmpty()) }
    var temp by remember { mutableStateOf(base.temperature.toString()) }
    var advanced by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    val error = when {
        modelId.isBlank() -> "请填写模型 ID"
        provider.models.any { it.id != base.id && (it.modelId == modelId || it.id == modelId) } -> "该服务已有同名模型 ID"
        else -> null
    }
    val badTokens = tokens.isNotBlank() && tokens.numberIn(128..16384) == null
    val temperature = validAiTemperature(temp)
    SheetHeading(if (initial == null) "添加模型" else "编辑模型", onBack)
    AiHint(provider.name + " · 模型 ID 请与服务商提供的名称保持一致。")
    SoftInputField(modelId, { modelId = it.trim() }, "模型 ID", "例如 gpt-4o-mini", isError = attempted && error != null)
    if (attempted && error != null) AiHint(error, true)
    SoftInputField(name, { name = it.take(36) }, "显示名称（选填）", "留空则显示模型 ID")
    ToggleRow("支持图片识别", vision) { vision = it }
    SoftTextAction(if (advanced) "收起高级参数" else "展开高级参数", { advanced = !advanced }, horizontalPadding = 0.dp)
    if (advanced) {
        SoftInputField(
            tokens, { tokens = it.trim() }, "输出上限（128–16384 tokens）", "跟随全局设置 · $globalTokens",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = badTokens
        )
        SoftInputField(
            temp, { temp = it }, "温度（0–2，越低越稳定）", "0.2",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = temperature == null
        )
        ToggleRow("关闭深度思考", noThinking) { noThinking = it }
    }
    if (badTokens || temperature == null) AiHint("请检查高级参数中的输出上限和温度。", true)
    PrimaryLimeButton("保存模型") {
        attempted = true
        if (error == null && !badTokens && temperature != null) {
            onSave(base.copy(
                modelId = modelId, displayName = name.trim(), supportsVision = vision,
                disableThinking = noThinking, maxTokens = tokens.toIntOrNull(), temperature = temperature
            ))
        }
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, Modifier.weight(1f), fontSize = 15.sp, color = QingLvColors.InkPrimary)
        SoftSwitch(value, onChange, modifier = Modifier.clearAndSetSemantics { })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LimitsEditor(
    limits: AiLimitsConfig,
    usage: Int,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onSave: (AiLimitsConfig) -> Unit
) {
    var daily by remember { mutableStateOf(limits.dailyRequestLimit.toString()) }
    var tokens by remember { mutableStateOf(limits.defaultMaxTokens.toString()) }
    var timeout by remember { mutableStateOf(limits.requestTimeoutSeconds.toString()) }
    var image by remember { mutableIntStateOf(limits.maxImageSizePx) }
    var advanced by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }
    val count = daily.numberIn(0..10000)
    val maxTokens = tokens.numberIn(128..16384)
    val seconds = timeout.numberIn(10..180)
    SheetHeading("用量与限制", onBack)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("今日已用 $usage 次", Modifier.weight(1f), color = QingLvColors.InkPrimary, fontSize = 16.sp)
        if (usage > 0) SoftTextAction("重置计数", { reset = true })
    }
    LimitField(daily, "每日上限（0–10000 次，0 表示不限）", listOf(20, 50, 100, 0), count == null) { daily = it }
    CleanCard {
        SettingsRow(
            Icons.Rounded.Tune, if (advanced) "收起高级设置" else "高级设置",
            "$tokens tokens · ${timeout} 秒 · ${image} px", onClick = { advanced = !advanced }
        )
    }
    if (advanced) {
        LimitField(tokens, "默认输出上限（128–16384 tokens）", listOf(512, 1024, 2048, 4096), maxTokens == null) { tokens = it }
        AiHint("单个模型设置了输出上限时，优先使用模型的设置。")
        LimitField(timeout, "请求超时（10–180 秒）", listOf(15, 30, 45, 60, 90), seconds == null) { timeout = it }
        AiHint("图片最长边（像素）")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(768 to "省流", 1024 to "均衡", 1536 to "高清").forEach { (size, text) ->
                SoftChip("$size $text", image == size, { image = size })
            }
        }
    }
    if (count == null || maxTokens == null || seconds == null) AiHint("请输入对应范围内的整数。", true)
    PrimaryLimeButton("保存设置", count != null && maxTokens != null && seconds != null) {
        if (count != null && maxTokens != null && seconds != null) {
            onSave(limits.copy(
                dailyRequestLimit = count, defaultMaxTokens = maxTokens,
                requestTimeoutSeconds = seconds, maxImageSizePx = image
            ))
        }
    }
    if (reset) {
        QingLvDialog(
            onDismissRequest = { reset = false }, title = "重置今日计数？",
            confirmText = "重置", confirmDestructive = true,
            onConfirm = {
                reset = false
                onReset()
            }
        ) { AiHint("仅清零本机今日的 $usage 次使用记录，不影响服务商的计费。") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LimitField(value: String, label: String, presets: List<Int>, invalid: Boolean, onChange: (String) -> Unit) {
    SoftInputField(
        value, { onChange(it.trim()) }, label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = invalid
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        presets.forEach { option ->
            SoftChip(if (option == 0) "不限" else option.toString(), option.toString() == value, { onChange(option.toString()) })
        }
    }
}
