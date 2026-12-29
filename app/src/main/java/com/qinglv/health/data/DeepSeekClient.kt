package com.qinglv.health.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * Local-only storage for the user's own DeepSeek API Key.
 * Stored separately from health records and never included in JSON backups.
 */
object DeepSeekSettings {
    private const val PREFS_NAME = "qinglv_deepseek_prefs"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    const val DEFAULT_MODEL = "deepseek-chat"
    const val VISION_MODEL = "deepseek-flash"
    const val API_ENDPOINT = "https://api.deepseek.com/chat/completions"

    fun getLegacyApiKey(context: Context): String {
        return prefs(context).getString(KEY_API_KEY, "")?.trim().orEmpty()
    }

    fun getApiKey(context: Context): String {
        val target = AiAssistantStore.resolveTarget(context)
        if (target != null && target.apiKey.isNotBlank()) return target.apiKey
        return getLegacyApiKey(context)
    }

    fun setApiKey(context: Context, key: String) {
        val cleaned = key.trim()
        prefs(context).edit().apply {
            if (cleaned.isEmpty()) remove(KEY_API_KEY) else putString(KEY_API_KEY, cleaned)
        }.apply()
    }

    fun clearApiKey(context: Context) {
        prefs(context).edit().remove(KEY_API_KEY).apply()
    }

    fun getModel(context: Context): String {
        val target = AiAssistantStore.resolveTarget(context)
        if (target != null && target.modelId.isNotBlank()) return target.modelId
        return prefs(context).getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty()
            .ifBlank { DEFAULT_MODEL }
    }

    fun isConfigured(context: Context): Boolean = AiAssistantStore.isConfigured(context)

    fun maskedKey(apiKey: String): String {
        val k = apiKey.trim()
        return when {
            k.isEmpty() -> ""
            k.length <= 8 -> "••••"
            else -> "${k.take(4)}••••${k.takeLast(4)}"
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

data class AiMealEstimate(
    val name: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val note: String
)

data class AiWorkoutEstimate(
    val title: String,
    val category: WorkoutCategory,
    val durationMinutes: Int,
    val caloriesBurned: Int,
    val note: String
)

data class AiGuidedExerciseItem(
    val id: String,
    val workSeconds: Int,
    val restSeconds: Int
)

data class AiWorkoutPlanSuggestion(
    val planName: String,
    val summary: String,
    val items: List<AiGuidedExerciseItem>
)

data class AiRemoteModel(
    val id: String,
    val ownedBy: String = ""
)

sealed interface AiQuickLogTask {
    val id: String
    val date: java.time.LocalDate

    data class Meal(
        override val id: String,
        override val date: java.time.LocalDate,
        val mealType: MealType,
        val name: String,
        val calories: Int,
        val proteinG: Int,
        val carbsG: Int,
        val fatG: Int,
        val note: String = ""
    ) : AiQuickLogTask

    data class Workout(
        override val id: String,
        override val date: java.time.LocalDate,
        val title: String,
        val category: WorkoutCategory,
        val durationMinutes: Int,
        val caloriesBurned: Int,
        val note: String = ""
    ) : AiQuickLogTask

    data class Weight(
        override val id: String,
        override val date: java.time.LocalDate,
        val weightKg: Float,
        val note: String = ""
    ) : AiQuickLogTask

    data class Water(
        override val id: String,
        override val date: java.time.LocalDate,
        val cups: Int
    ) : AiQuickLogTask
}

data class AiQuickLogResult(
    val summary: String,
    val tasks: List<AiQuickLogTask>
)

object DeepSeekClient {
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 45_000

    private const val SYSTEM_PROMPT = """你是一位严谨、简洁的中国营养估算助手。用户会用自然语言描述他吃了一顿什么食物，或上传食物照片。
请按常见中餐/日常份量进行合理估算，并严格只返回一个 JSON 对象，不要包含任何多余文字或 Markdown 代码块。
JSON 字段如下：
{
  "name": "简短清晰的食物名称（最多18个字）",
  "calories": 整数热量(kcal),
  "proteinG": 整数蛋白质(g),
  "carbsG": 整数碳水化合物(g),
  "fatG": 整数脂肪(g),
  "note": "简短说明估算依据和假设份量（最多50个字）"
}"""

    fun resolveChatCompletionsEndpoint(baseUrl: String): String {
        val cleaned = baseUrl.trim().trimEnd('/')
        if (cleaned.isEmpty()) return DeepSeekSettings.API_ENDPOINT
        if (cleaned.endsWith("/chat/completions", ignoreCase = true)) return cleaned
        return "$cleaned/chat/completions"
    }

    internal fun resolveModelsEndpoint(baseUrl: String): String {
        val cleaned = baseUrl.trim().trimEnd('/')
        if (cleaned.isEmpty()) return "https://api.deepseek.com/models"
        val root = when {
            cleaned.endsWith("/chat/completions", ignoreCase = true) ->
                cleaned.dropLast("/chat/completions".length)
            cleaned.endsWith("/models", ignoreCase = true) ->
                cleaned.dropLast("/models".length)
            else -> cleaned
        }.trimEnd('/')
        return "$root/models"
    }

    private fun modelListCandidates(baseUrl: String): List<String> {
        val primary = resolveModelsEndpoint(baseUrl)
        val root = primary.removeSuffix("/models")
        val path = runCatching { URL(root).path.orEmpty().trimEnd('/') }.getOrDefault("")
        return buildList {
            add(primary)
            if (!path.contains("/v1", ignoreCase = true)) {
                val fallback = "$root/v1/models"
                if (fallback != primary) add(fallback)
            }
        }
    }

    private fun getJson(
        endpoint: String,
        apiKey: String,
        readTimeoutMs: Int = 25_000
    ): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).readText()
            }.orEmpty()
            if (code !in 200..299) throw HttpException(code, text)
            text
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseModelsResponse(raw: String): List<AiRemoteModel> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val obj = JSONObject(trimmed)
            obj.optJSONArray("data") ?: obj.optJSONArray("models")
                ?: throw org.json.JSONException("模型列表缺少 data 字段")
        }
        val seen = HashSet<String>()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.opt(i) ?: continue
                val id: String
                val ownedBy: String
                if (item is String) {
                    id = item.trim()
                    ownedBy = ""
                } else {
                    val obj = item as? JSONObject ?: continue
                    id = obj.optString("id", "").ifBlank { obj.optString("name", "") }
                        .removePrefix("models/").trim()
                    ownedBy = obj.optString("owned_by", "").ifBlank { obj.optString("ownedBy", "") }.trim()
                }
                if (id.isNotBlank() && seen.add(id)) {
                    add(AiRemoteModel(id = id, ownedBy = ownedBy))
                }
            }
        }
    }

    suspend fun fetchModels(
        baseUrl: String,
        apiKey: String,
        providerName: String = "AI 服务"
    ): Result<List<AiRemoteModel>> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("请先填写 API Key"))
        }
        val result = runCatching {
            var lastError: Throwable? = null
            var raw: String? = null
            for (endpoint in modelListCandidates(baseUrl)) {
                try {
                    raw = getJson(endpoint, key)
                    break
                } catch (e: HttpException) {
                    lastError = e
                    if (e.statusCode == 404 || e.statusCode == 405) continue
                    throw e
                }
            }
            val body = raw ?: throw (lastError ?: IllegalStateException("无法获取模型列表"))
            val models = parseModelsResponse(body)
            if (models.isEmpty()) throw IllegalStateException("服务商返回了空的模型列表")
            models
        }
        result.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(IllegalStateException(friendlyModelListError(it, providerName), it)) }
        )
    }

    private fun friendlyModelListError(throwable: Throwable, providerName: String): String {
        return when (throwable) {
            is HttpException -> when (throwable.statusCode) {
                400 -> "请求参数有误 (HTTP 400)"
                401 -> "API Key 无效或没有读取模型列表的权限，请检查 $providerName 设置"
                403 -> "服务商拒绝访问模型列表 (HTTP 403)，可能暂不支持自动获取"
                404, 405 -> "该服务商可能不支持自动获取模型列表，请手动添加模型 ID"
                429 -> "请求过于频繁，请稍后再试"
                in 500..599 -> "$providerName 暂时繁忙 (${throwable.statusCode})，请稍后重试"
                else -> "获取模型列表失败 (HTTP ${throwable.statusCode})"
            }
            is SocketTimeoutException -> "获取模型列表超时，请检查网络后重试"
            is UnknownHostException -> "无法连接 $providerName，请检查网络或接口地址"
            is org.json.JSONException -> "模型列表返回格式异常，请手动添加模型 ID"
            is IllegalStateException -> throwable.message ?: "获取模型列表失败"
            else -> throwable.message?.takeIf { it.isNotBlank() } ?: "获取模型列表失败"
        }
    }

    suspend fun estimateMeal(
        target: ResolvedAiTarget,
        mealDescription: String,
        imageBase64Jpeg: String? = null
    ): Result<AiMealEstimate> = estimateMeal(
        apiKey = target.apiKey,
        mealDescription = mealDescription,
        model = target.modelId,
        imageBase64Jpeg = imageBase64Jpeg,
        endpoint = target.endpoint,
        maxTokens = target.maxTokens,
        temperature = target.temperature,
        timeoutSeconds = target.timeoutSeconds,
        disableThinking = target.disableThinking,
        providerName = target.providerName
    )

    suspend fun estimateMeal(
        apiKey: String,
        mealDescription: String,
        model: String = DeepSeekSettings.DEFAULT_MODEL,
        imageBase64Jpeg: String? = null,
        endpoint: String = DeepSeekSettings.API_ENDPOINT,
        maxTokens: Int = 1024,
        temperature: Float = 0.2f,
        timeoutSeconds: Int = 45,
        disableThinking: Boolean = false,
        providerName: String = "AI 服务"
    ): Result<AiMealEstimate> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        val desc = mealDescription.trim()
        val hasImage = !imageBase64Jpeg.isNullOrBlank()
        if (key.isEmpty()) return@withContext Result.failure(IllegalStateException("请先在设置 → AI 辅助中配置 API Key"))
        if (desc.isEmpty() && !hasImage) {
            return@withContext Result.failure(IllegalArgumentException("请输入食物描述或上传食物图片"))
        }

        val effectiveEndpoint = resolveChatCompletionsEndpoint(endpoint)
        val effectiveModel = if (hasImage && endpoint == DeepSeekSettings.API_ENDPOINT && model == DeepSeekSettings.DEFAULT_MODEL) {
            DeepSeekSettings.VISION_MODEL
        } else {
            model.ifBlank { DeepSeekSettings.DEFAULT_MODEL }
        }
        val effectiveMaxTokens = maxTokens.coerceIn(128, 16384)
        val effectiveReadTimeoutMs = (timeoutSeconds.coerceIn(10, 180)) * 1000
        val shouldDisableThinking = disableThinking || effectiveModel.contains("flash", ignoreCase = true)

        val userText = when {
            hasImage && desc.isNotEmpty() -> "请结合图片和以下补充说明估算这顿餐食的热量与营养素，仅返回 JSON：$desc"
            hasImage -> "请识别图片中的食物并按常见份量估算热量与三大营养素，仅返回 JSON。"
            else -> desc
        }

        val userMessage = if (hasImage) {
            JSONObject().apply {
                put("role", "user")
                put(
                    "content",
                    JSONArray().apply {
                        put(
                            JSONObject()
                                .put("type", "image_url")
                                .put(
                                    "image_url",
                                    JSONObject()
                                        .put("url", "data:image/jpeg;base64,$imageBase64Jpeg")
                                        .put("detail", "auto")
                                )
                        )
                        put(
                            JSONObject()
                                .put("type", "text")
                                .put("text", userText)
                        )
                    }
                )
            }
        } else {
            JSONObject().put("role", "user").put("content", userText)
        }

        val fallbackName = desc.takeIf { it.isNotBlank() }?.take(18) ?: "图片估算餐食"

        fun buildPayload(useJsonMode: Boolean): String = JSONObject().apply {
            put("model", effectiveModel)
            if (shouldDisableThinking) {
                put("reasoning_effort", "none")
            } else {
                put("temperature", temperature.coerceIn(0f, 2f).toDouble())
            }
            put("max_tokens", effectiveMaxTokens)
            if (useJsonMode) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                    put(userMessage)
                }
            )
        }.toString()

        runCatching {
            val firstRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = true), effectiveReadTimeoutMs)
            try {
                parseMealEstimateResponse(firstRaw, fallbackName = fallbackName)
            } catch (_: EmptyContentException) {
                // Some providers' JSON mode may return whitespace-only content;
                // retry once without response_format and parse the JSON block directly.
                val retryRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = false), effectiveReadTimeoutMs)
                parseMealEstimateResponse(retryRaw, fallbackName = fallbackName)
            }
        }.recoverCatching { throwable ->
            throw IllegalStateException(friendlyErrorMessage(throwable, providerName), throwable)
        }
    }

    private const val WORKOUT_ESTIMATE_PROMPT = """你是一位专业、简洁的运动消耗估算助手。用户会用自然语言描述刚完成的运动，或上传运动记录截图（如手表、Keep、微信运动、跑步机屏幕等）。
请结合提供的体重信息（若有）按常见 MET 代谢当量合理估算时长与消耗热量，严格只返回一个 JSON 对象，不要包含任何多余文字或 Markdown 代码块。
JSON 字段如下：
{
  "title": "简短清晰的运动名称（最多14个字）",
  "category": "CARDIO、STRENGTH、STRETCH 或 WALK 四选一",
  "durationMinutes": 整数时长(分钟，1到600),
  "caloriesBurned": 整数消耗热量(kcal，1到5000),
  "note": "简短说明估算依据（最多50个字）"
}"""

    private const val WORKOUT_PLAN_PROMPT = """你是一位专业、温和的居家跟练编排教练。请根据用户的需求与当日身体状态，严格从提供的候选动作库中挑选 3 到 8 个动作，并合理安排顺序、每项训练秒数（15~180，5的倍数）和组间休息秒数（5~60，5的倍数）。
只能使用候选动作库中已有的 id，禁止编造不存在的 id。严格只返回一个 JSON 对象，不要包含多余文字或 Markdown 代码块。
JSON 字段如下：
{
  "planName": "简短有吸引力的计划名（最多12个字）",
  "summary": "简短说明编排思路和节奏提醒（最多60个字）",
  "exercises": [
    {"id": "动作id", "workSeconds": 40, "restSeconds": 15}
  ]
}"""

    suspend fun estimateWorkout(
        target: ResolvedAiTarget,
        workoutDescription: String,
        imageBase64Jpeg: String? = null,
        userWeightKg: Float? = null
    ): Result<AiWorkoutEstimate> = withContext(Dispatchers.IO) {
        val key = target.apiKey.trim()
        val desc = workoutDescription.trim()
        val hasImage = !imageBase64Jpeg.isNullOrBlank()
        if (key.isEmpty()) return@withContext Result.failure(IllegalStateException("请先在设置 → AI 辅助中配置 API Key"))
        if (desc.isEmpty() && !hasImage) {
            return@withContext Result.failure(IllegalArgumentException("请输入运动描述或上传运动截图"))
        }

        val effectiveEndpoint = resolveChatCompletionsEndpoint(target.endpoint)
        val effectiveModel = if (hasImage && target.endpoint == DeepSeekSettings.API_ENDPOINT && target.modelId == DeepSeekSettings.DEFAULT_MODEL) {
            DeepSeekSettings.VISION_MODEL
        } else {
            target.modelId.ifBlank { DeepSeekSettings.DEFAULT_MODEL }
        }
        val effectiveMaxTokens = target.maxTokens.coerceIn(128, 16384)
        val effectiveReadTimeoutMs = (target.timeoutSeconds.coerceIn(10, 180)) * 1000
        val shouldDisableThinking = target.disableThinking || effectiveModel.contains("flash", ignoreCase = true)

        val weightHint = userWeightKg?.let { String.format(java.util.Locale.US, "用户当前体重约 %.1f kg。", it) }.orEmpty()
        val userText = when {
            hasImage && desc.isNotEmpty() -> "${weightHint}请结合运动截图和以下补充说明估算运动时长与热量消耗，仅返回 JSON：$desc"
            hasImage -> "${weightHint}请识别图片中的运动记录数据，估算运动名称、分类、时长与热量消耗，仅返回 JSON。"
            else -> "${weightHint}请根据以下描述估算运动信息与热量消耗，仅返回 JSON：$desc"
        }

        val userMessage = if (hasImage) {
            JSONObject().apply {
                put("role", "user")
                put(
                    "content",
                    JSONArray().apply {
                        put(
                            JSONObject()
                                .put("type", "image_url")
                                .put(
                                    "image_url",
                                    JSONObject()
                                        .put("url", "data:image/jpeg;base64,$imageBase64Jpeg")
                                        .put("detail", "auto")
                                )
                        )
                        put(JSONObject().put("type", "text").put("text", userText))
                    }
                )
            }
        } else {
            JSONObject().put("role", "user").put("content", userText)
        }

        val fallbackTitle = desc.takeIf { it.isNotBlank() }?.take(14) ?: "AI 识别运动"

        fun buildPayload(useJsonMode: Boolean): String = JSONObject().apply {
            put("model", effectiveModel)
            if (shouldDisableThinking) {
                put("reasoning_effort", "none")
            } else {
                put("temperature", target.temperature.coerceIn(0f, 2f).toDouble())
            }
            put("max_tokens", effectiveMaxTokens)
            if (useJsonMode) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", WORKOUT_ESTIMATE_PROMPT))
                    put(userMessage)
                }
            )
        }.toString()

        runCatching {
            val firstRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = true), effectiveReadTimeoutMs)
            try {
                parseWorkoutEstimateResponse(firstRaw, fallbackTitle = fallbackTitle)
            } catch (_: EmptyContentException) {
                val retryRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = false), effectiveReadTimeoutMs)
                parseWorkoutEstimateResponse(retryRaw, fallbackTitle = fallbackTitle)
            }
        }.recoverCatching { throwable ->
            throw IllegalStateException(friendlyErrorMessage(throwable, target.providerName), throwable)
        }
    }

    suspend fun generateWorkoutPlan(
        target: ResolvedAiTarget,
        userGoal: String,
        availableExercises: List<GuidedExercise>,
        contextSummary: String
    ): Result<AiWorkoutPlanSuggestion> = withContext(Dispatchers.IO) {
        val key = target.apiKey.trim()
        val goal = userGoal.trim()
        if (key.isEmpty()) return@withContext Result.failure(IllegalStateException("请先在设置 → AI 辅助中配置 API Key"))
        if (goal.isEmpty()) return@withContext Result.failure(IllegalArgumentException("请选择场景或输入训练需求"))
        if (availableExercises.isEmpty()) return@withContext Result.failure(IllegalStateException("当前没有可用动作库"))

        val effectiveEndpoint = resolveChatCompletionsEndpoint(target.endpoint)
        val effectiveModel = target.modelId.ifBlank { DeepSeekSettings.DEFAULT_MODEL }
        val effectiveMaxTokens = target.maxTokens.coerceIn(256, 16384)
        val effectiveReadTimeoutMs = (target.timeoutSeconds.coerceIn(10, 180)) * 1000
        val shouldDisableThinking = target.disableThinking || effectiveModel.contains("flash", ignoreCase = true)

        val catalogText = availableExercises.joinToString("\n") { ex ->
            "- id=${ex.id} | ${ex.title} | 分类=${ex.category.name}(${ex.category.label}) | 说明=${ex.posture} | 默认=${ex.workSeconds}s/休${ex.restSeconds}s"
        }
        val userPrompt = buildString {
            appendLine("用户需求：$goal")
            if (contextSummary.isNotBlank()) {
                appendLine("用户当前状态：$contextSummary")
            }
            appendLine("候选动作库：")
            append(catalogText)
        }

        fun buildPayload(useJsonMode: Boolean): String = JSONObject().apply {
            put("model", effectiveModel)
            if (shouldDisableThinking) {
                put("reasoning_effort", "none")
            } else {
                put("temperature", target.temperature.coerceIn(0f, 2f).toDouble())
            }
            put("max_tokens", effectiveMaxTokens)
            if (useJsonMode) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", WORKOUT_PLAN_PROMPT))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                }
            )
        }.toString()

        val allowedIds = availableExercises.mapTo(HashSet()) { it.id }

        runCatching {
            val firstRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = true), effectiveReadTimeoutMs)
            try {
                parseWorkoutPlanResponse(firstRaw, allowedIds = allowedIds)
            } catch (_: EmptyContentException) {
                val retryRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = false), effectiveReadTimeoutMs)
                parseWorkoutPlanResponse(retryRaw, allowedIds = allowedIds)
            }
        }.recoverCatching { throwable ->
            throw IllegalStateException(friendlyErrorMessage(throwable, target.providerName), throwable)
        }
    }

    internal fun parseWorkoutEstimateResponse(
        rawCompletionJson: String,
        fallbackTitle: String = "AI 估算运动"
    ): AiWorkoutEstimate {
        val obj = extractCompletionJsonObject(rawCompletionJson)
        val duration = obj.optDouble("durationMinutes", 0.0).toInt().coerceIn(0, 600)
        val calories = obj.optDouble("caloriesBurned", 0.0).toInt().coerceIn(0, 5000)
        if (duration <= 0 && calories <= 0) {
            error("未能识别有效的运动时长或热量，请描述更具体一些")
        }
        val title = obj.optString("title", fallbackTitle).trim().ifBlank { fallbackTitle }.take(20)
        val categoryRaw = obj.optString("category", "CARDIO").trim().uppercase()
        val category = WorkoutCategory.entries.firstOrNull { it.name == categoryRaw } ?: WorkoutCategory.CARDIO
        val finalDuration = if (duration > 0) duration else ((calories / category.kcalPerMin.toFloat()).toInt()).coerceIn(5, 180)
        val finalCalories = if (calories > 0) calories else (finalDuration * category.kcalPerMin).coerceIn(1, 5000)
        val note = obj.optString("note", "").trim().take(80)
        return AiWorkoutEstimate(
            title = title,
            category = category,
            durationMinutes = finalDuration,
            caloriesBurned = finalCalories,
            note = note
        )
    }

    internal fun parseWorkoutPlanResponse(
        rawCompletionJson: String,
        allowedIds: Set<String>
    ): AiWorkoutPlanSuggestion {
        val obj = extractCompletionJsonObject(rawCompletionJson)
        val arr = obj.optJSONArray("exercises")
            ?: throw EmptyContentException("未能解析推荐动作列表，请重试")
        val seen = HashSet<String>()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val itemObj = arr.optJSONObject(i) ?: continue
                val id = itemObj.optString("id", "").trim()
                if (id !in allowedIds || !seen.add(id)) continue
                val work = roundTo5(itemObj.optDouble("workSeconds", 40.0).toInt().coerceIn(15, 180))
                val rest = roundTo5(itemObj.optDouble("restSeconds", 15.0).toInt().coerceIn(5, 60))
                add(AiGuidedExerciseItem(id = id, workSeconds = work, restSeconds = rest))
            }
        }
        if (items.isEmpty()) {
            throw EmptyContentException("AI 未匹配到有效动作，请换个说法重试")
        }
        val planName = obj.optString("planName", "AI 定制跟练").trim().ifBlank { "AI 定制跟练" }.take(16)
        val summary = obj.optString("summary", "").trim().take(80)
        return AiWorkoutPlanSuggestion(planName = planName, summary = summary, items = items)
    }

    private const val QUICK_LOG_PROMPT = """你是轻律健康 App 的全能自然语言记账助手。用户会用口语描述饮食、运动、体重或饮水（可能一句话包含多项内容）。
请拆解为结构化记录任务数组，并按常见中国饮食份量和常规代谢当量进行合理估算。
严格只返回一个 JSON 对象，不要包含任何多余文字或 Markdown 代码块：
{
  "summary": "简短总结识别结果（最多36字）",
  "tasks": [
    {
      "type": "MEAL",
      "dateOffset": 0,
      "mealType": "BREAKFAST|LUNCH|DINNER|SNACK",
      "name": "简短食物名称（最多18字）",
      "calories": 整数热量(kcal),
      "proteinG": 整数蛋白(g),
      "carbsG": 整数碳水(g),
      "fatG": 整数脂肪(g),
      "note": "简短份量假设（最多30字）"
    },
    {
      "type": "WORKOUT",
      "dateOffset": 0,
      "title": "简短运动名称（最多14字）",
      "category": "CARDIO|STRENGTH|STRETCH|WALK",
      "durationMinutes": 整数分钟(1~600),
      "caloriesBurned": 整数消耗热量(kcal),
      "note": "简短说明（最多30字）"
    },
    {
      "type": "WEIGHT",
      "dateOffset": 0,
      "weightKg": 浮点数千克(若是斤请除以2换算为kg),
      "note": "如：晨起空腹称重"
    },
    {
      "type": "WATER",
      "dateOffset": 0,
      "cups": 整数杯数(按用户杯容量换算, 1~15)
    }
  ]
}
规则：
1. 若用户提到多种食物（例如“一个面包和一杯牛奶”），拆成多条 MEAL 任务，便于用户单独勾选。
2. dateOffset：0=默认/今天，-1=昨天，-2=前天，范围 -30 到 0。
3. 只输出用户实际提到或图片中出现的记录类型，不要凭空编造。
4. 若附带一张或多张图片（如餐食照片、体重秤数字、跑步机/运动手表截图、营养成分表或饮水照片），请综合识别所有图片及补充文字，拆分为对应任务。"""

    suspend fun parseQuickLog(
        target: ResolvedAiTarget,
        input: String,
        defaultDate: java.time.LocalDate,
        defaultMealType: MealType,
        userWeightKg: Float? = null,
        imagesBase64Jpeg: List<String> = emptyList(),
        waterCupMl: Int = 250
    ): Result<AiQuickLogResult> = withContext(Dispatchers.IO) {
        val key = target.apiKey.trim()
        val text = input.trim()
        val validImages = imagesBase64Jpeg.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        val hasImages = validImages.isNotEmpty()
        if (key.isEmpty()) return@withContext Result.failure(IllegalStateException("请先在设置 → AI 辅助中配置 API Key"))
        if (text.isEmpty() && !hasImages) {
            return@withContext Result.failure(IllegalArgumentException("请输入想记录的内容或上传图片"))
        }

        val effectiveEndpoint = resolveChatCompletionsEndpoint(target.endpoint)
        val effectiveModel = if (hasImages && effectiveEndpoint == DeepSeekSettings.API_ENDPOINT && target.modelId == DeepSeekSettings.DEFAULT_MODEL) {
            DeepSeekSettings.VISION_MODEL
        } else {
            target.modelId.ifBlank { DeepSeekSettings.DEFAULT_MODEL }
        }
        val effectiveMaxTokens = target.maxTokens.coerceIn(512, 16384)
        val effectiveReadTimeoutMs = (target.timeoutSeconds.coerceIn(10, 180)) * 1000
        val shouldDisableThinking = target.disableThinking || effectiveModel.contains("flash", ignoreCase = true)

        val userPrompt = buildString {
            appendLine("当前默认日期：$defaultDate")
            appendLine("当前默认餐次：${defaultMealType.name}（${defaultMealType.label}）")
            appendLine("用户饮水杯容量：每杯 ${if (waterCupMl in WATER_CUP_OPTIONS) waterCupMl else 250} ml")
            if (userWeightKg != null && userWeightKg in 20f..300f) {
                appendLine("用户当前体重：${"%.1f".format(userWeightKg)} kg")
            }
            if (text.isNotEmpty()) {
                append("用户输入：").append(text)
            } else {
                append("请识别以上 ${validImages.size} 张图片中的饮食、运动、体重或饮水信息，拆分为可勾选的健康记录任务并仅返回 JSON。")
            }
        }

        val userMessage = if (hasImages) {
            JSONObject().apply {
                put("role", "user")
                put(
                    "content",
                    JSONArray().apply {
                        validImages.forEach { imgBase64 ->
                            put(
                                JSONObject()
                                    .put("type", "image_url")
                                    .put(
                                        "image_url",
                                        JSONObject()
                                            .put("url", "data:image/jpeg;base64,$imgBase64")
                                            .put("detail", "auto")
                                    )
                            )
                        }
                        put(
                            JSONObject()
                                .put("type", "text")
                                .put("text", userPrompt)
                        )
                    }
                )
            }
        } else {
            JSONObject().put("role", "user").put("content", userPrompt)
        }

        fun buildPayload(useJsonMode: Boolean): String = JSONObject().apply {
            put("model", effectiveModel)
            if (shouldDisableThinking) {
                put("reasoning_effort", "none")
            } else {
                put("temperature", target.temperature.coerceIn(0f, 1f).toDouble())
            }
            put("max_tokens", effectiveMaxTokens)
            if (useJsonMode) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", QUICK_LOG_PROMPT))
                    put(userMessage)
                }
            )
        }.toString()

        runCatching {
            val firstRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = true), effectiveReadTimeoutMs)
            try {
                parseQuickLogResponse(firstRaw, defaultDate, defaultMealType)
            } catch (_: EmptyContentException) {
                val retryRaw = postJson(effectiveEndpoint, key, buildPayload(useJsonMode = false), effectiveReadTimeoutMs)
                parseQuickLogResponse(retryRaw, defaultDate, defaultMealType)
            }
        }.recoverCatching { throwable ->
            throw IllegalStateException(friendlyErrorMessage(throwable, target.providerName), throwable)
        }
    }

    internal fun parseQuickLogResponse(
        rawCompletionJson: String,
        defaultDate: java.time.LocalDate,
        defaultMealType: MealType
    ): AiQuickLogResult {
        val obj = extractCompletionJsonObject(rawCompletionJson)
        val arr = obj.optJSONArray("tasks")
            ?: throw EmptyContentException("未能识别出可记录的健康内容，请换个说法重试")
        val today = java.time.LocalDate.now()
        val tasks = buildList {
            for (i in 0 until arr.length().coerceAtMost(20)) {
                val item = arr.optJSONObject(i) ?: continue
                val type = item.optString("type", "").trim().uppercase()
                val offset = item.optDouble("dateOffset", 0.0).toInt().coerceIn(-30, 0)
                val targetDate = defaultDate.plusDays(offset.toLong()).let { d ->
                    if (d.isAfter(today)) today else d
                }
                val taskId = "task_${i}_${type}"
                when (type) {
                    "MEAL" -> {
                        val name = item.optString("name", "").trim().take(24)
                        val kcal = item.optDouble("calories", 0.0).toInt().coerceIn(0, 5000)
                        if (name.isBlank() || kcal <= 0) continue
                        val mealRaw = item.optString("mealType", defaultMealType.name).trim().uppercase()
                        val mealType = MealType.entries.firstOrNull { it.name == mealRaw } ?: defaultMealType
                        add(
                            AiQuickLogTask.Meal(
                                id = taskId,
                                date = targetDate,
                                mealType = mealType,
                                name = name,
                                calories = kcal,
                                proteinG = item.optDouble("proteinG", 0.0).toInt().coerceIn(0, 300),
                                carbsG = item.optDouble("carbsG", 0.0).toInt().coerceIn(0, 600),
                                fatG = item.optDouble("fatG", 0.0).toInt().coerceIn(0, 300),
                                note = item.optString("note", "").trim().take(60)
                            )
                        )
                    }
                    "WORKOUT" -> {
                        val title = item.optString("title", "").trim().take(20)
                        if (title.isBlank()) continue
                        val catRaw = item.optString("category", "CARDIO").trim().uppercase()
                        val category = WorkoutCategory.entries.firstOrNull { it.name == catRaw } ?: WorkoutCategory.CARDIO
                        val rawMins = item.optDouble("durationMinutes", 0.0).toInt().coerceIn(0, 600)
                        val rawKcal = item.optDouble("caloriesBurned", 0.0).toInt().coerceIn(0, 5000)
                        if (rawMins <= 0 && rawKcal <= 0) continue
                        val mins = if (rawMins > 0) rawMins else (rawKcal / category.kcalPerMin.coerceAtLeast(1)).coerceIn(5, 180)
                        val kcal = if (rawKcal > 0) rawKcal else (mins * category.kcalPerMin).coerceIn(1, 5000)
                        add(
                            AiQuickLogTask.Workout(
                                id = taskId,
                                date = targetDate,
                                title = title,
                                category = category,
                                durationMinutes = mins,
                                caloriesBurned = kcal,
                                note = item.optString("note", "").trim().take(60)
                            )
                        )
                    }
                    "WEIGHT" -> {
                        val kg = item.optDouble("weightKg", 0.0).toFloat()
                        if (!kg.isFinite() || kg !in 20f..300f) continue
                        add(
                            AiQuickLogTask.Weight(
                                id = taskId,
                                date = targetDate,
                                weightKg = kg,
                                note = item.optString("note", "").trim().take(60).ifBlank { "AI 速记称重" }
                            )
                        )
                    }
                    "WATER" -> {
                        val cups = item.optDouble("cups", 0.0).toInt().coerceIn(1, 15)
                        if (cups <= 0) continue
                        add(
                            AiQuickLogTask.Water(
                                id = taskId,
                                date = targetDate,
                                cups = cups
                            )
                        )
                    }
                }
            }
        }
        if (tasks.isEmpty()) {
            throw EmptyContentException("未能识别出有效的饮食、运动、体重或饮水记录，请描述更具体一些")
        }
        val summary = obj.optString("summary", "").trim().ifBlank { "已为你识别 ${tasks.size} 项待记录内容" }.take(60)
        return AiQuickLogResult(summary = summary, tasks = tasks)
    }

    private fun roundTo5(seconds: Int): Int = ((seconds + 2) / 5) * 5

    private fun extractCompletionJsonObject(rawCompletionJson: String): JSONObject {
        if (rawCompletionJson.isBlank()) {
            throw EmptyContentException("AI 返回空响应，请稍后重试")
        }
        val root = JSONObject(rawCompletionJson)
        val choices = root.optJSONArray("choices")
            ?: error("响应格式异常：缺少 choices")
        if (choices.length() == 0) error("AI 未返回有效结果")
        val firstChoice = choices.getJSONObject(0)
        val finishReason = firstChoice.optString("finish_reason", "")
        val contentRaw = firstChoice
            .getJSONObject("message")
            .optString("content", "")
            .trim()
        if (contentRaw.isEmpty()) {
            val msg = if (finishReason == "length") {
                "输出被截断，请重试或精简描述"
            } else {
                "模型未返回有效结果，请重试"
            }
            throw EmptyContentException(msg)
        }
        val jsonText = extractJsonObject(contentRaw)
        if (jsonText.isBlank()) {
            throw EmptyContentException("未能解析返回结果，请重试")
        }
        return JSONObject(jsonText)
    }

    suspend fun testConnection(target: ResolvedAiTarget): Result<String> = testConnection(
        apiKey = target.apiKey,
        model = target.modelId,
        endpoint = target.endpoint,
        timeoutSeconds = target.timeoutSeconds,
        disableThinking = target.disableThinking,
        providerName = target.providerName
    )

    suspend fun testConnection(
        apiKey: String,
        model: String = DeepSeekSettings.DEFAULT_MODEL,
        endpoint: String = DeepSeekSettings.API_ENDPOINT,
        timeoutSeconds: Int = 30,
        disableThinking: Boolean = false,
        providerName: String = "AI 服务"
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isEmpty()) return@withContext Result.failure(IllegalStateException("API Key 不能为空"))
        val effectiveEndpoint = resolveChatCompletionsEndpoint(endpoint)
        if (!effectiveEndpoint.startsWith("http://", ignoreCase = true) &&
            !effectiveEndpoint.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(IllegalStateException("接口地址格式无效，请以 https:// 开头"))
        }
        runCatching {
            val effectiveModel = model.ifBlank { DeepSeekSettings.DEFAULT_MODEL }
            val shouldDisableThinking = disableThinking || effectiveModel.contains("flash", ignoreCase = true)
            val payload = JSONObject().apply {
                put("model", effectiveModel)
                if (shouldDisableThinking) {
                    put("reasoning_effort", "none")
                } else {
                    put("temperature", 0.0)
                }
                put("max_tokens", 32)
                put(
                    "messages",
                    JSONArray().apply {
                        put(JSONObject().put("role", "user").put("content", "回复 ok"))
                    }
                )
            }
            val readTimeoutMs = (timeoutSeconds.coerceIn(10, 120)) * 1000
            postJson(effectiveEndpoint, key, payload.toString(), readTimeoutMs)
            "连接成功，$providerName（$effectiveModel）可用"
        }.recoverCatching { throwable ->
            throw IllegalStateException(friendlyErrorMessage(throwable, providerName), throwable)
        }
    }

    /**
     * Parses a DeepSeek OpenAI-compatible chat completion JSON response into [AiMealEstimate].
     * Exposed as internal for unit testing without network calls.
     */
    internal fun parseMealEstimateResponse(
        rawCompletionJson: String,
        fallbackName: String = "AI 估算饮食"
    ): AiMealEstimate {
        if (rawCompletionJson.isBlank()) {
            throw EmptyContentException("DeepSeek 返回空响应，请稍后重试")
        }
        val root = JSONObject(rawCompletionJson)
        val choices = root.optJSONArray("choices")
            ?: error("响应格式异常：缺少 choices")
        if (choices.length() == 0) error("DeepSeek 未返回估算结果")
        val firstChoice = choices.getJSONObject(0)
        val finishReason = firstChoice.optString("finish_reason", "")
        val contentRaw = firstChoice
            .getJSONObject("message")
            .optString("content", "")
            .trim()
        if (contentRaw.isEmpty()) {
            val msg = if (finishReason == "length") {
                "估算输出被截断，请重试或精简描述"
            } else {
                "模型未返回有效估算结果，请重试"
            }
            throw EmptyContentException(msg)
        }
        val jsonText = extractJsonObject(contentRaw)
        if (jsonText.isBlank()) {
            throw EmptyContentException("未能解析估算结果，请重试")
        }
        val obj = JSONObject(jsonText)

        val calories = obj.optDouble("calories", 0.0).toInt().coerceIn(0, 5000)
        if (calories <= 0) error("未能识别有效热量数值，请描述更具体一些")

        val name = obj.optString("name", fallbackName).trim().ifBlank { fallbackName }.take(28)
        val protein = obj.optDouble("proteinG", 0.0).toInt().coerceIn(0, 500)
        val carbs = obj.optDouble("carbsG", 0.0).toInt().coerceIn(0, 500)
        val fat = obj.optDouble("fatG", 0.0).toInt().coerceIn(0, 500)
        val note = obj.optString("note", "").trim().take(80)

        return AiMealEstimate(
            name = name,
            calories = calories,
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            note = note
        )
    }

    internal fun extractJsonObject(text: String): String {
        val trimmed = text.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    private fun postJson(
        endpoint: String,
        apiKey: String,
        body: String,
        readTimeoutMs: Int = READ_TIMEOUT_MS
    ): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = readTimeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).readText()
            }.orEmpty()
            if (code !in 200..299) {
                throw HttpException(code, text)
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private class HttpException(val statusCode: Int, val responseBody: String) : Exception("HTTP $statusCode")

    internal class EmptyContentException(message: String) : IllegalStateException(message)

    private fun friendlyErrorMessage(throwable: Throwable, providerName: String = "AI 服务"): String {
        return when (throwable) {
            is HttpException -> when (throwable.statusCode) {
                400 -> if (throwable.responseBody.contains("image", ignoreCase = true)) {
                    "当前模型暂不支持图片识别，请在 AI 设置中切换支持识图的模型或补充文字描述"
                } else {
                    "请求参数有误 (HTTP 400)"
                }
                401 -> "API Key 无效或已失效，请检查 $providerName 设置"
                402 -> "$providerName 账户余额不足，请充值后重试"
                404 -> "模型名称或接口地址无效 (HTTP 404)，请检查配置"
                429 -> "请求过于频繁或超出配额，请稍后再试"
                in 500..599 -> "$providerName 暂时繁忙 (${throwable.statusCode})，请稍后重试"
                else -> "请求失败 (HTTP ${throwable.statusCode})"
            }
            is SocketTimeoutException -> "请求超时，请检查网络或适当调大超时上限"
            is UnknownHostException -> "无法连接 $providerName，请检查网络或接口地址"
            is org.json.JSONException -> "AI 返回格式异常，请稍后重试"
            is IllegalStateException -> throwable.message ?: "估算失败，请重试"
            else -> throwable.message?.takeIf { it.isNotBlank() } ?: "估算失败，请重试"
        }
    }
}
