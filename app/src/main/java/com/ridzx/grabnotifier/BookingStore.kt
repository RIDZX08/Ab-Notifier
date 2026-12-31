package com.ridzx.grabnotifier

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BookingRecord(val timestamp: Long, val text: String, val test: Boolean = false)

object BookingStore {
    private const val PREFS = "booking_history"
    private const val KEY = "records"
    private const val LIMIT = 500

    @Synchronized fun add(context: Context, text: String, test: Boolean = false) {
        val records = readAll(context).toMutableList()
        records.add(0, BookingRecord(System.currentTimeMillis(), text, test))
        save(context, records.take(LIMIT))
    }

    @Synchronized fun readAll(context: Context): List<BookingRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                BookingRecord(item.optLong("timestamp"), item.optString("text"), item.optBoolean("test"))
            }
        } catch (_: Exception) {
            raw.lines().filter { it.isNotBlank() }.map { BookingRecord(0L, it) }
        }
    }

    @Synchronized fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    fun exportCsv(context: Context): String {
        val rows = readAll(context)
        return buildString {
            appendLine("timestamp,type,message")
            rows.forEach { record ->
                val date = if (record.timestamp > 0) SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(record.timestamp)) else ""
                append(date.csv()).append(',').append(if (record.test) "TEST" else "GRAB").append(',').append(record.text.csv()).appendLine()
            }
        }
    }

    fun backupJson(context: Context): String {
        val array = JSONArray()
        readAll(context).forEach { record ->
            array.put(JSONObject().put("timestamp", record.timestamp).put("text", record.text).put("test", record.test))
        }
        return JSONObject().put("format", "RIDZX_AB_NOTIFIER_BACKUP_V1").put("records", array).toString()
    }

    @Synchronized fun restoreJson(context: Context, json: String): Int {
        val root = JSONObject(json)
        require(root.optString("format") == "RIDZX_AB_NOTIFIER_BACKUP_V1") { "Format backup tidak sah" }
        val array = root.getJSONArray("records")
        val restored = (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            BookingRecord(item.optLong("timestamp"), item.optString("text"), item.optBoolean("test"))
        }.take(LIMIT)
        save(context, restored)
        return restored.size
    }

    private fun save(context: Context, records: List<BookingRecord>) {
        val array = JSONArray()
        records.forEach { array.put(JSONObject().put("timestamp", it.timestamp).put("text", it.text).put("test", it.test)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    private fun String.csv(): String = "\"" + replace("\"", "\"\"") + "\""
}
