# Android Input Agent v0.2.0 — PC Build Report

Date: **December 17, 2026** (~12:32–12:41 p.m. ET)
Build machine: Jon's desktop **DESKTOP-1PKQL8D**, inside `D:\Muse Sandbox`
Toolchain (same as the v0.1.0 build): Temurin JDK 17.0.21.1+2, Gradle 8.7,
Android SDK platform 34 + build-tools 34.0.0
(`D:\Muse Sandbox\tools\android-sdk`).
Source built: `D:\Muse Sandbox\projects\android-input-agent`
(copy of `~/workspace/phone-controller/android-input-agent/`).
Build log on the PC: `D:\Muse Sandbox\staging\input-agent-build\build.log`.
The desktop Firefox live call was not touched; no visible console windows
were opened (build ran as a hidden scheduled task, since removed).

## Build outcome — SUCCESS (after one real bug fix)

First run: the v0.2.0 code **compiled**, but 1 of 39 unit tests failed and
Gradle stopped before packaging:

- `VolumeMathTest > index to percent round trip` FAILED.
- Root cause: a regression introduced in the v0.2.0 scaffold —
  `VolumeMath.percentForIndex()` in `CommandParser.kt` clamped its result
  to `0..maxIndex` instead of `0..100` (the v0.1.0 code had `0..100`).
  E.g. `percentForIndex(15, 15)` returned 15 instead of 100.
- Fix: one line, `.coerceIn(0, maxIndex)` → `.coerceIn(0, 100)`, applied
  both on the PC copy and in the workspace source
  (`~/workspace/phone-controller/android-input-agent/`), so the fix is
  carried in the source of truth.

Second run: **BUILD SUCCESSFUL** — `testDebugUnitTest assembleDebug
assembleRelease` all green.

## Unit test results — 39/39 PASS

| Suite | Tests | Failures | Errors |
|---|---|---|---|
| CommandParserTest (v0.1 carried over) | 15 | 0 | 0 |
| InputAgentTest (new in v0.2) | 20 | 0 | 0 |
| VolumeMathTest | 4 | 0 | 0 |

(Note: BUILD-STATUS.md estimated 21 new InputAgentTest tests; the suite as
written contains 20. Reported as measured.)

## APK verification (aapt + apksigner, build-tools 34.0.0)

- Package: `com.jupitaltech.phonecontroller`
- versionName **0.2.0**, versionCode **2**, minSdk 26, targetSdk 34
- Debug APK: **5,660,912 bytes**, signature verifies — Android Debug
  certificate (same debug signing as v0.1.0, so it can upgrade the
  BlueStacks install in place; on the real phone it's a fresh install)
- Release APK also built: `app-release-unsigned.apk`, 4,619,807 bytes —
  **unsigned**, not staged for the phone (the signed debug APK is the one
  to install).

## Where the APK is (three copies, all 5,660,912 bytes)

1. **On Jon's phone (primary, via USB/MTP — copied Dec 17 ~12:44 p.m.):**
   the phone showed up on the PC as `moto g - 2026` (MTP, File transfer).
   Copy **succeeded** and was verified by reading the folder back:
   - On-phone path: **Internal shared storage → Download →
     `PhoneController-0.2.0-debug.apk`** (size on phone: 5,660,912 bytes,
     exact match). Nothing was installed — the file is just sitting in
     Download.
2. **Google Drive (backup route):** `H:\My Drive\PhoneController-0.2.0-debug.apk`
   on the desktop's synced Drive folder (uploads to Jon's Google Drive;
   on the phone it appears in the Drive app under the same name).
3. **Desktop:** `D:\Muse Sandbox\output\PhoneController-0.2.0-debug.apk`
   (build output also remains under
   `D:\Muse Sandbox\projects\android-input-agent\app\build\outputs\apk\`).

Heat during the build: GPU 33–34 °C the whole run (ceiling 72 °C) — no
thermal concern. Nothing was pushed to GitHub.

## Jon's install + Accessibility-grant steps (plain language)

Do these on the phone, in order. About two minutes.

1. Open the **Files** app (or **Downloads**) and tap
   **PhoneController-0.2.0-debug.apk** in the Download folder.
2. If Android asks, allow **"Install unknown apps"** for the Files app,
   then tap **Install**.
3. Open **Phone Controller**. The language picker appears — tap your
   language.
4. Tap **Open Accessibility Settings** in the app. In Settings go to
   **Installed apps** → **Phone Controller** → turn the switch **on** →
   tap **Allow** on Android's "full control" warning.
   (Important: after this, do **not** force-stop the app — Android marks
   the service "malfunctioning" until it's toggled off and on again.)
5. Still in Settings: **Apps → Phone Controller → Battery →
   Unrestricted** (so Android doesn't kill the controller in the
   background). When the app asks for notification permission, allow it —
   the STOP button lives in that notification.
6. Back in the app, the status line should read
   **"Accessibility service: ON."** That's the grant done.

After that, the remaining setup is channel configuration (GitHub token
typed on the phone only; tailnet endpoint + owner secret) — that part is
done together with Muse, not part of this install. Note the honest
limit from BUILD-STATUS.md: the **tailnet server endpoint does not exist
yet**, so until it's built, commands can only arrive via the GitHub
channel. The STOP kill switch (red banner + notification) works
regardless.

© 2026 Jupital Technologies.
