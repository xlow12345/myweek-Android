# TEMPO for Android

TEMPO is a personal life organizer packaged as an Android WebView app. It combines planning, tasks, habits, focus sessions, activity tracking and reminders.

## Build
GitHub Actions builds a debug APK on every push to main/master. Open **Actions → Build TEMPO APK**, then download the **tempo-apk** artifact after the run succeeds.

The app stores schedule data and habits locally on the device.

Build workflow updated to install Android SDK packages directly before compiling.

APK workflow trigger refresh.


## Release 1.3.0

The 1.3.0 release introduces a refreshed navigation system, focus timer, and weekly insights dashboard.


## Release 1.3.1

Fixes week calendar rendering and the week navigation view.


## Release 1.3.2

Improves the weekly date selector with a clear single-day selection state, a shortcut to today, and weekday-preserving week navigation.


## Release 1.4.0

A complete visual refresh with animated transitions, a refined dark interface, redesigned planner cards and activity priority levels. Existing local schedule data and habits remain compatible.


## Release 1.5.0

Smart Reminders schedule native Android notifications for future activities, with an acknowledgement action, five-minute repeat notifications, a five-minute snooze, and restoration after device reboot. Android 13+ notification permission is required. Devices without exact-alarm access use Android's inexact alarm fallback.


## Release 1.5.1

- Requests Android exact-alarm access so scheduled reminders can fire close to the selected minute instead of relying on delayed inexact alarms.
- If exact-alarm access is denied, reminders use Android's inexact fallback and may be delayed by the system.


## Release 1.6.0

- Adds native Android step counting using the hardware step-counter sensor, with step-detector fallback where needed.
- Keeps step totals while the app is in the background through a health foreground service and attempts to restore tracking after reboot.
- Adds daily goal, progress, estimated distance and energy, and a seven-day history view.
- Requests Android physical-activity permission, shows a retry action if permission is denied, and sequences notification and activity permission prompts. Distance and energy values are estimates, not medical measurements.


## Release 1.6.1

- Improves step sensor compatibility by supporting both Android's cumulative step-counter sensor and event-based step-detector sensor.
- Sequences notification and physical-activity permission requests to avoid overlapping Android dialogs.
- Adds an in-app permission retry action and clearly distinguishes missing hardware from missing permission.

- Checks permission and hardware availability before restoring the step-tracking service after reboot.

- Aligns the in-app version checker with the native Android 1.6.1 build number.


## Release 1.6.2

- Improves hardware step-counter handling by persisting a cumulative sensor baseline and detecting device reboot sessions.
- Avoids mixing cumulative sensor values across reboots, which could create large incorrect jumps.
- Uses the cumulative hardware step-counter as the preferred source; uses the one-event-per-step detector only when the cumulative counter is unavailable.
- Requests unbatched sensor delivery and updates the daily total from sensor deltas.


## Release 1.6.3

- Refreshes the step counter immediately when Android's hardware sensor reports new steps, instead of waiting for the screen's polling interval.
- Synchronizes the step display when the app returns to the foreground and keeps a one-second foreground refresh as a fallback.


## Release 1.7.0

- Adds fully customizable daily and weekly step targets, plus a configurable active-days-per-week target.
- Adds weekly progress, a current goal streak, and daily/weekly achievement milestones.
- Migrates the existing daily step goal automatically, preserving the user's current preference.
- Keeps goal settings separate from sensor readings; changing targets never changes recorded step counts.

- Release build: `1.7.0` (`versionCode 15`).


## Release 1.7.1

- Fixes saving custom step goals by guarding a stale reference to the removed goal label.
- Keeps weekly progress visible even when the percentage is below one percent.


## Release 1.8.0

- Replaces purple-tinted backgrounds and surfaces with a true black interface and neutral dark-gray cards.
- Keeps the selected accent color configurable in Settings and applies it to active states, progress, controls, and highlights.
- Uses black Android status-bar theme color.


## Release 1.8.1

- Adds a spring-like active-tab animation, animated icon pop, accent glow and active indicator to bottom navigation.
- Adds a short fade, lift and blur transition when switching app sections.
- Respects the Android reduced-motion accessibility preference.


## Release 1.9.0

- Rebrands the Android app as TEMPO while keeping the existing application ID and local storage keys, so existing installations can update without losing planner and habit data.
- Introduces a redesigned near-black interface with configurable accent color, light appearance, floating navigation and a central quick-add menu.
- Adds task management with categories, priorities, deadlines, filters, sorting and optional native reminders.
- Adds personal goals with editable progress, editable habits with frequency settings and streaks, and configurable focus/break sessions with local history.
- Adds multi-day activity creation for the selected week and expanded weekly/monthly reports.
- Keeps native step counts sourced from Android sensors. No sample step totals are inserted.
