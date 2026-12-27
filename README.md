# DayTask – Personal Assistant & Smart Reminder Android App

**DayTask** is a 100% offline, native Android personal assistant, monthly calendar, task manager, and smart reminder alarm application built with **Kotlin**, **Jetpack Compose (Material Design 3)**, **Room Database**, **DataStore Preferences**, **AlarmManager**, and **NotificationManager**.

No internet connection, Firebase project, account sign-in, or paid API keys are required.

---

## Key Features

- **Dashboard**: DayTask emblem, live ticking digital clock (12h/24h toggle), today's date, KPI counters (Today / Upcoming / Done), permission health banner, Today's Scheduled Tasks, Upcoming Reminders preview, and quick shortcuts.
- **Monthly Calendar**: Month navigation, Today jump button, color-coded dot indicators (scheduled, overdue, completed), selected-date task agenda, and direct task creation for any chosen date.
- **Add / Edit Task**: Title, description, Material 3 Date & Time pickers, priority levels (Low / Normal / High), reminder toggle, 5 offline bundled reminder chimes with live short audio preview, and repeating schedules (Once, Daily, Weekly, Monthly, Yearly, Custom Days).
- **Task Details**: Status badge, live countdown, full schedule metadata, sound preview, quick snooze buttons (5m / 10m / 15m), Mark Completed / Reopen, Edit, and Delete with confirmation.
- **Upcoming & Search**: Live search across titles and descriptions, filter chips (All Active, Overdue, Today, Future), and chronological grouping.
- **Completed Tasks**: Progress banner, search filter, one-tap Reopen (reschedules future reminders), Delete, and Clear All Completed.
- **Background Alarm Engine**:
  - Uses `AlarmManager.setExactAndAllowWhileIdle()` with safe fallback when exact alarm permission is denied.
  - Works in the background, when the app is closed, while using other apps, and on the lock screen (subject to Android battery/DND settings).
  - Separate high-importance `NotificationChannel` per reminder sound for reliable audible alerts.
  - Short, pleasant synthesized `.wav` tones (never continuous looping alarms).
  - Expanded notification exposes **all 5 actions**: *View Task*, *Done*, *Snooze 5m*, *Snooze 10m*, and *Snooze 15m*.
  - Automatically cancels future alarms when tasks are completed or deleted.
  - Reschedules all pending reminders on device reboot, app update, clock change, and timezone change (`BootAndTimeReceiver`).
- **Permissions & Reliability Guide**: Live checks and direct system settings launchers for Notifications (`POST_NOTIFICATIONS`), Exact Alarms (`SCHEDULE_EXACT_ALARM`), and Battery Optimization, plus OEM-specific tips (Samsung, Xiaomi, OnePlus/Oppo/Realme, Huawei) and a 3-second Test Reminder trigger.
- **Settings**: Light / Dark / System theme, 12h / 24h clock format, default reminder sound & preview, default snooze duration, test reminder notification, and manual alarm reschedule.

---

## Requirements

- **Android Studio**: Ladybug / Meerkat or newer (supporting AGP 9.x and JDK 17+)
- **JDK**: Java 17 (`sourceCompatibility` & `targetCompatibility` set to `JavaVersion.VERSION_17`)
- **Minimum Android Version**: Android 8.0 Oreo (`minSdk = 26`)
- **Permissions**:
  - `POST_NOTIFICATIONS` (Android 13+ runtime permission)
  - `SCHEDULE_EXACT_ALARM` (Android 12+ exact alarm access)
  - `RECEIVE_BOOT_COMPLETED` (reschedule reminders after reboot)
  - `VIBRATE` (notification vibration)
  - *Deliberately omits `INTERNET` permission.*

---

## Build a Debug APK in Android Studio

1. Open **Android Studio** and select **Open**.
2. Choose the root folder of this project (`DayTask`) and wait for Gradle Sync to finish.
3. Verify Gradle JDK is set to **JDK 17** (or newer compatible):
   - *Settings / Preferences → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK*.
4. In the top menu, click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Once the build succeeds, click **locate** or navigate to:

   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

### Build via Command Line (Gradle Wrapper)

```bash
./gradlew assembleDebug
```

The installable debug APK will be created at:

```
app/build/outputs/apk/debug/app-debug.apk
```

---

## Reliability Notes

Android can suppress notification sound or delay exact triggers when:
- The device is muted or Do Not Disturb blocks reminders.
- Notifications or Exact Alarms permissions are denied.
- The user manually force-stops the app from system settings.
- Aggressive OEM battery savers restrict background alarms.

Open **Settings → Notification & Alarm Guide** inside DayTask to check live status and run a 3-second Test Reminder.
