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

    /** The media card on the lock screen ends at about 43% of its height. */
    @Test fun middleClearsTheMediaCard() {
        val halfOfScreen = LOCK_PULSE / 2f * 1224f / 2720f
        assertTrue(LockPulsePosition.MIDDLE.y - halfOfScreen >= 0.43f)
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
}
