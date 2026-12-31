package com.centimusic.messages.ui

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.centimusic.messages.data.ContactInfo
import com.centimusic.messages.data.PhoneContact
import com.centimusic.messages.ui.components.LocalMotion
import com.centimusic.messages.ui.people.CallsScreen
import com.centimusic.messages.ui.people.ContactsScreen
import com.centimusic.messages.ui.profile.ProfileScreen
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
import com.centimusic.messages.ui.theme.LocalBubbleStyle
import com.centi.kit.look.Look
import com.centi.kit.look.Palette
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.CentiTheme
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
        thread(2, "Kofi Mensah", sms(2, 2, "+233201234567", "Always.", 3 * 60 * min, mine = true), pinned = true).copy(muted = true),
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

    private fun shot(
        name: String,
        palette: Palette = Palette.IRON_MAN,
        bubbles: BubbleStyle = BubbleStyle.HOLO,
        font: com.centi.kit.theme.FontChoice = com.centi.kit.theme.FontChoice.THEME,
        content: @Composable () -> Unit,
    ) {
        captureRoboImage("build/screenshots/$name.png") {
            CompositionLocalProvider(LocalMotion provides false) {
                CentiTheme(Look(theme = ThemeMode.valueOf(palette.name), font = font)) {
                    CompositionLocalProvider(
                        LocalBubbleStyle provides bubbles,
                        com.centi.kit.components.LocalSuiteApp provides com.centi.kit.components.SuiteApp.MESSAGE,
                        com.centi.kit.components.LocalArcMotion provides false,
                    ) {
                        Box(Modifier.fillMaxSize().background(com.centi.kit.theme.NmTheme.colors.background)) {
                            com.centi.kit.components.SuiteBackdrop()
                            content()
                        }
                    }
                }
            }
        }
    }

    /** The chats screen as the app shows it. */
    private fun inbox(list: List<Thread>? = threads) = @Composable {
        Box(Modifier.fillMaxSize()) {
            InboxScreen(
                list, onOpen = {}, onProfile = {}, onTogglePin = {}, onMarkRead = {}, loadContacts = { emptyList() },
                settings = Settings(), onMarkAllRead = {}, onSettings = {}, now = now, bottomInset = 80.dp,
            )
        }
    }

    @Test fun fontLora() = shot("50_font_lora", Palette.ZEN, font = com.centi.kit.theme.FontChoice.LORA, content = inbox())
    @Test fun fontCaveat() = shot("50_font_caveat", Palette.EMO, font = com.centi.kit.theme.FontChoice.CAVEAT, content = inbox())
    @Test fun inboxIronMan() = shot("01_inbox_ironman", content = inbox())
    @Test fun inboxNothingDark() = shot("02_inbox_dark_emo", Palette.EMO, content = inbox())
    @Test fun inboxNothingLight() = shot("03_inbox_light_zen", Palette.ZEN, content = inbox())
    @Test fun inboxReggae() = shot("12_inbox_reggae", Palette.REGGAE, content = inbox())
    @Test fun chatEmo() = shot("13_chat_dark_emo", Palette.EMO) {
        ChatScreen("+46701234567", "Ava Lindqvist", personal, canReply = true, onBack = {}, onSend = { true })
    }
    @Test fun loadingEmo() = shot("14_loading_dark_emo", Palette.EMO, content = inbox(null))
    @Test fun loadingZen() = shot("15_loading_light_zen", Palette.ZEN, content = inbox(null))
    @Test fun loadingReggae() = shot("16_loading_reggae", Palette.REGGAE, content = inbox(null))
    @Test fun inboxNothingDarkNew() = shot("20_inbox_nothing_dark", Palette.NOTHING_DARK, content = inbox())
    @Test fun loadingNothingLight() = shot("21_loading_nothing_light", Palette.NOTHING_LIGHT, content = inbox(null))
    @Test fun inboxNeon() = shot("22_inbox_neon", Palette.NEON, content = inbox())
    @Test fun loadingNeon() = shot("23_loading_neon", Palette.NEON, content = inbox(null))
    @Test fun inboxCafe() = shot("24_inbox_cafe", Palette.CAFE, content = inbox())
    @Test fun inboxGalaxy() = shot("25_inbox_galaxy", Palette.GALAXY, content = inbox())
    @Test fun inboxJazz() = shot("26_inbox_jazz", Palette.JAZZ, content = inbox())
    @Test fun inboxOcean() = shot("27_inbox_ocean", Palette.OCEAN, content = inbox())
    @Test fun inboxArcade() = shot("29_inbox_arcade", Palette.ARCADE, content = inbox())
    @Test fun inboxForest() = shot("29_inbox_forest", Palette.FOREST, content = inbox())
    @Test fun inboxCassette() = shot("29_inbox_cassette", Palette.CASSETTE, content = inbox())
    @Test fun inboxGraffiti() = shot("29_inbox_graffiti", Palette.GRAFFITI, content = inbox())
    @Test fun inboxWestern() = shot("29_inbox_western", Palette.WESTERN, content = inbox())
    @Test fun loadingArcade() = shot("30_loading_arcade", Palette.ARCADE, content = inbox(null))
    @Test fun inboxWallpaper() = shot("29_inbox_wallpaper", Palette.WALLPAPER, content = inbox())
    @Test fun loadingWallpaper() = shot("30_loading_wallpaper", Palette.WALLPAPER, content = inbox(null))
    @Test fun loadingClover() = shot("30_loading_clover", Palette.CLOVER, content = inbox(null))
    @Test fun loadingKawaii() = shot("30_loading_kawaii", Palette.KAWAII, content = inbox(null))
    @Test fun loadingClassical() = shot("30_loading_classical", Palette.CLASSICAL, content = inbox(null))
    @Test fun loadingCafe() = shot("28_loading_cafe", Palette.CAFE, content = inbox(null))
    @Test fun loadingJazz() = shot("28_loading_jazz", Palette.JAZZ, content = inbox(null))
    @Test fun permissionEmo() = shot("17_permission_dark_emo", Palette.EMO) { PermissionScreen(onResult = {}) }
    @Test fun profileReggae() = shot("18_profile_reggae", Palette.REGGAE) {
        ProfileScreen(
            address = "+46701234567", name = "Ava Lindqvist", info = ContactInfo("Ava Lindqvist", null, "content://x"),
            messages = personal, starred = setOf(21L), muted = false, blocked = false,
            onBack = {}, onSearch = {}, onMute = {}, onBlock = {}, onTheme = {}, onChatSettings = {},
        )
    }
    @Test fun inboxLoading() = shot("04_inbox_loading", content = inbox(null))

    private val waiting = listOf(
        com.centimusic.messages.data.Waiting(1, "+46701234567", "Can't wait. Send it over when it's ready", now, held = true),
        com.centimusic.messages.data.Waiting(2, "+46701234567", "Happy birthday! 🎂", now + 24 * 60 * min),
        com.centimusic.messages.data.Waiting(3, "+46701234567", "Call me when you land", now + 72 * 60 * min, failed = true),
    )
    private fun chatWaiting() = @Composable {
        ChatScreen(
            "+46701234567", "Ava Lindqvist", personal.dropLast(1), canReply = true, onBack = {}, onSend = { true }, waiting = waiting,
            savedReplies = listOf("On my way"), incomingDraft = "See you at the studio",
        )
    }
    @Test fun chatWaitingReggae() = shot("40_chat_waiting_reggae", Palette.REGGAE, content = chatWaiting())
    @Test fun chatWaitingLight() = shot("40_chat_waiting_light", Palette.NOTHING_LIGHT, content = chatWaiting())
    @Test fun scheduled() = shot("41_scheduled", Palette.NOTHING_DARK) {
        com.centimusic.messages.ui.chat.ScheduledScreen(waiting.drop(1), { "Ava Lindqvist" }, onOpen = {}, onBack = {})
    }
    @Test fun sendLater() = shot("42_send_later", Palette.REGGAE) {
        com.centimusic.messages.ui.chat.SendLaterDialog(onPick = {}, onDismiss = {})
    }
    @Test fun savedReplies() = shot("43_saved_replies", Palette.NOTHING_LIGHT) {
        com.centimusic.messages.ui.chat.SavedRepliesDialog(com.centimusic.messages.data.DEFAULT_REPLIES, onSave = {}, onDismiss = {})
    }

    @Test fun personalChat() = shot("05_chat_personal_ironman") {
        ChatScreen("+46701234567", "Ava Lindqvist", personal, canReply = true, onBack = {}, onSend = { true }, starred = setOf(21L))
    }

    @Test fun bankChat() = shot("06_chat_bank_ironman") {
        ChatScreen("VM-HDFCBK-S", "HDFCBK", chat, canReply = false, onBack = {}, onSend = { true })
    }

    @Test fun personalChatLightSolid() = shot("07_chat_light_solid", Palette.ZEN, BubbleStyle.SOLID) {
        ChatScreen("+46701234567", "Ava Lindqvist", personal, canReply = true, onBack = {}, onSend = { true })
    }

    @Test fun profile() = shot("08_profile_ironman") {
        ProfileScreen(
            address = "+46701234567", name = "Ava Lindqvist", info = ContactInfo("Ava Lindqvist", null, "content://x"),
            messages = personal, starred = setOf(21L), muted = false, blocked = false,
            onBack = {}, onSearch = {}, onMute = {}, onBlock = {}, onTheme = {}, onChatSettings = {},
        )
    }

    @Test fun settingsTab() = shot("09_settings_ironman") {
        Box(Modifier.fillMaxSize()) {
            SettingsScreen(Settings(), unread = 3, onChange = {}, onMarkAllRead = {}, onBack = {})
        }
    }

    @Test fun settingsLight() = shot("10_settings_light_zen", Palette.ZEN) {
        SettingsScreen(Settings(), unread = 0, onChange = {}, onMarkAllRead = {}, onBack = {})
    }

    @Test fun smsAppDialog() = shot("31_sms_app_dialog") {
        com.centimusic.messages.ui.settings.SmsAppDialog(onConfirm = {}, onDismiss = {})
    }

    @Test fun calls() = shot("11_calls_ironman") {
        Box(Modifier.fillMaxSize()) {
            CallsScreen(threads, onOpen = {}, onProfile = {}, onSettings = {}, bottomInset = 80.dp)
        }
    }

    @Test fun contacts() = shot("12_contacts_ironman") {
        Box(Modifier.fillMaxSize()) {
            ContactsScreen(
                loadContacts = { listOf(PhoneContact("Ava Lindqvist", "+46 70 123 45 67"), PhoneContact("Kofi Mensah", "+233 20 123 4567"), PhoneContact("Mira Okada", "+81 90 1234 5678")) },
                onOpen = {},
                onSettings = {},
                bottomInset = 80.dp,
            )
        }
    }

    @Test fun permission() = shot("13_permission_ironman") { PermissionScreen(onResult = {}) }
}
