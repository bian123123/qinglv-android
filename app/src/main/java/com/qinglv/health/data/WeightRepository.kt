package com.qinglv.health.data

import android.content.ContentValues

fun HealthRepository.getAllWeights(): List<WeightEntry> {
    val list = mutableListOf<WeightEntry>()
    dbHelper.readableDatabase.rawQuery(
        "SELECT id, date, weight_kg, note, created_at FROM weights ORDER BY date ASC, created_at ASC",
        null
    ).use { c ->
        while (c.moveToNext()) {
            list += WeightEntry(
                id = c.getLong(0),
                date = c.getString(1),
                weightKg = c.getFloat(2),
                note = c.getString(3),
                createdAt = c.getLong(4)
            )
        }
    }
    return list
}

fun HealthRepository.getWeightsByDate(date: String): List<WeightEntry> {
    val list = mutableListOf<WeightEntry>()
    dbHelper.readableDatabase.rawQuery(
        "SELECT id, date, weight_kg, note, created_at FROM weights WHERE date = ? ORDER BY created_at DESC",
        arrayOf(date)
    ).use { c ->
        while (c.moveToNext()) {
            list += WeightEntry(
                id = c.getLong(0),
                date = c.getString(1),
                weightKg = c.getFloat(2),
                note = c.getString(3),
                createdAt = c.getLong(4)
            )
        }
    }
    return list
}

fun HealthRepository.addWeight(date: String, weightKg: Float, note: String, createdAt: Long = System.currentTimeMillis()): Long {
    val values = ContentValues().apply {
        put("date", date)
        put("weight_kg", weightKg)
        put("note", note.trim())
        put("created_at", createdAt)
    }
    return dbHelper.writableDatabase.insert("weights", null, values)
}

fun HealthRepository.updateWeight(id: Long, weightKg: Float, note: String) {
    val values = ContentValues().apply {
        put("weight_kg", weightKg)
        put("note", note.trim())
    }
    dbHelper.writableDatabase.update("weights", values, "id = ?", arrayOf(id.toString()))
}

fun HealthRepository.deleteWeight(id: Long) {
    dbHelper.writableDatabase.delete("weights", "id = ?", arrayOf(id.toString()))
}
