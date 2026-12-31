package com.centidial

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import android.telecom.CallAudioState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.centidial.call.AudioInfo
import com.centidial.call.CallInfo
import com.centidial.call.CallPhase
import com.centidial.data.CallKind
import com.centidial.data.Contact
import com.centidial.data.DialPrefs
import com.centidial.data.NumberFormatter
import com.centidial.data.OrbitStyle
import com.centidial.data.PhoneNumber
import com.centidial.data.RecentCall
import com.centidial.ui.call.CallContent
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.home.DialerActions
import com.centidial.ui.home.DialerApp
import com.centidial.ui.home.DialerPreview
import com.centidial.ui.home.Tab
import com.centidial.ui.settings.SettingsScreen
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.CentiTheme
import com.centi.kit.theme.NmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders every main screen with sample data to PNG files in build/screenshots, so layouts can be checked
 * without a phone. CI uploads the folder as the "screenshots" artifact.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = System.currentTimeMillis()
    private val min = 60_000L

    private val contacts = listOf(
        Contact(1, "Aki", listOf(PhoneNumber("+971543534538", "Mobile")), null, starred = true),
        Contact(2, "Claire Dunn", listOf(PhoneNumber("+442079460958", "Mobile"), PhoneNumber("+442079460000", "Work")), null, starred = true),
        Contact(3, "Marco Rossi", listOf(PhoneNumber("+393471234567", "Mobile")), null, starred = false),
        Contact(4, "Zoë Martin", listOf(PhoneNumber("+33612345678", "Home")), null, starred = true),
        Contact(5, "Benjamin Alexander Featherstonehaugh", listOf(PhoneNumber("+15550102030", "Work")), null, starred = false),
        Contact(6, "Dad", listOf(PhoneNumber("+639171234567", "Mobile")), null, starred = true),
    )

    private val recents = listOf(
        RecentCall(11, "+971543534538", "Aki", CallKind.Outgoing, now - 2 * min, 134, null, 1),
        RecentCall(12, "+15550199999", null, CallKind.Missed, now - 40 * min, 0, null, 3, listOf(12, 13, 14), isNew = true),
        RecentCall(15, "+442079460958", "Claire Dunn", CallKind.Incoming, now - 5 * 60 * min, 620, null, 1),
        RecentCall(16, "+393471234567", "Marco Rossi", CallKind.Rejected, now - 26 * 60 * min, 0, null, 1),
        RecentCall(17, "+15550102030", "Benjamin Alexander Featherstonehaugh", CallKind.Outgoing, now - 3 * 24 * 60 * min, 3840, null, 2, listOf(17, 18)),
        RecentCall(19, "", null, CallKind.Incoming, now - 9 * 24 * 60 * min, 45, null, 1),
        RecentCall(20, "+639171234567", "Dad", CallKind.Blocked, now - 12 * 24 * 60 * min, 0, null, 1),
    )

    private fun actions() = DialerActions(
        formatter = NumberFormatter(RuntimeEnvironment.getApplication()),
        call = {}, open = {}, back = {}, reload = {}, openAppSettings = {}, deleteCalls = {}, clearHistory = {},
    )

    private fun shot(name: String, theme: ThemeMode = ThemeMode.IRON_MAN, prefs: DialPrefs = DialPrefs(), settleMs: Long = 1500, font: com.centi.kit.theme.FontChoice = com.centi.kit.theme.FontChoice.THEME, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CentiTheme(Look(theme = theme, font = font)) {
                CompositionLocalProvider(LocalPrefs provides prefs) {
                    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
                        com.centi.kit.components.SuiteBackdrop()
                        content()
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(settleMs)
        // Draw the window straight into a bitmap (captureToImage waits for a frame that a paused
        // clock never delivers).
        var bitmap: Bitmap? = null
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(b))
            bitmap = b
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun call(phase: CallPhase, name: String? = "Aki", connectedAgoMs: Long = 0) = CallInfo(
        id = 1,
        number = "+971543534538",
        name = name,
        photoUri = null,
        phase = phase,
        connectedAt = if (connectedAgoMs > 0) now - connectedAgoMs else 0,
        canHold = true,
        canMerge = false,
        isConference = false,
        endedReason = null,
    )

    private val earpiece = AudioInfo(false, CallAudioState.ROUTE_EARPIECE, CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER)

    @Test fun fontPoppinsDialer() = shot("50_font_poppins_dialer", ThemeMode.WALLPAPER, font = com.centi.kit.theme.FontChoice.POPPINS) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer, typed = "97154"))
    }
    @Test fun fontCaveatRecents() = shot("50_font_caveat_recents", ThemeMode.FOREST, font = com.centi.kit.theme.FontChoice.CAVEAT) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 11))
    }
    @Test fun fontOrbitronDialer() = shot("50_font_orbitron_dialer", ThemeMode.SYNTH, font = com.centi.kit.theme.FontChoice.ORBITRON) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer, typed = "97154"))
    }
    @Test fun motionWallpaperRecents() = shot("51_motion_wallpaper_recents", ThemeMode.WALLPAPER) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 11))
    }
    @Test fun motionNothingRecents() = shot("51_motion_nothing_recents", ThemeMode.NOTHING_DARK) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 11))
    }
    @Test fun dialer() = shot("01_dialer") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer, typed = "97154"))
    }

    @Test fun dialerEmpty() = shot("02_dialer_empty") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun recents() = shot("03_recents") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 11))
    }

    @Test fun recentsUnknownExpanded() = shot("04_recents_unknown") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 12))
    }

    @Test fun search() = shot("05_search") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, query = "cla"))
    }

    @Test fun callDialing() = shot("06_call_dialing") {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    /** Every theme's own ring round the caller, side by side. */
    @Test fun callerAnimations() = shot("40_caller_animations") {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
            ThemeMode.entries.filter { it != ThemeMode.SYSTEM }.chunked(3).forEach { row ->
                androidx.compose.foundation.layout.Row(Modifier.weight(1f)) {
                    row.forEach { theme ->
                        CentiTheme(Look(theme = theme)) {
                            Box(Modifier.weight(1f).fillMaxSize().background(NmTheme.colors.background), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                com.centidial.ui.components.CallerOrb(photo = null, animate = true, size = 118.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    /** The live-call meter of every theme, as it sits under the timer. */
    @Test fun voiceMeters() = shot("42_voice_meters") {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
            ThemeMode.entries.filter { it != ThemeMode.SYSTEM }.chunked(2).forEach { row ->
                androidx.compose.foundation.layout.Row(Modifier.weight(1f)) {
                    row.forEach { theme ->
                        CentiTheme(Look(theme = theme)) {
                            Box(Modifier.weight(1f).fillMaxSize().background(NmTheme.colors.background), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                com.centidial.ui.call.HudReadout("0:09", live = true)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun activeNeon() = shot("43_active_neon", ThemeMode.NEON) {
        CallContent(call(CallPhase.Active, connectedAgoMs = 9_000), null, earpiece)
    }

    @Test fun activeOcean() = shot("43_active_ocean", ThemeMode.OCEAN) {
        CallContent(call(CallPhase.Active, connectedAgoMs = 9_000), null, earpiece)
    }

    @Test fun ringingNothingDark() = shot("41_ringing_nothing_dark", ThemeMode.NOTHING_DARK) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingNothingLight() = shot("41_ringing_nothing_light", ThemeMode.NOTHING_LIGHT) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingNeon() = shot("41_ringing_neon", ThemeMode.NEON) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingGalaxy() = shot("41_ringing_galaxy", ThemeMode.GALAXY) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingOcean() = shot("41_ringing_ocean", ThemeMode.OCEAN) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingSynth() = shot("41_ringing_synth", ThemeMode.SYNTH) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun wallpaperSettings() = shot("33_wallpaper_settings", theme = ThemeMode.WALLPAPER) {
        SettingsScreen(actions())
    }

    @Test fun ringingWallpaper() = shot("41_ringing_wallpaper", ThemeMode.WALLPAPER) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun cloverSettings() = shot("33_clover_settings", theme = ThemeMode.CLOVER) {
        SettingsScreen(actions())
    }

    @Test fun ringingClover() = shot("41_ringing_clover", ThemeMode.CLOVER) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingKawaii() = shot("41_ringing_kawaii", ThemeMode.KAWAII) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingWestern() = shot("41_ringing_western", ThemeMode.WESTERN) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingWinter() = shot("41_ringing_winter", ThemeMode.WINTER) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun ringingRock() = shot("41_ringing_rock", ThemeMode.ROCK) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun callDialingArc() = shot("07_call_dialing_arc_reactor", prefs = DialPrefs(orbitStyle = OrbitStyle.ARC)) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun callActive() = shot("08_call_active") {
        CallContent(call(CallPhase.Active, connectedAgoMs = 75_000), null, earpiece.copy(muted = true, route = CallAudioState.ROUTE_SPEAKER))
    }

    @Test fun callIncoming() = shot("09_call_incoming") {
        CallContent(call(CallPhase.Ringing), null, earpiece)
    }

    @Test fun incomingReggae() = shot("60_incoming_reggae", ThemeMode.REGGAE) { CallContent(call(CallPhase.Ringing), null, earpiece) }
    @Test fun incomingNothingLight() = shot("60_incoming_nothing_light", ThemeMode.NOTHING_LIGHT) { CallContent(call(CallPhase.Ringing), null, earpiece) }
    @Config(qualifiers = "w360dp-h720dp-night-xhdpi")
    @Test fun incomingSmall() = shot("60_incoming_small") { CallContent(call(CallPhase.Ringing), null, earpiece) }

    private fun options(panel: com.centidial.ui.call.RingPanel) = @Composable {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) { com.centidial.ui.call.RingOptions(call(CallPhase.Ringing), panel) {} }
    }
    @Test fun incomingReplies() = shot("61_incoming_replies", ThemeMode.REGGAE, content = options(com.centidial.ui.call.RingPanel.REPLY))
    @Test fun incomingRemind() = shot("61_incoming_remind", ThemeMode.NOTHING_DARK, content = options(com.centidial.ui.call.RingPanel.REMIND))
    @Test fun afterCall() = shot("62_after_call", ThemeMode.REGGAE) {
        CallContent(call(CallPhase.Ended), null, earpiece) { com.centidial.ui.call.AfterCall(null, {}, {}, {}) }
    }
    @Test fun afterCallNote() = shot("62_after_call_note", ThemeMode.NOTHING_LIGHT) {
        CallContent(call(CallPhase.Ended), null, earpiece) { com.centidial.ui.call.AfterCall("Bring the keys on Friday", {}, {}, {}) }
    }
    @Test fun speedDialPage() = shot("63_speed_dial", ThemeMode.REGGAE, DialPrefs(speedDial = mapOf(2 to com.centidial.data.SpeedDial("+639171234567", "Dad"), 3 to com.centidial.data.SpeedDial("911", null)))) {
        com.centidial.ui.home.SpeedDialScreen(contacts, actions())
    }
    @Test fun speedDialPick() = shot("63_speed_dial_pick") { com.centidial.ui.home.SpeedDialScreen(contacts, actions(), pick = 2) }
    @Test fun recentsWithReminder() {
        val app = RuntimeEnvironment.getApplication()
        val item = com.centidial.call.CallBacks.add(app, "+442079460958", "Claire Dunn", now + 60 * min)!!
        com.centidial.data.CallNotes.add(app, "+971543534538", "Bring the keys on Friday")
        try {
            shot("64_recents_reminder", ThemeMode.REGGAE) { DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 11)) }
        } finally {
            com.centidial.call.CallBacks.cancel(app, item.id)
            com.centidial.data.CallNotes.latest(app, "+971543534538")?.let { com.centidial.data.CallNotes.remove(app, "+971543534538", it) }
        }
    }

    @Test fun callLongNameHeld() = shot("10_call_long_name_held") {
        CallContent(
            call(CallPhase.Active, name = "Benjamin Alexander Featherstonehaugh", connectedAgoMs = 3_725_000),
            call(CallPhase.Holding, name = "Claire Dunn"),
            earpiece,
        )
    }

    @Config(qualifiers = "w360dp-h720dp-night-xhdpi")
    @Test fun callSmallScreen() = shot("11_call_small_screen") {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Config(qualifiers = "w360dp-h720dp-night-xhdpi")
    @Test fun dialerSmallScreen() = shot("12_dialer_small_screen") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer, typed = "5550"))
    }

    @Test fun settings() = shot("13_settings") {
        SettingsScreen(actions())
    }

    @Test fun nothingDarkDialer() = shot("14_dark_emo_dialer", theme = ThemeMode.EMO) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer, typed = "97154"))
    }

    @Test fun nothingDarkCall() = shot("15_dark_emo_call", theme = ThemeMode.EMO) {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun nothingLightRecents() = shot("16_light_zen_recents", theme = ThemeMode.ZEN) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents))
    }

    @Test fun nothingLightCall() = shot("17_light_zen_call", theme = ThemeMode.ZEN) {
        CallContent(call(CallPhase.Active, connectedAgoMs = 9_000), null, earpiece)
    }

    @Test fun reggaeDialer() = shot("18_reggae_dialer", theme = ThemeMode.REGGAE) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun emoKeypad() = shot("19_dark_emo_keypad", theme = ThemeMode.EMO) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun zenDialer() = shot("20_light_zen_dialer", theme = ThemeMode.ZEN) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun reggaeCall() = shot("21_reggae_call", theme = ThemeMode.REGGAE) {
        CallContent(call(CallPhase.Active, connectedAgoMs = 9_000), null, earpiece)
    }

    @Test fun nothingDarkDialerNew() = shot("23_nothing_dark_dialer", theme = ThemeMode.NOTHING_DARK) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun nothingLightDialerNew() = shot("24_nothing_light_dialer", theme = ThemeMode.NOTHING_LIGHT) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun neonDialer() = shot("25_neon_dialer", theme = ThemeMode.NEON) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun neonSettings() = shot("26_neon_settings", theme = ThemeMode.NEON) {
        SettingsScreen(actions())
    }

    @Test fun cafeDialer() = shot("27_cafe_dialer", theme = ThemeMode.CAFE) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun galaxyDialer() = shot("28_galaxy_dialer", theme = ThemeMode.GALAXY) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun jazzDialer() = shot("29_jazz_dialer", theme = ThemeMode.JAZZ) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun oceanDialer() = shot("30_ocean_dialer", theme = ThemeMode.OCEAN) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun oceanSettings() = shot("31_ocean_settings", theme = ThemeMode.OCEAN) {
        SettingsScreen(actions())
    }

    @Test fun arcadeDialer() = shot("32_arcade_dialer", theme = ThemeMode.ARCADE) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun synthDialer() = shot("32_synth_dialer", theme = ThemeMode.SYNTH) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun forestDialer() = shot("32_forest_dialer", theme = ThemeMode.FOREST) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun winterDialer() = shot("32_winter_dialer", theme = ThemeMode.WINTER) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun cassetteDialer() = shot("32_cassette_dialer", theme = ThemeMode.CASSETTE) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Dialer))
    }

    @Test fun kawaiiSettings() = shot("33_kawaii_settings", theme = ThemeMode.KAWAII) {
        SettingsScreen(actions())
    }

    @Test fun emoSettings() = shot("22_dark_emo_settings", theme = ThemeMode.EMO) {
        SettingsScreen(actions())
    }
}
