package com.ridzx.grabnotifier

import android.app.Notification
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

class GrabNotificationListener : NotificationListenerService() {
    private var tts: TextToSpeech? = null

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != GRAB_DRIVER_PACKAGE) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val combined = "$title $body".trim()
        if (combined.isBlank() || !isAdvanceBooking(combined)) return

        BookingStore.add(applicationContext, combined)
        playAlert()
    }

    private fun isAdvanceBooking(text: String): Boolean {
        val normalized = text.lowercase(Locale.ROOT)
        return ADVANCE_TERMS.any { normalized.contains(it) }
    }

    private fun playAlert() {
        try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90).startTone(ToneGenerator.TONE_PROP_BEEP2, 700)
            val vibrator = if (Build.VERSION.SDK_INT >= 31) {
                getSystemService(VibratorManager::class.java).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
            else @Suppress("DEPRECATION") vibrator.vibrate(500)
            tts?.speak("Advance booking detected", TextToSpeech.QUEUE_FLUSH, null, "advance-booking")
        } catch (_: Exception) { }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    companion object {
        // Verify this package against the installed Grab Driver app on the target phone.
        private const val GRAB_DRIVER_PACKAGE = "com.grabtaxi.driver2"
        private val ADVANCE_TERMS = listOf(
            "advance booking", "advance bookings", "scheduled booking",
            "scheduled ride", "pre-book", "prebook", "reservation", "booked for"
        )
    }
}
