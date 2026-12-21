# CentiKeys

A Nothing-inspired Android keyboard with themes. It is a separate app from CentiMusic, with its own
package (`com.centikeys`) and APK, and it lives in this repository as the `:centikeys` module.

> Independent project, not affiliated with Nothing Technology Ltd., and it does not use Nothing's logos.

## Keyboard
Rounded translucent keys with dot-matrix (Doto) letters, digit hints on the top row (long-press to
type the number), a space bar with a dotted wordmark and accent dot, a key popup above the finger,
spring keypress animation and haptics. Shift / double-tap caps lock, auto-capitalisation, two symbol
layers, optional number row, backspace repeat, double-space period, and an enter key that follows the
field (search, send, go, next, done).

A toolbar sits above the keys: the CENTIKEYS wordmark, then dotted icons for clipboard,
settings, themes, more and hide keyboard. While a word is being typed it turns into three word suggestions
(offline, and off in password and incognito fields).

- **Emoji**: nine categories (including Unicode 15.1 emoji) plus recently used; emoji the phone can't draw are hidden.
- **Clipboard**: text copied while the keyboard runs, tap to paste. Kept in memory only, never
  saved, and text marked sensitive by the source app is skipped.
- **Themes**: switch theme straight from the keyboard.
- **More**: voice typing, switch keyboard, hide keyboard,
  settings, and switches for number row, key popup, vibration and suggestions.

- **Space bar cursor**: slide along the space bar to move the cursor.
- **Swipe to delete words**: swipe left from backspace; each step further left adds a word.
- **Text editing** (in More): arrows, Home/End, Select mode, select all, copy, cut, paste, undo,
  redo and delete.
- **Glyph light**: a row of dots along the top ripples out from each key press.
- **Background photo**: any photo behind the keys, dimmed and optionally frosted; copied into the
  app's private storage.

Letter layouts: QWERTY, QWERTZ, AZERTY, Colemak and Dvorak (Typing → Keyboard layout).
Number pad: a phone-style pad (1–9 grid, 0, ., −, space, ⌫, enter) opens in number and phone fields, or from More → Number pad.

Key borders: None, Thin, Bold, Dotted or Glow (Style → Key borders). Key shape: Rounded, Soft, Pill or
Square (Style → Key shape). Glyph light styles: Ripple, Sweep, Sparkle, Pulse or Blaster (a tiny dot ship that shoots with every key).

**GIFs**: the toolbar's GIF button opens trending GIFs, quick categories and search (typed with the
keyboard). GIFs are sent as real animated GIFs where the app accepts them, otherwise as a link. The GIPHY
API key is built in at compile time from the `GIPHY_API_KEY` CI secret; there's nothing to set up in the app. Only
GIF searches go online; this is the only reason CentiKeys has the internet permission.

- **Smart clipboard**: copy a one-time code, link, phone number or email and a chip offers to paste
  the code, open the link, call or write.
- **Boot animation**: rows power on and the Glyph strip sweeps when the keyboard opens.
- **Keyboard modes**: full, one-handed (left or right, with a side strip) or floating (drag it anywhere).
- The Glyph light gets brighter and wider the faster you type. ARC theme: navy HUD with cyan glow and
  a scan line on the space bar. Key shapes add Chamfer (cut corners) and Outline.

- **HUD effects** (each switchable): HUD frame, reactor space bar, shockwave presses with a reticle,
  light trail, terminal boot line, theme-switch glitch, curved one-handed rows.
- **Radial menu**: hold the emoji key, slide to clipboard, GIF, edit, themes, one-handed or settings.
- **Commands**: type `/` for `/time`, `/date`, `/calc 12*8`, `/upper`, `/lower`, `/title`, `/flip`,
  `/shrug`, `/tableflip`; tap the result to insert it.
- Themes add Crimson Gold, Hologram, and the Core set (Crimson Core, Gold Core, Titanium: edge-lit armour keys, an angled frame and a coloured reactor core); key shapes add Hexagon; Glyph styles add Wave.

Key height is adjustable in the app (75–130%).
- **Voice typing**: the mic on the toolbar opens a HUD voice panel (a core with rotating arcs and a
  dot ring that follows your voice) and types what you say, phrase after phrase. Spoken commands:
  “new line”, “delete that”, “send”, “stop”; spoken punctuation (“comma”, “question mark”…).
  Uses the phone's speech recognizer; the microphone is asked for on first use.
- **Long-press accents**: hold a letter for its accents (é è ê ë…), slide to one and lift; the top
  row offers its digit first. Hold the period for ! ? , ' " : ; - @.
- **Personal dictionary**: learns the words you type (on the phone only, never in password fields)
  and suggests them first. Clear it in Typing → Dictionary.
- **Dot stickers**: DOT in the GIF panel. Animated dot-matrix stickers made on the phone (no GIPHY
  needed), or type your own text to send it scrolling.
- **Key sounds** (Tick, Mechanical, Pop; generated, silent when the phone is), **press styles**
  (Sink, Pop, Ripple, Glow) and **key fonts** (Dot matrix, Clean, Mono).

## Themes
Dark, Red (glowing borders), Light, Nothing (pure black, dotted, red accent), Bauhaus (keys in five bold colours) and Custom (background,
key, key text, accent and border colours with an HSV colour picker and hex entry). The app shows
setup steps, a working live preview, theme cards, the colour list and an **Apply theme** button.
Settings are saved in DataStore; an open keyboard changes immediately.

## Build
`./gradlew :centikeys:assembleRelease` · tests: `./gradlew :centikeys:testDebugUnitTest`.
CI uploads `CentiKeys.apk` next to `CentiMusic.apk`.
