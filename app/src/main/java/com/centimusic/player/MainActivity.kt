package com.centimusic.player

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.centimusic.player.navigation.CentiMusicRoot
import com.centimusic.player.ui.themes.WallpaperTheme
import com.centimusic.player.widget.PlayerWidget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container get() = (application as CentiMusicApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        // Swaps the launch theme for Theme.CentiMusic; AnimatedSplash takes over from the system splash.
        installSplashScreen().setOnExitAnimationListener { it.remove() }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleViewIntent(intent)
        setContent { CentiMusicRoot(container) }
        // Let the suite apps start in the theme CentiMusic is wearing.
        lifecycleScope.launch {
            val prefs = container.preferences
            runCatching { prefs.shareTheme(prefs.preferences.first().themeMode) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (WallpaperTheme.refresh(this)) lifecycleScope.launch { PlayerWidget().refresh(applicationContext) }
        container.music.refreshPermission()
    }

    /** "Open with CentiMusic" from a file manager. */
    private fun handleViewIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action != Intent.ACTION_VIEW) return
        lifecycleScope.launch {
            container.music.songForExternalUri(uri)?.let { container.player.play(listOf(it)) }
        }
    }
}
