# CentiMusic

A minimalist, fully offline Android music player inspired by Nothing's design language: monochrome surfaces, dot-matrix type, geometric
artwork and a single red accent. It plays the music already on your phone. There are no accounts,
no streaming and no network permission.

> CentiMusic is an independent project. It is not affiliated with, endorsed by or a product of Nothing Technology Ltd.,
> and it does not use Nothing's logos.

## Features

| Area | What it does |
| --- | --- |
| **Delete** | "Delete from device" in every song's menu. Android 11+ shows the system confirmation; Android 10 confirms in-app then may ask the system; Android 8–9 asks for the legacy write permission only when you delete. Deleted songs leave the queue, playlists, likes and history. Imported files are deleted through their provider when it allows it, otherwise removed from the library. |
| **Library** | Scans MediaStore for local audio (title, artist, album, duration, track no., year, folder, artwork). Rescans automatically when files change, and on demand. Duplicates are removed by content URI. |
| **Import** | Pick audio files from any folder or document provider with the system file picker (persisted read access). Also opens audio from "Open with" in file managers. |
| **Home** | Dot-matrix hero, Shuffle all, Recently Played, Recently Added and Albums shelves, built from your real library. Empty, loading and permission states. |
| **Library screen** | Liked Songs, Playlists, Albums, Artists, All Songs, Folders, Recently Played, Recently Added — with live counts. Album/artist/folder detail pages with Play, Shuffle and Add-to-playlist. Song sorting (title, artist, album, date added, duration) and album sorting. |
| **Search** | Accent- and case-insensitive search over songs, artists, albums and playlists, recent searches with per-item delete and Clear, and a "Your artists" shortcut row drawn from your own library. |
| **Playlists** | Create, rename, delete, add/remove songs, drag to reorder, play, shuffle, song count and total duration. Stored in Room. |
| **Now Playing** | JARVIS-style HUD player: circular artwork that turns slowly while playing, ten audio-reactive visualizers around it, live waveform strip, neon seek bar with scrubbing, glowing circular controls (shuffle, previous, play/pause, next, repeat off/all/one), media volume slider, like, add to playlist, audio output, queue, more options, sleep timer and speed. |
| **Lyrics** | Follows the song line by line; tap a line to jump to it. Offline: read from the song file's tag (MP3, FLAC, Ogg, Opus, M4A), a `.lrc` file you choose, or a lyrics folder. |
| **Landscape** | Every Now Playing theme puts the cover beside the controls, and the tabs move to the side on short screens. |
| **Backup** | Playlists, favorites, play counts, song edits, themes and settings in one JSON file. Restoring adds to what is there. |
| **Widget** | Player widget with cover, previous, play/pause and next, in the shared theme. CentiContact has a favourites widget and CentiFiles a storage widget. |
| **Queue** | Mirrors the real ExoPlayer playlist in play order: now playing, up next, tap to jump, remove, drag to reorder (when shuffle is off), clear. |
| **Playback** | Media3 ExoPlayer inside a `MediaSessionService`: background playback, media notification, lock-screen and Bluetooth/headset controls, audio focus, pause on "becoming noisy", skip silence, missing-file skipping, and queue/position restore (including Android's media resumption). |
| **Launch** | Animated splash: the dot equalizer bounces, the CentiMusic wordmark types out in dot-matrix, then "Made by Vincent with ♥" fades in. It continues seamlessly from the system launch screen (AndroidX SplashScreen), plays once per launch, and can be skipped with a tap. |
| **Visualizer** | Full-screen black dot-matrix waveform driven by the music's measured loudness, a red dot that tracks the real playback position (tap/drag to seek), track title/artist/artwork and Media3-synced controls. See below. |
| **Settings** | Theme (System/Light/Dark, applied instantly), remember shuffle & repeat, resume last queue, pause on disconnect, skip silence, ignore short audio, rescan, import, clear search history, privacy, about, version. Stored in DataStore. |

### Themes

Settings → Theme opens live previews of all twenty-three themes. Each theme is its own module under `ui/themes/`
(`ThemeUi`): backdrop, navigation bar, home hero, Now Playing layout, mini player, type and components.
The choice is saved and applies at once.

| Theme | Look | Now Playing |
|---|---|---|
| Dark | Emo / Gothic: near-black smoke under a red moon, gothic spires, crows and falling petals, Inter type with a faint red glitch on titles, dark cards with glowing red outlines, red chips and "See All →" links | The cover in a red circular spectrum with a glowing red edge and petals drifting past, title with favourite, a glowing red progress bar, shuffle, previous, a red-ringed play button, next and repeat, and a red waveform along the bottom (optional black-and-white artwork) |
| Light | Japanese minimalism: paper white, misty mountains under a pale sun, a torii, cherry-blossom branches and petals, a small red seal, Playfair Display titles over Inter, white cards on soft shadows, sakura-pink accents | The round cover on a white mat with a thin visualizer around it, spacious centred title, a fine ink progress line with a sakura thumb, quiet controls round an ink play button, a thin waveform and an "Up next" card |
| JARVIS (default) | Black with red neon HUD, Chakra Petch and Share Tech Mono | Three-layer reactor with a boot-up animation and a scan line on track change; live readouts: source format and bitrate, level in dBFS, ≈BPM, sample rate |
| Reggae | A neon tropical night session across the whole app: Poppins type, deep black into forest green under a glowing sunset with palm silhouettes, dark cards with red-yellow-green neon edges, yellow pill buttons, library chips, playlist cards with vibe badges (palm, wave, vinyl, sun, heart) | The cover as a turning vinyl record ringed by animated red, yellow and green rings, the Reggae Pulse around it, title and artist with favourite and add-to-playlist, a red-to-yellow progress bar, shuffle, previous, a neon play ring, next and repeat, and a tricolour frequency visualizer along the bottom |
| Wallpaper | Material You: on Android 12 and later every colour comes from the system palette, light or dark with the phone; before that it is worked out from the wallpaper's main colour. Soft rounded shapes, Poppins titles over Inter (`ui/themes/WallpaperTheme.kt`; the colours come from centikit's `WallpaperColors`, so every Centi app shares them) | A scalloped cover with the pulse round it, and a play button that is a soft square while playing and scalloped when paused |
| Clover | Fine sage line-art on a fade from night to leaf green: a clover in a double square frame, dashed lines and thin circles, Comfortaa titles over Poppins | A round cover inside the double frame with the pulse between them, a clover play button and a sage-to-butter progress bar |

Shared across themes: accent colours taken from the current cover, springy press feedback on controls,
and slide transitions when the track changes. The ≈BPM readout is an estimate from beat onsets.

Fonts are bundled under `app/src/main/res/font/` and are all under the SIL Open Font License 1.1.

**Settings → Appearance → Font** replaces every theme's type with one face: the phone's own font or one of
ten bundled ones (centikit's `FontChoice`, licences in `licenses/`). "Theme font" brings the designed ones back.

### Spectrum bars

Every theme's Now Playing ends in a row of bars mirrored about the centre, bass in the middle, in the theme's
colours (`ui/player/ThemeSpectrum`). They follow the measured frequency bands.

### Player on the lock screen

Pulse visualizer → *Show on lock screen* draws a whole player over the phone's own lock screen: the cover with the
theme's pulse, the song, its progress, previous, play and next, and the theme's bars along the bottom edge.
`LockLook` gives each theme one of four layouts with its own frame, progress line and buttons; `LockPlayer` draws them.
Android keeps ordinary overlays below the lock screen, so this uses an accessibility overlay
(`lockscreen/LockPulseService`). On a rooted phone one tap turns it on; without root it is switched on in
Accessibility settings. It asks for no screen content. Only the three buttons take touches, and for two seconds after
a touch elsewhere they don't either, as a PIN pad may be opening under them. The player steps aside for a call or the
camera, and a paused song keeps it for ten minutes.

Apps can't restyle Android's own player. With root, CentiMusic is granted `WRITE_SECURE_SETTINGS` once and turns
`media_controls_lock_screen` (Android 13 and later) off while it has a song, and back on afterwards, so other apps
keep their player. Without it, a shorter layout keeps to the room below Android's player.

### Pulse visualizer

The Pulse is independent of the theme. Open it from Now Playing (ring icon) or Settings → Pulse visualizer.
Each theme has eight visualizers of its own and lists only those; it remembers its own choice. You can switch it off, and set the animation
intensity and sensitivity. A battery-friendly mode halves the frame rate and the particle count.
Every style is driven by the audio that is actually playing: the player's audio sink measures loudness
and 16 frequency bands (a small FFT on the decoded PCM). That avoids Android's `Visualizer` API, which
needs the microphone permission. Measurement starts when a visualizer is on screen, and stops (and
releases) when none is shown, the pulse is off, or playback pauses.

Each theme keeps its own Pulse settings: style, on/off, animation intensity, sensitivity and
battery-friendly mode are saved per theme, so changing the visualizer in Dark never changes Light's.

| Family | Styles |
|---|---|
| Dark | Emo Reactor (default), Blood Moon, Gothic Spectrum, Dark Wave, Falling Petals, Red Energy |
| Light | Zen Dots (default), Sakura Pulse, Minimal Spectrum, Floating Wave, Sunset Ring, Zen Reactor |
| JARVIS | Advanced Spectrum (default), Mechanical Reactor, JARVIS HUD, Energy Pulse, Particle Spectrum, Red Neon Ring, Glass HUD, Dynamic Waveform |
| Reggae | Roots Spectrum (default), Reggae Reactor, Dub Wave, Vinyl Pulse, Tropical Energy, Riddim Rings, Sunrise Rays, Steppers Drum |

The mini player shows the art turning inside a red progress ring, a five-bar mini spectrum, play/pause and next.
Animation runs only while music plays and the screen is visible, and stops when system animations are off.


## Tech stack

Kotlin · Jetpack Compose (Material 3 for dialogs/sheets only) · Media3 ExoPlayer + MediaSession ·
Room · DataStore · Navigation Compose · [Reorderable](https://github.com/Calvin-LL/Reorderable) for
drag-and-drop · Gradle Kotlin DSL with a version catalog.

- `minSdk` 26 (Android 8.0), `compileSdk`/`targetSdk` 35
- AGP 8.9.1, Kotlin 2.1.20, Gradle 8.14.3 (wrapper included)

## Project structure

```
app/src/main/java/com/centimusic/player/
├── CentiMusicApp.kt, AppContainer.kt, MainActivity.kt   app layer, manual DI
├── data/
│   ├── media/        Song/Album/Artist/Folder models, MediaStore scanner, artwork loader, MusicRepository
│   ├── database/     Room entities, DAOs, AppDatabase
│   ├── preferences/  DataStore-backed settings
│   └── repository/   Playlists, favourites, play & search history
├── playback/         PlaybackService (ExoPlayer + MediaSession), PlayerConnection (MediaController → StateFlow), output monitor
├── navigation/       Routes, Navigator, root scaffold (NavHost, bottom bar, mini-player, permissions, file picker)
└── ui/
    ├── theme/        Colors, typography (Doto dot-matrix + sans), spacing, custom stroke icon set
    ├── components/   Artwork + generated placeholders, grain texture, rows, mini-player, bottom nav, sheets, dialogs
    └── home/ player/ library/ search/ playlists/ queue/ settings/
```

UI state flows one way: repositories expose `Flow`s → ViewModels combine them into immutable UI
state → Compose renders it. Every playback command goes through the `MediaController`, so the
app, notification, lock screen and headset buttons always agree.

## Building

Requirements: JDK 17+ and the Android SDK (platform 35). Android Studio Ladybug or newer works out of the box.

```bash
./gradlew assembleDebug          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # JVM unit tests
./gradlew installDebug           # install on a connected device
```

If the SDK isn't auto-detected, create `local.properties` with `sdk.dir=/path/to/Android/sdk`.

### Signing (install updates without uninstalling)

Android only installs an APK over an existing app when both are signed with the same key. CI signs
every build with one permanent key stored in two repository secrets (Settings → Secrets and variables
→ Actions):

| Secret | Value |
| --- | --- |
| `CENTIMUSIC_KEYSTORE` | The PKCS12 keystore, base64-encoded (alias `centimusic`) |
| `CENTIMUSIC_KEY_PASSWORD` | Its password (store and key) |

Each CI run also gets a higher `versionCode` (the run number), so new APKs install as updates and keep
your library, playlists and settings. Keep a private backup of the keystore: losing it means users
must uninstall once to switch to a new key. Builds without the secrets (local or pull requests) use the
machine's own debug key.

### CI

`.github/workflows/android.yml` builds the release APKs and runs the unit tests on every push. The APKs
are attached to each run as **CentiMusic.apk**, **CentiDial.apk**, **CentiContact.apk**,
**CentiMessage.apk**, **CentiKeys.apk**, **CentiFiles.apk** and **CentiCalc.apk**, uploaded un-zipped so they install straight from the download.

## CentiSuite: CentiMusic, CentiDial, CentiContact, CentiMessage

![CentiSuite](docs/centisuite_preview.png)

Six more apps live in this repository and are built by the same Gradle project and CI run. Together
they and CentiMusic are **CentiSuite**: one interface across music, phone, contacts and messages.

| App | Module | Package | APK |
| --- | --- | --- | --- |
| CentiMusic (player) | `:app` | `com.centimusic.player` | **CentiMusic.apk** |
| CentiDial (phone) | `:centidial` | `com.centidial` | **CentiDial.apk** |
| CentiContact | `:centicontacts` | `com.centi.contacts` | **CentiContact.apk** |
| CentiMessage (SMS) | `:messages` | `com.centimusic.messages` | **CentiMessage.apk** |
| CentiKeys (keyboard) | `:centikeys` | `com.centikeys` | **CentiKeys.apk** |
| CentiFiles (file manager) | `:centifiles` | `com.centimusic.files` | **CentiFiles.apk** |
| CentiCalc (calculator) | `:centicalc` | `com.centimusic.calculator` | **CentiCalc.apk** |

CentiMusic can blend songs (Settings → Blend between songs): `SongFader` lets a second player finish the old
song while the main player, which the notification and queue follow, starts the next. Playlists include three
that fill themselves: Most played, Not played lately and Never played.

CentiKeys fixes typos when a word ends (backspace brings back what was typed, and that word is left alone
from then on), expands your own shortcuts, and types a word when a finger slides over its letters. All of it
runs on the phone from a bundled word list (`centikeys/src/main/assets/words_en.txt`, MIT, see `licenses/`),
and none of it runs in password fields.

CentiKeys suggests email addresses typed before (Typing → Email addresses lists them; they stay on
the phone and are never taken from password fields or private tabs). The keys' touch areas meet, so a
touch between two keys types the nearest one.

CentiKeys' default theme, **CentiMusic**, follows the theme CentiMusic is wearing: its colours and
its scenery behind the keys. It reads the shared look through the same signature-protected provider
as the other apps, and picks up a change the next time the keyboard opens. Its own themes (Nothing,
ARC, Crimson Core and the rest) and custom colours are still there in its settings.

### One design: `:centikit`

The CentiSuite look is Nothing-style minimalism with a futuristic armoured, arc-reactor feel. All
artwork is original.

- **Palette:**
  - Background `#080808`, secondary `#151515`.
  - Primary accent `#FF1725`, secondary accent `#8B0000`.
  - Text `#FFFFFF`, secondary text `#929292`, borders `#292929`.
- **Type:** sans for everything you read. Doto dot-matrix only for identity: the wordmark, the
  number you dial, the caller's name.
- **Parts:**
  - The same header in every app: the app's mark in red, its name, and a short caption.
  - The same suite bar: **Dialer · Recents · Contacts · Messages · Music**. The selected tab lights
    red. A tab another app owns opens that app with a fade, straight onto that tab.
  - CentiMusic keeps its own **Home · Search · Library** on the same bar, plus **Suite**, which
    opens CentiDial, CentiContact or CentiMessage.
  - Charcoal glass cards with fine borders, red filter pills, a capsule search field.
  - A glowing red call button, a glowing red FAB and a glowing send button.
  - A subtle backdrop of armour plates with faint red seams, and an arc ring around portraits.
- **Icons:** each launcher icon is a plain white symbol on one colour: note on red, handset on green, person on
  orange, speech bubble on blue, folder on yellow, calculator on gray, keyboard on purple. Each has a
  monochrome layer for themed icons.
- **Themes:** CentiSuite is the default. Nothing Dark, Nothing Light and follow the system are still
  there, as are the accent colours and pure black.
- **One look for all three:**
  - Change the theme in any of them and the other two follow the next time they open.
  - Each app serves its look through a small content provider guarded by a `signature` permission,
    so only apps signed with the same key can read it. It takes the newest when it comes to the front.

### Font and moving scenery

- **Day and night themes:** `DayNight` holds a day theme, a night theme and when each starts. It is shared like the
  font, and `LookStore.look` wears whichever is due; the theme chosen before comes back when it is turned off.
- **One hand:** `ReachBar` puts search and the main button above the bottom bar, and rises with the keyboard.
  `cardSlice` draws long lists as cards without giving up lazy loading.
- **Font:** `FontChoice` is part of the shared look, so a font picked in any Centi app reaches the others the next
  time they open. It carries its own time stamp: CentiMusic keeps its own theme but still shares the font, and
  builds without fonts are ignored. In CentiKeys it sets the key letters too.
- **Moving scenery:** `SuiteBackdrop` draws a theme's scenery once and keeps it, with `sceneMotion` over it: petals,
  snow, bubbles, fireflies, shooting stars, falling pixels, a tumbleweed... It redraws about 30 times a second,
  stops while the app is off screen, and holds still when the phone's animations are off. CentiMusic has its own
  backdrops, and CentiKeys keeps the keyboard itself still.

### What's in each app

- **CentiMusic:** the CentiSuite palette and backdrop, the suite header and bar. Its own Light,
  Dark and System theme setting stays; dark uses CentiSuite.

- **CentiDial:**
  - Big dial pad with lit keys, the number in dot type and a glowing call button.
  - Recents with circular avatars, incoming and outgoing call screens.
  - An incoming call opens the full call screen, or a pop-up while the phone is in use (Settings →
    Incoming calls). If the phone blocks one, the other is used. Settings also lists any phone
    setting that hides calls, with a button to fix it.
  - Its own missed call notification: a tap opens Recents, with *Call back* and *Message* buttons.
  - Speed dial: hold 2–9 on the keypad. Call-back reminders and notes on each call in Recents.
  - While a call rings: answer, decline, decline with a quick reply, or decline and be reminded.
- **CentiContact:**
  - Search, then **All · Favorites · Groups**. Groups are read from the phone's contact groups.
  - A details screen with the photo inside the arc ring and quick Call / Message actions.
  - A red + button to add a contact.
- **CentiMessage:**
  - A clean conversation list with red unread badges and a red ✎ button to start a chat.
  - Dark charcoal bubbles for them and deep red-tinted bubbles for you (or solid red, in Settings).
  - A composer with a glowing send button.
  - If CentiDial or CentiContact isn't installed, Recents and Contacts use CentiMessage's own
    Calls and Contacts tabs.

### How they work together

- **CentiDial → CentiContact:**
  - The Contacts button opens CentiContact.
  - *Contact* opens the person's page.
  - *Save* or *Show number* opens CentiContact' "Save number" screen, or the person who has it.
  - Back returns to CentiDial.
- **CentiContact → CentiDial:** call buttons and the Dialer tab go to CentiDial. A direct call needs
  `CALL_PHONE`, asked the first time; otherwise the number opens on the keypad.
- **CentiMessage → CentiDial:** the Calls tab's dial pad and the call buttons open CentiDial's keypad.

If a companion app isn't installed, the phone's own app is used.

### CentiContact

- **Contacts tab:** everyone under dot-type A–Z headers with a call button on each.
- **Merge duplicates:** finds the same name, number or email and joins the entries with Android's own aggregation
  exceptions, so nothing is deleted and it can be undone.
- **Birthdays:** a soonest-first list and a daily reminder at a chosen hour; birthdays are edited in the contact editor.
- **Favourites tab:** starred people as tiles.
- **Search:** names, initials and numbers; an unknown number can be saved.
- **Contact page:** a halftone dot portrait, Call / Message / Email / Edit, and cards for numbers,
  emails, addresses and details. Star, edit or share (vCard).
- **Permissions:** `READ_CONTACTS` / `WRITE_CONTACTS`, plus optional `CALL_PHONE`.
- **Editing:** its own editor (`data/ContactEditor`, `ui/EditScreen`) for names, phones, emails, addresses, work and notes, with delete.
  It answers Android's insert and edit requests, so CentiDial and CentiMessage use it too. Only changed fields are written.

### CentiMessage

- An SMS app: it reads the texts on the phone, shows new ones as they arrive and replies with the SIM.
  It has no internet permission.
- **Chats:** filters (All, Personal, Business, Unread), "Copy 482913" chips for one-time codes,
  pinned, muted and blocked senders.
- **Other screens:** a conversation view with outlined or filled bubbles, profiles, and Calls /
  Contacts tabs.
- **Settings:** from the gear in the header, as in CentiDial. It has the shared look plus bubble style, text size, code chips and notification options.
- **Beside the phone's SMS app, or as it:** by default CentiMessage doesn't replace your SMS app, and read,
  pinned, starred, muted and blocked states are kept inside the app. Android holds back texts made for
  automatic code filling (SMS Retriever and WebOTP) for three hours from every app except the SMS app, so
  Settings → *Get every code* can make CentiMessage the SMS app. It then saves and sends texts itself.
  MMS and RCS aren't supported either way.
- **Send later:** write a text, tap the clock and pick a time. Waiting texts show in the chat and under *Scheduled texts*;
  they survive a restart. If the phone was off for more than six hours, it asks before sending.
- **Undo send:** a sent text waits five seconds, or until you leave the app. It can be turned off in Settings.
- **Saved replies:** the note button in an empty text box.

### CentiFiles

- Three tabs: **Files** (categories, recent files, places), **Storage** (space by type, largest folders
  and files) and **Clean** (junk, duplicates, large files, old downloads and screenshots).
- **Fast by design:** `FileIndex` reads sizes from Android's MediaStore instead of opening each file,
  keeps the list on disk, and reads it again only when MediaStore's generation number changes.
  `Snapshot` adds up every folder and category in one pass, so sizes are there on the first frame.
- Recycle bin (30 days, with Undo), zip and unzip, batch rename, search by type, size and date,
  a picture viewer and a text viewer, SD cards and USB drives. No internet permission.

**Private folder:** files moved there are copied into the app's own storage, checked, and only then removed from
where they were. It opens with a fingerprint or the screen lock, locks when the app is left, and blocks screenshots.
The files are not encrypted: an app with root access can still read them, and uninstalling CentiFiles deletes them
unless you choose to keep its data.

### CentiCalc

- Basic and scientific calculator with memory and history, a unit converter, and tools for tips,
  discounts, percentages and loans. Each theme has its own key shape and border (`KeyLook.kt`), the
  same ones CentiKeys uses. It asks for no phone permissions.
- **Currency:** converts at a rate you type, kept per pair (no internet access). **Split by person:** own items, shared items, tip and tax.

### Building them

```bash
./gradlew :centidial:assembleRelease :centicontacts:assembleRelease :messages:assembleRelease :centifiles:assembleRelease :centicalc:assembleRelease
./gradlew :centidial:testDebugUnitTest :centicontacts:testDebugUnitTest :messages:testDebugUnitTest :centifiles:testDebugUnitTest :centicalc:testDebugUnitTest
```

The unit tests include screenshot tests (Robolectric) that render the main screens to
`<module>/build/screenshots/`. CI uploads them as the `screenshots` artifact and also prints them
into the log.

All the apps are signed with the CentiMusic key (`CENTIMUSIC_KEYSTORE`, alias `centimusic`). The
shared look depends on it, and so does installing new APKs as updates.

## Visualizer and the lock screen

### How the waveform is driven

Android's `android.media.audiofx.Visualizer` requires the `RECORD_AUDIO` (microphone) permission,
so CentiMusic doesn't use it. Instead ExoPlayer is built with `MeteringRenderersFactory`, which wraps
the real audio sink in `LevelMeteringAudioSink`, a pass-through `ForwardingAudioSink`:

- Decoded PCM (16/24/32-bit integer or float) is measured in 25 ms slices; each slice's RMS level is
  stored on a dB scale with its presentation timestamp (`AudioLevelMeter`).
- The sink also reports the timestamp currently being output, so the UI shows only levels that are
  already audible. The waveform follows what you hear rather than audio that is still buffered.
- Each column of the waveform is one measured slice; smoothing is limited to a fast-attack/slow-release
  filter. Nothing is randomised. For formats that can't be measured (e.g. passthrough), the screen
  says "Live levels aren't available for this audio format" instead of faking motion.
- Metering only runs while the visualizer is on screen; the frame loop runs only while music is playing
  and the app is visible. Pausing freezes the waveform; a new track clears it. No extra permissions.

### What appears where

| Where | What you get |
| --- | --- |
| **System lock screen and notification** | Android's standard media controls from the Media3 `MediaSessionService`: title, artist, album, artwork (loaded by `ArtworkBitmapLoader`, including embedded art of imported files), play/pause, previous, next and the seek bar. Android draws these itself. Apps cannot put a custom or animated view inside the system lock-screen media controls, so the visualizer is **not** shown there. |
| **Inside CentiMusic** | The animated visualizer (Now Playing → waveform button). |
| **Optional: Settings → "Visualizer on lock screen"** (off by default) | While the visualizer is open, CentiMusic's window is allowed to show over the keyguard (`setShowWhenLocked`). If the phone locks while you're on that screen, waking it shows the visualizer without unlocking, and the controls still work. Leaving it while locked asks you to unlock first, so the rest of the app stays protected. The app never launches itself over the lock screen (Android restricts background activity starts and full-screen intents), so this only applies when the visualizer was already open. |

## Permissions

| Permission | Why |
| --- | --- |
| `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 8–12, `maxSdkVersion 32`) | Read the device's audio through MediaStore. No broad storage access is requested. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep playing in the background. |
| `POST_NOTIFICATIONS` (Android 13+) | Show the playback notification. |
| `WAKE_LOCK` | Keep the CPU awake while playing with the screen off. |
| `WRITE_EXTERNAL_STORAGE` (Android 8–9 only, `maxSdkVersion 28`) | Requested only when you delete a song; newer versions use the system delete dialog instead. |

If audio access is denied the app still works with files picked through the system file picker.

## Design

Dark: background `#080808`, text `#FFFFFF` / `#A0A0A0`, dividers `#252525`.
Light: background `#FAFAF8`, text `#111111` / `#686868`, dividers `#E5E5E2`.
Accent `#FF3030` in both. Large headings use **Doto** (dot-matrix, SIL OFL 1.1 — see
`licenses/Doto-OFL.txt`); metadata uses the system sans-serif. Icons are custom vectors drawn on a
24-unit grid with one 1.6 stroke weight.

### App icon

The CentiMusic mark is an original dot-matrix equalizer: five columns of white dots on black, with the
top dot of the tallest column in red. It is used for the launcher icon (with a monochrome layer for
themed icons), the launch screen, the animated splash and the notification.

### Controls

The main play/pause button is a red (`#FF3030`) disc with a white glyph on Now Playing, the visualizer
and the mini-player; other controls are white (black in the light theme), and active shuffle/repeat
turn red. On Now Playing the artwork is circular and sits at the centre of the pulse ring.

### Typography

Dot-matrix (Doto) is used for screen and section headings, track titles, the bottom-navigation labels,
buttons, time and duration labels and small section kickers. Song, artist and album lines in lists stay
in the sans-serif face for readability.

## Visualizer and the lock screen

### How the waveform is driven

Android's `android.media.audiofx.Visualizer` requires the `RECORD_AUDIO` (microphone) permission,
so CentiMusic doesn't use it. Instead ExoPlayer is built with `MeteringRenderersFactory`, which wraps
the real audio sink in `LevelMeteringAudioSink`, a pass-through `ForwardingAudioSink`:

- Decoded PCM (16/24/32-bit integer or float) is measured in 25 ms slices; each slice's RMS level is
  stored on a dB scale with its presentation timestamp (`AudioLevelMeter`).
- The sink also reports the timestamp currently being output, so the UI shows only levels that are
  already audible. The waveform follows what you hear rather than audio that is still buffered.
- Each column of the waveform is one measured slice; smoothing is limited to a fast-attack/slow-release
  filter. Nothing is randomised. For formats that can't be measured (e.g. passthrough), the screen
  says "Live levels aren't available for this audio format" instead of faking motion.
- Metering only runs while the visualizer is on screen; the frame loop runs only while music is playing
  and the app is visible. Pausing freezes the waveform; a new track clears it. No extra permissions.

### What appears where

| Where | What you get |
| --- | --- |
| **System lock screen and notification** | Android's standard media controls from the Media3 `MediaSessionService`: title, artist, album, artwork (loaded by `ArtworkBitmapLoader`, including embedded art of imported files), play/pause, previous, next and the seek bar. Android draws these itself. Apps cannot put a custom or animated view inside the system lock-screen media controls, so the visualizer is **not** shown there. |
| **Inside CentiMusic** | The animated visualizer (Now Playing → waveform button). |
| **Optional: Settings → "Visualizer on lock screen"** (off by default) | While the visualizer is open, CentiMusic's window is allowed to show over the keyguard (`setShowWhenLocked`). If the phone locks while you're on that screen, waking it shows the visualizer without unlocking, and the controls still work. Leaving it while locked asks you to unlock first, so the rest of the app stays protected. The app never launches itself over the lock screen (Android restricts background activity starts and full-screen intents), so this only applies when the visualizer was already open. |

## Permissions

| Permission | Why |
| --- | --- |
| `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 8–12, `maxSdkVersion 32`) | Read the device's audio through MediaStore. No broad storage access is requested. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep playing in the background. |
| `POST_NOTIFICATIONS` (Android 13+) | Show the playback notification. |
| `WAKE_LOCK` | Keep the CPU awake while playing with the screen off. |
| `WRITE_EXTERNAL_STORAGE` (Android 8–9 only, `maxSdkVersion 28`) | Requested only when you delete a song; newer versions use the system delete dialog instead. |

If audio access is denied the app still works with files picked through the system file picker.

## Design

Dark: background `#080808`, text `#FFFFFF` / `#A0A0A0`, dividers `#252525`.
Light: background `#FAFAF8`, text `#111111` / `#686868`, dividers `#E5E5E2`.
Accent `#FF3030` in both. Large headings use **Doto** (dot-matrix, SIL OFL 1.1 — see
`licenses/Doto-OFL.txt`); metadata uses the system sans-serif. Icons are custom vectors drawn on a
24-unit grid with one 1.6 stroke weight.

### App icon

The CentiMusic mark is an original dot-matrix equalizer: five columns of white dots rising from a
common baseline on black, with the top dot of the tallest column in red. It ships as an adaptive
vector icon with a monochrome layer for Android 13 themed icons, and the same mark is used for the
launch screen and the notification icon.
