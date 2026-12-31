package com.centimusic.player.lockscreen

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.centi.kit.components.Clover
import com.centi.kit.components.cloverScene
import com.centimusic.player.data.preferences.LockPulsePosition
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.data.preferences.ThemeMode
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import com.centimusic.player.ui.pulse.PulseTestHook
import com.centimusic.player.ui.settings.LockPulseDialog
import com.centimusic.player.ui.settings.PositionRow
import com.centimusic.player.ui.theme.CentiMusicTheme
import com.centimusic.player.ui.themes.themeUi
import com.centimusic.player.ui.player.spectrumLook
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class LockPulseTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test fun showsOnlyOnALockedLitScreenWithMusic() {
        fun show(playing: Boolean = true, screenOn: Boolean = true, locked: Boolean = true, covered: Boolean = false, pulseOn: Boolean = true) =
            LockPulse.shouldShow(playing, screenOn, locked, covered, pulseOn)
        assertTrue(show())
        assertFalse(show(playing = false))
        assertFalse(show(screenOn = false))
        assertFalse(show(locked = false))
        assertFalse(show(covered = true))
        assertFalse(show(pulseOn = false))
    }

    @Test fun onlyAndroidCanStartTheServiceAndItReadsNoContent() {
        val found = context.packageManager.queryIntentServices(
            Intent("android.accessibilityservice.AccessibilityService").setPackage(context.packageName), PackageManager.GET_META_DATA,
        ).single().serviceInfo
        assertEquals("android.permission.BIND_ACCESSIBILITY_SERVICE", found.permission)
        val xml = context.resources.getXml(found.metaData.getInt("android.accessibilityservice"))
        while (xml.next() != org.xmlpull.v1.XmlPullParser.START_TAG) Unit
        assertFalse(xml.getAttributeBooleanValue("http://schemas.android.com/apk/res/android", "canRetrieveWindowContent", true))
    }

    /** Runs the script in a real shell with a stand-in for Android's `settings` command. */
    private fun enabledAfter(before: String): String {
        val store = File.createTempFile("settings", null).apply { writeText(before) }
        val fake = "settings() { case \"\$1 \$3\" in 'get enabled_accessibility_services') cat ${store.path};; 'put enabled_accessibility_services') printf %s \"\$4\" > ${store.path};; esac; }\n"
        val p = ProcessBuilder("sh", "-c", fake + LockPulse.rootScript("com.me", "com.me/com.me.Pulse")).redirectErrorStream(true).start()
        assertTrue(p.waitFor(10, TimeUnit.SECONDS))
        assertEquals(p.inputStream.bufferedReader().readText(), 0, p.exitValue())
        return store.readText().also { store.delete() }
    }

    @Test fun rootKeepsOtherAccessibilityServices() {
        assertEquals("com.me/com.me.Pulse", enabledAfter("null"))
        assertEquals("com.me/com.me.Pulse", enabledAfter(""))
        assertEquals("com.a/.X:com.b/com.b.Y:com.me/com.me.Pulse", enabledAfter("com.a/.X:com.b/com.b.Y"))
        assertEquals("com.a/.X:com.me/com.me.Pulse", enabledAfter("com.me/.Pulse:com.a/.X"))
    }

    @Test fun leavesWhenThePhoneIsUnlocked() {
        var locked = true
        var gone = false
        val view = LockPulseView(context, { locked }, { gone = true })
        // Frames are given by hand: a test has no screen refresh to wait for.
        for (ms in 1_000L..2_000L step 16) assertTrue(view.tick(ms))
        assertTrue("fades in", view.alpha > 0.9f)
        locked = false
        assertTrue("goes away", (2_016L..3_000L step 16).any { !view.tick(it) })
        assertTrue(gone)
    }

    @Test fun oneTapLeavesThePulseAlone() {
        val view = LockPulseView(context, { true }, {})
        for (ms in 1_000L..2_000L step 16) view.tick(ms)
        view.touched(2_010)
        for (ms in 2_016L..4_000L step 16) { view.tick(ms); assertTrue("still there", view.alpha > 0.9f) }
        // Typing a PIN: out of the way, and back soon after.
        view.touched(4_010); view.touched(4_300)
        for (ms in 4_316L..5_000L step 16) view.tick(ms)
        assertEquals(0f, view.alpha)
        for (ms in 5_016L..6_200L step 16) view.tick(ms)
        assertTrue("comes back", view.alpha > 0.9f)
    }

    private fun box(l: LockLayout, y: Float) = lockBox(1224, 2720, (1224 * LOCK_WIDTH).toInt(), l.height, y, (1224 * LOCK_FOOT).toInt())

    /** On a real phone Android's player ends at 52.5% of the height, and the charging text starts at 84.5%. */
    @Test fun playerNeverCoversAndroidsPlayerOrTheChargingText() {
        ThemeMode.entries.forEach { t ->
            val short = LockPlayer(t, androidx.compose.ui.unit.Density(3f), measurer(), compact = true).layout
            assertTrue("$t ${box(short, 1f)}", box(short, 1f).top >= 2720 * 0.53f)
        }
        LockLayout.entries.forEach { l -> LockPulsePosition.entries.forEach { p -> assertTrue("$l $p", box(l, p.y).bottom <= 2720 * 0.84f) } }
    }

    private fun measurer() = androidx.compose.ui.text.TextMeasurer(
        androidx.compose.ui.text.font.createFontFamilyResolver(context), androidx.compose.ui.unit.Density(3f), androidx.compose.ui.unit.LayoutDirection.Ltr,
    )

    @Test fun androidsPlayerIsHiddenOnlyWhenAllowedAndPutBack() {
        fun setting() = android.provider.Settings.Secure.getInt(context.contentResolver, LockPulse.SYSTEM_PLAYER, 1)
        LockPulse.hideSystemPlayer(context, true)
        assertEquals("not allowed", 1, setting())
        org.robolectric.Shadows.shadowOf(context as android.app.Application).grantPermissions(android.Manifest.permission.WRITE_SECURE_SETTINGS)
        LockPulse.hideSystemPlayer(context, true)
        assertEquals(0, setting())
        LockPulse.hideSystemPlayer(context, false)
        assertEquals(1, setting())
        // Turned off by the user in Android's own settings: not CentiMusic's to turn on.
        android.provider.Settings.Secure.putInt(context.contentResolver, LockPulse.SYSTEM_PLAYER, 0)
        LockPulse.hideSystemPlayer(context, false)
        assertEquals(0, setting())
    }

    @Test fun everyButtonIsInsideThePlayerAndBigEnough() {
        val width = 400 * LOCK_WIDTH // dp
        LockLayout.entries.forEach { l ->
            val at = LockPlaces(l, androidx.compose.ui.geometry.Size(width, width * l.height))
            // The three touch areas share the strip equally; each drawn button must lie in its own.
            listOf(at.previous, at.play, at.next).forEachIndexed { i, b ->
                val zone = at.touch.left + at.touch.width / 3f * i
                assertTrue("$l $i", b.center.x in zone..(zone + at.touch.width / 3f))
                assertTrue("$l $i inside", b.left >= 0 && b.right <= at.size.width && b.bottom <= at.size.height)
            }
            assertTrue("$l touch ${at.touch}", at.touch.width / 3f >= 48f && at.touch.height >= 48f)
        }
    }

    @Test fun pausedSongKeepsThePlayerForAWhile() {
        val track = com.centimusic.player.data.media.Song(id = "x", title = "x", artist = "x", album = "x", albumId = 1L, durationMs = 1L, trackNumber = 1, year = 1, dateAddedSec = 1L, folder = "x", source = com.centimusic.player.data.media.SongSource.MEDIA_STORE)
        assertTrue(LockPulse.hasSong(LockPulse.Song(playing = true), 0))
        assertFalse("nothing loaded", LockPulse.hasSong(LockPulse.Song(paused = true), 0))
        val paused = LockPulse.Song(track, paused = true, atMs = 1_000)
        assertTrue(LockPulse.hasSong(paused, 60_000))
        assertFalse(LockPulse.hasSong(paused, 1_000 + LockPulse.PAUSED_MS))
        assertFalse("silenced by a call", LockPulse.hasSong(LockPulse.Song(track), 0))
        val s = LockPulse.Song(playing = true, positionMs = 1_000, durationMs = 10_000, atMs = 500)
        assertEquals(3_000L, s.positionAt(2_500))
        assertEquals("never past the end", 10_000L, s.positionAt(99_000))
        assertEquals("still while paused", 1_000L, s.copy(playing = false).positionAt(2_500))
    }

    @Test fun buttonsReachThePlayerAndLetAPinThrough() {
        val did = mutableListOf<String>()
        LockPulse.controls = LockPulse.Controls({ did += "previous" }, { did += "play" }, { did += "next" })
        val row = lockButtons(context) { _, _ -> }
        for (i in 0 until 3) row.getChildAt(i).performClick()
        LockPulse.controls = null
        assertEquals(listOf("previous", "play", "next"), did)

        var on = false
        val view = LockPulseView(context, { true }, {})
        view.onButtons = { on = it }
        for (ms in 1_000L..2_000L step 16) view.tick(ms)
        assertTrue(on)
        view.touched(2_010)
        view.tick(2_032)
        assertFalse("a PIN pad may be opening", on)
        for (ms in 2_048L..4_100L step 16) view.tick(ms)
        assertTrue("back soon", on)
    }

    @Test fun barsFadeWithThePulse() {
        var locked = true
        val view = LockPulseView(context, { locked }, {})
        for (ms in 1_000L..2_000L step 16) view.tick(ms)
        assertTrue(view.bars.alpha > 0.9f)
        locked = false
        for (ms in 2_016L..3_000L step 16) if (!view.tick(ms)) break
        assertTrue(view.bars.alpha == 0f)
    }

    private fun lock(name: String, vararg themes: ThemeMode) = captureRoboImage("build/screenshots/$name.png") {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { cloverScene(1f, Clover.Leaf) }
            Column(Modifier.fillMaxWidth()) {
                themes.toList().chunked(2).forEach { row ->
                    Row {
                        row.forEach { theme ->
                            Canvas(Modifier.weight(1f).aspectRatio(1f)) {
                                val history = FloatArray(72) { i -> 0.4f + 0.4f * kotlin.math.sin(i * 0.4f) }
                                val colors = themeUi(theme).colors
                                lockPulse(PulseStyle.defaultFor(theme), colors, null, 0.75f, history, PulseTestHook.fakeBands(0.8f, 4f), 4f)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun lockScreenClover() = lock("95_lock_pulse_clover", ThemeMode.CLOVER)
    @Test fun lockScreenWallpaper() = lock("95_lock_pulse_wallpaper", ThemeMode.WALLPAPER)
    @Test fun lockScreenThemes() = lock(
        "95_lock_pulse_themes", ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT, ThemeMode.DARK, ThemeMode.LIGHT,
        ThemeMode.JARVIS, ThemeMode.REGGAE, ThemeMode.KAWAII, ThemeMode.GALAXY,
    )

    @Test fun lockScreenBars() = captureRoboImage("build/screenshots/95_lock_bars.png") {
        Column(Modifier.fillMaxWidth()) {
            listOf(ThemeMode.CLOVER, ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT, ThemeMode.REGGAE).forEach { theme ->
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f / LOCK_BARS)) {
                    cloverScene(1f, Clover.Leaf)
                    val colors = themeUi(theme).colors
                    lockBars(spectrumLook(theme, colors), colors, PulseTestHook.fakeBands(0.8f, 4f))
                }
            }
        }
    }

    @Test fun lockScreenDialog() = captureRoboImage("build/screenshots/95_lock_pulse_dialog.png") {
        CentiMusicTheme(ThemeMode.CLOVER) { LockPulseDialog(busy = false, failed = true, {}, {}, {}) }
    }

    @Test fun lockScreenPosition() = captureRoboImage("build/screenshots/95_lock_pulse_position.png") {
        CentiMusicTheme(ThemeMode.CLOVER) { PositionRow(LockPulsePosition.MIDDLE) {} }
    }

    /** Every theme's player over a busy picture. */
    private fun players(name: String, vararg themes: ThemeMode, compact: Boolean = false) = captureRoboImage("build/screenshots/$name.png") {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val cover = androidx.compose.ui.graphics.ImageBitmap(300, 300).also {
            val p = androidx.compose.ui.graphics.Paint()
            val on = androidx.compose.ui.graphics.Canvas(it)
            for (k in 0 until 10) on.drawRect(0f, k * 30f, 300f, k * 30f + 30f, p.apply { color = androidx.compose.ui.graphics.Color.hsv(k * 36f, 0.6f, 0.85f) })
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { cloverScene(1f, Clover.Leaf) }
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                themes.forEachIndexed { i, theme ->
                    val player = LockPlayer(theme, density, measurer, compact)
                    player.setSong(if (i % 2 == 0) "Three Little Birds" else "A Very Long Song Title That Never Fits On One Line", "Island Sound System")
                    Canvas(Modifier.fillMaxWidth(LOCK_WIDTH).aspectRatio(1f / player.layout.height)) {
                        val history = FloatArray(72) { k -> 0.4f + 0.4f * kotlin.math.sin(k * 0.4f) }
                        player.draw(this, PulseStyle.defaultFor(theme), LockFrameState(cover, i % 2 == 0, 0.42f, "1:28", "4:34", 0.75f, history, PulseTestHook.fakeBands(0.8f, 4f), 1f))
                    }
                }
            }
        }
    }

    @Test fun players1() = players("96_lock_player_1", ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT, ThemeMode.LIGHT)
    @Test fun players2() = players("96_lock_player_2", ThemeMode.DARK, ThemeMode.REGGAE)
    @Test fun players3() = players("96_lock_player_3", ThemeMode.JARVIS, ThemeMode.NEON)
    @Test fun players4() = players("96_lock_player_4", ThemeMode.CAFE, ThemeMode.JAZZ, ThemeMode.ARCADE)
    @Test fun players5() = players("96_lock_player_5", ThemeMode.GALAXY, ThemeMode.OCEAN)
    @Test fun players6() = players("96_lock_player_6", ThemeMode.SYNTH, ThemeMode.CASSETTE)
    @Test fun players7() = players("96_lock_player_7", ThemeMode.FOREST, ThemeMode.WESTERN, ThemeMode.CLASSICAL)
    @Test fun players8() = players("96_lock_player_8", ThemeMode.WINTER, ThemeMode.KAWAII)
    @Test fun players9() = players("96_lock_player_9", ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.WALLPAPER)
    @Test fun playersShort1() = players("97_lock_short_1", ThemeMode.REGGAE, ThemeMode.JARVIS, ThemeMode.DARK, compact = true)
    @Test fun playersShort2() = players("97_lock_short_2", ThemeMode.KAWAII, ThemeMode.NEON, ThemeMode.CLOVER, compact = true)
    @Test fun playersClover() = players("96_lock_player_clover", ThemeMode.CLOVER)
}
