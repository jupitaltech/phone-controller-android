# Phone Controller for Android — Test Report

Date: **December 14, 2026** (evening, ET)
Version: 0.1.0 (debug APK, versionCode 1)
Build machine: **Jon's home PC** (AMD FX-9590, 31.9 GB RAM, Windows),
inside `D:\Muse Sandbox`, per Jon's PC-compute directive.
Toolchain installed into the sandbox for this job: Temurin JDK 17.0.21,
Gradle 8.7, Android SDK platform 34 + build-tools 34.0.0 (into
`D:\Muse Sandbox\tools\android-sdk`).

## Compile — PASS

`gradle testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL**
(after two fixes during the session: AGP 8 `buildConfig` feature flag,
and a real `org.json` test dependency — the android.jar stub throws in
local unit tests).

- APK: `app-debug.apk`, **5,623,360 bytes**
- aapt badging verified: package `com.jupitaltech.phonecontroller`,
  versionName `0.1.0`, minSdk 26, targetSdk 34, compileSdk 34
- Permissions in the APK exactly as designed: INTERNET,
  ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, POST_NOTIFICATIONS,
  BLUETOOTH_CONNECT
- PC heat during the build: GPU 30–31 °C, ~10 W (Jon's ceilings:
  72 °C / 144 W) — no thermal concern. CPU temp sensor (LibreHardware
  Monitor) was not running, so no CPU temperature reading was captured.

## Unit tests — PASS (19/19)

Run on Jon's PC as part of the build (`testDebugUnitTest`); JUnit XML
reports are in `test-evidence/` in the workspace project folder.

| Suite | Tests | Failures | Errors |
|---|---|---|---|
| CommandParserTest | 15 | 0 | 0 |
| VolumeMathTest | 4 | 0 | 0 |

Coverage: every command type parses; malformed JSON, missing ids,
unknown commands, bad bluetooth states, unknown global actions,
out-of-range volume levels, and target-less launches are all rejected;
volume percent↔index math including clamping and rounding.

## BlueStacks runtime test — BLOCKED (did not run)

Jon's condition: test in BlueStacks in the sandbox before the app ever
touches his real phone. **BlueStacks is not installed on Jon's PC.**
Verified Dec 14, 2026 by direct checks on the machine:

- No `BlueStacks` / `BlueStacks_nxt` folder under `C:\Program Files`,
  `C:\Program Files (x86)`, `C:\ProgramData`, `D:\Program Files`,
  `D:\Games`, or `D:\Emulation`
- No BlueStacks entries in the Windows uninstall registry keys
- No BlueStacks services or running processes
- No BlueStacks shortcuts on the desktop or Start Menu

Per Jon's standing rule, no new software was installed on his PC to
fill the gap. The fallback (an Android emulator on Muse's VM) does not
exist either: the VM has no JDK/Android SDK and no KVM, so no emulator
can run there.

**Consequence:** the scripted command sequence (volume up/down, launch
an app, Home, Recents, Bluetooth tile) has **not** been run against the
app on any device or emulator. The APK is compile-verified and
unit-tested only. Jon's real phone was not touched at any point.

Next step when Jon approves installing BlueStacks on the PC (or points
to an existing install): install the APK into BlueStacks, enable the
accessibility service inside it, point the app at the channel repo,
and run the command sequence end to end, recording pass/fail per
command here.

---

# Addendum — December 16, 2026: BlueStacks runtime test (desktop)

Jon directed (Dec 16, 2026, 2:52 p.m. ET): "use BlueStacks on my desktop
to proceed with testing and development. And then update it and let me
know." BlueStacks 5 is now installed on the desktop (Jon moved it there
Dec 15), so the emulator leg left blocked above was run.

**Environment:** desktop DESKTOP-1PKQL8D, BlueStacks 5 instance already
running (Android 11, 720x1604, profile SM-S908E), driven over BlueStacks'
bundled `HD-Adb.exe` (device `emulator-5554`). The same 0.1.0 debug APK
(5,623,360 bytes) was copied into `D:\Muse Sandbox\staging` and installed
with `adb install -r` → **Success**; package
`com.jupitaltech.phonecontroller` present. Desktop GPU stayed at/below
60 °C / 133 W during setup and cooled to 34 °C / 13 W after; the laptop
backup pull (robocopy) ran undisturbed throughout. Evidence (screenshots,
UI dumps, logcat, dumpsys output) is in `test-evidence/runtime-2026-12-16/`
in this project folder, mirrored on the desktop under
`D:\Muse Sandbox\staging\pc-test\`.

## Runtime results

| # | Behavior | Verdict | Evidence |
|---|---|---|---|
| 1 | Install + launch | **PASS** | `pm list packages` shows the package; MainActivity renders fully (pc-01-main.png) |
| 2 | Volume up/down via the real `CommandExecutor` (the app's manual test buttons call the same executor code the channel uses) | **PASS** | App's own log: up clamped at 100% (step 15 of 15) twice from max; down → 93% (14/15); down → 87% (13/15); up → 93% (14/15). Bidirectional movement and clamping both observed (pc-06-ui.xml, pc-09 screenshot) |
| 3 | Accessibility service enablement | **PASS** (via the real Settings GUI flow) | See narrative below. Final state: app status line reads "Accessibility service: ON"; `dumpsys accessibility` shows the service under **Bound services** with **Crashed services empty** (pc-a11y6.txt, pc-09-a11y-on.png) |
| 4 | Controller foreground service | **PASS** | Tapping Start Controller produced a running foreground service: `dumpsys activity services` shows `ControllerService` `isForeground=true`, `foregroundId=1001`, notification "Watching your private command channel" posted (phase-2 output) |
| 5 | Channel polling loop against the live GitHub API (negative path) | **PASS** | With a deliberately invalid test token saved, the app logged `poll: HTTP 401 fetching phone-controller/command.json` at 15:12:44, :49, :54, :59 — exactly the configured 5-second cadence — reaching api.github.com from inside the emulator, presenting the token, and surfacing GitHub's bad-credentials response without crashing or acting. Token was then cleared and the controller stopped; the instance was left unconfigured with accessibility ON (pc-11-ui.xml) |
| 6 | Channel round-trip: `launch`, `global` (home/back/recents/quick_settings/notifications), `bluetooth`, `navigate`, and channel-delivered `volume` | **NOT RUN — blocked** | These executor paths are reachable only through a successfully fetched channel command. That needs (a) the channel repo to exist and (b) a valid GitHub token in the app. Repo creation via the Muse GitHub App is still blocked (see below) and the token is Jon's to create and type in — it is never handled by Muse. The command parser/dispatch for all five types is covered by the 19/19 unit tests; the volume executor itself is runtime-proven (row 2). The accessibility service the other commands depend on is runtime-proven bound and connected (row 3) |
| 7 | `launch` Maps / `navigate` in this instance | **NOT RUN — additionally blocked locally** | Google Maps (`com.google.android.apps.maps`) is **not installed** in this BlueStacks instance (verified via `pm list packages`; Chrome and Play services are present). Even with the channel live, Maps-targeted commands could not complete here until Maps is installed in the emulator. On Jon's real phone Maps is present |

## Accessibility narrative (the one real fight)

Enabling the service by writing `enabled_accessibility_services` /
`accessibility_enabled` through ADB secure settings registered the
service as enabled, and `dumpsys accessibility` briefly showed it Bound —
but an `am force-stop` of the app during testing (this session's own
doing) killed the app process, after which Android listed the service
under **Crashed services** and Settings labeled it "Not working. Tap for
info." / "This service is malfunctioning." No exception from the app's
own code exists anywhere in logcat (the only FATAL EXCEPTION in the log
is an unrelated BlueStacks `svc` shell crash from earlier that day), so
this was the standard Android force-stop state, not an app bug. Secure-
settings toggles did not clear it. Recovery was the normal user flow,
driven through the emulator GUI with ADB taps: Accessibility Settings →
Phone Controller → switch off → STOP on the confirmation dialog → switch
on → ALLOW on the "full control of your device" dialog. The service then
bound cleanly and stayed bound. **Lesson for the real phone:** enable
the service through Settings exactly as the README says, and do not
force-stop the app afterwards.

## Channel repo — BLOCKED (not yet created)

`jupitaltech/phone-controller-channel` (private) is the app's default
channel repo, with `phone-controller/command.json` and
`phone-controller/status.json` under it. **The repo could not be
created during this session:** the Muse GitHub App's
`create_repository` call returned `403 Resource not accessible by
integration` — the App installation does not carry repo-creation
permission (its read access to Jon's existing repos was verified the
same evening). Creating the two empty repos (this one, and the public
`phone-controller-android` source repo) is a 30-second job for Jon in
his signed-in browser, or for a browser session using his
Continue-with-Google GitHub sign-in. Seed files for the channel repo
are prepared in `channel-seed/` in the workspace project folder; the
source snapshot is likewise ready to push the moment the repos exist.
The app ships with the repo/path defaults pre-filled; Jon only adds
his token on the phone.

**Update, Dec 16, 2026:** creation was retried through the GitHub
connector and failed identically — `POST https://api.github.com/user/repos:
403 Resource not accessible by integration` (the attempt itself was
approved and still refused; the App installation's permission set is the
blocker, unchanged since Dec 14). Both repos were also verified still
nonexistent (404 on read). Everything is now prepared locally,
commit-ready, so the push is a single step once the repos exist:

- Source repo: this project folder is a git repository (branch `main`)
  with the full source, docs, license, and test evidence committed.
- Channel repo: NOT yet wrapped in its own git repository (an earlier
  version of this report said it was — that was wrong, corrected Dec 16,
  2026). The channel files remain ready as plain seed files in this
  project's `channel-seed/` folder (`phone-controller/command.json` and
  `phone-controller/status.json`, plus a README), to be committed once
  the GitHub repo exists.

**Jon's exact steps (about a minute, in his signed-in GitHub browser):**
create two repositories under the `jupitaltech` account —
`phone-controller-channel` set to **Private**, and
`phone-controller-android` set to **Public** — then make sure both are
included in the Muse GitHub App installation's repository selection
(GitHub Settings → Applications → Muse → Repository access), so the
prepared snapshots can be pushed. After that, the only remaining
real-phone step is the one already in the README: create a fine-grained
personal access token with Contents read/write on
`phone-controller-channel` only, and type it into the app on the phone
(never into chat, never into source).

**Update, Dec 16, 2026 (later — repos created, pushes attempted):** Jon
created both repos in his GitHub browser and the Muse GitHub App
installation was set to "All repositories". Push results via the GitHub
connector's snapshot route:

- **phone-controller-channel (Private): LIVE** —
  https://github.com/jupitaltech/phone-controller-channel — commit
  `8b4dcaeba5fc933cd909e6ad06a2803b46fc25e6` on `main` containing
  `phone-controller/command.json` and `phone-controller/status.json`,
  verified by read-back through the connector. The connector's
  initialization also added a generated `README.md` at the repo root.
- **phone-controller-android (Public): PUSH REJECTED** — the connector
  validates the whole snapshot before writing and refused it with:
  "snapshot file `app/gradle/wrapper/gradle-wrapper.jar` is not UTF-8".
  The snapshot route accepts UTF-8 text files only; the 62-file
  selection also contains 10 binary PNG screenshots under
  `test-evidence/runtime-2026-12-16/`. Nothing was pushed; the repo
  remains empty (verified). Next step needs Jon's agreement: push the
  51 text files and omit the 11 binary files (the gradle wrapper jar
  and the PNGs), which stay in the local git repo — or pick another
  route for the binaries.
