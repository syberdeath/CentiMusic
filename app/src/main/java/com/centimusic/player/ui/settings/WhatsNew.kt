package com.centimusic.player.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing

private class Release(val title: String, val date: String, val items: List<String>)

/** Newest first. Add an entry at the top with each update. */
private val Changelog = listOf(
    Release(
        "A lock screen player for every theme",
        "Dec 31, 2026",
        listOf(
            "The lock screen now has a full player in your theme: cover and pulse, song, progress and working buttons",
            "Four layouts, and each theme has its own frame, progress line and buttons",
            "With root, Android's own player is hidden while CentiMusic has a song. Without root, ours keeps below it",
        ),
    ),
    Release(
        "Day and night themes",
        "Dec 31, 2026",
        listOf(
            "Settings, Appearance, Day and night themes: one theme for the day, another for the evening, in all your Centi apps",
            "The search field sits at the bottom, under your thumb",
        ),
    ),
    Release(
        "Songs that blend, smart playlists",
        "Dec 31, 2026",
        listOf(
            "Settings, Playback, Blend between songs: the next song now starts while the last one fades away",
            "Playlists has three that fill themselves: Most played, Not played lately and Never played",
            "Edit info can tidy a messy file name, and use one cover, artist and album for every song of an album",
        ),
    ),
    Release(
        "Pick your font",
        "Dec 30, 2026",
        listOf(
            "Settings, Appearance, Font: ten typefaces, your phone's own font, or the one made for each theme",
            "The font you pick is shared with your other Centi apps",
        ),
    ),
    Release(
        "A livelier Wallpaper theme",
        "Dec 30, 2026",
        listOf(
            "Home and Now Playing move much more: shapes that melt into each other, float up and ripple with the music",
            "A turning rim round the cover, a seek line that waves, and a play button that changes shape",
            "Backgrounds drift while music plays, and rest when you pause",
            "A hopping mascot, a new track-change effect, and livelier Wallpaper pulses",
        ),
    ),
    Release(
        "Wallpaper in every app",
        "Dec 29, 2026",
        listOf(
            "Your other Centi apps now have the Wallpaper theme and follow CentiMusic when you pick it",
            "The lock screen pulse sits lower, clear of the media player",
            "One tap on the lock screen no longer hides the pulse; it only steps aside while you type a PIN or scroll",
        ),
    ),
    Release(
        "Wallpaper theme",
        "Dec 28, 2026",
        listOf(
            "A new theme that takes its colors from your wallpaper (Material You) and changes when your wallpaper does",
            "It is light or dark with your phone, and has eight pulses of its own",
        ),
    ),
    Release(
        "Spectrum in every theme",
        "Dec 26, 2026",
        listOf(
            "The moving bars from the Dark theme now sit at the bottom of Now Playing in every theme, in its own colors",
            "The same bars run along the bottom edge of the lock screen, behind its buttons",
            "The lock screen pulse always shows the cover of the song that is playing",
            "Tapping play no longer flashes a square behind the button",
        ),
    ),
    Release(
        "Clover, and a pulse on the lock screen",
        "Dec 26, 2026",
        listOf(
            "A new Clover theme: fine sage lines, a framed clover and deep leaf green, with eight pulses of its own",
            "The pulse can now show on your lock screen while music plays. Turn it on in Settings, Pulse visualizer",
        ),
    ),
    Release(
        "New app icon",
        "Dec 24, 2026",
        listOf("A simple icon: a white note on red"),
    ),
    Release(
        "Lyrics, landscape, backup and a widget",
        "Dec 23, 2026",
        listOf(
            "Lyrics on Now Playing that follow the song. Tap a line to jump to it",
            "Lyrics come from the song itself or .lrc files, with no internet",
            "Turn your phone: Now Playing puts the cover beside the controls in every theme, and the tabs move to the side",
            "Back up playlists, favorites, themes and settings to one file, and restore them",
            "A player widget for your home screen, in your theme's colors",
            "Calmer backgrounds behind lists and settings, so text is easier to read",
        ),
    ),
)

@Composable
internal fun WhatsNewDialog(onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(20),
        title = { Text("What's new", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Changelog.forEach { release ->
                    Text(release.title, style = NmTheme.type.title, color = colors.textPrimary)
                    Text(release.date, style = NmTheme.type.bodySmall, color = colors.textSecondary)
                    Spacer(Modifier.height(Spacing.m))
                    release.items.forEach { item ->
                        Row(Modifier.padding(bottom = Spacing.s)) {
                            Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).background(colors.accent))
                            Spacer(Modifier.width(Spacing.m))
                            Text(item, style = NmTheme.type.body, color = colors.textSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = colors.accent) } },
    )
}
