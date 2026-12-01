# 365D — The Better Me Project

A private 365-day habit, activity, and reflection tracker. The project has a browser edition and a native Android edition.

## Native Android app

The native app is in the `native/android-kotlin` branch.

- Kotlin + Jetpack Compose interface
- Room / SQLite database stored locally in the app's private storage
- Daily check-ins for walking, gentle movement, outdoor time, and a steady sleep routine
- Up to eight habits, including custom habits
- Activity log with duration
- Rest-day marking and daily reflection notes
- Calendar history and progress totals
- Editable project start date
- JSON backup export and restore using Android's document picker
- No account, analytics service, or app server required

### Build

The GitHub Actions workflow builds a debug APK. Open the Actions tab, select a successful **Build Android APK** run, and download the `365D-debug-apk` artifact. Extract the ZIP and install the APK on an Android device.

Requirements for local builds: JDK 17 and Android SDK 35.

## Browser edition

The browser edition is in the repository's web app source and can be run with Node.js 20 or newer:

```bash
npm install
npm run dev
npm run build
```

It includes daily check-ins, custom habits, activity logs, rest days, notes, a calendar, and JSON backup/restore. Browser data stays in local storage and can be cleared by the browser or Android app.

## Backup and privacy

The native app stores entries in its private on-device Room database. It does not upload entries to a server. Use **Settings → Export backup** to save a JSON file somewhere safe. **Restore backup replaces the current native app data**, so export the current data before restoring another file.

A backup contains habit names, activity records, dates, notes, and the project start date. Treat it as private.

## Project principles

- Consistency matters more than streaks.
- Rest days are valid.
- Activity should be comfortable and appropriate for the person doing it.
- The tracker is a reflection tool, not a medical or fitness assessment.
