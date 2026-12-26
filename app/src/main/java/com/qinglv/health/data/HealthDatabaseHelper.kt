package com.qinglv.health.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class HealthDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE weights (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date TEXT NOT NULL,
                weight_kg REAL NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE workouts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date TEXT NOT NULL,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                duration_minutes INTEGER NOT NULL,
                calories_burned INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE meals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date TEXT NOT NULL,
                meal_type TEXT NOT NULL,
                name TEXT NOT NULL,
                calories INTEGER NOT NULL,
                protein_g INTEGER NOT NULL DEFAULT 0,
                carbs_g INTEGER NOT NULL DEFAULT 0,
                fat_g INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE water (
                date TEXT PRIMARY KEY,
                cups INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE goals (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                height_cm REAL NOT NULL,
                target_weight_kg REAL NOT NULL,
                daily_calorie_target INTEGER NOT NULL,
                daily_exercise_minutes_target INTEGER NOT NULL,
                daily_water_cups_target INTEGER NOT NULL,
                badge_char TEXT NOT NULL
            )
            """.trimIndent()
        )

        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS weights")
        db.execSQL("DROP TABLE IF EXISTS workouts")
        db.execSQL("DROP TABLE IF EXISTS meals")
        db.execSQL("DROP TABLE IF EXISTS water")
        db.execSQL("DROP TABLE IF EXISTS goals")
        onCreate(db)
    }

    private fun seedInitialData(db: SQLiteDatabase) {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        val today = LocalDate.now()
        val now = System.currentTimeMillis()

        // Default user goals
        db.insert("goals", null, ContentValues().apply {
            put("id", 1)
            put("height_cm", 170f)
            put("target_weight_kg", 60.0f)
            put("daily_calorie_target", 1800)
            put("daily_exercise_minutes_target", 30)
            put("daily_water_cups_target", 8)
            put("badge_char", "律")
        })

        // Gentle 6-day weight trend leading up to today
        val sampleWeights = listOf(
            6L to 63.4f,
            5L to 63.2f,
            4L to 63.0f,
            3L to 62.9f,
            2L to 62.7f,
            1L to 62.5f,
            0L to 62.3f
        )
        sampleWeights.forEachIndexed { idx, (daysAgo, kg) ->
            val dateStr = today.minusDays(daysAgo).format(formatter)
            db.insert("weights", null, ContentValues().apply {
                put("date", dateStr)
                put("weight_kg", kg)
                put("note", if (daysAgo == 0L) "晨起空腹称重" else "日常记录")
                put("created_at", now - (daysAgo * 86_400_000L) + idx * 1000L)
            })
        }

        // Sample workouts for today and yesterday
        val todayStr = today.format(formatter)
        val yesterdayStr = today.minusDays(1).format(formatter)

        db.insert("workouts", null, ContentValues().apply {
            put("date", todayStr)
            put("title", "腰背舒缓拉伸")
            put("category", WorkoutCategory.STRETCH.name)
            put("duration_minutes", 12)
            put("calories_burned", 48)
            put("note", "晨起唤醒身体")
            put("created_at", now - 7_200_000L)
        })
        db.insert("workouts", null, ContentValues().apply {
            put("date", yesterdayStr)
            put("title", "户外轻松慢跑")
            put("category", WorkoutCategory.CARDIO.name)
            put("duration_minutes", 30)
            put("calories_burned", 270)
            put("note", "傍晚公园慢跑")
            put("created_at", now - 86_400_000L)
        })

        // Sample meals for today
        db.insert("meals", null, ContentValues().apply {
            put("date", todayStr)
            put("meal_type", MealType.BREAKFAST.name)
            put("name", "燕麦牛奶配蓝莓")
            put("calories", 320)
            put("protein_g", 14)
            put("carbs_g", 48)
            put("fat_g", 8)
            put("created_at", now - 10_800_000L)
        })
        db.insert("meals", null, ContentValues().apply {
            put("date", todayStr)
            put("meal_type", MealType.LUNCH.name)
            put("name", "煎鸡胸藜麦沙拉")
            put("calories", 480)
            put("protein_g", 42)
            put("carbs_g", 38)
            put("fat_g", 14)
            put("created_at", now - 3_600_000L)
        })

        // Sample water intake for today
        db.insert("water", null, ContentValues().apply {
            put("date", todayStr)
            put("cups", 4)
        })
    }

    companion object {
        private const val DATABASE_NAME = "qinglv_health.db"
        private const val DATABASE_VERSION = 1
    }
}
