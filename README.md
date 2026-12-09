# Minimal

An Android home screen that turns a phone into a minimalist one: the time, the
date, a glucose reading, and a few apps as plain words. Everything else is
hidden, and a guard keeps it hidden.

## How it works

- **HomeActivity** is the launcher. Long-press the time to reach the control screen.
- **GuardService** is an accessibility service. When any window comes to the
  front it checks which app owns it, and sends anything not allowed back home.
  That closes every back door at once: notifications, recents, links, the
  share sheet, Settings and the Play Store. It reads only the package name of
  the front window, nothing on screen.
- **ControlActivity** is the way out. While locked: type a sentence, and the
  whole phone opens for 15 minutes. An optional wait before the sentence
  (1, 5 or 10 minutes) and the open time are set on the settings screen. While
  unlocked (or before the guard is on) it is the settings screen: home apps,
  allowed apps, glucose token, all apps.

Always allowed, whatever the settings: calls and emergency calls, the
keyboard, permission and share dialogs, the photo picker, and Google sign-in
dialogs. See `Allow.kt`.

The glucose line reads `bg_latest` from davenn.com with the `X-BG-Token` read
token, entered on the phone and never committed. Older than 15 minutes, it is
shown dimmed as stale.

## Escape hatches

The unlock flow is the intended one. If the phone ever gets stuck, rebooting
into safe mode (hold the power-off button on the power menu) turns off every
third-party accessibility service, the guard included.

## Build

No dependencies beyond the Android framework.

```
./gradlew assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
```

Needs the Android SDK (platform 36). The GitHub Actions workflow builds the
APK on every push and attaches it to the run.

## Install

1. Copy the APK to the phone and open it; allow installing from that source.
2. Open Minimal, long-press the time, and follow the setup screen:
   make it the home screen, then turn on "Minimal guard" in Accessibility.
   Android 13+ calls that a restricted setting for sideloaded apps: in
   Settings > Apps > Minimal, tap the three dots and choose
   "Allow restricted settings" first.
3. Enter the glucose token.
