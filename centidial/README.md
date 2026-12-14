# CentiDial

A minimalist Android phone app inspired by Nothing's design language: black surfaces, dot-matrix
type, a caller avatar drawn in dots, and red kept for hanging up and missed calls. No internet
permission, no accounts.

> CentiDial is an independent project. It is not affiliated with, endorsed by or a product of
> Nothing Technology Ltd., and it does not use Nothing's logos.

## Features

| Area | What it does |
| --- | --- |
| **Call screen** | Dot-matrix caller avatar (the contact photo re-drawn in dots, or a silhouette) with dotted arcs that orbit while calling or ringing. Caller name in Doto, live call timer, Mute, Keypad (DTMF), Speaker / Bluetooth, Add call, More (hold, swap, merge) and a red hang-up button. Shows over the lock screen; the screen turns off near your ear. |
| **Incoming calls** | Full-screen ringing screen with Answer / Decline, and a heads-up notification with the same actions. Android plays your ringtone. |
| **Keypad** | Dot-matrix keypad with DTMF tones (follows the system setting) and haptics, T9 contact search as you type, long-press 0 for `+`, long-press 1 for voicemail, long-press the number to paste, long-press ⌫ to clear, call with an empty keypad to recall the last number. |
| **Recents** | Call log grouped by day, consecutive calls folded, missed calls in red; tap to expand for Call, Message, Save / Contact and **Delete**. Clear the whole call history from the trash button or Settings. |
| **Contacts** | A–Z list; tap for the contact page: dot-matrix photo, every number with Call and Message, recent calls with them, Favourite, Share, Delete. **Edit** name and numbers (with labels) in the app, or create a new contact, including straight from the keypad or a recent call. |
| **Favourites** | Starred contacts as dot-avatar tiles: tap to call, hold for details. |
| **Settings** | Theme (System / Light / Dark), contact picture style, orbit animation, start tab, flip to silence, screen off near ear, vibrate on answer / end, dial pad tones, keypad vibration, smart (T9) search, grouped recents, tap to call back, plus shortcuts to blocked numbers, calling accounts and carrier call settings. |
| **Dual SIM** | When Android asks which SIM to use, the call screen lists them. |

To answer calls with it, open CentiDial and tap **Make CentiDial your phone app** (Android's
default-phone-app role). Without the role it can still place calls; Android's own call screen then
handles them. Permissions: phone, contacts (read and edit), call log (read and delete), notifications.

The design follows CentiMusic: the same colours, Doto dot-matrix type, rounded cards, dotted
dividers, floating dock and single red accent.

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
