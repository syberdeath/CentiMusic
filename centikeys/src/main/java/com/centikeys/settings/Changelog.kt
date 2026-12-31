package com.centikeys.settings

/** One update in the "What's new" list. */
data class Release(val title: String, val date: String, val items: List<String>)

/** CentiKeys updates, newest first. Add a new entry at the top with each update. */
val Changelog = listOf(
    Release(
        "Day and night themes",
        "Dec 31, 2026",
        listOf("With Match CentiMusic, the keys follow the day and night themes you set in any other Centi app"),
    ),
    Release(
        "Autocorrect, shortcuts and swiping",
        "Dec 31, 2026",
        listOf(
            "Typos are fixed after a space: teh becomes the. Delete brings back what you typed, and it is left alone from then on",
            "Shortcuts: make a short word such as addr type a whole address. Typing, Shortcuts",
            "Swipe typing: slide over the letters to type a word, then pick another one above the keys if needed",
            "Far more words to choose from while typing",
        ),
    ),
    Release(
        "Your emails, and surer keys",
        "Dec 31, 2026",
        listOf(
            "Email addresses you've typed before are suggested, also in login fields. See or remove them in Typing, Email addresses",
            "After the @, common endings such as gmail.com are one tap",
            "No dead spots: a touch between two keys always types the nearest one",
            "Fast two-thumb typing keeps your letters in the right order",
            "Swiping left from delete no longer triggers the phone's Back gesture",
        ),
    ),
    Release(
        "Pick your font",
        "Dec 30, 2026",
        listOf(
            "Typing, Font: ten typefaces, your phone's own font, or the usual one, for the keys and these settings",
            "The font is shared with your other Centi apps",
            "The scenery behind these settings now moves; the keyboard itself stays still so it never distracts",
        ),
    ),
    Release(
        "Wallpaper theme",
        "Dec 29, 2026",
        listOf("A new theme that takes its colors from your wallpaper (Material You), light or dark with your phone"),
    ),
    Release(
        "Clover theme",
        "Dec 26, 2026",
        listOf("A new theme with fine sage lines, a framed clover and deep leaf green behind the keys"),
    ),
    Release(
        "New app icon",
        "Dec 24, 2026",
        listOf("A simple icon: a white keyboard on purple", "The launch animation shows the new icon"),
    ),
    Release(
        "Cleaner settings",
        "Dec 22, 2026",
        listOf(
            "Settings redesigned with more room, larger text and an easier-to-read font",
            "A large preview tops both Themes and Style, so you see every change as you make it",
            "Theme tiles are bigger and simpler, three to a row on most phones",
            "Key shape, key borders and colours are now together in Style",
            "Setup shows one step at a time",
            "Fixed: theme previews drew their scenery twice, such as two moons on Emo",
        ),
    ),
    Release(
        "Every theme, its own keys",
        "Dec 22, 2026",
        listOf(
            "Each theme now has its own key shape and borders: arches for Emo, cut plates for JARVIS, leaves for Forest, ice crystals for Winter, guitar picks for Rock Stage, gilded frames for Concert Hall, tape-deck buttons for Cassette, leaning keys for Synthwave and more",
            "Colours checked against CentiMusic and corrected: Concert Hall is wine red and gold, Retro Arcade purple and green, Graffiti spray green and pink, and Neon and Synthwave show their two-colour neon",
            "Style → Keys changes the shape and borders of the theme you're on, and every theme remembers its own. Reset goes back to the theme's design",
            "New shapes: Leaf, Arch, Pick, Ticket and Slant. New borders: Double, Raised and Edge light",
            "Key shape and border choices made before this update start again from each theme's own design",
                    ),
    ),
    Release(
        "Themes, redesigned",
        "Dec 22, 2026",
        listOf(
            "Every CentiMusic theme has its own key design now instead of the same dark keys: Reggae has rows of red, gold and green keys on deep jungle green, Kawaii has pastel rows, Arcade has coin-yellow letters, Jazz Noir has brass details, and so on",
            "All themes in one grid: no more CentiMusic and Keyboard tabs",
            "HUD effects are gone (frame, reactor space bar, shockwaves, light trail, boot line and curved rows). Only the theme switch glitch stays, under Style → Effects",
        ),
    ),
    Release(
        "A new CentiKeys",
        "Dec 22, 2026",
        listOf(
            "Redesigned from the ground up: a cleaner, calmer app with big page titles and a dot-matrix touch",
            "New floating dock at the bottom for Themes, Style, Typing and About, with pages that slide between each other",
            "Themes is now a compact gallery: the theme you pick sits in a small preview strip at the top, then three tiles to a row with All, CentiMusic and Keyboard filters, so many more themes fit on screen",
            "No more mascots on the theme cards: just the scenery and the keyboard in each theme's colours",
            "Picking a theme previews it; an Apply button floats above the dock until you apply it",
            "Style opens with a live look at your keyboard; Typing opens with a field to try it",
            "Every setting uses the same new cards, rows and switches, and works in dark and light",
            "Brand-new icon: a keycap with a dot-matrix K and one red dot. On Android 12 and later it drops in, presses and types itself when the app opens",
            "Everything you had set is kept, and the keyboard itself is unchanged",
        ),
    ),
    Release(
        "CentiMusic themes",
        "Dec 21, 2026",
        listOf(
            "CentiKeys joins CentiMusic, CentiDial, CentiContact and CentiMessage, built and signed together",
            "All 21 CentiMusic themes as keyboard themes, each with its own colours and scenery behind the keys: Nothing Dark, Nothing Light, Emo, Zen, JARVIS, Reggae, Neon, Lo-fi Café, Galaxy, Jazz Noir, Ocean, Retro Arcade, Synthwave, Forest, Winter, Cassette, Rock Stage, Graffiti, Kawaii, Western and Concert Hall",
            "Match CentiMusic (the new default): the keyboard wears whatever theme CentiMusic is wearing and changes with it the next time it opens",
            "Settings now wear the keyboard theme in use: its colours, and its scenery for CentiMusic themes",
            "Cleaner theme cards: each theme's mascot moves in the top-left corner, over the keyboard in its colours, with its scenery behind",
            "The settings header shows the mascot of the theme in use, moving, in place of the logo",
            "Themes in Settings are grouped into CentiMusic themes and keyboard themes",
            "New CentiKeys icon in the CentiSuite style: a dot keyboard with one red key inside the arc ring. On Android 12 and later it animates when the app opens: the ring draws in and turns, the keys light up and the red key blinks",
            "Settings tidied up: the setup steps scroll with the page, choices wrap instead of running off the edge, colours are a row of swatches, and every section lines up",
            "Settings fit any screen: small phones, tablets and landscape, where they sit centred",
            "Your own themes, custom colours and photo background are unchanged",
        ),
    ),
    Release(
        "Voice core & dot stickers",
        "Dec 3, 2026",
        listOf(
            "Voice typing inside the keyboard: tap the mic for the HUD voice panel. Say “new line”, “delete that”, “send” or “stop”",
            "Hold a key for accents and symbols (é, ñ, ü…); hold the period for ! ? , and more",
            "Personal dictionary: CentiKeys learns your words and suggests them first (on your phone only)",
            "Dot stickers: animated dot-matrix stickers (LOL, GG, ♥…) or your own scrolling text, made on your phone",
            "Key sounds: Tick, Mechanical or Pop, one per key with no delay, even when typing fast",
            "Press styles: Sink, Pop, Ripple or Glow",
            "Key fonts: Dot matrix, Clean or Mono",
            "Space no longer jumps back to letters while typing numbers",
            "Fixes: vibration and press style changes apply at once, voice stays off in password fields and stops when you leave a field, accent row stays on screen, GIF grid and downloads more reliable",
        ),
    ),
    Release(
        "Crimson Plate & faster typing",
        "Dec 3, 2026",
        listOf(
            "New Crimson Plate theme: CENTICORE header, beveled keys, armour space bar and a glowing emblem",
            "New Crimson Core, Gold Core and Titanium themes with edge-lit keys",
            "Keys no longer redraw on every key press, so typing feels snappier",
            "The reactor and emblem rest while you're not typing, saving battery",
            "Themes picked from the keyboard now show in Settings",
            "This What's new page",
        ),
    ),
    Release(
        "HUD pack",
        "Dec 2, 2026",
        listOf(
            "HUD effects: frame, reactor space bar, shockwave presses, light trail, terminal boot line, glitch",
            "Hold the emoji key for the radial menu",
            "Type / for commands: /calc, /time, /date, /upper, /flip, /shrug and more",
            "Smart clipboard chips for codes, links, phone numbers and emails",
            "One-handed and floating keyboard modes, with curved rows",
            "ARC, Hologram and Crimson Gold themes; Chamfer, Outline and Hexagon keys; Wave glyph",
        ),
    ),
    Release(
        "GIFs & Blaster",
        "Nov 30, 2026",
        listOf(
            "GIF search, ready to use",
            "Newer emoji",
            "Key shapes and more Glyph styles, including Blaster",
            "Bauhaus theme",
            "Space below keys picks itself on phones with gesture navigation",
        ),
    ),
    Release(
        "Typing & layouts",
        "Nov 29, 2026",
        listOf(
            "Fixed letters being dropped when typing fast",
            "QWERTZ, AZERTY, Colemak and Dvorak layouts, and a number pad",
            "Emoji panel, clipboard history, text editing and photo backgrounds",
            "Slide the space bar to move the cursor; swipe left on backspace to delete words",
            "Key borders, key popup and the Glyph light",
        ),
    ),
    Release(
        "First release",
        "Nov 28, 2026",
        listOf("CentiKeys: a Nothing-inspired keyboard with themes"),
    ),
)
