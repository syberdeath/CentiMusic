package com.centimusic.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.components.SuiteApp
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.components.SuiteMark
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.navigation.Routes
import com.centimusic.player.ui.components.BottomNavBar
import com.centimusic.player.ui.components.EmissionClock
import com.centimusic.player.ui.components.HeroOrb
import com.centimusic.player.ui.theme.CentiMusicTheme
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders CentiMusic's home HUD and suite bar to build/screenshots/ for review without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class ScreenshotTest {

    /** One theme family's pulse styles side by side, in that theme's palette, mid-song. */
    private fun pulses(name: String, family: ThemeMode, time: Float, level: Float) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiMusicTheme(family) {
                val colors = NmTheme.colors
                val history = FloatArray(72) { i -> (0.5f + 0.5f * kotlin.math.sin(i * 0.37f) * kotlin.math.cos(i * 0.11f)).coerceIn(0.05f, 1f) * (0.4f + 0.6f * level) }
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(colors.background).padding(8.dp)) {
                    com.centimusic.player.data.preferences.PulseStyle.forTheme(family).chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth().weight(1f)) {
                            pair.forEach { style ->
                                Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                        with(com.centimusic.player.ui.pulse.PulseTestHook) {
                                            draw(style, level, history, time, colors.textPrimary, colors.accent, accent2 = colors.accent2)
                                        }
                                        drawCircle(colors.surfaceHigh, radius = size.minDimension / 2f * 0.76f)
                                    }
                                    Text(style.label, color = colors.textSecondary, modifier = Modifier.align(Alignment.BottomCenter))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** The Now Playing controls stack (visualizer frame, waveform, seek, controls, volume) with fake audio. */
    @Test fun playerControls() {
        captureRoboImage("build/screenshots/06_player_controls.png") {
            CentiMusicTheme(ThemeMode.DARK) {
                val colors = NmTheme.colors
                val pulse = androidx.compose.runtime.remember {
                    com.centimusic.player.ui.pulse.ArtworkPulse(72, true).apply {
                        activityState = androidx.compose.runtime.mutableStateOf(1f)
                        for (i in engine.history.indices) engine.history[i] = (0.45f + 0.45f * kotlin.math.sin(i * 0.5f) * kotlin.math.cos(i * 0.13f)).coerceIn(0.05f, 1f)
                        for (i in engine.bands.indices) engine.bands[i] = (0.9f - i * 0.04f) * (0.7f + 0.3f * kotlin.math.sin(i * 1.3f))
                    }
                }
                val history = pulse.engine.history
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxSize().background(colors.background).padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(340.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            with(com.centimusic.player.ui.pulse.PulseTestHook) {
                                draw(com.centimusic.player.data.preferences.PulseStyle.SPECTRUM, 0.8f, history, 6.2f, colors.textPrimary, colors.accent, pulse.engine.bands)
                            }
                            drawCircle(androidx.compose.ui.graphics.Color(0xFF2A2A2A), radius = size.minDimension / 2f * 0.76f)
                        }
                    }
                    Text("Midnight Circuit", style = NmTheme.type.trackTitle, color = colors.textPrimary)
                    Text("Arc Lights", style = NmTheme.type.title, color = colors.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    com.centimusic.player.ui.player.WaveformStrip(pulse)
                    com.centimusic.player.ui.player.NeonSeekBar(positionMs = 84_000, durationMs = 214_000, playing = false, onSeek = {})
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val icons = com.centimusic.player.ui.theme.NmIcons
                        com.centimusic.player.ui.player.HudButton(icons.Shuffle, "Shuffle", {}, active = true, size = 44.dp, iconSize = 20.dp)
                        com.centimusic.player.ui.player.HudButton(icons.Previous, "Previous", {}, size = 54.dp, iconSize = 24.dp)
                        com.centimusic.player.ui.player.HudPlayButton(true, pulse, { 2f }, onClick = {})
                        com.centimusic.player.ui.player.HudButton(icons.Next, "Next", {}, size = 54.dp, iconSize = 24.dp)
                        com.centimusic.player.ui.player.HudButton(icons.Repeat, "Repeat", {}, size = 44.dp, iconSize = 20.dp)
                    }
                    com.centimusic.player.ui.player.VolumeControl()
                }
            }
        }
    }

    @Test fun pulsesJarvis() = pulses("04_pulses_jarvis", ThemeMode.JARVIS, time = 7.3f, level = 0.85f)
    @Test fun pulsesDark() = pulses("05_pulses_dark", ThemeMode.DARK, time = 5.1f, level = 0.7f)
    @Test fun pulsesLight() = pulses("05_pulses_light", ThemeMode.LIGHT, time = 3.1f, level = 0.6f)
    @Test fun pulsesReggae() = pulses("05_pulses_reggae", ThemeMode.REGGAE, time = 4.4f, level = 0.8f)
    @Test fun pulsesNothingDark() = pulses("06_pulses_nothing_dark", ThemeMode.NOTHING_DARK, time = 4.2f, level = 0.75f)
    @Test fun pulsesNothingLight() = pulses("06_pulses_nothing_light", ThemeMode.NOTHING_LIGHT, time = 3.6f, level = 0.7f)
    @Test fun pulsesNeon() = pulses("06_pulses_neon", ThemeMode.NEON, time = 5.3f, level = 0.8f)
    @Test fun pulsesCafe() = pulses("07_pulses_cafe", ThemeMode.CAFE, time = 4.7f, level = 0.75f)
    @Test fun pulsesGalaxy() = pulses("08_pulses_galaxy", ThemeMode.GALAXY, time = 6.1f, level = 0.8f)
    @Test fun pulsesJazz() = pulses("09_pulses_jazz", ThemeMode.JAZZ, time = 5.5f, level = 0.75f)
    @Test fun pulsesOcean() = pulses("09_pulses_ocean", ThemeMode.OCEAN, time = 4.9f, level = 0.8f)
    @Test fun pulsesArcade() = pulses("10_pulses_arcade", ThemeMode.ARCADE, time = 4.1f, level = 0.8f)
    @Test fun pulsesSynth() = pulses("10_pulses_synth", ThemeMode.SYNTH, time = 4.4f, level = 0.8f)
    @Test fun pulsesForest() = pulses("10_pulses_forest", ThemeMode.FOREST, time = 4.7f, level = 0.8f)
    @Test fun pulsesWinter() = pulses("10_pulses_winter", ThemeMode.WINTER, time = 5.0f, level = 0.8f)
    @Test fun pulsesCassette() = pulses("10_pulses_cassette", ThemeMode.CASSETTE, time = 5.3f, level = 0.8f)
    @Test fun pulsesRock() = pulses("10_pulses_rock", ThemeMode.ROCK, time = 5.6f, level = 0.8f)
    @Test fun pulsesGraffiti() = pulses("10_pulses_graffiti", ThemeMode.GRAFFITI, time = 5.9f, level = 0.8f)
    @Test fun pulsesKawaii() = pulses("10_pulses_kawaii", ThemeMode.KAWAII, time = 6.2f, level = 0.8f)
    @Test fun pulsesWestern() = pulses("10_pulses_western", ThemeMode.WESTERN, time = 6.5f, level = 0.8f)
    @Test fun pulsesClassical() = pulses("10_pulses_classical", ThemeMode.CLASSICAL, time = 6.8f, level = 0.8f)

    /** Each theme's own Now Playing layout, with fake audio and no player behind it. */
    private fun nowPlaying(name: String, mode: ThemeMode) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiMusicTheme(mode) {
                val pulse = androidx.compose.runtime.remember {
                    com.centimusic.player.ui.pulse.ArtworkPulse(72, true).apply {
                        activityState = androidx.compose.runtime.mutableStateOf(1f)
                        for (i in engine.history.indices) engine.history[i] = (0.45f + 0.45f * kotlin.math.sin(i * 0.5f) * kotlin.math.cos(i * 0.13f)).coerceIn(0.05f, 1f)
                        for (i in engine.bands.indices) engine.bands[i] = (0.9f - i * 0.04f) * (0.7f + 0.3f * kotlin.math.sin(i * 1.3f))
                    }
                }
                val song = com.centimusic.player.data.media.Song(
                    "content://centimusic.test/track/1", "Midnight Circuit", "Nova Reyes", "Neon Atlas", 1L, 214_000L, 1, 2024, 0L, "Music",
                    com.centimusic.player.data.media.SongSource.IMPORTED,
                )
                val playback = com.centimusic.player.playback.PlaybackState(connected = true, current = song, isPlaying = true, durationMs = 214_000L, hasNext = true, repeatMode = 2)
                val motion = com.centimusic.player.ui.player.ArtworkMotion(true).apply { phase = 3.2f }
                val noop = {}
                val model = com.centimusic.player.ui.player.NowPlayingModel(
                    song = song, playback = playback, positionMs = 84_000L, shownPositionMs = 84_000L, scrubbing = false, isLiked = true,
                    pulse = pulse, motion = motion,
                    output = com.centimusic.player.playback.OutputDevice("Phone speaker", com.centimusic.player.playback.OutputKind.PHONE),
                    status = "", cardScale = 1f, glyphArtwork = false,
                    swipeX = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) },
                    swipeY = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) },
                    actions = com.centimusic.player.ui.player.NowPlayingActions(
                        noop, noop, noop, noop, noop, noop, {}, {}, noop, noop, noop, noop, noop, noop, noop, noop, noop,
                    ),
                )
                Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
                    com.centimusic.player.ui.theme.LocalThemeUi.current.NowPlaying(model)
                }
            }
        }
    }

    @Test fun nowPlayingJarvis() = nowPlaying("20_now_playing_jarvis", ThemeMode.JARVIS)
    @Test fun nowPlayingDark() = nowPlaying("21_now_playing_dark", ThemeMode.DARK)
    @Test fun nowPlayingLight() = nowPlaying("22_now_playing_light", ThemeMode.LIGHT)
    @Test fun nowPlayingReggae() = nowPlaying("23_now_playing_reggae", ThemeMode.REGGAE)
    @Test fun nowPlayingNothingDark() = nowPlaying("24_now_playing_nothing_dark", ThemeMode.NOTHING_DARK)
    @Test fun nowPlayingNothingLight() = nowPlaying("25_now_playing_nothing_light", ThemeMode.NOTHING_LIGHT)
    @Test fun nowPlayingNeon() = nowPlaying("26_now_playing_neon", ThemeMode.NEON)
    @Test fun nowPlayingCafe() = nowPlaying("27_now_playing_cafe", ThemeMode.CAFE)
    @Test fun nowPlayingGalaxy() = nowPlaying("28_now_playing_galaxy", ThemeMode.GALAXY)
    @Test fun nowPlayingJazz() = nowPlaying("29_now_playing_jazz", ThemeMode.JAZZ)
    @Test fun nowPlayingOcean() = nowPlaying("29_now_playing_ocean", ThemeMode.OCEAN)
    @Test fun nowPlayingArcade() = nowPlaying("30_now_playing_arcade", ThemeMode.ARCADE)
    @Test fun nowPlayingSynth() = nowPlaying("30_now_playing_synth", ThemeMode.SYNTH)
    @Test fun nowPlayingForest() = nowPlaying("30_now_playing_forest", ThemeMode.FOREST)
    @Test fun nowPlayingWinter() = nowPlaying("30_now_playing_winter", ThemeMode.WINTER)
    @Test fun nowPlayingCassette() = nowPlaying("30_now_playing_cassette", ThemeMode.CASSETTE)
    @Test fun nowPlayingRock() = nowPlaying("30_now_playing_rock", ThemeMode.ROCK)
    @Test fun nowPlayingGraffiti() = nowPlaying("30_now_playing_graffiti", ThemeMode.GRAFFITI)
    @Test fun nowPlayingKawaii() = nowPlaying("30_now_playing_kawaii", ThemeMode.KAWAII)
    @Test fun nowPlayingWestern() = nowPlaying("30_now_playing_western", ThemeMode.WESTERN)
    @Test fun nowPlayingClassical() = nowPlaying("30_now_playing_classical", ThemeMode.CLASSICAL)

    /** Each theme's navigation bar and backdrop. */
    @Test fun navBars() {
        captureRoboImage("build/screenshots/24_nav_bars.png") {
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                ThemeMode.entries.forEach { mode ->
                    CentiMusicTheme(mode) {
                        Box(Modifier.fillMaxWidth().weight(1f).background(NmTheme.colors.background)) {
                            com.centimusic.player.ui.theme.LocalThemeUi.current.Backdrop()
                            Text(mode.label, style = NmTheme.type.screenTitle, color = NmTheme.colors.textPrimary, modifier = Modifier.padding(24.dp))
                            com.centimusic.player.ui.theme.LocalThemeUi.current.NavBar(Routes.HOME, {}, Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }
            }
        }
    }
}
