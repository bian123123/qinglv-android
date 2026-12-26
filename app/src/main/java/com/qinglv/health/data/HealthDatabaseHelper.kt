package com.qinglv.health.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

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
                badge_char TEXT NOT NULL,
                weight_unit TEXT NOT NULL DEFAULT 'KG',
                theme_mode TEXT NOT NULL DEFAULT 'SYSTEM',
                onboarding_done INTEGER NOT NULL DEFAULT 0,
                avatar_id TEXT NOT NULL DEFAULT 'sprout',
                nickname TEXT NOT NULL DEFAULT '轻律伙伴'
            )
            """.trimIndent()
        )
        createV4Tables(db)
        initDefaultGoals(db)
        initDefaultReminders(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("DROP TABLE IF EXISTS weights")
            db.execSQL("DROP TABLE IF EXISTS workouts")
            db.execSQL("DROP TABLE IF EXISTS meals")
            db.execSQL("DROP TABLE IF EXISTS water")
            db.execSQL("DROP TABLE IF EXISTS goals")
            onCreate(db)
            return
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE goals ADD COLUMN weight_unit TEXT NOT NULL DEFAULT 'KG'")
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE goals ADD COLUMN theme_mode TEXT NOT NULL DEFAULT 'SYSTEM'")
            db.execSQL("ALTER TABLE goals ADD COLUMN onboarding_done INTEGER NOT NULL DEFAULT 1")
            createV4Tables(db)
            initDefaultReminders(db)
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE goals ADD COLUMN avatar_id TEXT NOT NULL DEFAULT 'sprout'")
            db.execSQL("ALTER TABLE goals ADD COLUMN nickname TEXT NOT NULL DEFAULT '轻律伙伴'")
        }
    }

    private fun createV4Tables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_status (
                date TEXT PRIMARY KEY,
                body_fat REAL,
                waist_cm REAL,
                sleep_hours REAL,
                mood_tags TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS favorite_foods (
                name TEXT PRIMARY KEY,
                serving_desc TEXT NOT NULL DEFAULT '',
                meal_type TEXT NOT NULL,
                calories INTEGER NOT NULL,
                protein_g INTEGER NOT NULL DEFAULT 0,
                carbs_g INTEGER NOT NULL DEFAULT 0,
                fat_g INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reminders (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL,
                hour INTEGER NOT NULL,
                minute INTEGER NOT NULL,
                enabled INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    private fun initDefaultGoals(db: SQLiteDatabase) {
        db.insert("goals", null, ContentValues().apply {
            put("id", 1)
            put("height_cm", 170f)
            put("target_weight_kg", 60.0f)
            put("daily_calorie_target", 1800)
            put("daily_exercise_minutes_target", 30)
            put("daily_water_cups_target", 8)
            put("badge_char", "律")
            put("weight_unit", WeightUnit.KG.name)
            put("theme_mode", ThemeMode.SYSTEM.name)
            put("onboarding_done", 0)
            put("avatar_id", "sprout")
            put("nickname", "轻律伙伴")
        })
    }

    private fun initDefaultReminders(db: SQLiteDatabase) {
        HealthPresets.defaultReminders.forEach { r ->
            db.insertWithOnConflict(
                "reminders",
                null,
                ContentValues().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("subtitle", r.subtitle)
                    put("hour", r.hour)
                    put("minute", r.minute)
                    put("enabled", if (r.enabled) 1 else 0)
                },
                SQLiteDatabase.CONFLICT_IGNORE
            )
        }
    }

    companion object {
        private const val DATABASE_NAME = "qinglv_health.db"
        private const val DATABASE_VERSION = 5
    }
}
