package com.qinglv.health.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.AiAssistantConfig
import com.qinglv.health.data.AiAssistantStore
import com.qinglv.health.data.AiLimitsConfig
import com.qinglv.health.data.AiModelConfig
import com.qinglv.health.data.AiProviderConfig
import com.qinglv.health.data.AiProviderPreset
import com.qinglv.health.data.AiProviderPresets
import com.qinglv.health.data.DeepSeekClient
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.PrimaryLimeButton
import com.qinglv.health.ui.components.QingLvBottomSheet
import com.qinglv.health.ui.components.SoftIconButton
import com.qinglv.health.ui.components.SoftProgressBar
import com.qinglv.health.ui.components.SoftSecondaryButton
import com.qinglv.health.ui.components.SoftTextAction
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.launch

private sealed interface Panel {
    data object Picker : Panel
    data object Presets : Panel
    data object Limits : Panel
    data class Manage(val id: String) : Panel
    data class Service(
        val existing: AiProviderConfig? = null,
        val preset: AiProviderPreset? = null,
        val useModel: AiModelConfig? = null
    ) : Panel
    data class Model(val provider: AiProviderConfig, val initial: AiModelConfig? = null) : Panel
}

@Composable
fun AiSettingsScreen(
    onBack: () -> Unit,
    onConfigChanged: (String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(AiAssistantStore.load(context)) }
    var usage by remember { mutableIntStateOf(AiAssistantStore.getTodayUsageCount(context)) }
    val panels = remember { mutableStateListOf<Panel>() }
    val current = config.findDefaultPair()
    fun back() { panels.removeLastOrNull() }
    fun save(next: AiAssistantConfig, message: String) {
        AiAssistantStore.save(context, next)
        config = next
        onConfigChanged(message)
    }
    fun choose(provider: AiProviderConfig, model: AiModelConfig) {
        if (!provider.hasApiKey) {
            panels.add(Panel.Service(existing = provider, useModel = model))
        } else {
            save(config.select(provider, model), "默认模型已切换为 ${model.effectiveName}")
            panels.clear()
        }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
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
            Text("AI 辅助设置", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
        }
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 36.dp)
        ) {
            item {
                ModelOverview(
                    config, current,
                    onPick = { panels.add(Panel.Picker) },
                    onSetup = {
                        val provider = current?.first ?: config.providers.firstOrNull()
                        panels.add(when {
                            provider == null -> Panel.Presets
                            provider.models.isEmpty() -> Panel.Model(provider)
                            else -> Panel.Service(existing = provider, useModel = current?.second?.takeUnless { provider.hasApiKey })
                        })
                    }
                )
            }
            item { UsageCard(usage, config.limits) { panels.add(Panel.Limits) } }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "服务与模型", Modifier.weight(1f), fontSize = 18.sp,
                        color = QingLvColors.InkPrimary, fontWeight = FontWeight.Bold
                    )
                    SoftTextAction("＋ 添加服务", { panels.add(Panel.Presets) }, containerColor = QingLvColors.VioletSoft)
                }
            }
            items(config.providers, key = { it.id }) { provider ->
                CleanCard {
                    SettingsRow(
                        Icons.Rounded.Dns, provider.name,
                        "${provider.models.size} 个模型 · " + when {
                            !provider.hasApiKey -> "未填密钥"
                            provider.id == current?.first?.id && config.providers.size > 1 -> "默认服务"
                            else -> "已填密钥"
                        },
                        action = "管理", onClick = { panels.add(Panel.Manage(provider.id)) }
                    )
                }
            }
            item {
                Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Rounded.Lock, null, Modifier.size(16.dp), tint = QingLvColors.InkMuted)
                    AiHint("密钥保存在本机，不随 JSON 备份导出。测试和估算时会向所选服务发送请求。")
                }
            }
        }
    }

    val panel = panels.lastOrNull() ?: return
    key(panel) {
        QingLvBottomSheet(onDismissRequest = ::back, contentHorizontalPadding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (panel) {
                    Panel.Picker -> {
                        SheetHeading("切换默认模型", ::back)
                        config.providers.filter { it.models.isNotEmpty() }.forEach { provider ->
                            AiHint(provider.name + if (provider.hasApiKey) "" else " · 选择后填写密钥")
                            CleanCard {
                                Column {
                                    provider.models.forEach { model ->
                                        val active = provider.id == current?.first?.id && model.id == current.second.id
                                        SettingsRow(
                                            if (model.supportsVision) Icons.Rounded.PhotoCamera else Icons.AutoMirrored.Rounded.Chat,
                                            model.effectiveName,
                                            if (model.supportsVision) "文字和图片" else "文字",
                                            selected = active, onClick = { choose(provider, model) }
                                        )
                                    }
                                }
                            }
                        }
                        SoftSecondaryButton("添加其他服务", Icons.Rounded.Add, { panels.add(Panel.Presets) }, Modifier.fillMaxWidth())
                    }
                    Panel.Presets -> {
                        SheetHeading("添加 AI 服务", ::back)
                        AiHint("选择服务，自动填入接口地址和常用模型。")
                        CleanCard {
                            Column {
                                AiProviderPresets.all.forEach { preset ->
                                    SettingsRow(
                                        Icons.Rounded.Dns, preset.name,
                                        if (preset.sampleModels.isEmpty()) "支持 OpenAI 兼容接口"
                                        else preset.sampleModels.joinToString("、") { it.effectiveName },
                                        onClick = { panels.add(Panel.Service(preset = preset)) }
                                    )
                                }
                            }
                        }
                    }
                    is Panel.Service -> ServiceEditor(
                        initial = panel.existing, preset = panel.preset, useModel = panel.useModel,
                        needsDefault = current?.first?.hasApiKey != true || Panel.Picker in panels,
                        hasSelection = current != null,
                        onBack = ::back
                    ) { provider, model ->
                        save(config.saveProvider(provider, model), if (model == null) "服务已保存" else "已选用 ${model.effectiveName}")
                        panels.clear()
                        if (provider.models.isEmpty()) panels.add(Panel.Manage(provider.id))
                    }
                    is Panel.Manage -> {
                        val provider = config.providers.first { it.id == panel.id }
                        ManageService(
                            provider, config, onBack = ::back,
                            onEdit = { panels.add(Panel.Service(existing = provider)) },
                            onModel = { panels.add(Panel.Model(provider, it)) },
                            onSelect = { choose(provider, it) },
                            onRemove = { next, wholeService ->
                                if (wholeService) panels.clear()
                                save(next, if (wholeService) "已删除服务" else "已删除模型")
                            },
                            onAddModels = { added ->
                                if (added.isNotEmpty()) {
                                    val existing = provider.models.map { it.modelId }.toSet()
                                    val fresh = added.filterNot { it.modelId in existing }
                                    if (fresh.isNotEmpty()) {
                                        save(
                                            config.saveProvider(provider.copy(models = provider.models + fresh)),
                                            "已添加 ${fresh.size} 个模型"
                                        )
                                    }
                                }
                            }
                        )
                    }
                    is Panel.Model -> ModelEditor(
                        panel.provider, panel.initial, config.limits.defaultMaxTokens, ::back
                    ) { model ->
                        save(config.saveProvider(panel.provider.saveModel(model)), "已保存 ${model.effectiveName}")
                        back()
                    }
                    Panel.Limits -> LimitsEditor(
                        config.limits, usage, ::back,
                        onReset = {
                            AiAssistantStore.resetTodayUsage(context)
                            usage = 0
                            onConfigChanged("已重置今日用量")
                        }
                    ) {
                        save(config.copy(limits = it), "已保存用量与限制")
                        back()
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelOverview(
    config: AiAssistantConfig,
    current: Pair<AiProviderConfig, AiModelConfig>?,
    onPick: () -> Unit,
    onSetup: () -> Unit
) {
    val context = LocalContext.current
    val provider = current?.first
    val model = current?.second
    val ready = provider?.hasApiKey == true
    val vision = model?.takeIf { it.supportsVision } ?: provider?.models?.find { it.supportsVision }
    // A response for an old model or key must never appear on a new selection.
    val scope = rememberCoroutineScope()
    var testing by remember(config) { mutableStateOf(false) }
    var result by remember(config) { mutableStateOf<Result<String>?>(null) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)))
            .padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(20.dp), tint = QingLvColors.LimeAccent)
            Spacer(Modifier.width(8.dp))
            Text("默认模型", Modifier.weight(1f), fontSize = 14.sp, color = QingLvColors.HeroSubtext)
            if (model != null) SoftTextAction(
                "切换模型", onPick, containerColor = Color.White.copy(alpha = 0.13f), contentColor = Color.White
            )
        }
        Text(
            model?.effectiveName ?: "尚未选择模型", fontSize = 24.sp, lineHeight = 30.sp,
            color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Text(
            when {
                provider == null -> "添加服务和模型后即可使用 AI 估算饮食。"
                !ready -> "填写 ${provider.name} 的 API Key 后即可估算饮食。"
                else -> "${provider.name} · ${model?.modelId}"
            },
            Modifier.padding(top = 5.dp), fontSize = 13.sp, lineHeight = 19.sp, color = QingLvColors.HeroSubtext
        )
        if (model != null) {
            Row(
                Modifier.padding(top = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(Icons.Rounded.PhotoCamera, null, Modifier.size(17.dp), tint = QingLvColors.LimeAccent)
                Text(
                    when {
                        vision == null -> "此服务未标注识图模型"
                        vision == model -> "当前模型支持拍照识别"
                        else -> "拍照识别  ·  " + vision.effectiveName.removeSuffix(" (识图)")
                    },
                    color = Color.White, fontSize = 13.sp, lineHeight = 18.sp
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        if (ready) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    PrimaryLimeButton(if (testing) "正在测试…" else "测试连接", enabled = !testing) {
                        val target = AiAssistantStore.resolveTarget(context) ?: return@PrimaryLimeButton
                        testing = true
                        result = null
                        scope.launch {
                            result = DeepSeekClient.testConnection(target)
                            testing = false
                        }
                    }
                }
                if (testing) CircularProgressIndicator(Modifier.size(24.dp), QingLvColors.LimeAccent, 2.dp)
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.13f))
                        .bounceClickable(pressedScale = 0.96f, onClick = onSetup)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "编辑服务",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        } else {
            PrimaryLimeButton(when {
                model != null -> "填写 API Key"
                config.providers.isEmpty() -> "添加 AI 服务"
                else -> "添加模型"
            }, onClick = onSetup)
        }
        result?.let { response ->
            Text(
                response.fold(
                    onSuccess = { "连接成功，可以使用当前模型" },
                    onFailure = { it.message?.replace(provider?.apiKey.orEmpty().trim(), "••••") ?: "连接失败，请检查服务设置" }
                ),
                Modifier.padding(top = 12.dp), fontSize = 13.sp, lineHeight = 19.sp,
                color = if (response.isSuccess) QingLvColors.LimeAccent else Color.White
            )
        }
    }
}

@Composable
private fun UsageCard(usage: Int, limits: AiLimitsConfig, onClick: () -> Unit) {
    val limit = limits.dailyRequestLimit
    val reached = limit > 0 && usage >= limit
    CleanCard {
        Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "今日用量", Modifier.weight(1f), fontSize = 16.sp,
                    fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary
                )
                Text("用量与限制", color = QingLvColors.VioletPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp), tint = QingLvColors.VioletPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (limit == 0) "已用 $usage 次 · 不限次数" else "$usage / $limit 次" +
                    if (reached) "  ·  已达上限" else "  ·  还可用 ${limit - usage} 次",
                fontSize = 14.sp, color = if (reached) QingLvColors.PeachInk else QingLvColors.InkSecondary
            )
            if (limit > 0) {
                Spacer(Modifier.height(10.dp))
                SoftProgressBar(usage.toFloat() / limit, color = if (reached) QingLvColors.PeachInk else QingLvColors.VioletPrimary)
            }
        }
    }
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    detail: String,
    action: String? = null,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(40.dp).background(QingLvColors.VioletSoft, RoundedCornerShape(14.dp)), Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = QingLvColors.VioletPrimary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = QingLvColors.InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            AiHint(detail)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (action != null) Text(action, color = QingLvColors.VioletPrimary, fontSize = 13.sp)
            Icon(
                if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.ChevronRight,
                if (selected) "当前默认模型" else null, Modifier.size(21.dp),
                tint = if (selected || action != null) QingLvColors.VioletPrimary else QingLvColors.InkMuted
            )
        }
    }
}

@Composable
internal fun AiHint(text: String, error: Boolean = false) {
    Text(text, color = if (error) QingLvColors.PeachInk else QingLvColors.InkSecondary, fontSize = 13.sp, lineHeight = 19.sp)
}

@Composable
internal fun SheetHeading(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = QingLvColors.InkPrimary)
        SoftIconButton(Icons.Rounded.Close, "返回", onBack, containerColor = QingLvColors.InputSurface)
    }
}
