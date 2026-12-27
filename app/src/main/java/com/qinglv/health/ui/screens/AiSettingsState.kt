package com.qinglv.health.ui.screens

import com.qinglv.health.data.AiAssistantConfig
import com.qinglv.health.data.AiModelConfig
import com.qinglv.health.data.AiProviderConfig
import java.net.URI

internal fun AiAssistantConfig.select(provider: AiProviderConfig, model: AiModelConfig) =
    copy(defaultProviderId = provider.id, defaultModelId = model.id)

// Keep edits local to the selected service. Prefer its next model after removal,
// then a configured service, then a template that still needs a key.
internal fun AiAssistantConfig.withProviders(updated: List<AiProviderConfig>): AiAssistantConfig {
    val next = copy(providers = updated)
    val current = next.findDefaultPair()
    if (current != null) return next.select(current.first, current.second)
    val available = updated.filter { it.models.isNotEmpty() }
    val fallback = available.find { it.id == defaultProviderId }
        ?: available.find { it.hasApiKey }
        ?: available.firstOrNull()
        ?: return next.copy(defaultProviderId = "", defaultModelId = "")
    return next.select(fallback, fallback.models.first())
}

internal fun AiAssistantConfig.saveProvider(
    provider: AiProviderConfig,
    selectedModel: AiModelConfig? = null
): AiAssistantConfig {
    val updated = if (providers.any { it.id == provider.id }) {
        providers.map { if (it.id == provider.id) provider else it }
    } else providers + provider
    val next = withProviders(updated)
    return if (selectedModel == null) next else next.select(provider, selectedModel)
}

internal fun AiProviderConfig.saveModel(model: AiModelConfig) = copy(
    models = if (models.any { it.id == model.id }) {
        models.map { if (it.id == model.id) model else it }
    } else models + model
)

internal fun validAiEndpoint(address: String): Boolean = runCatching {
    val uri = URI(address.trim())
    uri.scheme in listOf("https", "http") && !uri.host.isNullOrBlank() &&
        uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
        (uri.port == -1 || uri.port in 1..65535)
}.getOrDefault(false)

internal fun validAiTemperature(value: String): Float? =
    value.trim().replace(',', '.').toFloatOrNull()?.takeIf { it in 0f..2f }

internal fun String.numberIn(range: IntRange): Int? =
    trim().toIntOrNull()?.takeIf { it in range }
