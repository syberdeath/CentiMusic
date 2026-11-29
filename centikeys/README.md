# CentiKeys

A Nothing-inspired Android keyboard with themes. It is a separate app from CentiMusic, with its own
package (`com.centikeys`) and APK, and it lives in this repository as the `:centikeys` module.

> Independent project, not affiliated with Nothing Technology Ltd., and it does not use Nothing's logos.

## Keyboard
Rounded translucent glass keys, dot-matrix (Doto) letters, a pill suggestion bar with a dotted logo
and microphone, a dotted space bar, spring keypress animation and haptics. Shift / double-tap caps
lock, auto-capitalisation, two symbol layers, optional number row, backspace repeat, double-space
period, and an enter key that follows the field (search, send, go, next, done). Offline word
completion is turned off in password and incognito fields. The microphone hands over to an installed
voice-typing keyboard. Tapping the logo opens the app.

The emoji key opens an emoji panel with categories (smileys, people, animals & nature, food, activities,
travel, objects, symbols, flags) and recently used emoji; emoji the phone can't draw are hidden.
A key popup shows the pressed letter above your finger (can be turned off), and a hide button sits
in the suggestion bar. Key height is adjustable in the app (75–130%), and keys default to a near-square shape.

## Themes
Dark, Red (glowing borders), Light, Nothing (pure black, dotted, red accent) and Custom (background,
key, key text, accent and border colours with an HSV colour picker and hex entry). The app shows
setup steps, a working live preview, theme cards, the colour list and an **Apply theme** button.
Settings are saved in DataStore; an open keyboard changes immediately.

## Build
`./gradlew :centikeys:assembleRelease` · tests: `./gradlew :centikeys:testDebugUnitTest`.
CI uploads `CentiKeys.apk` next to `CentiMusic.apk`.
