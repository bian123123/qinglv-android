package com.qinglv.health.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class BackupValidatorTest {
    private fun sample(version: Int = 5): JSONObject = JSONObject().apply {
        put("app", "QingLv")
        put("schemaVersion", version)
        put("exportedAt", 1760000000000L)
        put("goals", JSONObject().apply {
            put("heightCm", 170.0)
            put("targetWeightKg", 60.0)
            put("dailyCalorieTarget", 1800)
            put("dailyExerciseMinutesTarget", 30)
            put("dailyWaterCupsTarget", 8)
            put("badgeChar", "律")
            put("weightUnit", "KG")
            if (version >= 4) {
                put("themeMode", "SYSTEM")
                put("onboardingDone", true)
            }
        })
        put("weights", JSONArray().put(JSONObject()
            .put("date", "2026-12-27").put("weightKg", 63.0)
            .put("note", "").put("createdAt", 1760000000000L)))
        put("workouts", JSONArray())
        put("meals", JSONArray())
        put("water", JSONArray().put(JSONObject().put("date", "2026-12-27").put("cups", 4)))
        if (version >= 4) {
            put("dailyStatus", JSONArray().put(JSONObject()
                .put("date", "2026-12-27").put("sleepHours", 7.5).put("note", "")
                .put("moodTags", "")))
            put("favoriteFoods", JSONArray())
        }
        if (version >= 5) {
            put("reminders", JSONArray())
            put("customFoods", JSONArray())
            put("mealCombos", JSONArray())
            put("workoutPlans", "[]")
        }
    }

    private fun rejected(json: String) {
        assertTrue("expected malformed backup to fail validation", runCatching {
            BackupValidator.validate(json)
        }.isFailure)
    }

    @Test fun validCurrentPreviewReportsCounts() {
        val preview = BackupValidator.validate(sample().toString()).preview
        assertEquals(5, preview.schemaVersion)
        assertEquals(1, preview.weights)
        assertEquals(1, preview.water)
        assertEquals(1, preview.dailyStatuses)
        assertEquals(0, preview.reminders)
        assertEquals(0, preview.customFoods)
    }

    @Test fun validLegacyBackupsRemainSupported() {
        val v3 = BackupValidator.validate(sample(3).toString()).preview
        assertNull(v3.dailyStatuses)
        assertNull(v3.reminders)
        val v4 = BackupValidator.validate(sample(4).toString()).preview
        assertEquals(1, v4.dailyStatuses)
        assertNull(v4.reminders)
    }

    @Test fun correctEmptyBackupValidButUnidentifiedJsonRejected() {
        val empty = sample().put("weights", JSONArray()).put("water", JSONArray())
        assertEquals(0, BackupValidator.validate(empty.toString()).preview.weights)
        rejected("{}")
        rejected("[]")
        rejected(sample().put("app","Other").toString())
        rejected(sample().put("schemaVersion",99).toString())
    }

    @Test fun rejectsIncompletePayloadBeforeDatabaseAccess() {
        val candidate = sample()
        candidate.remove("meals")
        rejected(candidate.toString())
        val v5 = sample()
        v5.remove("reminders")
        rejected(v5.toString())
    }

    @Test fun rejectsMalformedDateAndNonnumericWater() {
        rejected(sample().put("water", JSONArray().put(JSONObject().put("date", "2026-02-30").put("cups", 4))).toString())
        rejected(sample().put("water", JSONArray().put(JSONObject().put("date", "2026-12-27").put("cups", "4"))).toString())
        rejected(sample().put("water", JSONArray().put(JSONObject().put("date", "2026-12-27").put("cups", 3.7))).toString())
    }

    @Test fun rejectsDuplicateSingletonDatesAndOutOfBoundsReminders() {
        val water = sample().getJSONArray("water")
        water.put(water.getJSONObject(0))
        rejected(sample().put("water", water).toString())
        val invalidReminder = JSONObject().put("id", "one").put("title", "提醒")
            .put("subtitle", "").put("hour", 24).put("minute", 0).put("enabled", true)
        rejected(sample().put("reminders", JSONArray().put(invalidReminder)).toString())
    }

    @Test fun rejectsMalformedDietAndWorkoutData() {
        rejected(sample().put("customFoods", JSONArray().put(JSONObject())).toString())
        rejected(sample().put("mealCombos", JSONArray().put(JSONObject())).toString())
        rejected(sample().put("workoutPlans", "{}").toString())
    }

    @Test fun rejectsTrailingNonWhitespace() {
        rejected(sample().toString() + " garbage")
    }
}
