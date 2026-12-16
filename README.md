# Phone Controller for Android

A hands-free companion app by **Jupital Technologies**. While driving,
Jon asks his assistant (Muse / Jennifer) by voice to do things on his
phone — flip between apps, get back to the navigation screen, turn
Bluetooth on or off, raise or lower the volume — without touching the
phone. This app is the hands that carry those commands out.

The Muse phone link can't do any of that (its 43 commands include no
app-switching, Bluetooth, media-volume, or navigation control — verified
Dec 14, 2026). Phone Controller fills exactly that gap.

## How it works

1. **Command channel** — a private GitHub repo
   (`jupitaltech/phone-controller-channel`) holds two small files under
   `phone-controller/`:
   - `command.json` — the latest command, written by Muse.
   - `status.json` — the result, written back by this app after it acts.
2. The app's foreground service polls `command.json` every few seconds
   (default 5, adjustable). A command runs **exactly once** — its `id` is
   remembered — and the outcome is written to `status.json`, so Muse
   only confirms success after the phone itself reports it.
3. Commands:
   | cmd | fields | does |
   |---|---|---|
   | `volume` | `dir`: `up`/`down`, or `level`: 0–100 | media volume (AudioManager) |
   | `launch` | `app`: name, or `package`: package id | opens an installed app; `maps`/`navigation` opens Google Maps |
   | `global` | `action`: `home`/`back`/`recents`/`quick_settings`/`notifications` | accessibility global action |
   | `bluetooth` | `state`: `on`/`off`/`toggle` | opens Quick Settings and taps the Bluetooth tile, then reads the real Bluetooth state back |
   | `navigate` | `to`: place or address | starts Google Maps navigation (`google.navigation` intent) |
4. Parsing is strict: malformed JSON, a missing `id`, or an unknown
   command is ignored. The app never acts on its own — only on a
   well-formed command from the channel.

## Setup (Jon, when parked)

1. Install the APK (sideload — it is not on the Play Store).
2. Open **Phone Controller** and fill in the channel settings:
   - Repository: `jupitaltech/phone-controller-channel` (pre-filled)
   - Command file: `phone-controller/command.json` (pre-filled)
   - Status file: `phone-controller/status.json` (pre-filled)
   - **Token**: a GitHub fine-grained personal access token with
     Contents read/write on that one private repo. Create it on GitHub
     under your own account and type it into the phone yourself — it is
     stored only in the app's private storage on the phone and is never
     in this source code.
   - Poll interval: 5 seconds is a good default.
3. Tap **Save Settings**, then **Open Accessibility Settings** and enable
   **Phone Controller** (needed for app-switching, Quick Settings, and
   the Bluetooth tile — Android gives those powers to no ordinary app).
4. Tap **Start Controller**. The main screen shows the accessibility
   status, channel status, and a log of every command and its result.
   The Volume − / + buttons test volume control without the channel.

## Build

Gradle project lives in `app/` (same layout as Gig Switcher):

```
cd app
./gradlew testDebugUnitTest assembleDebug
```

Needs JDK 17 and Android SDK platform 34 / build-tools 34.0.0.
The 0.1.0 debug APK was compiled on Jon's PC (see TEST-REPORT.md);
`gradle-wrapper.jar` is not tracked in git (snapshot pushes carry text
only) — run `gradle wrapper --gradle-version 8.7` once after cloning if
`gradlew` needs it.

## Safety

- Acts only on commands from the configured private channel.
- No analytics, no ads, no data collection; the only network traffic is
  the channel repo polling and status write-back.
- Bluetooth is toggled by tapping the real Quick Settings tile, and the
  app reports the Bluetooth state it actually observes afterwards.

## Status

v0.1.0 — built and unit-tested Dec 14, 2026 (19/19). The BlueStacks
runtime test Jon required before any phone install **ran on Dec 16,
2026** on his desktop: install, launch, volume control through the real
executor, accessibility-service enablement, the foreground polling
service, and the live GitHub poll loop (401 negative path) all passed.
The full channel round-trip (launch / global / bluetooth / navigate
delivered from the channel repo) is still untested — it is blocked on
the channel repo existing and on the token only Jon can create; the
GitHub App cannot create the repos (403, rechecked Dec 16). Exact
remaining steps are in TEST-REPORT.md. **The real phone stays untouched
until Jon says otherwise.**

© 2026 Jupital Technologies. All rights reserved (see LICENSE).
