package com.centimusic.player.data.preferences

/**
 * Every Now Playing visualizer, grouped by the theme it was designed for ([family]). Each theme
 * has its own visualizers and its own saved choice.
 * All are driven by the audio that is actually playing (loudness history plus frequency bands
 * measured inside the player's audio sink). Enum names are persisted.
 */
enum class PulseStyle(val family: ThemeMode, val label: String, val description: String) {
    // Dark — Emo / Gothic: red moon, petals, glowing red.
    EMO_REACTOR(ThemeMode.DARK, "Emo Reactor", "A red circular spectrum around the cover with white and red particles"),
    BLOOD_MOON(ThemeMode.DARK, "Blood Moon", "Glowing red rings and drifting atmospheric embers"),
    GOTHIC_SPECTRUM(ThemeMode.DARK, "Gothic Spectrum", "White frequency bars tipped in red, like a gothic crown"),
    DARK_WAVE(ThemeMode.DARK, "Dark Wave", "A monochrome waveform with red highlights on the loud parts"),
    FALLING_PETALS(ThemeMode.DARK, "Falling Petals", "Red petals that drift down faster and brighter with the music"),
    RED_ENERGY(ThemeMode.DARK, "Red Energy", "Reactive red energy waves that surge on every beat"),

    // Light — Japanese minimalism: sakura, mountains, quiet lines.
    ZEN_DOTS(ThemeMode.LIGHT, "Zen Dots", "A minimalist dotted circular spectrum"),
    SAKURA_PULSE(ThemeMode.LIGHT, "Sakura Pulse", "Soft pink and grey circular waves with a few blossoms"),
    MINIMAL_SPECTRUM(ThemeMode.LIGHT, "Minimal Spectrum", "Fine monochrome frequency bars"),
    FLOATING_WAVE(ThemeMode.LIGHT, "Floating Wave", "A smooth waveform floating around the cover"),
    SUNSET_RING(ThemeMode.LIGHT, "Sunset Ring", "A subtle warm-coloured circular spectrum"),
    ZEN_REACTOR(ThemeMode.LIGHT, "Zen Reactor", "Thin concentric circles that react to the music"),

    // JARVIS — futuristic AI reactor.
    SPECTRUM(ThemeMode.JARVIS, "Advanced Spectrum", "Layered spectrum rings, peaks and orbiting particles"),
    REACTOR(ThemeMode.JARVIS, "Mechanical Reactor", "Arc-reactor coils that charge and spark with the beat"),
    HUD(ThemeMode.JARVIS, "JARVIS HUD", "Counter-rotating arcs, a tick ring and a radar sweep"),
    ENERGY(ThemeMode.JARVIS, "Energy Pulse", "Shockwaves and an energy field that surge on loud hits"),
    PARTICLES(ThemeMode.JARVIS, "Particle Spectrum", "Red frequency bars that throw particles on every beat"),
    NEON(ThemeMode.JARVIS, "Red Neon Ring", "Glowing neon ring that bends with the bass"),
    GLASS(ThemeMode.JARVIS, "Glass HUD", "Frosted glass rings with a scanning readout"),
    WAVEFORM(ThemeMode.JARVIS, "Dynamic Waveform", "Circular frequency bars, mirrored inside and out"),

    // Reggae — roots, dub and vinyl.
    ROOTS(ThemeMode.REGGAE, "Roots Spectrum", "Red, yellow and green frequency bars around the record"),
    REGGAE_REACTOR(ThemeMode.REGGAE, "Reggae Reactor", "Three glowing rings for bass, mids and treble, with reactive particles"),
    DUB(ThemeMode.REGGAE, "Dub Wave", "Horizontal red, yellow and green waves that swing with the bass"),
    VINYL(ThemeMode.REGGAE, "Vinyl Pulse", "A turning record with a circular spectrum around it"),
    TROPICAL(ThemeMode.REGGAE, "Tropical Energy", "Organic colour waves and rings that pulse outward with the beat"),
    RIDDIM(ThemeMode.REGGAE, "Riddim Rings", "Pulsating coloured rings with organic particles"),
    SUNRISE(ThemeMode.REGGAE, "Sunrise Rays", "Red, gold and green rays that stretch with each frequency"),
    STEPPERS(ThemeMode.REGGAE, "Steppers Drum", "Kick, snare and hi-hat pads that fire on the beat"),

    // Nothing Dark: dot-matrix, white on black with one red light.
    DOT_MATRIX(ThemeMode.NOTHING_DARK, "Dot Matrix", "A ring of grid-aligned dots that light up with each frequency"),
    LIGHT_STRIPS(ThemeMode.NOTHING_DARK, "Light Strips", "Rounded light strips round the cover that glow with the music"),
    DOT_WAVE(ThemeMode.NOTHING_DARK, "Dot Wave", "A dotted waveform that ripples round the cover"),
    RED_DOT(ThemeMode.NOTHING_DARK, "Red Dot", "A red dot orbiting dotted rings that open on the beat"),
    SEGMENT_METER(ThemeMode.NOTHING_DARK, "Segment Meter", "Radial dotted meters with a red peak"),
    SCANLINE(ThemeMode.NOTHING_DARK, "Scanline", "A dotted dial swept by a red scan line"),

    // Nothing Light: the same language in ink on white paper.
    HALFTONE(ThemeMode.NOTHING_LIGHT, "Halftone", "Halftone dots that grow with each frequency"),
    PAPER_DOTS(ThemeMode.NOTHING_LIGHT, "Paper Dots", "Concentric dotted circles that swell with bass, mids and treble"),
    LEVEL_ARCS(ThemeMode.NOTHING_LIGHT, "Level Arcs", "Two rounded arcs that fill like level meters"),
    INK_BARS(ThemeMode.NOTHING_LIGHT, "Ink Bars", "Fine ink bars round the cover, the loudest in red"),
    DOT_ORBIT(ThemeMode.NOTHING_LIGHT, "Dot Orbit", "Dots orbiting at three speeds for bass, mids and treble"),
    TICK_DIAL(ThemeMode.NOTHING_LIGHT, "Tick Dial", "Clock ticks that stretch with the music and a red hand"),

    // Neon: synthwave glow in magenta, cyan and violet.
    NEON_SPECTRUM(ThemeMode.NEON, "Neon Spectrum", "Glowing bars that fade from magenta to cyan"),
    LASER_RINGS(ThemeMode.NEON, "Laser Rings", "Neon rings for bass, mids and treble"),
    NEON_WAVE(ThemeMode.NEON, "Neon Wave", "Two glowing waves, magenta and cyan, wrapped round the cover"),
    RETRO_GRID(ThemeMode.NEON, "Retro Grid", "A polar synthwave grid that warps with the bass"),
    LASER_BEAMS(ThemeMode.NEON, "Laser Beams", "Rotating laser beams that stretch with each frequency"),
    STARFIELD(ThemeMode.NEON, "Starfield", "Neon stars that stream outward on every beat"),

    // Lo-fi Café: warm, soft and hand-made.
    LOFI_BARS(ThemeMode.CAFE, "Lo-fi Bars", "Chunky rounded bars in caramel and espresso"),
    STEAM_RINGS(ThemeMode.CAFE, "Steam Rings", "Soft wavy rings that drift off the cover like steam"),
    LATTE_SWIRL(ThemeMode.CAFE, "Latte Art", "A caramel and rose spiral that swirls with the music"),
    RAINY_WINDOW(ThemeMode.CAFE, "Rainy Window", "Rain streaks past the cover; beats land as ripples"),
    BEAN_RING(ThemeMode.CAFE, "Bean Ring", "Coffee beans that hop outward with their frequency"),
    TAPE_WOBBLE(ThemeMode.CAFE, "Tape Wobble", "Two rings that warble like a worn cassette"),

    // Galaxy: orbits, nebulae and stars.
    PLANET_ORBITS(ThemeMode.GALAXY, "Planet Orbits", "Three moons on their orbits for bass, mids and treble"),
    NEBULA_CLOUD(ThemeMode.GALAXY, "Nebula Cloud", "Purple, blue and pink clouds that billow with the sound"),
    STAR_SPECTRUM(ThemeMode.GALAXY, "Star Spectrum", "Fine rays tipped with sparkling stars"),
    COSMIC_WAVE(ThemeMode.GALAXY, "Cosmic Wave", "Glowing waves twisting round the cover"),
    SUPERNOVA(ThemeMode.GALAXY, "Supernova", "Shockwaves and star dust thrown out on every beat"),
    STAR_LINKS(ThemeMode.GALAXY, "Constellation", "Stars joined into a figure that stretches with the music"),

    // Jazz Noir: gold deco, spotlights and smoke.
    ART_DECO(ThemeMode.JAZZ, "Art Deco", "A gold sunburst of long and short rays"),
    SPOTLIGHT(ThemeMode.JAZZ, "Spotlight", "Warm beams sweep round the cover through gold dust"),
    FLOATING_NOTES(ThemeMode.JAZZ, "Floating Notes", "Gold notes drift up and away as the band swings"),
    GOLD_GROOVE(ThemeMode.JAZZ, "Gold Groove", "Record grooves that ripple with each frequency"),
    PIANO_KEYS(ThemeMode.JAZZ, "Piano Keys", "A ring of keys that sink and light up with their notes"),
    SMOKE_RINGS(ThemeMode.JAZZ, "Smoke Rings", "Soft wine-tinted smoke rolling outward"),

    // Ocean: waves, bubbles and coral.
    ROLLING_WAVES(ThemeMode.OCEAN, "Rolling Waves", "Three sea rings that swell with bass, mids and treble"),
    BUBBLES(ThemeMode.OCEAN, "Bubbles", "Bubbles rising past the cover, more when it's loud"),
    TIDE_SPECTRUM(ThemeMode.OCEAN, "Tide Spectrum", "Water columns capped with foam"),
    WHALE_SONG(ThemeMode.OCEAN, "Whale Song", "Slow ripples that warble with the melody"),
    CORAL_BLOOM(ThemeMode.OCEAN, "Coral Bloom", "Coral branches that grow and fork with the music"),
    JELLYFISH(ThemeMode.OCEAN, "Jellyfish", "A glowing bell with swaying tentacles"),
    PIXEL_BARS(ThemeMode.ARCADE, "Pixel Bars", "Chunky 8-bit bars stacked in blocks"),
    BLOCK_STACK(ThemeMode.ARCADE, "Block Stack", "Falling blocks that pile up with the bass"),
    PIXEL_SNAKE(ThemeMode.ARCADE, "Pixel Snake", "A pixel snake that slithers round the cover"),
    STAR_SHOOTER(ThemeMode.ARCADE, "Star Shooter", "Pixel stars streaking outward on every beat"),
    POWER_METER(ThemeMode.ARCADE, "Power Meter", "A segmented power ring that charges with the music"),
    HIGH_SCORE(ThemeMode.ARCADE, "High Score", "Coins and sparkles burst out on the hits"),

    GRID_WAVE(ThemeMode.SYNTH, "Grid Wave", "A neon grid ring that ripples with the bass"),
    SUN_STRIPES(ThemeMode.SYNTH, "Sun Stripes", "Striped sun rays that stretch with the music"),
    SUN_LASERS(ThemeMode.SYNTH, "Sun Lasers", "Pink and cyan lasers fanning from the cover"),
    CHROME_EQ(ThemeMode.SYNTH, "Chrome EQ", "A chrome-capped circular equaliser"),
    VHS_GLITCH(ThemeMode.SYNTH, "VHS Glitch", "Tracking lines and colour split on the beat"),
    MOUNTAIN_LINE(ThemeMode.SYNTH, "Mountain Line", "A jagged neon mountain line round the cover"),

    FIREFLIES(ThemeMode.FOREST, "Fireflies", "Fireflies swarm and glow brighter with the music"),
    GROWING_VINES(ThemeMode.FOREST, "Growing Vines", "Vines that grow and curl with the melody"),
    LEAF_FALL(ThemeMode.FOREST, "Leaf Fall", "Leaves tumble round the cover"),
    MUSHROOM_RING(ThemeMode.FOREST, "Mushroom Ring", "A fairy ring of mushrooms that bounce on the beat"),
    POND_RIPPLES(ThemeMode.FOREST, "Pond Ripples", "Ripples spreading like a stone in a pond"),
    TREE_RINGS(ThemeMode.FOREST, "Tree Rings", "Wood-grain rings that swell with the bass"),

    SNOWFALL(ThemeMode.WINTER, "Snowfall", "Snow swirls round the cover, faster when it is loud"),
    ICE_CRYSTALS(ThemeMode.WINTER, "Ice Crystals", "Frost crystals that grow from the rim"),
    AURORA(ThemeMode.WINTER, "Aurora", "Northern-light ribbons that sway with the music"),
    FROST_BARS(ThemeMode.WINTER, "Frost Bars", "Icicle bars capped with frost"),
    SNOWFLAKE_BLOOM(ThemeMode.WINTER, "Snowflake Bloom", "A giant snowflake that blooms on the beat"),
    JINGLE_BELLS(ThemeMode.WINTER, "Jingle Bells", "Little bells that ring round the cover"),

    TAPE_REELS(ThemeMode.CASSETTE, "Tape Reels", "Twin reels spinning with the music"),
    VU_NEEDLE(ThemeMode.CASSETTE, "VU Needle", "Two swinging needles on retro dials"),
    LED_LADDER(ThemeMode.CASSETTE, "LED Ladder", "Green, amber and red LED segments"),
    TAPE_HISS(ThemeMode.CASSETTE, "Tape Hiss", "A soft wobble of tape noise round the cover"),
    REWIND_BLUR(ThemeMode.CASSETTE, "Rewind Blur", "Motion streaks that spin up with the beat"),
    MIXTAPE_STICKERS(ThemeMode.CASSETTE, "Mixtape Stickers", "Little stickers that pop out with the hits"),

    AMP_BARS(ThemeMode.ROCK, "Amp Bars", "Red and amber bars like a cranked amp"),
    LIGHTNING(ThemeMode.ROCK, "Lightning", "Bolts strike out from the cover on loud hits"),
    PYRO(ThemeMode.ROCK, "Pyro", "Fire bursts that go off on every beat"),
    STRING_SHAKE(ThemeMode.ROCK, "String Shake", "Guitar strings that shake with the riff"),
    CROWD_HANDS(ThemeMode.ROCK, "Crowd Hands", "Hands in the air bouncing round the cover"),
    STAGE_SWEEP(ThemeMode.ROCK, "Stage Sweep", "Spotlight beams sweeping round the cover"),

    SPRAY_SPLATTER(ThemeMode.GRAFFITI, "Spray Splatter", "Paint splatters that spray out on the beat"),
    BOOMBOX_BARS(ThemeMode.GRAFFITI, "Boombox Bars", "Bold bars in spray-paint colours"),
    PAINT_DRIPS(ThemeMode.GRAFFITI, "Paint Drips", "Drips running from the rim with the bass"),
    STOMP(ThemeMode.GRAFFITI, "Stomp", "A shock ring that stamps on every kick"),
    PAINT_RIPPLES(ThemeMode.GRAFFITI, "Paint Ripples", "Rings of colour rippling outward"),
    STICKER_BOMB(ThemeMode.GRAFFITI, "Sticker Bomb", "Stickers slapped round the cover"),

    HEART_BOUNCE(ThemeMode.KAWAII, "Heart Bounce", "Hearts bouncing round the cover"),
    CANDY_BARS(ThemeMode.KAWAII, "Candy Bars", "Pastel striped bars with round tips"),
    SPARKLE_BURST(ThemeMode.KAWAII, "Sparkle Burst", "Sparkles popping out with the music"),
    RAINBOW_ARC(ThemeMode.KAWAII, "Rainbow Arc", "Rainbow rings that swell with the beat"),
    BUBBLE_POP(ThemeMode.KAWAII, "Bubble Pop", "Pastel bubbles that pop on the hits"),
    STAR_RAIN(ThemeMode.KAWAII, "Star Rain", "Little stars falling past the cover"),

    HEAT_HAZE(ThemeMode.WESTERN, "Heat Haze", "A shimmering haze ring round the cover"),
    SAND_DUNES(ThemeMode.WESTERN, "Sand Dunes", "Rolling dunes that rise with the bass"),
    CAMPFIRE(ThemeMode.WESTERN, "Campfire", "Flames and sparks dancing with the music"),
    SHERIFF_STAR(ThemeMode.WESTERN, "Sheriff Star", "A gold star ring that turns with the beat"),
    CANYON_ECHO(ThemeMode.WESTERN, "Canyon Echo", "Echo rings bouncing back from the canyon"),
    TUMBLEWEED(ThemeMode.WESTERN, "Tumbleweed", "Tumbleweeds rolling round the cover"),

    SHEET_MUSIC(ThemeMode.CLASSICAL, "Sheet Music", "A staff of notes circling the cover"),
    VIOLIN_STRINGS(ThemeMode.CLASSICAL, "Violin Strings", "Four strings that vibrate with the melody"),
    CHANDELIER(ThemeMode.CLASSICAL, "Chandelier", "Crystal drops that sparkle with the music"),
    HARP_STRINGS(ThemeMode.CLASSICAL, "Harp Strings", "Golden harp strings round the cover"),
    METRONOME(ThemeMode.CLASSICAL, "Metronome", "A swinging pendulum keeping time"),
    ORCHESTRA_WAVE(ThemeMode.CLASSICAL, "Orchestra Wave", "Layered waves for strings, brass and winds"),

    CLOVER_BLOOM(ThemeMode.CLOVER, "Clover Bloom", "Four leaves that open round the cover with the bass"),
    CLOVER_RING(ThemeMode.CLOVER, "Clover Ring", "Little clovers that grow with their own frequency"),
    STEM_BARS(ThemeMode.CLOVER, "Stem Bars", "Fine sage bars, each tipped with a dewdrop"),
    LUCKY_FRAME(ThemeMode.CLOVER, "Lucky Frame", "Thin rings and turning square frames"),
    DASHED_ORBIT(ThemeMode.CLOVER, "Dashed Orbit", "Dashed rings that turn against each other"),
    CLOVER_DRIFT(ThemeMode.CLOVER, "Clover Drift", "Clovers floating down past the cover"),
    MEADOW_WAVE(ThemeMode.CLOVER, "Meadow Wave", "Soft lines that sway like grass in the wind"),
    COZY_HEARTS(ThemeMode.CLOVER, "Cozy Hearts", "Outlined hearts drifting out on the beat"),

    SCALLOP_BLOOM(ThemeMode.WALLPAPER, "Scallop Bloom", "Soft scalloped rings that swell with the bass"),
    PILL_BARS(ThemeMode.WALLPAPER, "Pill Bars", "Chunky rounded bars in your two main colors"),
    SHAPE_PARADE(ThemeMode.WALLPAPER, "Shape Parade", "Little shapes circling, each growing with its own frequency"),
    TONAL_RINGS(ThemeMode.WALLPAPER, "Tonal Rings", "Layered shades for bass, middle and treble"),
    WAVY_RING(ThemeMode.WALLPAPER, "Wavy Ring", "Two thick wavy lines rolling past each other"),
    PILL_ORBIT(ThemeMode.WALLPAPER, "Pill Orbit", "Curved pills that thicken as they turn"),
    SHAPE_CONFETTI(ThemeMode.WALLPAPER, "Shape Confetti", "Shapes popping out from the cover on the beat"),
    PEBBLE_DRIFT(ThemeMode.WALLPAPER, "Pebble Drift", "Soft shapes floating down past the cover");

    companion object {
        /** Saved value meaning "use the theme's own visualizer". */
        const val FOLLOW_THEME = "FOLLOW_THEME"

        /** The visualizer each theme starts with. */
        fun defaultFor(theme: ThemeMode): PulseStyle = when (theme) {
            ThemeMode.DARK -> EMO_REACTOR
            ThemeMode.LIGHT -> ZEN_DOTS
            ThemeMode.JARVIS -> SPECTRUM
            ThemeMode.REGGAE -> ROOTS
            ThemeMode.NOTHING_DARK -> LIGHT_STRIPS
            ThemeMode.NOTHING_LIGHT -> TICK_DIAL
            ThemeMode.NEON -> NEON_SPECTRUM
            ThemeMode.CAFE -> LOFI_BARS
            ThemeMode.GALAXY -> PLANET_ORBITS
            ThemeMode.JAZZ -> ART_DECO
            ThemeMode.OCEAN -> ROLLING_WAVES
            ThemeMode.ARCADE -> PIXEL_BARS
            ThemeMode.SYNTH -> GRID_WAVE
            ThemeMode.FOREST -> FIREFLIES
            ThemeMode.WINTER -> SNOWFALL
            ThemeMode.CASSETTE -> TAPE_REELS
            ThemeMode.ROCK -> AMP_BARS
            ThemeMode.GRAFFITI -> SPRAY_SPLATTER
            ThemeMode.KAWAII -> HEART_BOUNCE
            ThemeMode.WESTERN -> CAMPFIRE
            ThemeMode.CLASSICAL -> SHEET_MUSIC
            ThemeMode.CLOVER -> CLOVER_BLOOM
            ThemeMode.WALLPAPER -> SCALLOP_BLOOM
        }

        fun forTheme(theme: ThemeMode): List<PulseStyle> = entries.filter { it.family == theme }

        /**
         * Restores a saved style; null means follow the theme. Styles from older versions map to
         * their closest replacement.
         */
        fun fromSaved(name: String?): PulseStyle? = when (name) {
            null, FOLLOW_THEME -> null
            "ORBIT" -> REACTOR
            "SONAR", "RADAR" -> GLASS
            "WAVE" -> WAVEFORM
            "GALAXY", "LOCK_ON" -> ENERGY
            "SPEAKER" -> REGGAE_REACTOR
            "BASSLINE" -> TROPICAL
            "DOTS" -> EMO_REACTOR
            "HALO" -> BLOOD_MOON
            "MONO_WAVE" -> DARK_WAVE
            "GLYPH_MATRIX", "GLYPH_STRIPS", "SEGMENT_ARC" -> GOTHIC_SPECTRUM
            "RADIAL_SCOPE" -> RED_ENERGY
            "ORBIT_DOTS" -> FALLING_PETALS
            "SOFT_SPECTRUM", "LINE_SPECTRUM" -> MINIMAL_SPECTRUM
            "ELEGANT_WAVE" -> FLOATING_WAVE
            "GENTLE_PULSE", "INK_RIPPLE" -> ZEN_REACTOR
            "PETAL_BLOOM" -> SAKURA_PULSE
            "PEARL_HALO", "CONSTELLATION" -> ZEN_DOTS
            else -> entries.firstOrNull { it.name == name }
        }
    }
}
