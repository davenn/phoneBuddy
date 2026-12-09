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

Needs the Android SDK (platform 36). Locally, release builds are signed with
the debug key.

## Releases

`.github/workflows/build.yml` builds a signed APK and app bundle on every push,
numbering each with the run number. On the default branch it also uploads the
bundle to Google Play's **internal testing** track, so an installed copy
updates itself through the Play Store.

Signing uses an upload key kept only in GitHub secrets (`SIGNING_KEYSTORE_B64`,
`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`); Play App Signing holds the real
app key, so a lost upload key can be reset from the Play Console. Publishing
needs `PLAY_SERVICE_ACCOUNT_JSON`, and is skipped until it is set.

Play's very first upload of an app has to be made by hand in the Play Console;
the workflow takes over from the second.

The guard is an accessibility service in an app that is not an accessibility
tool, so Play requires the in-app disclosure (`ControlActivity.disclose()`)
and an accessibility declaration in the Play Console. Keep the two in step.

## Install

1. Copy the APK to the phone and open it; allow installing from that source.
2. Open Minimal, long-press the time, and follow the setup screen:
   make it the home screen, then turn on "Minimal guard" in Accessibility.
   Android 13+ calls that a restricted setting for sideloaded apps: in
   Settings > Apps > Minimal, tap the three dots and choose
   "Allow restricted settings" first.
3. Enter the glucose token.
