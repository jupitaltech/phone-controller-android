# Phone Controller for Android — design (Jon's direction, Dec 14, 2026)

> Renamed from the working title "Hands-Free Bridge" when Jon named the
> app on Dec 14, 2026: **Phone Controller for Android**.

## What Jon wants
While driving, Jon asks Jennifer (Muse) by voice to do things on his phone —
flip between apps, get back to the navigation screen, turn Bluetooth on/off,
raise/lower volume — without touching the phone. Hands-free, eyes-free.

## Why the current phone link can't do it (verified Dec 14, 2026)
The Muse device bridge on Jon's moto g - 2026 exposes exactly 43 commands
(alarms, calendar, calls, contacts, geofences, health, location, messages,
notifications, reminders, battery, network state). Checked live Dec 14:
**no app-switching, no Bluetooth, no media-volume, no navigation control.**
Those requests all failed against that wall during the Dec 14 drive
(navigation screen switch, Bluetooth on, hardware volume boost).

## The build: a small companion Android app (same pattern as Gig Switcher)
A Kotlin app Jon installs on his own phone. Three parts:

1. **Accessibility service** (Jon enables it once in Settings):
   - Global actions: Home, Back, Recents, open Quick Settings
   - Tap the Bluetooth tile in Quick Settings (BluetoothAdapter.enable()
     is blocked for ordinary apps on current Android; the tile tap is the
     working route)
   - Launch any installed app by name; bring Google Maps/navigation forward
2. **Audio control** (no special permission): AudioManager — media volume
   up, down, or set to a percent.
3. **Navigation intents**: start Google Maps navigation to a named place
   (google.navigation intent), re-open Maps to the front.

## How Muse commands it — the channel (settled at build time)
- A **private** GitHub repo, `jupitaltech/phone-controller-channel`, holds
  two files under `phone-controller/`:
  - `command.json` — written by Muse: `{"id": "...", "cmd": "...", ...}`
  - `status.json` — written by the app after executing, with the result.
- The app polls `command.json` every few seconds (default 5) through the
  GitHub Contents API, using a token **Jon enters once on the phone**.
  The token lives only in the app's private on-device storage — never in
  source code, never handled by Muse (same rule as Gig Switcher).
- A command runs exactly once (ids are remembered). The app writes the
  outcome to `status.json`; Muse reads it back and only then confirms
  to Jon out loud. Nothing is claimed done until the status says so.
- Commands: `launch`, `volume`, `bluetooth`, `global`, `navigate`.
  Parsing is strict — malformed or unknown commands are ignored.

## Safety rules (Jon's, from Gig Switcher and standing rules)
- Commands come only from Jon's own channel repo; the app ignores
  anything that is not a well-formed command.
- No auto-anything: the app only acts when a command arrives.
- Driving first: every action is one voice ask, zero phone touches.
- **Test in BlueStacks first; never test on Jon's real phone.**

## Today's stopgap (no build needed)
Google Assistant on the phone already opens apps and toggles Bluetooth by
voice ("Hey Google, open Maps" / "turn on Bluetooth"). It can't take
commands from Muse, but it covers Jon's own voice asks right now.

## Status
- Dec 14, 2026: design written at Jon's direction during a drive; Jon
  named the app "Phone Controller for Android" and ordered it built,
  BlueStacks-tested, and deployed the same evening.
- Build + test results: see TEST-REPORT.md.
