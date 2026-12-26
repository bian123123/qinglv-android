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
                weight_unit TEXT NOT NULL DEFAULT 'KG'
            )
            """.trimIndent()
        )

        initDefaultGoals(db)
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
        })
    }

    companion object {
        private const val DATABASE_NAME = "qinglv_health.db"
        private const val DATABASE_VERSION = 3
    }
}
