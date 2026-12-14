package com.centimusic.messages.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.centimusic.messages.ui.components.LocalHudMotion
import com.centimusic.messages.data.Accent
import com.centimusic.messages.data.BubbleStyle
import com.centimusic.messages.data.Sender
import com.centimusic.messages.data.Settings
import com.centimusic.messages.data.Sms
import com.centimusic.messages.data.Status
import com.centimusic.messages.data.Thread
import com.centimusic.messages.ui.chat.ChatScreen
import com.centimusic.messages.ui.inbox.InboxScreen
import com.centimusic.messages.ui.permission.PermissionScreen
import com.centimusic.messages.ui.settings.SettingsScreen
import com.centimusic.messages.ui.theme.CentiMessagesTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders each screen to build/screenshots/ so the design can be reviewed without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class ScreenshotTest {
    private val now = System.currentTimeMillis()
    private val min = 60_000L

    private fun sms(id: Long, thread: Long, address: String, body: String, ago: Long, mine: Boolean = false, read: Boolean = true) =
        Sms(id, thread, address, body, now - ago, if (mine) Sender.ME else Sender.THEM, if (mine) Status.SENT else Status.RECEIVED, read)

    private fun thread(id: Long, name: String, last: Sms, unread: Int = 0, pinned: Boolean = false) =
        Thread(id, last.address, name, last, unread, pinned)

    private val threads = listOf(
        thread(1, "Ava Lindqvist", sms(1, 1, "+46701234567", "Testing a new glyph pattern tonight, sending a video in a bit", 8 * min, read = false), unread = 2, pinned = true),
        thread(2, "Kofi Mensah", sms(2, 2, "+233201234567", "Always.", 3 * 60 * min, mine = true), pinned = true),
        thread(3, "HDFCBK", sms(3, 3, "VM-HDFCBK-S", "482913 is your OTP for login to NetBanking. Valid for 10 mins. Do not share it with anyone.", 2 * min, read = false), unread = 1),
        thread(4, "GCash", sms(4, 4, "GCash", "You have received PHP 1,500.00 from JUAN D. Your new balance is PHP 3,210.55.", 40 * min)),
        thread(5, "SBIUPI", sms(5, 5, "AD-SBIUPI", "Rs 2,500.00 debited from A/c XX1234 on 03-Dec for UPI to SWIGGY. Avl Bal Rs 10,500.50", 26 * 60 * min)),
        thread(6, "Mira Okada", sms(6, 6, "+81901234567", "Kerning pairs tomorrow. Want an early build?", 2 * 24 * 60 * min)),
        thread(7, "Leo Marchetti", sms(7, 7, "+393401234567", "Shot the whole series in black and white", 5 * 24 * 60 * min)),
    )

    private val chat = listOf(
        sms(10, 3, "VM-HDFCBK-S", "Rs 2,500.00 debited from A/c XX1234 on 02-Dec for UPI to SWIGGY. Avl Bal Rs 10,500.50", 26 * 60 * min),
        sms(11, 3, "VM-HDFCBK-S", "Your A/c XX1234 is credited with INR 45,000.00 on 03-Dec by NEFT. Avl Bal INR 55,500.50", 50 * min),
        sms(12, 3, "VM-HDFCBK-S", "482913 is your OTP for login to NetBanking. Valid for 10 mins. Do not share it with anyone.", 2 * min),
    )

    private val personal = listOf(
        sms(20, 1, "+46701234567", "Did the prototypes arrive?", 2 * 60 * min, mine = true),
        sms(21, 1, "+46701234567", "Yes! The transparent back looks unreal.", 2 * 60 * min - 2 * min),
        sms(22, 1, "+46701234567", "Glyphs next?", 2 * 60 * min - 3 * min, mine = true),
        sms(23, 1, "+46701234567", "Testing a new glyph pattern tonight", 9 * min),
        sms(24, 1, "+46701234567", "Sending a video in a bit", 8 * min),
        sms(25, 1, "+46701234567", "Can't wait. Send it over when it's ready", 1 * min, mine = true),
    )

    private fun shot(name: String, dark: Boolean, accent: Accent = Accent.ARC, bubbles: BubbleStyle = BubbleStyle.HOLO, content: @Composable () -> Unit) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiMessagesTheme(dark = dark, accent = accent, bubbles = bubbles) {
                CompositionLocalProvider(LocalHudMotion provides false, content = content)
            }
        }
    }

    private fun inbox() = @Composable {
        InboxScreen(threads, {}, {}, {}, { emptyList() }, Settings(), {}, {}, now = now)
    }

    @Test fun inboxDark() = shot("1_inbox_dark", dark = true, content = inbox())
    @Test fun inboxLight() = shot("2_inbox_light", dark = false, content = inbox())
    @Test fun inboxRed() = shot("3_inbox_dark_red", dark = true, accent = Accent.RED, content = inbox())

    @Test fun bankChatDark() = shot("4_chat_bank_dark", dark = true) {
        ChatScreen("VM-HDFCBK-S", "HDFCBK", chat, canReply = false, onBack = {}, onSend = { true })
    }

    @Test fun personalChatDark() = shot("5_chat_personal_dark", dark = true) {
        ChatScreen("+46701234567", "Ava Lindqvist", personal, canReply = true, onBack = {}, onSend = { true })
    }

    @Test fun personalChatLightSolid() = shot("6_chat_personal_light_solid", dark = false, bubbles = BubbleStyle.SOLID) {
        ChatScreen("+46701234567", "Ava Lindqvist", personal, canReply = true, onBack = {}, onSend = { true })
    }

    @Test fun settingsDark() = shot("7_settings_dark", dark = true) {
        SettingsScreen(Settings(), unread = 3, onChange = {}, onMarkAllRead = {}, onBack = {})
    }

    @Test fun settingsLight() = shot("8_settings_light", dark = false) {
        SettingsScreen(Settings(theme = com.centimusic.messages.data.ThemeMode.LIGHT), unread = 0, onChange = {}, onMarkAllRead = {}, onBack = {})
    }

    @Test fun permission() = shot("9_permission_dark", dark = true) { PermissionScreen(onResult = {}) }
}
