# CentiDial

A minimalist Android phone app inspired by Nothing's design language: black surfaces, dot-matrix
type, a caller avatar drawn in dots, and red kept for hanging up and missed calls. No internet
permission, no accounts.

> CentiDial is an independent project. It is not affiliated with, endorsed by or a product of
> Nothing Technology Ltd., and it does not use Nothing's logos.

## Features

| Area | What it does |
| --- | --- |
| **Themes** | **Iron Man** (black, red, metallic gold; default), **Nothing Dark** (black, white, grey) and **Nothing Light** (white, grey, red). Saved in preferences. |
| **Dialer** | "Phone" heading in dot-matrix type with search and settings; large number display with backspace beside it; matching contacts as you dial (T9); dotted-ring keypad with DTMF tones and haptics; red round call button in a turning ring of metal dots. Long-press 0 for `+`, 1 for voicemail, the number to paste. |
| **Recents** | All / Missed / Incoming / Outgoing filters, favourites as one-tap shortcuts, calls grouped by day with avatar, name, number, time, call-type icon and a callback button. Missed calls in red with a red LED; unseen missed calls show a red count on the bottom bar. Tap a call for Call, Message, Contact / Save and Delete; clear all from the trash button. |
| **Search** | Names and numbers from your contacts and call history. |
| **Contacts** | Handled by your **separate Contacts app** (see below). The bottom bar's Contacts button opens it; Contact / Save / hold-a-favourite open the contact or number in it. |
| **Call screen** | Large avatar inside an animated HUD (red in Iron Man): HUD, Arc reactor, Glyph, Pulse, Sonar, Sound bars, Atom, Vortex or Ring. Connecting scanner, live timer with equalizer, Mute, Keypad, Speaker / Bluetooth, Add call (Merge / Swap with two calls), Video (shown, not yet supported), Hold, large red end button. Over the lock screen; screen off near your ear. |
| **Settings** | Theme, Contacts app, contact pictures, caller animation, start tab, flip to silence, proximity, vibrations, keypad tones / vibration, T9 search, grouped recents, tap to call back, clear call history, blocked numbers, calling accounts, carrier call settings. |

## Separate Contacts app

CentiDial does not manage contacts. It only **reads** them (caller ID, names and photos in Recents,
search), and hands everything else to your Contacts app through standard Android intents:

- **Finding it**: at runtime, never hard-coded. It uses the app chosen in **Settings → Contacts app**
  if it's still installed, otherwise the apps that answer the Contacts intents (`CATEGORY_APP_CONTACTS`,
  viewing / inserting contacts), preferring one you installed over the built-in one. If your app
  declares none of those, pick it under **Show other apps**.
- **Opening**: the Contacts button opens the app; a contact opens with `ACTION_VIEW` on its lookup URI;
  a number opens with `SHOW_OR_CREATE_CONTACT`, falling back to `ACTION_INSERT_OR_EDIT` and then to
  the app's main screen, each targeted at the chosen package.
- **Not installed**: you get a message instead of a crash.
- Package visibility on Android 11+ is declared with `<queries>` in the manifest.

## Tech stack

Kotlin · Jetpack Compose · Android Telecom (`InCallService`, `RoleManager.ROLE_DIALER`) ·
Gradle Kotlin DSL with a version catalog. `minSdk` 26 (Android 8.0), `targetSdk` 35.

```
app/src/main/java/com/centidial/
├── MainActivity.kt        tabs, keypad, handles DIAL / tel: links
├── call/                  InCallService, CallManager (Telecom → StateFlow), call screen activity, notifications
├── data/                  contacts, call log, number/name/time helpers (unit tested)
└── ui/                    call screen, dialer screens, keypad, dot avatar, theme and icons
```

## Building

```bash
./gradlew assembleDebug          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # JVM unit tests
```

CI builds the release APK on every push and attaches it to the run as **CentiDial.apk**. While the
project lives in the CentiMusic repository that's `.github/workflows/centidial.yml` there; the copy in
`.github/workflows/android.yml` here takes over if this folder becomes its own repository.

### Signing

Android only installs an APK over an existing app when both are signed with the same key. Add these
repository secrets (Settings → Secrets and variables → Actions):

| Secret | Value |
| --- | --- |
| `CENTIDIAL_KEYSTORE` | The keystore file, base64-encoded (`base64 -w0 key.jks`) |
| `CENTIDIAL_KEY_PASSWORD` | Store and key password |
| `CENTIDIAL_KEY_ALIAS` | Optional key alias; defaults to `centidial` |

You can reuse CentiMusic's keystore: set the alias secret to `centimusic`. Without the secrets each
build uses a one-off key, and you must uninstall before installing a newer build.

## Font

Doto by The Doto Project Authors, SIL Open Font License 1.1 (`licenses/Doto-OFL.txt`).
