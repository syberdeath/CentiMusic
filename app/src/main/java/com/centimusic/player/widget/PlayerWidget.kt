package com.centimusic.player.widget

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.View
import android.widget.RemoteViews
import com.centi.kit.theme.NmColors
import com.centi.kit.widget.CentiWidget
import com.centi.kit.widget.WidgetSize
import com.centi.kit.widget.card
import com.centi.kit.widget.rounded
import com.centi.kit.widget.text
import com.centi.kit.widget.tint
import com.centimusic.player.CentiMusicApp
import com.centimusic.player.MainActivity
import com.centimusic.player.R
import com.centimusic.player.data.media.ArtworkLoader
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.themes.WallpaperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/** What the widget shows; kept on disk so it is right even when CentiMusic isn't running. */
data class WidgetSong(val id: String, val title: String, val artist: String, val playing: Boolean) {
    companion object {
        private fun prefs(context: Context) = context.getSharedPreferences("player_widget", Context.MODE_PRIVATE)

        fun load(context: Context): WidgetSong? = prefs(context).run {
            val id = getString("id", null) ?: return null
            WidgetSong(id, getString("title", "").orEmpty(), getString("artist", "").orEmpty(), getBoolean("playing", false))
        }

        fun save(context: Context, song: WidgetSong) = prefs(context).edit()
            .putString("id", song.id).putString("title", song.title).putString("artist", song.artist).putBoolean("playing", song.playing).apply()
    }
}

/** The player on the home screen: cover, song and controls in the theme's colours. */
class PlayerWidget : CentiWidget() {
    override suspend fun draw(context: Context, colors: NmColors, size: WidgetSize): RemoteViews {
        val song = WidgetSong.load(context)
        return views(context, wallpaperColors(context, colors), size, song, song?.let { cover(context, it.id) })
    }

    companion object {
        private const val COVER_PX = 256
        private var pending: Job? = null

        /** The Wallpaper theme's colours when it is on; the shared look only knows the other themes. */
        private suspend fun wallpaperColors(context: Context, shared: NmColors): NmColors {
            val app = context.applicationContext as? CentiMusicApp ?: return shared
            if (app.container.preferences.current().themeMode != ThemeMode.WALLPAPER) return shared
            WallpaperTheme.refresh(context)
            val c = WallpaperTheme.current.colors
            return shared.copy(
                isDark = c.isDark, background = c.background, surface = c.surface, surfaceHigh = c.surfaceHigh, textPrimary = c.textPrimary,
                textSecondary = c.textSecondary, accent = c.accent, onAccent = c.onAccent, divider = c.divider,
            )
        }

        fun views(context: Context, colors: NmColors, size: WidgetSize, song: WidgetSong?, cover: Bitmap?): RemoteViews {
            val tall = size.height >= 108
            // Without measurements (some launchers give none) assume the usual four columns.
            val width = if (size.width <= 0) 320 else size.width
            return RemoteViews(context.packageName, if (tall) R.layout.widget_player_tall else R.layout.widget_player).apply {
                card(colors)
                text(R.id.widget_title, song?.title ?: "CentiMusic", colors.textPrimary)
                text(R.id.widget_artist, song?.artist ?: "Tap to choose a song", colors.textSecondary)
                if (cover != null) {
                    setImageViewBitmap(R.id.widget_art, cover)
                    setInt(R.id.widget_art, "setColorFilter", 0)
                } else {
                    setImageViewResource(R.id.widget_art, R.drawable.ic_widget_note)
                    tint(R.id.widget_art, colors.accent)
                }
                tint(R.id.widget_previous, colors.textPrimary)
                tint(R.id.widget_next, colors.textPrimary)
                tint(R.id.widget_play_disc, colors.accent)
                tint(R.id.widget_play_icon, colors.onAccent)
                val playing = song?.playing == true
                setImageViewResource(R.id.widget_play_icon, if (playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
                setContentDescription(R.id.widget_play_icon, if (playing) "Pause" else "Play")
                // The title keeps its room; the outer buttons go first when the widget is narrow.
                setViewVisibility(R.id.widget_previous, if (song != null && (tall && width >= 270 || width >= 300)) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.widget_next, if (song != null && (tall && width >= 240 || width >= 230)) View.VISIBLE else View.GONE)

                val open = PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                setOnClickPendingIntent(R.id.widget_root, open)
                // Nothing has ever played: there is nothing to resume, so play opens the app too.
                setOnClickPendingIntent(R.id.widget_play, if (song == null) open else button(context, PlayerWidgetButtons.TOGGLE))
                setOnClickPendingIntent(R.id.widget_previous, button(context, PlayerWidgetButtons.PREVIOUS))
                setOnClickPendingIntent(R.id.widget_next, button(context, PlayerWidgetButtons.NEXT))
            }
        }

        private fun button(context: Context, action: String) = PendingIntent.getBroadcast(
            context, 0, Intent(context, PlayerWidgetButtons::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        /** Called by the playback service whenever the song or play / pause changes. */
        fun publish(context: Context, song: WidgetSong) {
            val app = context.applicationContext as CentiMusicApp
            if (WidgetSong.load(app) == song) return
            WidgetSong.save(app, song)
            pending?.cancel()
            pending = app.container.scope.launch {
                // Skipping quickly through songs draws only the one it stops at.
                delay(120)
                withContext(Dispatchers.Default) { PlayerWidget().refresh(app) }
            }
        }

        /** The song's cover, cropped and rounded, kept as a file so a restart doesn't need the library. */
        private suspend fun cover(context: Context, id: String): Bitmap? = withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "widget_cover_${id.hashCode().toUInt()}.png")
            if (file.exists()) return@withContext if (file.length() == 0L) null else BitmapFactory.decodeFile(file.path)
            val container = (context.applicationContext as CentiMusicApp).container
            val song = withTimeoutOrNull(4_000) { container.music.awaitLibrary() }?.byId?.get(id) ?: return@withContext null
            val cover = ArtworkLoader.load(context, song, 512)?.rounded(COVER_PX, COVER_PX * 0.16f)
            context.cacheDir.listFiles { f -> f.name.startsWith("widget_cover_") }?.forEach { it.delete() }
            // An empty file remembers that this song has no cover.
            runCatching { file.outputStream().use { out -> cover?.compress(Bitmap.CompressFormat.PNG, 100, out) } }
            cover
        }
    }
}

/** The widget's buttons. Starts playback again from the last queue when CentiMusic isn't running. */
class PlayerWidgetButtons : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val container = (context.applicationContext as CentiMusicApp).container
        val pending = goAsync()
        container.scope.launch {
            try {
                withTimeoutOrNull(9_000) {
                    val player = container.player
                    if (!player.awaitQueue()) {
                        // No saved queue (resuming is turned off): play the library from the shown song.
                        if (action == TOGGLE) {
                            val songs = container.music.awaitLibrary().songs
                            val shown = WidgetSong.load(context)?.id
                            player.play(songs, songs.indexOfFirst { it.id == shown }.coerceAtLeast(0))
                        }
                        return@withTimeoutOrNull
                    }
                    when (action) {
                        TOGGLE -> player.togglePlayPause()
                        NEXT -> player.next()
                        PREVIOUS -> player.previous()
                    }
                }
                // Give the service a moment to take over before the system may sleep the app again.
                delay(300)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val TOGGLE = "com.centimusic.player.widget.TOGGLE"
        const val NEXT = "com.centimusic.player.widget.NEXT"
        const val PREVIOUS = "com.centimusic.player.widget.PREVIOUS"
    }
}
