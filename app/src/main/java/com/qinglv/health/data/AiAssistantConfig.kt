package com.qinglv.health.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

/**
 * Configuration for a single model under an AI provider.
 */
data class AiModelConfig(
    val id: String = UUID.randomUUID().toString(),
    val modelId: String,
    val displayName: String = "",
    val supportsVision: Boolean = false,
    val maxTokens: Int? = null,
    val temperature: Float = 0.2f,
    val disableThinking: Boolean = false
) {
    val effectiveName: String
        get() = displayName.trim().ifBlank { modelId }
}

/**
 * Configuration for an OpenAI-compatible AI provider.
 * API keys are stored strictly locally in SharedPreferences and never exported in JSON backups.
 */
data class AiProviderConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val baseUrl: String,
    val apiKey: String = "",
    val models: List<AiModelConfig> = emptyList()
) {
    val hasApiKey: Boolean
        get() = apiKey.trim().isNotEmpty()
}

/**
 * Global safety & cost limits for AI assistant calls.
 */
data class AiLimitsConfig(
    val defaultMaxTokens: Int = 1024,
    val requestTimeoutSeconds: Int = 45,
    val dailyRequestLimit: Int = 50, // 0 means unlimited
    val maxImageSizePx: Int = 1024
)

data class AiAssistantConfig(
    val providers: List<AiProviderConfig> = defaultProviders(),
    val defaultProviderId: String = PRESET_DEEPSEEK_ID,
    val defaultModelId: String = "deepseek-chat",
    val limits: AiLimitsConfig = AiLimitsConfig()
) {
    fun findDefaultPair(): Pair<AiProviderConfig, AiModelConfig>? {
        val provider = providers.firstOrNull { it.id == defaultProviderId } ?: return null
        val model = provider.models.firstOrNull { it.id == defaultModelId || it.modelId == defaultModelId }
            ?: return null
        return provider to model
    }

    companion object {
        const val PRESET_DEEPSEEK_ID = "deepseek"

        fun defaultProviders(legacyDeepSeekKey: String = ""): List<AiProviderConfig> = listOf(
            AiProviderConfig(
                id = PRESET_DEEPSEEK_ID,
                name = "DeepSeek",
                baseUrl = "https://api.deepseek.com",
                apiKey = legacyDeepSeekKey,
                models = listOf(
                    AiModelConfig(
                        id = "deepseek-chat",
                        modelId = "deepseek-chat",
                        displayName = "DeepSeek Chat",
                        supportsVision = false,
                        maxTokens = 1024,
                        temperature = 0.2f,
                        disableThinking = false
                    ),
                    AiModelConfig(
                        id = "deepseek-flash",
                        modelId = "deepseek-flash",
                        displayName = "DeepSeek Flash (识图)",
                        supportsVision = true,
                        maxTokens = 1024,
                        temperature = 0.2f,
                        disableThinking = true
                    )
                )
            )
        )
    }
}

/**
 * Built-in provider templates for quick setup in AI settings.
 */
data class AiProviderPreset(
    val key: String,
    val name: String,
    val baseUrl: String,
    val sampleModels: List<AiModelConfig>
)

object AiProviderPresets {
    val all: List<AiProviderPreset> = listOf(
        AiProviderPreset(
            key = "deepseek",
            name = "DeepSeek",
            baseUrl = "https://api.deepseek.com",
            sampleModels = listOf(
                AiModelConfig(id = "deepseek-chat", modelId = "deepseek-chat", displayName = "DeepSeek Chat"),
                AiModelConfig(id = "deepseek-flash", modelId = "deepseek-flash", displayName = "DeepSeek Flash", supportsVision = true, disableThinking = true),
                AiModelConfig(id = "deepseek-reasoner", modelId = "deepseek-reasoner", displayName = "DeepSeek Reasoner", maxTokens = 2048)
            )
        ),
        AiProviderPreset(
            key = "openai",
            name = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            sampleModels = listOf(
                AiModelConfig(id = "gpt-4o-mini", modelId = "gpt-4o-mini", displayName = "GPT-4o mini", supportsVision = true),
                AiModelConfig(id = "gpt-4o", modelId = "gpt-4o", displayName = "GPT-4o", supportsVision = true)
            )
        ),
        AiProviderPreset(
            key = "qwen",
            name = "通义千问",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
            sampleModels = listOf(
                AiModelConfig(id = "qwen-plus", modelId = "qwen-plus", displayName = "Qwen Plus"),
                AiModelConfig(id = "qwen-vl-max", modelId = "qwen-vl-max", displayName = "Qwen VL Max (识图)", supportsVision = true)
            )
        ),
        AiProviderPreset(
            key = "zhipu",
            name = "智谱 GLM",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            sampleModels = listOf(
                AiModelConfig(id = "glm-4-flash", modelId = "glm-4-flash", displayName = "GLM-4 Flash"),
                AiModelConfig(id = "glm-4v-flash", modelId = "glm-4v-flash", displayName = "GLM-4V Flash (识图)", supportsVision = true)
            )
        ),
        AiProviderPreset(
            key = "moonshot",
            name = "Moonshot (Kimi)",
            baseUrl = "https://api.moonshot.cn/v1",
            sampleModels = listOf(
                AiModelConfig(id = "moonshot-v1-8k", modelId = "moonshot-v1-8k", displayName = "Moonshot 8K"),
                AiModelConfig(id = "moonshot-v1-8k-vision-preview", modelId = "moonshot-v1-8k-vision-preview", displayName = "Moonshot Vision", supportsVision = true)
            )
        ),
        AiProviderPreset(
            key = "gemini",
            name = "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            sampleModels = listOf(
                AiModelConfig(id = "gemini-2.5-flash", modelId = "gemini-2.5-flash", displayName = "Gemini 2.5 Flash", supportsVision = true),
                AiModelConfig(id = "gemini-2.5-pro", modelId = "gemini-2.5-pro", displayName = "Gemini 2.5 Pro", supportsVision = true)
            )
        ),
        AiProviderPreset(
            key = "custom",
            name = "自定义兼容接口",
            baseUrl = "https://",
            sampleModels = emptyList()
        )
    )
}

/**
 * Resolved runtime target ready to execute an AI request.
 */
data class ResolvedAiTarget(
    val providerName: String,
    val endpoint: String,
    val apiKey: String,
    val modelId: String,
    val modelDisplayName: String,
    val supportsVision: Boolean,
    val maxTokens: Int,
    val temperature: Float,
    val timeoutSeconds: Int,
    val disableThinking: Boolean
)

/**
 * Local-only persistence for multi-provider AI assistant settings and daily usage quota.
 * Never exported in health JSON backups.
 */
object AiAssistantStore {
    private const val PREFS_NAME = "qinglv_ai_assistant_prefs"
    private const val KEY_CONFIG_JSON = "config_json"
    private const val KEY_USAGE_DATE = "usage_date"
    private const val KEY_USAGE_COUNT = "usage_count"

    fun load(context: Context): AiAssistantConfig {
        val sp = prefs(context)
        val raw = sp.getString(KEY_CONFIG_JSON, null)
        if (raw.isNullOrBlank()) {
            // Migrate legacy DeepSeek API key if present
            val legacyKey = DeepSeekSettings.getLegacyApiKey(context)
            val initial = AiAssistantConfig(
                providers = AiAssistantConfig.defaultProviders(legacyDeepSeekKey = legacyKey),
                defaultProviderId = AiAssistantConfig.PRESET_DEEPSEEK_ID,
                defaultModelId = "deepseek-chat",
                limits = AiLimitsConfig()
            )
            save(context, initial)
            return initial
        }
        return runCatching { fromJson(raw) }.getOrElse {
            AiAssistantConfig()
        }
    }

    fun save(context: Context, config: AiAssistantConfig) {
        prefs(context).edit().putString(KEY_CONFIG_JSON, toJson(config)).apply()
    }

    fun isConfigured(context: Context): Boolean {
        val config = load(context)
        val defaultPair = config.findDefaultPair()
        if (defaultPair != null && defaultPair.first.hasApiKey) return true
        return config.providers.any { it.hasApiKey && it.models.isNotEmpty() }
    }

    fun getTodayUsageCount(context: Context): Int {
        val sp = prefs(context)
        val today = LocalDate.now().toString()
        val storedDate = sp.getString(KEY_USAGE_DATE, "")
        return if (storedDate == today) sp.getInt(KEY_USAGE_COUNT, 0).coerceAtLeast(0) else 0
    }

    fun incrementTodayUsage(context: Context): Int {
        val sp = prefs(context)
        val today = LocalDate.now().toString()
        val next = getTodayUsageCount(context) + 1
        sp.edit()
            .putString(KEY_USAGE_DATE, today)
            .putInt(KEY_USAGE_COUNT, next)
            .apply()
        return next
    }

    fun resetTodayUsage(context: Context) {
        prefs(context).edit()
            .putString(KEY_USAGE_DATE, LocalDate.now().toString())
            .putInt(KEY_USAGE_COUNT, 0)
            .apply()
    }

    fun isDailyLimitReached(context: Context): Boolean {
        val limit = load(context).limits.dailyRequestLimit
        if (limit <= 0) return false
        return getTodayUsageCount(context) >= limit
    }

    /**
     * Resolves the effective provider & model for an AI request.
     * Uses the user's selected default model; if [needsVision] is true and the default model
     * does not declare vision support, prefers a vision-capable model under the same provider
     * when available, otherwise uses the default model directly.
     */
    fun resolveTarget(context: Context, needsVision: Boolean = false): ResolvedAiTarget? {
        val config = load(context)
        val pair = config.findDefaultPair()
            ?: config.providers.firstOrNull { it.hasApiKey && it.models.isNotEmpty() }?.let { it to it.models.first() }
            ?: return null
        val (provider, defaultModel) = pair
        if (!provider.hasApiKey) return null

        val chosenModel = if (needsVision && !defaultModel.supportsVision) {
            provider.models.firstOrNull { it.supportsVision } ?: defaultModel
        } else {
            defaultModel
        }

        val limits = config.limits
        return ResolvedAiTarget(
            providerName = provider.name,
            endpoint = DeepSeekClient.resolveChatCompletionsEndpoint(provider.baseUrl),
            apiKey = provider.apiKey.trim(),
            modelId = chosenModel.modelId.trim(),
            modelDisplayName = chosenModel.effectiveName,
            supportsVision = chosenModel.supportsVision,
            maxTokens = (chosenModel.maxTokens ?: limits.defaultMaxTokens).coerceIn(128, 16384),
            temperature = chosenModel.temperature.coerceIn(0f, 2f),
            timeoutSeconds = limits.requestTimeoutSeconds.coerceIn(10, 180),
            disableThinking = chosenModel.disableThinking
        )
    }

    fun summarySubtitle(context: Context): String {
        val config = load(context)
        val pair = config.findDefaultPair()
        val usage = getTodayUsageCount(context)
        val limit = config.limits.dailyRequestLimit
        val quota = if (limit > 0) " · 今日 $usage/$limit 次" else ""
        return when {
            pair != null && pair.first.hasApiKey ->
                "默认：${pair.first.name} / ${pair.second.effectiveName}$quota"
            pair != null ->
                "已选 ${pair.first.name} / ${pair.second.effectiveName}（待填 API Key）"
            else ->
                "配置模型供应商、模型参数、调用限制与默认模型"
        }
    }

    private fun toJson(config: AiAssistantConfig): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("defaultProviderId", config.defaultProviderId)
        root.put("defaultModelId", config.defaultModelId)
        root.put("limits", JSONObject().apply {
            put("defaultMaxTokens", config.limits.defaultMaxTokens)
            put("requestTimeoutSeconds", config.limits.requestTimeoutSeconds)
            put("dailyRequestLimit", config.limits.dailyRequestLimit)
            put("maxImageSizePx", config.limits.maxImageSizePx)
        })
        val providersArr = JSONArray()
        config.providers.forEach { p ->
            providersArr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("baseUrl", p.baseUrl)
                put("apiKey", p.apiKey)
                val modelsArr = JSONArray()
                p.models.forEach { m ->
                    modelsArr.put(JSONObject().apply {
                        put("id", m.id)
                        put("modelId", m.modelId)
                        put("displayName", m.displayName)
                        put("supportsVision", m.supportsVision)
                        if (m.maxTokens != null) put("maxTokens", m.maxTokens)
                        put("temperature", m.temperature.toDouble())
                        put("disableThinking", m.disableThinking)
                    })
                }
                put("models", modelsArr)
            })
        }
        root.put("providers", providersArr)
        return root.toString()
    }

    private fun fromJson(raw: String): AiAssistantConfig {
        val root = JSONObject(raw)
        val limitsObj = root.optJSONObject("limits")
        val limits = AiLimitsConfig(
            defaultMaxTokens = (limitsObj?.optInt("defaultMaxTokens", 1024) ?: 1024).coerceIn(128, 16384),
            requestTimeoutSeconds = (limitsObj?.optInt("requestTimeoutSeconds", 45) ?: 45).coerceIn(10, 180),
            dailyRequestLimit = (limitsObj?.optInt("dailyRequestLimit", 50) ?: 50).coerceIn(0, 10000),
            maxImageSizePx = (limitsObj?.optInt("maxImageSizePx", 1024) ?: 1024).coerceIn(512, 2048)
        )
        val providersArr = root.optJSONArray("providers")
        val providers = buildList {
            if (providersArr != null) {
                for (i in 0 until providersArr.length()) {
                    val po = providersArr.optJSONObject(i) ?: continue
                    val modelsArr = po.optJSONArray("models")
                    val models = buildList {
                        if (modelsArr != null) {
                            for (j in 0 until modelsArr.length()) {
                                val mo = modelsArr.optJSONObject(j) ?: continue
                                val modelId = mo.optString("modelId", "").trim()
                                if (modelId.isEmpty()) continue
                                add(
                                    AiModelConfig(
                                        id = mo.optString("id", "").ifBlank { modelId },
                                        modelId = modelId,
                                        displayName = mo.optString("displayName", ""),
                                        supportsVision = mo.optBoolean("supportsVision", false),
                                        maxTokens = if (mo.has("maxTokens") && !mo.isNull("maxTokens")) {
                                            mo.optInt("maxTokens", 1024).coerceIn(128, 16384)
                                        } else null,
                                        temperature = mo.optDouble("temperature", 0.2).toFloat().coerceIn(0f, 2f),
                                        disableThinking = mo.optBoolean("disableThinking", false)
                                    )
                                )
                            }
                        }
                    }
                    add(
                        AiProviderConfig(
                            id = po.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                            name = po.optString("name", "未命名供应商").ifBlank { "未命名供应商" },
                            baseUrl = po.optString("baseUrl", "").trim(),
                            apiKey = po.optString("apiKey", "").trim(),
                            models = models
                        )
                    )
                }
            }
        }
        return AiAssistantConfig(
            providers = providers,
            defaultProviderId = root.optString("defaultProviderId", ""),
            defaultModelId = root.optString("defaultModelId", ""),
            limits = limits
        )
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
