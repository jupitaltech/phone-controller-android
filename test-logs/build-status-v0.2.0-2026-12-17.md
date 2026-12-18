# Android Input Agent (Phone Controller v0.2.0) — Build Status

Date: **December 17, 2026**
Scaffold location: `~/workspace/phone-controller/android-input-agent/`
Base: Phone Controller v0.1.0 (`~/workspace/phone-controller-android/`),
extended in place — same package, same Gradle layout, same channels.

## Compile status — NOT COMPILED (stated plainly)

**The v0.2.0 scaffold has not been compiled.** This VM has no JDK, no
Gradle, and no Android SDK (checked Dec 17, 2026: no `java`/`javac`/
`gradle`/`kotlinc` on PATH, no `/usr/lib/jvm`, no Android SDK), and the
task constraints bar touching Jon's desktop/laptop from this session.

What was done instead: every file was written against the v0.1.0 code
that **did** compile and unit-test green on Jon's PC (Temurin JDK 17,
Gradle 8.7, AGP 8.5.2, Kotlin 2.0.20 — see
`~/workspace/phone-controller-android/TEST-REPORT.md`), and the new code
passed a static review pass here (brace/paren balance per file, API
usage checked against the Android 34 SDK surface, cross-references
between files verified). Static review is **not** a build: the first
real compile is step 1 of the test plan below and compile errors, if
any, get fixed then.

### Carried over from v0.1.0 (previously compiled + runtime-proven)
- Gradle project skeleton, manifest structure, `GitHubChannel`,
  `LogStore`, volume math, and the parser core for
  `volume`/`launch`/`global`/`bluetooth`/`navigate`.
- The accessibility service's global actions and Bluetooth tile tap.
- v0.1.0's 19 unit tests (`CommandParserTest`) are carried over
  unchanged and should still pass — the parser changes are additive
  (plus the `launch_app` alias).

### New in v0.2.0 (written, statically reviewed, NOT compiled or run)
- `ScreenTree.kt` — accessibility-tree snapshot model + JSON serializer.
- `SafetyGuard.kt` — payment/credential refusal rules (pure JVM).
- `CommandAuth.kt` — HMAC-SHA256 signed-envelope verification with
  freshness + nonce replay protection (pure JVM).
- `TailnetChannel.kt` — tailnet HTTP client; auth enforced before parse.
- Parser + executor + accessibility-service support for
  `get_screen_tree`, `tap` (coords or node selector), `swipe`,
  `long_press`, `type`, `screenshot`.
- Session banner (`TYPE_ACCESSIBILITY_OVERLAY`) with STOP, notification
  STOP action, persisted kill switch.
- Language picker at every start + products button + © line in
  `MainActivity`; `LanguageCatalog.kt`.
- 21 new unit tests (`InputAgentTest`): new-command parsing, auth
  (valid/unsigned/wrong-secret/tampered/stale/replayed/canonicalization),
  guard verdicts. **Written, not yet run.**

## Stubbed / not yet real

| Piece | State |
|---|---|
| Tailnet **server endpoint** (desktop/VM side, DESIGN.md §4.1) | **Does not exist yet.** The phone client is implemented against the spec; the endpoint (~100-line service) is remaining work. Until it exists, only the GitHub channel can deliver commands. |
| Ed25519 signatures | Specified as the upgrade in DESIGN.md §4.1; scaffold enforces HMAC-SHA256 instead. |
| Screenshot over GitHub channel | Byte-count recorded in `status.json` only; full PNG returns only over the tailnet channel (by design — base64 in git is the wrong transport). |
| Flag images for the language picker | **Not bundled.** Picker falls back to text code chips. Needs `flag_<code>.png` files in `app/src/main/res/drawable-nodpi/` (16 languages in `LanguageCatalog`). |
| App-string translations | Picker language persists and the picker itself is language-driven; the rest of the UI strings are still English (same state as the other Jupital apps' non-core languages; the six fully-translated languages are en/es/fr/de/pt/it). |
| `get_screen_tree` across all windows | Scaffold reads the **active window** only; multi-window capture (split-screen, dialogs as separate windows) is future work. |
| Battery-optimization exemption | A setup step for Jon (DESIGN.md §7), not code — Android offers no API for an app to exempt itself. |

## Remaining work (in order)

1. **First compile + unit tests** on Jon's PC in `D:\Muse Sandbox`
   (toolchain already installed there from the v0.1.0 build):
   `gradlew testDebugUnitTest assembleDebug` — fix whatever the
   compiler finds; expect the usual first-build friction.
2. **Tailnet endpoint**: implement the small server from DESIGN.md §4.1
   (holds one outstanding signed command; accepts result posts;
   binds to the tailnet interface only) + the Muse-side writer helper
   that signs envelopes with the owner secret.
3. **BlueStacks test plan** (below).
4. Flag PNG assets + first translated string pass.
5. Ed25519 migration (envelope `v: 2`).
6. Only after all of the above: Jon's one-time phone setup (DESIGN.md §7).
   **Nothing has been installed on Jon's real phone, and nothing has
   been pushed to GitHub.**

## BlueStacks test plan (desktop)

*Prerequisite: the desktop BlueStacks inventory
(`bluestacks-desktop-inventory.md`, a sibling report) had **not landed**
when this was written — confirm the instance details (BlueStacks
version, Android version, ADB port) from it before running. Known from
Dec 16, 2026: BlueStacks 5 on DESKTOP-1PKQL8D, Android 11 instance at
720×1604, driven via bundled `HD-Adb.exe` (device `emulator-5554`);
respect Jon's heat ceilings (CPU 56 °C) while it runs.*

0. Build the APK on the PC (step 1 above); copy the debug APK into
   `D:\Muse Sandbox\staging`.
1. `adb install -r` the v0.2.0 APK over the v0.1.0 install (same
   package/signature — upgrade in place). Launch: language picker
   appears → tap a non-English language → main screen shows it as the
   persisted pick; relaunch → picker preselects it.
2. Enable the accessibility service through the real Settings GUI flow
   (the Dec 16 lesson: GUI flow only, no `settings put secure` shortcut,
   no force-stop afterwards). Verify `dumpsys accessibility` shows the
   service Bound, Crashed empty; app status line reads ON.
3. GitHub channel regression (v0.1 commands): with the channel repo's
   test token configured, deliver `volume`, `launch`, `global` (home /
   back / recents), `bluetooth`, `navigate` — the round-trip that was
   blocked in Dec 16 testing — and confirm `status.json` write-backs.
   (Maps is not installed in that instance; install it or accept
   `navigate` failing with the honest executor error.)
4. Input-agent commands over the GitHub channel (text results):
   `get_screen_tree` on the launcher → JSON tree in status detail;
   `tap` by text on a Settings row → screenshot-verify the screen
   changed; `swipe` on the app drawer; `long_press` on a home-screen
   icon → context menu appears; `type` into a notes/search field →
   text present.
5. Safety guard proofs (the important ones):
   - Open a screen containing a password field (e.g. a browser sign-in
     page) → send `type` and `tap` → both **refused**, refusal reason in
     the log and the status write-back.
   - Open a screen with "Pay now"/checkout language (a shopping app's
     cart page) → `tap` refused.
   - `get_screen_tree` and `screenshot` still succeed on those screens
     (read-only allowed).
6. Kill switch proofs: start a session → banner visible on screen →
   tap banner **STOP** → controller stops, flag persisted; send another
   command → refused with "kill switch engaged"; restart the app →
   still refused; tap **Start Controller** → commands flow again.
   Repeat once using the notification STOP action.
7. Tailnet channel (once remaining-work step 2 exists): point the app
   at the endpoint on the desktop's tailnet address; send a signed
   `screenshot` envelope → result post carries a real PNG; send the
   same envelope again (replay) → rejected + logged; send an envelope
   with a corrupted signature → rejected + logged; send one with a
   10-minute-old timestamp → rejected + logged.
8. Record pass/fail per step in a TEST-REPORT addendum in
   `~/workspace/phone-controller-android/` style (evidence: screenshots
   + UI dumps under a dated `test-evidence/` folder), and only then
   raise the real-phone install with Jon.

© 2026 Jupital Technologies.
