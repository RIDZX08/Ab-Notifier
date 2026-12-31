package com.ridzx.grabnotifier

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BookingStore {
    private const val PREFS = "booking_history"
    private const val KEY = "items"

    fun add(context: Context, text: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val updated = (listOf("$stamp  •  $text") + readAll(context)).take(100)
        prefs.edit().putString(KEY, updated.joinToString("\n")).apply()
    }

    fun readAll(context: Context? = null): List<String> {
        if (context == null) return emptyList()
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }
    }
}
