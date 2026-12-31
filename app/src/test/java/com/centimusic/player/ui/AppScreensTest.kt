package com.centimusic.player.ui

import android.content.ComponentName
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.centimusic.player.CentiMusicApp
import com.centimusic.player.data.database.FavoriteEntity
import com.centimusic.player.data.database.ImportedTrackEntity
import com.centimusic.player.data.database.PlayHistoryEntity
import com.centimusic.player.data.database.PlaylistEntity
import com.centimusic.player.data.database.PlaylistTrackEntity
import com.centimusic.player.navigation.CentiMusicRoot
import com.centimusic.player.navigation.Routes
import com.centimusic.player.playback.PlaybackService
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.runBlocking
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real CentiMusic screens, with a small sample library in the app's own database, to
 * build/screenshots/ so the layout can be reviewed without a phone. A screen that can't render
 * here is logged and skipped rather than failing the build.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-night-xxhdpi")
class AppScreensTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** Runs only in CI's separate "App screens" step, so it can never block the APK build. */
    @Before fun onlyWhenAsked() {
        Assume.assumeTrue(System.getProperty("centimusic.appShots") == "true")
        // No playback service under Robolectric: the player stays disconnected, as before launch.
        shadowOf(app).declareComponentUnbindable(ComponentName(app, PlaybackService::class.java))
        shadowOf(app).grantPermissions(android.Manifest.permission.READ_MEDIA_AUDIO, android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private val app get() = ApplicationProvider.getApplicationContext<CentiMusicApp>()

    private val tracks = listOf(
        Triple("Midnight Circuit", "Nova Reyes", "Neon Atlas"),
        Triple("Glass Horizon", "Nova Reyes", "Neon Atlas"),
        Triple("Static Bloom", "Kairo", "Low Orbit"),
        Triple("Paper Satellites", "Kairo", "Low Orbit"),
        Triple("Red Signal", "The Quiet Engines", "Arc"),
        Triple("Iron Lullaby", "The Quiet Engines", "Arc"),
        Triple("Afterlight", "Mira Sol", "Soft Machines"),
        Triple("Coastline", "Mira Sol", "Soft Machines"),
        Triple("Velvet Static", "Dune Theory", "Mirage"),
        Triple("Night Bus", "Dune Theory", "Mirage"),
        Triple("Hollow Moon", "Ezra Vale", "Telescope"),
        Triple("Small Hours", "Ezra Vale", "Telescope"),
    )

    private fun seed() = runBlocking {
        val db = app.container.database
        val now = System.currentTimeMillis()
        val rows = tracks.mapIndexed { i, (title, artist, album) ->
            ImportedTrackEntity("content://centimusic.test/track/$i", title, artist, album, (150 + i * 17) * 1000L, i % 6 + 1, 2024, now - i * 86_400_000L)
        }
        db.importedTrackDao().upsert(rows)
        rows.take(6).forEachIndexed { i, r -> db.historyDao().upsertPlay(PlayHistoryEntity(r.uri, now - i * 3_600_000L, 12 - i)) }
        rows.filterIndexed { i, _ -> i % 3 == 0 }.forEach { db.favoriteDao().insert(FavoriteEntity(it.uri, now)) }
        val id = db.playlistDao().insertPlaylist(PlaylistEntity(name = "Late drive", createdAt = now, updatedAt = now))
        db.playlistDao().insertTracks(rows.take(5).mapIndexed { i, r -> PlaylistTrackEntity(playlistId = id, mediaId = r.uri, position = i) })
        app.container.preferences.setGreetingName("Vincent")
    }

    private fun settle(rounds: Int = 30) = repeat(rounds) {
        compose.mainClock.advanceTimeBy(100)
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(40)
    }

    private fun screen(name: String, route: String, theme: com.centimusic.player.data.preferences.ThemeMode? = null) {
        runCatching {
            seed()
            if (theme != null) runBlocking { app.container.preferences.setThemeMode(theme) }
            var waited = 0
            while (app.container.music.library.value.isEmpty && waited < 150) {
                shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(40); waited++
            }
            System.err.println("Screenshot $name: library has ${app.container.music.library.value.songs.size} songs")
            compose.mainClock.autoAdvance = false
            compose.setContent { CentiMusicRoot(app.container, launchSplash = false, startRoute = route) }
            settle()
            compose.onRoot().captureRoboImage("build/screenshots/$name.png")
        }.onFailure { System.err.println("Screenshot $name skipped: $it"); it.printStackTrace() }
    }

    /** The launch splash in [theme], caught [atMs] in (after the wordmark and greeting are in). */
    private fun splash(name: String, theme: com.centimusic.player.data.preferences.ThemeMode, atMs: Int = 6200) {
        runCatching {
            seed()
            runBlocking {
                app.container.preferences.setThemeMode(theme)
                app.container.preferences.setAlwaysFullSplash(true)
            }
            compose.mainClock.autoAdvance = false
            compose.setContent { CentiMusicRoot(app.container, launchSplash = true, startRoute = Routes.HOME) }
            settle(atMs / 100)
            compose.onRoot().captureRoboImage("build/screenshots/$name.png")
        }.onFailure { System.err.println("Screenshot $name skipped: $it"); it.printStackTrace() }
    }

    /** Settings → About CentiMusic, dressed in [theme]. */
    private fun about(name: String, theme: com.centimusic.player.data.preferences.ThemeMode) {
        runCatching {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                androidx.compose.runtime.CompositionLocalProvider(com.centimusic.player.navigation.LocalAppContainer provides app.container) {
                    com.centimusic.player.ui.theme.CentiMusicTheme(theme) {
                        androidx.compose.foundation.layout.Box(
                            androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF3A3A3A)).padding(24.dp),
                            contentAlignment = androidx.compose.ui.Alignment.Center,
                        ) { com.centimusic.player.ui.settings.ThemedAboutCard(theme, {}) }
                    }
                }
            }
            settle(12)
            compose.onRoot().captureRoboImage("build/screenshots/$name.png")
        }.onFailure { System.err.println("Screenshot $name skipped: $it"); it.printStackTrace() }
    }

    @Test fun aboutNothingDark() = about("70_about_nothing_dark", com.centimusic.player.data.preferences.ThemeMode.NOTHING_DARK)
    @Test fun aboutNothingLight() = about("71_about_nothing_light", com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT)
    @Test fun aboutDark() = about("72_about_dark", com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Test fun aboutLight() = about("73_about_light", com.centimusic.player.data.preferences.ThemeMode.LIGHT)
    @Test fun aboutJarvis() = about("74_about_jarvis", com.centimusic.player.data.preferences.ThemeMode.JARVIS)
    @Test fun aboutReggae() = about("75_about_reggae", com.centimusic.player.data.preferences.ThemeMode.REGGAE)
    @Test fun aboutNeon() = about("76_about_neon", com.centimusic.player.data.preferences.ThemeMode.NEON)
    @Test fun aboutCafe() = about("77_about_cafe", com.centimusic.player.data.preferences.ThemeMode.CAFE)
    @Test fun aboutGalaxy() = about("78_about_galaxy", com.centimusic.player.data.preferences.ThemeMode.GALAXY)
    @Test fun aboutJazz() = about("79_about_jazz", com.centimusic.player.data.preferences.ThemeMode.JAZZ)
    @Test fun aboutOcean() = about("80_about_ocean", com.centimusic.player.data.preferences.ThemeMode.OCEAN)
    @Test fun aboutArcade() = about("82_about_arcade", com.centimusic.player.data.preferences.ThemeMode.ARCADE)
    @Test fun aboutSynth() = about("82_about_synth", com.centimusic.player.data.preferences.ThemeMode.SYNTH)
    @Test fun aboutForest() = about("82_about_forest", com.centimusic.player.data.preferences.ThemeMode.FOREST)
    @Test fun aboutWinter() = about("82_about_winter", com.centimusic.player.data.preferences.ThemeMode.WINTER)
    @Test fun aboutCassette() = about("82_about_cassette", com.centimusic.player.data.preferences.ThemeMode.CASSETTE)
    @Test fun aboutRock() = about("82_about_rock", com.centimusic.player.data.preferences.ThemeMode.ROCK)
    @Test fun aboutGraffiti() = about("82_about_graffiti", com.centimusic.player.data.preferences.ThemeMode.GRAFFITI)
    @Test fun aboutKawaii() = about("82_about_kawaii", com.centimusic.player.data.preferences.ThemeMode.KAWAII)
    @Test fun aboutWestern() = about("82_about_western", com.centimusic.player.data.preferences.ThemeMode.WESTERN)
    @Test fun aboutWallpaper() = about("82_about_wallpaper", com.centimusic.player.data.preferences.ThemeMode.WALLPAPER)
    @Test fun aboutClover() = about("82_about_clover", com.centimusic.player.data.preferences.ThemeMode.CLOVER)
    @Test fun aboutClassical() = about("82_about_classical", com.centimusic.player.data.preferences.ThemeMode.CLASSICAL)

    @Test fun splashJarvis() = splash("50_splash_jarvis", com.centimusic.player.data.preferences.ThemeMode.JARVIS)
    @Test fun splashDark() = splash("51_splash_dark", com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Test fun splashLight() = splash("52_splash_light", com.centimusic.player.data.preferences.ThemeMode.LIGHT)
    @Test fun splashReggae() = splash("53_splash_reggae", com.centimusic.player.data.preferences.ThemeMode.REGGAE)
    @Test fun splashNothingDark() = splash("54_splash_nothing_dark", com.centimusic.player.data.preferences.ThemeMode.NOTHING_DARK)
    @Test fun splashNothingLight() = splash("55_splash_nothing_light", com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT)
    @Test fun splashNeon() = splash("56_splash_neon", com.centimusic.player.data.preferences.ThemeMode.NEON)
    @Test fun splashCafe() = splash("57_splash_cafe", com.centimusic.player.data.preferences.ThemeMode.CAFE)
    @Test fun splashGalaxy() = splash("58_splash_galaxy", com.centimusic.player.data.preferences.ThemeMode.GALAXY)
    @Test fun splashJazz() = splash("59_splash_jazz", com.centimusic.player.data.preferences.ThemeMode.JAZZ)
    @Test fun splashOcean() = splash("59_splash_ocean", com.centimusic.player.data.preferences.ThemeMode.OCEAN)
    @Test fun splashArcade() = splash("83_splash_arcade", com.centimusic.player.data.preferences.ThemeMode.ARCADE)
    @Test fun splashSynth() = splash("83_splash_synth", com.centimusic.player.data.preferences.ThemeMode.SYNTH)
    @Test fun splashForest() = splash("83_splash_forest", com.centimusic.player.data.preferences.ThemeMode.FOREST)
    @Test fun splashWinter() = splash("83_splash_winter", com.centimusic.player.data.preferences.ThemeMode.WINTER)
    @Test fun splashCassette() = splash("83_splash_cassette", com.centimusic.player.data.preferences.ThemeMode.CASSETTE)
    @Test fun splashRock() = splash("83_splash_rock", com.centimusic.player.data.preferences.ThemeMode.ROCK)
    @Test fun splashGraffiti() = splash("83_splash_graffiti", com.centimusic.player.data.preferences.ThemeMode.GRAFFITI)
    @Test fun splashKawaii() = splash("83_splash_kawaii", com.centimusic.player.data.preferences.ThemeMode.KAWAII)
    @Test fun splashWestern() = splash("83_splash_western", com.centimusic.player.data.preferences.ThemeMode.WESTERN)
    @Test fun splashWallpaper() = splash("83_splash_wallpaper", com.centimusic.player.data.preferences.ThemeMode.WALLPAPER)
    @Test fun splashClover() = splash("83_splash_clover", com.centimusic.player.data.preferences.ThemeMode.CLOVER)
    @Test fun splashClassical() = splash("83_splash_classical", com.centimusic.player.data.preferences.ThemeMode.CLASSICAL)

    @Test fun home() = screen("10_app_home", Routes.HOME)
    @Test fun search() = screen("11_app_search", Routes.SEARCH)
    @Test fun library() = screen("12_app_library", Routes.LIBRARY)
    @Test fun songs() = screen("13_app_songs", Routes.SONGS)
    @Test fun albums() = screen("14_app_albums", Routes.ALBUMS)
    @Test fun playlists() = screen("15_app_playlists", Routes.PLAYLISTS)
    @Test fun playlistsReggae() = screen("86_playlists_reggae", Routes.PLAYLISTS, com.centimusic.player.data.preferences.ThemeMode.REGGAE)
    @Test fun smartList() = screen("86_smart_most_played", "smart/MOST_PLAYED", com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT)
    @Test fun editSong() = screen("87_edit_song", "edit/" + android.net.Uri.encode("content://centimusic.test/track/0"), com.centimusic.player.data.preferences.ThemeMode.NOTHING_DARK)
    @Test fun settings() = screen("16_app_settings", Routes.SETTINGS)
    @Test fun themes() = screen("17_app_themes", Routes.THEMES)
    @Test fun visualizer() = screen("18_app_visualizer", Routes.VISUALIZER)
    @Test fun homeDark() = screen("30_home_dark", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Test fun homeLight() = screen("31_home_light", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.LIGHT)
    @Test fun homeReggae() = screen("32_home_reggae", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.REGGAE)
    @Test fun homeNothingDark() = screen("60_home_nothing_dark", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.NOTHING_DARK)
    @Test fun homeNothingLight() = screen("61_home_nothing_light", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT)
    @Test fun homeNeon() = screen("62_home_neon", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.NEON)
    @Test fun homeCafe() = screen("66_home_cafe", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.CAFE)
    @Test fun homeGalaxy() = screen("67_home_galaxy", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.GALAXY)
    @Test fun homeJazz() = screen("68_home_jazz", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.JAZZ)
    @Test fun homeOcean() = screen("69_home_ocean", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.OCEAN)
    @Test fun homeArcade() = screen("81_home_arcade", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.ARCADE)
    @Test fun homeSynth() = screen("81_home_synth", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.SYNTH)
    @Test fun homeForest() = screen("81_home_forest", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.FOREST)
    @Test fun homeWinter() = screen("81_home_winter", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.WINTER)
    @Test fun homeCassette() = screen("81_home_cassette", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.CASSETTE)
    @Test fun homeRock() = screen("81_home_rock", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.ROCK)
    @Test fun homeGraffiti() = screen("81_home_graffiti", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.GRAFFITI)
    @Test fun homeKawaii() = screen("81_home_kawaii", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.KAWAII)
    @Test fun homeWestern() = screen("81_home_western", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.WESTERN)
    @Test fun homeWallpaper() = screen("81_home_wallpaper", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.WALLPAPER)
    @Test fun homeClover() = screen("81_home_clover", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.CLOVER)
    @Test fun homeClassical() = screen("81_home_classical", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.CLASSICAL)
    @Test fun libraryWinter() = screen("84_library_winter", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.WINTER)
    @Test fun libraryArcade() = screen("84_library_arcade", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.ARCADE)
    @Test fun themesPickerNew() = screen("85_themes_picker_more", Routes.THEMES, com.centimusic.player.data.preferences.ThemeMode.CLASSICAL)
    @Test fun libraryCafe() = screen("66_library_cafe", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.CAFE)
    @Test fun libraryJazz() = screen("68_library_jazz", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.JAZZ)
    @Test fun libraryNeon() = screen("63_library_neon", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.NEON)
    @Test fun libraryNothingLight() = screen("64_library_nothing_light", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT)
    @Test fun themesPicker() = screen("65_themes_picker", Routes.THEMES, com.centimusic.player.data.preferences.ThemeMode.NEON)
    @Test fun libraryLight() = screen("33_library_light", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.LIGHT)
    @Test fun libraryReggae() = screen("34_library_reggae", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.REGGAE)
    @Test fun libraryDark() = screen("35_library_dark", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Test fun playlistsDark() = screen("36_playlists_dark", Routes.PLAYLISTS, com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Test fun playlistsLight() = screen("37_playlists_light", Routes.PLAYLISTS, com.centimusic.player.data.preferences.ThemeMode.LIGHT)
    @Test fun searchLight() = screen("38_search_light", Routes.SEARCH, com.centimusic.player.data.preferences.ThemeMode.LIGHT)
    @Test fun equalizerDark() = screen("39_equalizer_dark", Routes.EQUALIZER, com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Test fun equalizerJarvis() = screen("40_equalizer_jarvis", Routes.EQUALIZER, com.centimusic.player.data.preferences.ThemeMode.JARVIS)
    @Test fun settingsDark() = screen("41_settings_dark", Routes.SETTINGS, com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun homeLandscapeJarvis() = screen("95_land_home_jarvis", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.JARVIS)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun homeLandscapeNothingLight() = screen("95_land_home_nothing_light", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.NOTHING_LIGHT)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun homeLandscapeNeon() = screen("95_land_home_neon", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.NEON)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun libraryLandscapeDark() = screen("95_land_library_dark", Routes.LIBRARY, com.centimusic.player.data.preferences.ThemeMode.DARK)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun songsLandscapeWinter() = screen("95_land_songs_winter", Routes.SONGS, com.centimusic.player.data.preferences.ThemeMode.WINTER)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun settingsLandscapeNothingDark() = screen("95_land_settings_nothing_dark", Routes.SETTINGS, com.centimusic.player.data.preferences.ThemeMode.NOTHING_DARK)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun themesLandscapeLight() = screen("95_land_themes_light", Routes.THEMES, com.centimusic.player.data.preferences.ThemeMode.LIGHT)
    @Config(qualifiers = "w800dp-h360dp-land-night-xhdpi") @Test fun searchLandscapeCafe() = screen("95_land_search_cafe", Routes.SEARCH, com.centimusic.player.data.preferences.ThemeMode.CAFE)
    @Config(qualifiers = "w1280dp-h800dp-land-night-mdpi") @Test fun homeTablet() = screen("96_tablet_home_neon", Routes.HOME, com.centimusic.player.data.preferences.ThemeMode.NEON)
}
