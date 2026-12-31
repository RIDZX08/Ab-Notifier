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
import java.util.Locale

class GrabNotificationListener : NotificationListenerService() {
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != GRAB_DRIVER_PACKAGE) return
        val extras = sbn.notification.extras
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.joinToString(" ") { it.toString() }.orEmpty()
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = listOf(
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty(),
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
            textLines
        ).filter { it.isNotBlank() }.joinToString(" ")
        val combined = "$title $body".trim()
        if (combined.isBlank() || !isAdvanceBooking(combined)) return
        if (isDuplicate(combined, sbn.postTime)) return
        BookingStore.add(applicationContext, combined)
        playAlert()
    }

    private fun isAdvanceBooking(text: String): Boolean {
        val normalized = text.lowercase(Locale.ROOT)
        return ADVANCE_TERMS.any { normalized.contains(it) }
    }

    private fun isDuplicate(text: String, postedAt: Long): Boolean {
        val prefs = getSharedPreferences("booking_dedupe", Context.MODE_PRIVATE)
        val fingerprint = text.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim().hashCode().toString()
        val previousFingerprint = prefs.getString("last_fingerprint", null)
        val previousTime = prefs.getLong("last_time", 0L)
        if (fingerprint == previousFingerprint && kotlin.math.abs(postedAt - previousTime) < DEDUPE_WINDOW_MS) return true
        prefs.edit().putString("last_fingerprint", fingerprint).putLong("last_time", postedAt).apply()
        return false
    }

    private fun playAlert() {
        val prefs = getSharedPreferences("notifier_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("sound_enabled", true)) {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 700)
                handler.postDelayed({ tone.release() }, 900)
            } catch (_: Exception) { }
        }
        if (prefs.getBoolean("vibration_enabled", true)) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= 31) {
                    getSystemService(VibratorManager::class.java).defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
                else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(500)
                }
            } catch (_: Exception) { }
        }
        if (prefs.getBoolean("voice_enabled", true)) {
            tts?.speak("Advance booking detected", TextToSpeech.QUEUE_FLUSH, null, "advance-booking")
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    companion object {
        private const val GRAB_DRIVER_PACKAGE = "com.grabtaxi.driver2"
        private const val DEDUPE_WINDOW_MS = 30_000L
        private val ADVANCE_TERMS = listOf(
            "advance booking", "advance bookings", "scheduled booking",
            "scheduled ride", "pre-book", "prebook", "reservation", "booked for",
            "tempahan berjadual", "tempahan awal", "tempahan dijadualkan"
        )
    }
}
