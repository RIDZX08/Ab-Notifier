# RIDZX GRAB ADVANCE BOOKING NOTIFIER

Android app that watches user-authorized Grab Driver notifications and alerts when an advance/scheduled booking notification is detected.

## Features
- Android Notification Listener (user must grant Notification Access)
- Detect advance-booking keywords from Grab Driver notifications
- Sound, vibration and optional text-to-speech alert
- Local notification history (stored on device)
- Dark green dashboard

## Important
This app only reads notifications that Android exposes after the user explicitly grants Notification Access. It does not access Grab accounts, automate booking acceptance, or guarantee detection when Grab does not post a notification. Detection keywords may need tuning against real, redacted Grab Driver notification examples.

## Build
Open this project in Android Studio or use the GitHub Actions workflow to build the debug APK.


## RIDZX AB-Notifier PRO 1.2.0

- Advance Booking notification matching (English and Malay phrases).
- Notification history with search and up to 500 saved records.
- CSV export and JSON backup/restore.
- Sound, vibration, voice, repeat-alert and quiet-hour settings.
- Dashboard counters and permission diagnostics.
- Test Detection mode adds a clearly labelled test record; it does not generate a real Grab notification.

### Important limitations

Detection only works when Android exposes the notification and the Grab Driver package identifier matches `com.grabtaxi.driver2`. Verify this on the target phone with a real, redacted Advance Booking notification. Android battery/background restrictions may affect delivery. The app does not access Grab backend data and does not auto-accept bookings.
