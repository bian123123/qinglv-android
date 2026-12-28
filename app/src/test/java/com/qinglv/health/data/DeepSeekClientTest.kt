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

    @Test
    fun parseWorkoutEstimateResponse_parsesFieldsAndMapsCategory() {
        val response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\"title\":\"晚饭后快走\",\"category\":\"WALK\",\"durationMinutes\":45,\"caloriesBurned\":210,\"note\":\"按60kg体重快走估算\"}"
                  }
                }
              ]
            }
        """.trimIndent()

        val result = DeepSeekClient.parseWorkoutEstimateResponse(response)
        assertEquals("晚饭后快走", result.title)
        assertEquals(WorkoutCategory.WALK, result.category)
        assertEquals(45, result.durationMinutes)
        assertEquals(210, result.caloriesBurned)
        assertEquals("按60kg体重快走估算", result.note)
    }

    @Test
    fun parseWorkoutPlanResponse_filtersUnknownIdsAndRoundsSeconds() {
        val response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\"planName\":\"睡前舒缓\",\"summary\":\"温和放松\",\"exercises\":[{\"id\":\"g2\",\"workSeconds\":43,\"restSeconds\":12},{\"id\":\"unknown_id\",\"workSeconds\":30,\"restSeconds\":10},{\"id\":\"g2\",\"workSeconds\":60,\"restSeconds\":15},{\"id\":\"g6\",\"workSeconds\":10,\"restSeconds\":90}]}"
                  }
                }
              ]
            }
        """.trimIndent()

        val allowed = setOf("g1", "g2", "g6")
        val plan = DeepSeekClient.parseWorkoutPlanResponse(response, allowedIds = allowed)
        assertEquals("睡前舒缓", plan.planName)
        assertEquals("温和放松", plan.summary)
        assertEquals(2, plan.items.size)
        assertEquals("g2", plan.items[0].id)
        assertEquals(45, plan.items[0].workSeconds)
        assertEquals(10, plan.items[0].restSeconds)
        assertEquals("g6", plan.items[1].id)
        assertEquals(15, plan.items[1].workSeconds)
        assertEquals(60, plan.items[1].restSeconds)
    }

    @Test
    fun parseQuickLogResponseParsesMixedTasksAndDates() {
        val raw = """
            {
              "choices": [{
                "finish_reason": "stop",
                "message": {
                  "content": "{\"summary\":\"识别到早餐2项、饮水和称重\",\"tasks\":[{\"type\":\"MEAL\",\"dateOffset\":0,\"mealType\":\"BREAKFAST\",\"name\":\"全麦面包\",\"calories\":210,\"proteinG\":7,\"carbsG\":36,\"fatG\":4,\"note\":\"约1个\"},{\"type\":\"MEAL\",\"dateOffset\":0,\"mealType\":\"BREAKFAST\",\"name\":\"纯牛奶\",\"calories\":130,\"proteinG\":8,\"carbsG\":11,\"fatG\":6,\"note\":\"约250ml\"},{\"type\":\"WATER\",\"dateOffset\":0,\"cups\":2},{\"type\":\"WEIGHT\",\"dateOffset\":-1,\"weightKg\":62.5,\"note\":\"昨早称重\"},{\"type\":\"WORKOUT\",\"dateOffset\":0,\"title\":\"慢跑\",\"category\":\"CARDIO\",\"durationMinutes\":30,\"caloriesBurned\":270,\"note\":\"户外\"}]}"
                }
              }]
            }
        """.trimIndent()
        val defaultDate = java.time.LocalDate.of(2026, 12, 28)
        val result = DeepSeekClient.parseQuickLogResponse(raw, defaultDate, MealType.LUNCH)
        assertEquals("识别到早餐2项、饮水和称重", result.summary)
        assertEquals(5, result.tasks.size)
        val meal1 = result.tasks[0] as AiQuickLogTask.Meal
        assertEquals(MealType.BREAKFAST, meal1.mealType)
        assertEquals("全麦面包", meal1.name)
        assertEquals(210, meal1.calories)
        assertEquals(defaultDate, meal1.date)
        val water = result.tasks[2] as AiQuickLogTask.Water
        assertEquals(2, water.cups)
        val weight = result.tasks[3] as AiQuickLogTask.Weight
        assertEquals(62.5f, weight.weightKg, 0.01f)
        assertEquals(defaultDate.minusDays(1), weight.date)
        val workout = result.tasks[4] as AiQuickLogTask.Workout
        assertEquals("慢跑", workout.title)
        assertEquals(30, workout.durationMinutes)
        assertEquals(270, workout.caloriesBurned)
    }
}

