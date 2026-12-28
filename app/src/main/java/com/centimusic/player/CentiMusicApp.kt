package com.centimusic.player

import android.app.Application
import com.centimusic.player.ui.themes.WallpaperTheme

class CentiMusicApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        WallpaperTheme.refresh(this)
        container = AppContainer(this)
    }
}
