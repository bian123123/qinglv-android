package com.qinglv.health.ui.screens

import com.qinglv.health.data.AiAssistantConfig
import com.qinglv.health.data.AiModelConfig
import com.qinglv.health.data.AiProviderConfig
import org.junit.Assert.*
import org.junit.Test

class AiSettingsStateTest {
    private val config = AiAssistantConfig()
    private val original = config.providers.single()
    private val model = AiModelConfig(modelId = "example")
    private val service = AiProviderConfig(
        name = "Example", baseUrl = "https://example.com/v1", apiKey = "demo", models = listOf(model)
    )

    @Test fun savingAdditionalServiceKeepsSelectionUnlessExplicitlySwitched() {
        assertEquals(config.findDefaultPair(), config.saveProvider(service).findDefaultPair())
        assertEquals(service to model, config.saveProvider(service, model).findDefaultPair())
    }

    @Test fun editingSelectedModelKeepsSelectionAndOtherModels() {
        val updated = original.models.first().copy(modelId = "new-id", maxTokens = 4096)
        val next = config.saveProvider(original.saveModel(updated))
        assertEquals(updated, next.findDefaultPair()?.second)
        assertEquals(original.models.last(), next.providers.single().models.last())
    }

    @Test fun removingActiveModelPrefersAnotherModelOfSameService() {
        val remaining = original.copy(models = original.models.drop(1))
        val next = config.saveProvider(service).saveProvider(remaining)
        assertEquals(remaining to original.models.last(), next.findDefaultPair())
    }

    @Test fun deletingServicePrefersConfiguredAlternativeThenAllowsEmptyList() {
        val template = service.copy(id = "unconfigured", apiKey = "")
        val next = config.withProviders(listOf(template, service))
        assertEquals(service to model, next.findDefaultPair())
        val empty = next.withProviders(emptyList())
        assertNull(empty.findDefaultPair())
        assertEquals(service to model, empty.saveProvider(service).findDefaultPair())
    }

    @Test fun addingFirstModelMakesEmptyServiceSelectable() {
        val empty = service.copy(models = emptyList())
        val next = config.withProviders(listOf(empty))
        assertNull(next.findDefaultPair())
        assertEquals(service to model, next.saveProvider(empty.saveModel(model)).findDefaultPair())
    }

    @Test fun endpointRequiresHttpHostWithoutCredentialsOrQuery() {
        assertTrue(validAiEndpoint("https://example.com/v1/chat/completions"))
        assertTrue(validAiEndpoint("http://localhost:8100/v1"))
        listOf("https://", "https:///v1", "ftp://example.com", "https://user@example.com",
            "https://example.com:99999", "https://example.com?key=test", "bad url").forEach {
            assertFalse(it, validAiEndpoint(it))
        }
    }

    @Test fun invalidValuesAreNotSilentlyClamped() {
        assertEquals(10000, "10000".numberIn(0..10000))
        assertNull("10001".numberIn(0..10000))
        assertNull("127".numberIn(128..16384))
        assertNull("".numberIn(10..180))
        assertNull(validAiTemperature("NaN"))
        assertNull(validAiTemperature("2.1"))
        assertEquals(0.25f, validAiTemperature("0,25"))
    }
}
