package com.centimusic.player

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.centimusic.player.navigation.CentiMusicRoot
import com.centi.kit.theme.WallpaperColors
import com.centi.kit.look.LookStore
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
            runCatching { com.centimusic.player.lockscreen.LockPulse.onAppOpened(applicationContext, prefs.preferences.first().lockHidesSystemPlayer) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        WallpaperColors.refresh(this)
        val look = LookStore.get(this)
        look.wallpaperChanged()
        // The font is shared by the Centi apps; the theme stays CentiMusic's own.
        lifecycleScope.launch { look.sync(fontOnly = true) }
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
