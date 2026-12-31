package com.ridzx.grabnotifier

import android.app.Notification
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Calendar
import java.util.Locale

class GrabNotificationListener : NotificationListenerService() {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
            if (ttsReady) {
                val preferred = tts?.setLanguage(Locale.getDefault())
                if (preferred == TextToSpeech.LANG_MISSING_DATA || preferred == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != GRAB_DRIVER_PACKAGE) return
        val extras = sbn.notification.extras
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString(" ") { it.toString() }.orEmpty()
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = listOf(
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty(),
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
            textLines
        ).filter { it.isNotBlank() }.joinToString(" ")
        val combined = "$title $body".trim()
        if (combined.isBlank() || !BookingMatcher.isAdvanceBooking(combined)) return
        if (isDuplicate(combined, sbn.postTime)) return
        BookingStore.add(applicationContext, combined)
        if (!isQuietHours()) playAlert()
    }

    private fun isDuplicate(text: String, postedAt: Long): Boolean {
        val prefs = getSharedPreferences("booking_dedupe", Context.MODE_PRIVATE)
        val fingerprint = BookingMatcher.fingerprint(text).hashCode().toString()
        val key = "seen_$fingerprint"
        val previousTime = prefs.getLong(key, 0L)
        if (kotlin.math.abs(postedAt - previousTime) < DEDUPE_WINDOW_MS) return true
        prefs.edit().putLong(key, postedAt).apply()
        return false
    }

    private fun isQuietHours(): Boolean {
        val prefs = getSharedPreferences("notifier_settings", Context.MODE_PRIVATE)
        val start = parseMinutes(prefs.getString("quiet_start", "23:00")) ?: return false
        val end = parseMinutes(prefs.getString("quiet_end", "07:00")) ?: return false
        if (start == end) return false
        val now = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
        return if (start < end) now in start until end else now >= start || now < end
    }

    private fun parseMinutes(value: String?): Int? {
        val parts = value?.split(":") ?: return null
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private fun playAlert() {
        val prefs = getSharedPreferences("notifier_settings", Context.MODE_PRIVATE)
        val repeats = prefs.getInt("repeat_count", 1).coerceIn(1, 5)
        repeat(repeats) { index ->
            val delay = index * 1100L
            if (prefs.getBoolean("sound_enabled", true)) {
                handler.postDelayed({
                    try {
                        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 650)
                        handler.postDelayed({ tone.release() }, 850)
                    } catch (_: Exception) { }
                }, delay)
            }
            if (prefs.getBoolean("vibration_enabled", true)) {
                handler.postDelayed({ vibrate() }, delay)
            }
        }
        if (prefs.getBoolean("voice_enabled", true)) {
            handler.postDelayed({
                if (ttsReady) tts?.speak("Tempahan awal dikesan", TextToSpeech.QUEUE_FLUSH, null, "advance-booking")
            }, (repeats - 1) * 1100L)
        }
    }

    private fun vibrate() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator
            else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
            else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(450)
            }
        } catch (_: Exception) { }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
        super.onDestroy()
    }

    companion object {
        private const val GRAB_DRIVER_PACKAGE = "com.grabtaxi.driver2"
        private const val DEDUPE_WINDOW_MS = 30_000L
    }
}
