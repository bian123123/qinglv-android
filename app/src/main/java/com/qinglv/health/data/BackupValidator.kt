package com.qinglv.health.data

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.time.LocalDate

/** Preview the exact replacement payload before any destructive database writes. */
data class BackupPreview(
    val schemaVersion: Int,
    val exportedAt: Long,
    val weights: Int,
    val workouts: Int,
    val meals: Int,
    val water: Int,
    val dailyStatuses: Int?,
    val favoriteFoods: Int?,
    val reminders: Int?,
    val customFoods: Int?,
    val mealCombos: Int?,
    val workoutPlans: Int?
) {
    val summary: String
        get() = buildString {
            append("体重 ${weights} 条 · 运动 ${workouts} 条\n")
            append("饮食 ${meals} 条 · 饮水 ${water} 天")
            dailyStatuses?.let { append("\n身体状态 ${it} 条") }
            favoriteFoods?.let { append(" · 常吃收藏 ${it} 项") }
            reminders?.let { append("\n提醒 ${it} 项") }
            customFoods?.let { append(" · 自定义食物 ${it} 项") }
            mealCombos?.let { append(" · 常用餐 ${it} 项") }
            workoutPlans?.let { append("\n运动计划 ${it} 项") }
            if (schemaVersion < 5) append("\n旧版本备份未包含的新增数据会保留。")
        }
}

internal data class ValidatedBackup(val root: JSONObject, val preview: BackupPreview)

internal object BackupValidator {
    const val MAX_JSON_BYTES = 20 * 1024 * 1024
    private const val MAX_ROWS = 100_000

    fun validate(raw: String): ValidatedBackup {
        require(raw.length <= MAX_JSON_BYTES && raw.toByteArray(Charsets.UTF_8).size <= MAX_JSON_BYTES) {
            "备份文件过大"
        }
        val parser = JSONTokener(raw)
        val root = parser.nextValue() as? JSONObject ?: error("备份不是 JSON 对象")
        require(parser.nextClean() == '\u0000') { "备份文件有多余内容" }
        require(string(root, "app") == "QingLv") { "请选择轻律导出的备份" }
        val version = integer(root, "schemaVersion", 3, 5)
        val exportedAt = timestamp(root, "exportedAt")
        val goals = root.getJSONObject("goals")
        number(goals, "heightCm", 1.0, 300.0)
        number(goals, "targetWeightKg", 1.0, 1_000.0)
        integer(goals, "dailyCalorieTarget", 1, 100_000)
        integer(goals, "dailyExerciseMinutesTarget", 0, 1_440)
        integer(goals, "dailyWaterCupsTarget", 0, 100)
        string(goals, "badgeChar")
        enumValue(goals, "weightUnit", WeightUnit.entries.map { it.name })
        if (version >= 4 || goals.has("themeMode"))
            enumValue(goals, "themeMode", ThemeMode.entries.map { it.name })
        if (version >= 4 || goals.has("onboardingDone")) boolean(goals, "onboardingDone")
        if (goals.has("gender"))
            enumValue(goals, "gender", Gender.entries.map { it.name })
        if (goals.has("birthYear") && !goals.isNull("birthYear"))
            integer(goals, "birthYear", 1900, 2030)
        if (goals.has("activityLevel"))
            enumValue(goals, "activityLevel", ActivityLevel.entries.map { it.name })
        if (goals.has("waterCupMl")) {
            integer(goals, "waterCupMl", 100, 1000)
            require(goals.getInt("waterCupMl") in WATER_CUP_OPTIONS) { "饮水杯容量无效" }
        }
        if (goals.has("weekStartsOnMonday")) boolean(goals, "weekStartsOnMonday")
        if (goals.has("defaultHomeTab"))
            enumValue(goals, "defaultHomeTab", HomeTabPreference.entries.map { it.name })
        if (goals.has("defaultMealMode"))
            enumValue(goals, "defaultMealMode", MealDefaultMode.entries.map { it.name })
        if (goals.has("guidedValidSeconds")) {
            integer(goals, "guidedValidSeconds", 15, 60)
            require(goals.getInt("guidedValidSeconds") in listOf(15, 30, 60)) { "跟练有效时长无效" }
        }
        if (goals.has("defaultGuidedWorkSeconds")) integer(goals, "defaultGuidedWorkSeconds", 15, 180)
        if (goals.has("defaultGuidedRestSeconds")) integer(goals, "defaultGuidedRestSeconds", 5, 60)
        if (goals.has("autoSaveGuided")) boolean(goals, "autoSaveGuided")
        if (goals.has("guidedSoundEnabled")) boolean(goals, "guidedSoundEnabled")
        if (goals.has("defaultWorkoutCategory"))
            enumValue(goals, "defaultWorkoutCategory", WorkoutCategory.entries.map { it.name })
        if (goals.has("defaultWorkoutMinutes")) {
            integer(goals, "defaultWorkoutMinutes", 15, 60)
            require(goals.getInt("defaultWorkoutMinutes") in listOf(15, 30, 45, 60)) { "默认运动时长无效" }
        }
        if (goals.has("weightDefaultNote")) string(goals, "weightDefaultNote")
        if (goals.has("waterCelebrationEnabled")) boolean(goals, "waterCelebrationEnabled")
        if (goals.has("waterGoalHapticEnabled")) boolean(goals, "waterGoalHapticEnabled")
        if (goals.has("dayStartHour")) integer(goals, "dayStartHour", 0, 6)
        if (goals.has("returnToTodayOnOpen")) boolean(goals, "returnToTodayOnOpen")
        if (goals.has("timelineLatestFirst")) boolean(goals, "timelineLatestFirst")
        if (goals.has("timeFormat24h")) boolean(goals, "timeFormat24h")
        if (goals.has("homeShowHero")) boolean(goals, "homeShowHero")
        if (goals.has("homeShowQuickRecords")) boolean(goals, "homeShowQuickRecords")
        if (goals.has("homeShowDailyStatus")) boolean(goals, "homeShowDailyStatus")
        if (goals.has("macroPreset"))
            enumValue(goals, "macroPreset", MacroRatioPreset.entries.map { it.name })

        fun records(key: String, required: Boolean = true, validateRow: (JSONObject) -> String?): Int? {
            if (!root.has(key)) {
                require(!required) { "备份缺少 $key 数据" }
                return null
            }
            val arr = root.getJSONArray(key)
            require(arr.length() <= MAX_ROWS) { "备份记录过多" }
            val seen = hashSetOf<String>()
            for (i in 0 until arr.length()) {
                val unique = try {
                    validateRow(arr.getJSONObject(i))
                } catch (e: Exception) {
                    throw IllegalArgumentException("${key} 第 ${i + 1} 条记录格式无效", e)
                }
                if (unique != null) require(seen.add(unique)) { "${key} 存在重复记录" }
            }
            return arr.length()
        }

        val weights = records("weights") { o ->
            date(o); number(o, "weightKg", 0.01, 1_000.0); string(o, "note"); timestamp(o, "createdAt")
            null
        }!!
        val workouts = records("workouts") { o ->
            date(o); nonBlank(o, "title"); enumValue(o, "category", WorkoutCategory.entries.map { it.name })
            integer(o, "durationMinutes", 0, 100_000); integer(o, "caloriesBurned", 0, 1_000_000)
            string(o, "note"); timestamp(o, "createdAt"); null
        }!!
        val meals = records("meals") { o ->
            date(o); enumValue(o, "mealType", MealType.entries.map { it.name }); nonBlank(o, "name")
            nutrients(o); timestamp(o, "createdAt"); null
        }!!
        val water = records("water") { o ->
            integer(o, "cups", 0, 30); date(o)
        }!!
        val dailyStatuses = records("dailyStatus", required = version >= 4) { o ->
            optionalNumber(o, "bodyFat", 0.0, 100.0)
            optionalNumber(o, "waistCm", 0.01, 500.0)
            optionalNumber(o, "sleepHours", 0.0, 24.0)
            string(o, "moodTags"); string(o, "note"); date(o)
        }
        val favorites = records("favoriteFoods", required = version >= 4) { o ->
            string(o, "servingDesc"); enumValue(o, "mealType", MealType.entries.map { it.name })
            nutrients(o); nonBlank(o, "name")
        }
        val reminders = records("reminders", required = version >= 5) { o ->
            val id = nonBlank(o, "id").also { require(it.length <= 100) }
            nonBlank(o, "title"); string(o, "subtitle"); integer(o, "hour", 0, 23)
            integer(o, "minute", 0, 59); boolean(o, "enabled"); id
        }
        val customFoods = records("customFoods", required = version >= 5) { o ->
            DietDataCodec.decodeCustomFood(o).id
        }
        val mealCombos = records("mealCombos", required = version >= 5) { o ->
            DietDataCodec.decodeMealCombo(o).id
        }
        val workoutPlans = if (version >= 5 || root.has("workoutPlans")) {
            WorkoutPlanCodec.decode(string(root, "workoutPlans")).size
        } else null
        return ValidatedBackup(root, BackupPreview(
            version, exportedAt, weights, workouts, meals, water, dailyStatuses,
            favorites, reminders, customFoods, mealCombos, workoutPlans
        ))
    }

    private fun date(o: JSONObject): String {
        val raw = string(o, "date")
        require(Regex("\\d{4}-\\d{2}-\\d{2}").matches(raw))
        require(LocalDate.parse(raw).toString() == raw)
        return raw
    }

    private fun nutrients(o: JSONObject) {
        integer(o, "calories", 0, 1_000_000)
        integer(o, "proteinG", 0, 100_000)
        integer(o, "carbsG", 0, 100_000)
        integer(o, "fatG", 0, 100_000)
    }

    private fun string(o: JSONObject, key: String): String =
        o.get(key) as? String ?: error("$key 必须是字符串")

    private fun nonBlank(o: JSONObject, key: String): String =
        string(o, key).also { require(it.isNotBlank()) { "$key 不能为空" } }

    private fun enumValue(o: JSONObject, key: String, values: List<String>) {
        require(string(o, key) in values) { "$key 类型不正确" }
    }

    private fun boolean(o: JSONObject, key: String) {
        require(o.get(key) is Boolean) { "$key 必须是布尔值" }
    }

    private fun number(o: JSONObject, key: String, min: Double, max: Double): Double {
        val n = (o.get(key) as? Number)?.toDouble() ?: error("$key 必须是数字")
        require(n.isFinite() && n in min..max) { "$key 超出范围" }
        return n
    }

    private fun optionalNumber(o: JSONObject, key: String, min: Double, max: Double) {
        if (o.has(key)) number(o, key, min, max)
    }

    private fun integer(o: JSONObject, key: String, min: Int, max: Int): Int {
        val n = number(o, key, min.toDouble(), max.toDouble())
        require(n % 1.0 == 0.0) { "$key 必须是整数" }
        return n.toInt()
    }

    private fun timestamp(o: JSONObject, key: String): Long {
        val n = number(o, key, 0.0, 253402300799999.0)
        require(n % 1.0 == 0.0) { "$key 必须是时间戳" }
        return n.toLong()
    }
}
