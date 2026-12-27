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

    fun getApiKey(context: Context): String {
        return prefs(context).getString(KEY_API_KEY, "")?.trim().orEmpty()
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
        return prefs(context).getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty()
            .ifBlank { DEFAULT_MODEL }
    }

    fun isConfigured(context: Context): Boolean = getApiKey(context).isNotBlank()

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

    suspend fun estimateMeal(
        apiKey: String,
        mealDescription: String,
        model: String = DeepSeekSettings.DEFAULT_MODEL,
        imageBase64Jpeg: String? = null
    ): Result<AiMealEstimate> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        val desc = mealDescription.trim()
        val hasImage = !imageBase64Jpeg.isNullOrBlank()
        if (key.isEmpty()) return@withContext Result.failure(IllegalStateException("请先在设置中配置 DeepSeek API Key"))
        if (desc.isEmpty() && !hasImage) {
            return@withContext Result.failure(IllegalArgumentException("请输入食物描述或上传食物图片"))
        }

        val effectiveModel = if (hasImage) {
            DeepSeekSettings.VISION_MODEL
        } else {
            model.ifBlank { DeepSeekSettings.DEFAULT_MODEL }
        }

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
            // deepseek-flash enables thinking mode by default; disable it so reasoning tokens
            // never exhaust max_tokens and leave message.content empty.
            if (effectiveModel.contains("flash", ignoreCase = true)) {
                put("reasoning_effort", "none")
            } else {
                put("temperature", 0.2)
            }
            put("max_tokens", 1024)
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
            val firstRaw = postJson(DeepSeekSettings.API_ENDPOINT, key, buildPayload(useJsonMode = true))
            try {
                parseMealEstimateResponse(firstRaw, fallbackName = fallbackName)
            } catch (_: EmptyContentException) {
                // DeepSeek JSON mode may occasionally return whitespace-only content;
                // retry once without response_format and parse the JSON block directly.
                val retryRaw = postJson(DeepSeekSettings.API_ENDPOINT, key, buildPayload(useJsonMode = false))
                parseMealEstimateResponse(retryRaw, fallbackName = fallbackName)
            }
        }.recoverCatching { throwable ->
            throw IllegalStateException(friendlyErrorMessage(throwable), throwable)
        }
    }

    suspend fun testConnection(
        apiKey: String,
        model: String = DeepSeekSettings.DEFAULT_MODEL
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isEmpty()) return@withContext Result.failure(IllegalStateException("API Key 不能为空"))
        runCatching {
            val effectiveModel = model.ifBlank { DeepSeekSettings.DEFAULT_MODEL }
            val payload = JSONObject().apply {
                put("model", effectiveModel)
                if (effectiveModel.contains("flash", ignoreCase = true)) {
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
            postJson(DeepSeekSettings.API_ENDPOINT, key, payload.toString())
            "连接成功，DeepSeek 服务可用"
        }.recoverCatching { throwable ->
            throw IllegalStateException(friendlyErrorMessage(throwable), throwable)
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

    private fun postJson(endpoint: String, apiKey: String, body: String): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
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

    private fun friendlyErrorMessage(throwable: Throwable): String {
        return when (throwable) {
            is HttpException -> when (throwable.statusCode) {
                400 -> if (throwable.responseBody.contains("image", ignoreCase = true)) {
                    "当前模型暂不支持图片识别，请稍后重试或补充文字描述"
                } else {
                    "请求参数有误 (HTTP 400)"
                }
                401 -> "API Key 无效或已失效，请检查设置"
                402 -> "DeepSeek 账户余额不足，请充值后重试"
                429 -> "请求过于频繁，请稍后再试"
                in 500..599 -> "DeepSeek 服务暂时繁忙 (${throwable.statusCode})，请稍后重试"
                else -> "请求失败 (HTTP ${throwable.statusCode})"
            }
            is SocketTimeoutException -> "请求超时，请检查网络后重试"
            is UnknownHostException -> "无法连接 DeepSeek 服务，请检查网络连接"
            is org.json.JSONException -> "AI 返回格式异常，请稍后重试"
            is IllegalStateException -> throwable.message ?: "估算失败，请重试"
            else -> throwable.message?.takeIf { it.isNotBlank() } ?: "估算失败，请稍后重试"
        }
    }
}
