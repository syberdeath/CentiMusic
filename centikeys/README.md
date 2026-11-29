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

A toolbar sits above the keys: the CENTIKEYS wordmark, then dotted icons for emoji, clipboard,
settings, themes, more and hide keyboard. While a word is being typed it turns into three word suggestions
(offline, and off in password and incognito fields).

- **Emoji**: nine categories plus recently used; emoji the phone can't draw are hidden.
- **Clipboard**: text copied while the keyboard runs, tap to paste. Kept in memory only, never
  saved, and text marked sensitive by the source app is skipped.
- **Themes**: switch theme straight from the keyboard.
- **More**: voice typing (hands over to an installed voice keyboard), switch keyboard, hide keyboard,
  settings, and switches for number row, key popup, vibration and suggestions.

Key height is adjustable in the app (75–130%).

## Themes
Dark, Red (glowing borders), Light, Nothing (pure black, dotted, red accent) and Custom (background,
key, key text, accent and border colours with an HSV colour picker and hex entry). The app shows
setup steps, a working live preview, theme cards, the colour list and an **Apply theme** button.
Settings are saved in DataStore; an open keyboard changes immediately.

## Build
`./gradlew :centikeys:assembleRelease` · tests: `./gradlew :centikeys:testDebugUnitTest`.
CI uploads `CentiKeys.apk` next to `CentiMusic.apk`.
