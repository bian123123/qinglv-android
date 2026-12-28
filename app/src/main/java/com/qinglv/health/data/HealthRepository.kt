package com.qinglv.health.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject

class HealthRepository(context: Context) {
    internal val appContext = context.applicationContext
    internal val dbHelper = HealthDatabaseHelper(appContext)

    fun close() { dbHelper.close() }

    internal fun readJsonModels(table: String): List<JSONObject> {
        return dbHelper.readableDatabase.rawQuery("SELECT json FROM $table ORDER BY rowid ASC", null).use { c ->
            buildList { while (c.moveToNext()) add(JSONObject(c.getString(0))) }
        }
    }

    internal fun saveJsonModel(table: String, id: String, json: JSONObject): Boolean =
        dbHelper.writableDatabase.insertWithOnConflict(
            table, null, ContentValues().apply { put("id", id); put("json", json.toString()) },
            SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L

}
