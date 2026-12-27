package com.qinglv.health.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepSeekClientTest {

    @Test
    fun extractJsonObject_handlesRawJsonAndCodeFence() {
        val raw = """{"name":"牛肉面","calories":520,"proteinG":24,"carbsG":68,"fatG":16,"note":"按一碗约450g估算"}"""
        assertEquals(raw, DeepSeekClient.extractJsonObject(raw))

        val fenced = "```json\n$raw\n```"
        assertEquals(raw, DeepSeekClient.extractJsonObject(fenced))

        val withProse = "好的，估算结果如下：\n$raw\n供参考。"
        assertEquals(raw, DeepSeekClient.extractJsonObject(withProse))
    }

    @Test
    fun parseMealEstimateResponse_parsesValidPayload() {
        val response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "```json\n{\"name\":\"番茄炒蛋盖饭\",\"calories\":610,\"proteinG\":18,\"carbsG\":82,\"fatG\":22,\"note\":\"按中份米饭220g+番茄炒蛋约200g估算\"}\n```"
                  }
                }
              ]
            }
        """.trimIndent()

        val result = DeepSeekClient.parseMealEstimateResponse(response, fallbackName = "午餐")
        assertEquals("番茄炒蛋盖饭", result.name)
        assertEquals(610, result.calories)
        assertEquals(18, result.proteinG)
        assertEquals(82, result.carbsG)
        assertEquals(22, result.fatG)
        assertTrue(result.note.contains("220g"))
    }

    @Test
    fun parseMealEstimateResponse_clampsOversizedMacrosAndUsesFallbackName() {
        val response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\"name\":\"\",\"calories\":9999,\"proteinG\":800,\"carbsG\":-5,\"fatG\":600,\"note\":\"test\"}"
                  }
                }
              ]
            }
        """.trimIndent()

        val result = DeepSeekClient.parseMealEstimateResponse(response, fallbackName = "我的加餐")
        assertEquals("我的加餐", result.name)
        assertEquals(5000, result.calories)
        assertEquals(500, result.proteinG)
        assertEquals(0, result.carbsG)
        assertEquals(500, result.fatG)
    }

    @Test(expected = IllegalStateException::class)
    fun parseMealEstimateResponse_rejectsZeroCalories() {
        val response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\"name\":\"白开水\",\"calories\":0,\"proteinG\":0,\"carbsG\":0,\"fatG\":0,\"note\":\"无热量\"}"
                  }
                }
              ]
            }
        """.trimIndent()

        DeepSeekClient.parseMealEstimateResponse(response)
    }

    @Test(expected = DeepSeekClient.EmptyContentException::class)
    fun parseMealEstimateResponse_emptyContentThrowsEmptyContentException() {
        val response = """
            {
              "choices": [
                {
                  "finish_reason": "length",
                  "message": {
                    "reasoning_content": "Thinking about biscuits...",
                    "content": ""
                  }
                }
              ]
            }
        """.trimIndent()

        DeepSeekClient.parseMealEstimateResponse(response)
    }
}
