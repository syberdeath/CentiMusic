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

    private fun home(name: String, mode: ThemeMode, phase: Float, level: Float) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiMusicTheme(mode) {
                val colors = NmTheme.colors
                val clock = EmissionClock().apply { this.phase = phase }
                Box(Modifier.fillMaxSize().background(colors.background)) {
                    SuiteBackdrop()
                    Box(Modifier.fillMaxWidth().height(460.dp)) {
                        HeroOrb(Modifier.fillMaxSize(), clock = clock, level = { level })
                        Row(
                            Modifier.fillMaxWidth().padding(start = Spacing.gutter, top = 40.dp).height(48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SuiteMark(SuiteApp.MUSIC, Modifier.size(26.dp))
                            Spacer(Modifier.width(Spacing.m))
                            Text("CentiMusic", style = com.centi.kit.theme.NmTheme.type.brand, color = colors.textPrimary)
                        }
                        Text(
                            "GOOD AFTERNOON,\nVINCENT",
                            style = NmTheme.type.hero.copy(fontSize = 30.sp),
                            color = colors.textPrimary,
                            modifier = Modifier.align(Alignment.BottomStart).padding(start = Spacing.gutter, bottom = 48.dp),
                        )
                    }
                    BottomNavBar(Routes.HOME, onSelect = {}, modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }

    /** All pulse styles side by side, mid-song: loudness varies around the ring. */
    private fun pulses(name: String, time: Float, level: Float) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiMusicTheme(ThemeMode.DARK) {
                val colors = NmTheme.colors
                val history = FloatArray(72) { i -> (0.5f + 0.5f * kotlin.math.sin(i * 0.37f) * kotlin.math.cos(i * 0.11f)).coerceIn(0.05f, 1f) * (0.4f + 0.6f * level) }
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(colors.background).padding(8.dp)) {
                    com.centimusic.player.data.preferences.PulseStyle.entries.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth().weight(1f)) {
                            pair.forEach { style ->
                                Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                        with(com.centimusic.player.ui.pulse.PulseTestHook) {
                                            draw(style, level, history, time, colors.textPrimary, colors.accent)
                                        }
                                        drawCircle(androidx.compose.ui.graphics.Color(0xFF2A2A2A), radius = size.minDimension / 2f * 0.76f)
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

    @Test fun pulsesLoud() = pulses("04_pulses_loud", time = 7.3f, level = 0.85f)
    @Test fun pulsesSoft() = pulses("05_pulses_soft", time = 3.1f, level = 0.35f)

    @Test fun idle() = home("01_home_hud_idle", ThemeMode.DARK, phase = 0.15f, level = 0f)
    @Test fun playing() = home("02_home_hud_playing", ThemeMode.DARK, phase = 0.6f, level = 0.8f)
    @Test fun light() = home("03_home_hud_light", ThemeMode.LIGHT, phase = 0.3f, level = 0.3f)
}
