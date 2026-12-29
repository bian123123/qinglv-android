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
                nickname TEXT NOT NULL DEFAULT '轻律伙伴',
                haptics_enabled INTEGER NOT NULL DEFAULT 1,
                gender TEXT NOT NULL DEFAULT 'UNSPECIFIED',
                birth_year INTEGER,
                activity_level TEXT NOT NULL DEFAULT 'LIGHT',
                water_cup_ml INTEGER NOT NULL DEFAULT 250,
                week_starts_on_monday INTEGER NOT NULL DEFAULT 1,
                default_home_tab TEXT NOT NULL DEFAULT 'TODAY',
                default_meal_mode TEXT NOT NULL DEFAULT 'AUTO',
                guided_valid_seconds INTEGER NOT NULL DEFAULT 15,
                default_guided_work_seconds INTEGER NOT NULL DEFAULT 40,
                default_guided_rest_seconds INTEGER NOT NULL DEFAULT 15,
                auto_save_guided INTEGER NOT NULL DEFAULT 1,
                guided_sound_enabled INTEGER NOT NULL DEFAULT 1,
                default_workout_category TEXT NOT NULL DEFAULT 'CARDIO',
                default_workout_minutes INTEGER NOT NULL DEFAULT 30,
                weight_default_note TEXT NOT NULL DEFAULT '晨起空腹称重',
                water_celebration_enabled INTEGER NOT NULL DEFAULT 1,
                water_goal_haptic_enabled INTEGER NOT NULL DEFAULT 1,
                day_start_hour INTEGER NOT NULL DEFAULT 0,
                return_to_today_on_open INTEGER NOT NULL DEFAULT 1,
                timeline_latest_first INTEGER NOT NULL DEFAULT 1,
                time_format_24h INTEGER NOT NULL DEFAULT 1,
                home_show_hero INTEGER NOT NULL DEFAULT 1,
                home_show_quick_records INTEGER NOT NULL DEFAULT 1,
                home_show_daily_status INTEGER NOT NULL DEFAULT 1,
                macro_preset TEXT NOT NULL DEFAULT 'BALANCED'
            )
            """.trimIndent()
        )
        createV4Tables(db)
        createV5Tables(db)
        initDefaultGoals(db)
        initDefaultReminders(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // The published v1 schema has the same health-record tables as v2. Never
        // reset the database just to remove old example entries or add settings.
        if (oldVersion < 3) {
            addColumnIfMissing(db, "goals", "weight_unit", "TEXT NOT NULL DEFAULT 'KG'")
        }
        if (oldVersion < 4) {
            addColumnIfMissing(db, "goals", "theme_mode", "TEXT NOT NULL DEFAULT 'SYSTEM'")
            addColumnIfMissing(db, "goals", "onboarding_done", "INTEGER NOT NULL DEFAULT 1")
            createV4Tables(db)
            initDefaultReminders(db)
        }
        if (oldVersion < 5) {
            createV5Tables(db)
            addColumnIfMissing(db, "goals", "avatar_id", "TEXT NOT NULL DEFAULT 'sprout'")
            addColumnIfMissing(db, "goals", "nickname", "TEXT NOT NULL DEFAULT '轻律伙伴'")
        }
        if (oldVersion < 6) {
            // Ensure both v5 tables and profile/haptics columns exist regardless of branch path
            createV5Tables(db)
            addColumnIfMissing(db, "goals", "avatar_id", "TEXT NOT NULL DEFAULT 'sprout'")
            addColumnIfMissing(db, "goals", "nickname", "TEXT NOT NULL DEFAULT '轻律伙伴'")
            addColumnIfMissing(db, "goals", "haptics_enabled", "INTEGER NOT NULL DEFAULT 1")
        }
        if (oldVersion < 7) {
            addColumnIfMissing(db, "goals", "gender", "TEXT NOT NULL DEFAULT 'UNSPECIFIED'")
            addColumnIfMissing(db, "goals", "birth_year", "INTEGER")
            addColumnIfMissing(db, "goals", "activity_level", "TEXT NOT NULL DEFAULT 'LIGHT'")
        }
        if (oldVersion < 8) {
            addColumnIfMissing(db, "goals", "water_cup_ml", "INTEGER NOT NULL DEFAULT 250")
            addColumnIfMissing(db, "goals", "week_starts_on_monday", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "default_home_tab", "TEXT NOT NULL DEFAULT 'TODAY'")
            addColumnIfMissing(db, "goals", "default_meal_mode", "TEXT NOT NULL DEFAULT 'AUTO'")
        }
        if (oldVersion < 9) {
            addColumnIfMissing(db, "goals", "guided_valid_seconds", "INTEGER NOT NULL DEFAULT 15")
            addColumnIfMissing(db, "goals", "default_guided_work_seconds", "INTEGER NOT NULL DEFAULT 40")
            addColumnIfMissing(db, "goals", "default_guided_rest_seconds", "INTEGER NOT NULL DEFAULT 15")
            addColumnIfMissing(db, "goals", "auto_save_guided", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "guided_sound_enabled", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "default_workout_category", "TEXT NOT NULL DEFAULT 'CARDIO'")
            addColumnIfMissing(db, "goals", "default_workout_minutes", "INTEGER NOT NULL DEFAULT 30")
            addColumnIfMissing(db, "goals", "weight_default_note", "TEXT NOT NULL DEFAULT '晨起空腹称重'")
            addColumnIfMissing(db, "goals", "water_celebration_enabled", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "water_goal_haptic_enabled", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "day_start_hour", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "goals", "return_to_today_on_open", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "timeline_latest_first", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "time_format_24h", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "home_show_hero", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "home_show_quick_records", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "home_show_daily_status", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "macro_preset", "TEXT NOT NULL DEFAULT 'BALANCED'")
        }
        if (oldVersion < 10) {
            // Repair intermediate v9 installs that may be missing later-added settings columns.
            addColumnIfMissing(db, "goals", "water_cup_ml", "INTEGER NOT NULL DEFAULT 250")
            addColumnIfMissing(db, "goals", "week_starts_on_monday", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "default_home_tab", "TEXT NOT NULL DEFAULT 'TODAY'")
            addColumnIfMissing(db, "goals", "default_meal_mode", "TEXT NOT NULL DEFAULT 'AUTO'")
            addColumnIfMissing(db, "goals", "guided_valid_seconds", "INTEGER NOT NULL DEFAULT 15")
            addColumnIfMissing(db, "goals", "default_guided_work_seconds", "INTEGER NOT NULL DEFAULT 40")
            addColumnIfMissing(db, "goals", "default_guided_rest_seconds", "INTEGER NOT NULL DEFAULT 15")
            addColumnIfMissing(db, "goals", "auto_save_guided", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "guided_sound_enabled", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "default_workout_category", "TEXT NOT NULL DEFAULT 'CARDIO'")
            addColumnIfMissing(db, "goals", "default_workout_minutes", "INTEGER NOT NULL DEFAULT 30")
            addColumnIfMissing(db, "goals", "weight_default_note", "TEXT NOT NULL DEFAULT '晨起空腹称重'")
            addColumnIfMissing(db, "goals", "water_celebration_enabled", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "water_goal_haptic_enabled", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "day_start_hour", "INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "goals", "return_to_today_on_open", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "timeline_latest_first", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "time_format_24h", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "home_show_hero", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "home_show_quick_records", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "home_show_daily_status", "INTEGER NOT NULL DEFAULT 1")
            addColumnIfMissing(db, "goals", "macro_preset", "TEXT NOT NULL DEFAULT 'BALANCED'")
        }
    }

    private fun addColumnIfMissing(db: SQLiteDatabase, table: String, name: String, type: String) {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            var found = false
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == name) found = true
            }
            found
        }
        if (!exists) db.execSQL("ALTER TABLE $table ADD COLUMN $name $type")
    }

    private fun createV5Tables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS custom_foods (id TEXT PRIMARY KEY, json TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS meal_combos (id TEXT PRIMARY KEY, json TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS workout_plans (id INTEGER PRIMARY KEY CHECK (id = 1), json TEXT NOT NULL)")
        // Date filtering and order become increasingly important with long histories.
        db.execSQL("CREATE INDEX IF NOT EXISTS weights_date_created ON weights(date, created_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS workouts_date_created ON workouts(date, created_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS meals_date_created ON meals(date, created_at)")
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
            put("haptics_enabled", 1)
            put("gender", Gender.UNSPECIFIED.name)
            putNull("birth_year")
            put("activity_level", ActivityLevel.LIGHT.name)
            put("water_cup_ml", 250)
            put("week_starts_on_monday", 1)
            put("default_home_tab", HomeTabPreference.TODAY.name)
            put("default_meal_mode", MealDefaultMode.AUTO.name)
            put("guided_valid_seconds", 15)
            put("default_guided_work_seconds", 40)
            put("default_guided_rest_seconds", 15)
            put("auto_save_guided", 1)
            put("guided_sound_enabled", 1)
            put("default_workout_category", WorkoutCategory.CARDIO.name)
            put("default_workout_minutes", 30)
            put("weight_default_note", "晨起空腹称重")
            put("water_celebration_enabled", 1)
            put("water_goal_haptic_enabled", 1)
            put("day_start_hour", 0)
            put("return_to_today_on_open", 1)
            put("timeline_latest_first", 1)
            put("time_format_24h", 1)
            put("home_show_hero", 1)
            put("home_show_quick_records", 1)
            put("home_show_daily_status", 1)
            put("macro_preset", MacroRatioPreset.BALANCED.name)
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
        private const val DATABASE_VERSION = 10
    }
}
