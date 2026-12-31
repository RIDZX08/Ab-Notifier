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
