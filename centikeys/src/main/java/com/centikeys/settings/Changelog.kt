package com.centikeys.settings

/** One update in the "What's new" list. */
data class Release(val title: String, val date: String, val items: List<String>)

/** CentiKeys updates, newest first. Add a new entry at the top with each update. */
val Changelog = listOf(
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
