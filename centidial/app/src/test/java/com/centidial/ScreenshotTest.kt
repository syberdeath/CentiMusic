package com.centidial

import android.graphics.Bitmap
import android.graphics.Canvas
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
import com.centidial.data.ContactDetail
import com.centidial.data.DialPrefs
import com.centidial.data.NumberFormatter
import com.centidial.data.PhoneEntry
import com.centidial.data.PhoneNumber
import com.centidial.data.RecentCall
import com.centidial.data.ThemeMode
import com.centidial.ui.call.CallContent
import com.centidial.ui.components.LocalPrefs
import com.centidial.ui.contact.ContactScreen
import com.centidial.ui.contact.EditContactScreen
import com.centidial.ui.home.DialerActions
import com.centidial.ui.home.DialerApp
import com.centidial.ui.home.DialerPreview
import com.centidial.ui.home.KeypadScreen
import com.centidial.ui.home.Tab
import com.centidial.ui.settings.SettingsScreen
import com.centidial.ui.theme.CentiDialTheme
import com.centidial.ui.theme.NmTheme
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
        RecentCall(12, "+15550199999", null, CallKind.Missed, now - 40 * min, 0, null, 3, listOf(12, 13, 14)),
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

    private fun shot(name: String, theme: ThemeMode = ThemeMode.DARK, settleMs: Long = 1500, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CentiDialTheme(theme) {
                CompositionLocalProvider(LocalPrefs provides DialPrefs()) {
                    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) { content() }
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

    @Test fun homeRecents() = shot("01_home_recents") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 11))
    }

    @Test fun homeRecentsUnknownExpanded() = shot("02_home_recents_unknown") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents, expandedRecent = 12))
    }

    @Test fun homeContacts() = shot("03_home_contacts") {
        DialerApp(null, 0, DialerPreview(contacts.sortedBy { it.name }, recents, Tab.Contacts))
    }

    @Test fun homeFavourites() = shot("04_home_favourites") {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Favourites))
    }

    @Test fun keypad() = shot("05_keypad") {
        KeypadScreen("97154", {}, contacts, recents, actions(), {})
    }

    @Test fun keypadEmpty() = shot("06_keypad_empty") {
        KeypadScreen("", {}, contacts, recents, actions(), {})
    }

    @Test fun callDialing() = shot("07_call_dialing") {
        CallContent(call(CallPhase.Dialing), null, earpiece)
    }

    @Test fun callActive() = shot("08_call_active") {
        CallContent(call(CallPhase.Active, connectedAgoMs = 75_000), null, earpiece.copy(muted = true, route = CallAudioState.ROUTE_SPEAKER))
    }

    @Test fun callIncoming() = shot("09_call_incoming") {
        CallContent(call(CallPhase.Ringing), null, earpiece)
    }

    @Test fun callUnknownLongName() = shot("10_call_long_name_held") {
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

    @Test fun callLight() = shot("12_call_active_light", theme = ThemeMode.LIGHT) {
        CallContent(call(CallPhase.Active, connectedAgoMs = 9_000), null, earpiece)
    }

    @Test fun contactPage() = shot("13_contact_page") {
        ContactScreen(
            1, recents, actions(),
            preview = ContactDetail(
                id = 1, lookupKey = null, rawContactId = 1, name = "Aki",
                phones = listOf(
                    PhoneEntry(1, "+971543534538", 2, "Mobile"),
                    PhoneEntry(2, "+97142345678", 1, "Home"),
                ),
                photoUri = null, starred = true,
            ),
        )
    }

    @Test fun editContact() = shot("14_edit_contact") {
        EditContactScreen(null, "+971543534538", actions())
    }

    @Test fun settings() = shot("15_settings") {
        SettingsScreen(actions())
    }

    @Test fun homeLight() = shot("16_home_recents_light", theme = ThemeMode.LIGHT) {
        DialerApp(null, 0, DialerPreview(contacts, recents, Tab.Recents))
    }
}
