package com.centimusic.files.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Environment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.centi.kit.components.LocalArcMotion
import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SuiteApp
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.CentiTheme
import com.centimusic.files.data.Category
import com.centimusic.files.data.FileKind
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowStatFs
import java.io.File
import java.io.RandomAccessFile

/** Renders the screens over a small made-up storage, so the design can be checked without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class ScreenshotTest {
    private lateinit var vm: AppViewModel
    private lateinit var root: String

    private val day = 86_400_000L

    /** A file that reports [size] without taking the space. */
    private fun file(path: String, size: Long, daysAgo: Int = 1) = File(root, path).apply {
        parentFile!!.mkdirs()
        RandomAccessFile(this, "rw").use { it.setLength(size) }
        setLastModified(System.currentTimeMillis() - daysAgo * day)
    }

    private fun picture(path: String, from: Int, to: Int, daysAgo: Int = 0) = File(root, path).apply {
        parentFile!!.mkdirs()
        val b = Bitmap.createBitmap(600, 450, Bitmap.Config.ARGB_8888)
        Canvas(b).apply {
            drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 600f, 450f, from, to, Shader.TileMode.CLAMP) })
            drawCircle(430f, 130f, 60f, Paint().apply { color = 0xCCFFFFFF.toInt(); isAntiAlias = true })
        }
        outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        setLastModified(System.currentTimeMillis() - daysAgo * day)
    }

    @Before fun setUp() {
        animateBars = false
        root = Environment.getExternalStorageDirectory().absolutePath
        ShadowStatFs.registerStats(root, 31_250_000, 9_900_000, 9_800_000) // 4 KB blocks: 128 GB, 40 GB free
        val mb = 1_000_000L
        picture("DCIM/Camera/IMG_2041.jpg", 0xFFFF8A65.toInt(), 0xFF5E35B1.toInt())
        picture("DCIM/Camera/IMG_2042.jpg", 0xFF4DD0E1.toInt(), 0xFF1A237E.toInt())
        picture("Pictures/Screenshots/Screenshot_1.jpg", 0xFFAED581.toInt(), 0xFF00695C.toInt(), 45)
        file("DCIM/Camera/VID_0098.mp4", 1_840 * mb, 2)
        file("Movies/Family trip to Osaka 2026.mp4", 2_600 * mb, 12)
        file("Music/Night Drive.mp3", 9 * mb, 30)
        file("Music/Album/Track 02 - A very long song title that goes on.flac", 42 * mb, 31)
        file("Download/Invoice December.pdf", 2 * mb, 0)
        file("Download/holiday-photos.zip", 310 * mb, 120)
        file("Download/app-release.apk", 48 * mb, 100)
        file("Documents/Budget 2026.xlsx", mb / 2, 3)
        file("Documents/Notes.txt", 0, 1).writeText("Shopping\n\n- Rice\n- Coffee beans\n- Batteries (AA)\n\nCall the garage about the car on Monday.")
        file("Documents/old.tmp", 12 * mb, 8)
        file("Documents/Letter.docx", mb, 5); file("Download/Letter copy.docx", mb, 4)
        RuntimeEnvironment.getApplication().let { app -> vm = AppViewModel(app) }
        vm.updateSettings { it.copy(favourites = setOf("$root/Documents"), recentSearches = listOf("invoice", "osaka")) }
        runBlocking {
            vm.loadOverview(force = true)
            vm.repo.list("$root/DCIM/Camera", false).plus(vm.repo.list("$root/Pictures/Screenshots", false)).filter { it.kind == FileKind.IMAGE }.forEach { f ->
                // Both sizes, so the pictures below show real thumbnails.
                listOf(100, 384).forEach { px -> checkNotNull(vm.thumbnails.load(f, px)) { "no thumbnail for ${f.name}" } }
            }
            listOf(root, "$root/Documents", "$root/DCIM/Camera").forEach { vm.repo.list(it, false) }
        }
    }

    private fun shot(name: String, theme: ThemeMode = ThemeMode.NOTHING_DARK, textScale: Float = 1f, font: com.centi.kit.theme.FontChoice = com.centi.kit.theme.FontChoice.THEME, content: @Composable () -> Unit = { AppScreens(vm) }) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiTheme(Look(theme = theme, font = font), textScale) {
                CompositionLocalProvider(LocalSuiteApp provides SuiteApp.FILES, LocalArcMotion provides false) { content() }
            }
        }
    }

    private fun on(vararg screens: Screen) = screens.forEach(vm::open)

    @Test fun fontFredoka() = shot("files_font_fredoka", ThemeMode.KAWAII, font = com.centi.kit.theme.FontChoice.FREDOKA)
    @Test fun fontMono() = shot("files_font_mono", font = com.centi.kit.theme.FontChoice.MONO)
    @Test fun home() = shot("files_home_dark")
    @Test fun homeLight() = shot("files_home_light", ThemeMode.NOTHING_LIGHT)
    @Test fun homeJarvis() = shot("files_home_jarvis", ThemeMode.IRON_MAN)
    @Test fun homeReggae() = shot("files_home_reggae", ThemeMode.REGGAE)
    @Test fun homeWallpaper() = shot("files_home_wallpaper", ThemeMode.WALLPAPER)
    @Test fun homeClover() = shot("files_home_clover", ThemeMode.CLOVER)
    @Test fun homeKawaii() = shot("files_home_kawaii", ThemeMode.KAWAII)
    @Test fun homeNeon() = shot("files_home_neon", ThemeMode.NEON)

    @Test fun storage() { vm.selectTab(Tab.STORAGE); shot("files_storage_dark") }
    @Test fun storageZen() { vm.selectTab(Tab.STORAGE); shot("files_storage_zen", ThemeMode.ZEN) }
    @Test fun clean() { runBlocking { vm.runScan() }; vm.selectTab(Tab.CLEAN); shot("files_clean_dark") }
    @Test fun cleanJazz() { runBlocking { vm.runScan() }; vm.selectTab(Tab.CLEAN); shot("files_clean_jazz", ThemeMode.JAZZ) }
    @Test fun cleanDetail() { runBlocking { vm.runScan() }; on(Screen.CleanDetail(CleanKind.DUPLICATES)); shot("files_duplicates") }

    @Test fun folder() { on(Screen.Folder(root)); shot("files_folder_root") }
    @Test fun folderOcean() { on(Screen.Folder("$root/Documents")); shot("files_folder_ocean", ThemeMode.OCEAN) }
    @Test fun selecting() {
        on(Screen.Folder("$root/Documents"))
        vm.toggleSelect("$root/Documents/Notes.txt"); vm.toggleSelect("$root/Documents/Letter.docx")
        shot("files_selecting_light", ThemeMode.NOTHING_LIGHT)
    }
    @Test fun images() { on(Screen.CategoryList(Category.IMAGES)); shot("files_images_cafe", ThemeMode.CAFE) }
    @Test fun kind() { on(Screen.KindList(FileKind.VIDEO)); shot("files_videos") }
    @Test fun recent() { on(Screen.Recent); shot("files_recent_winter", ThemeMode.WINTER) }
    @Test fun search() { on(Screen.Search); shot("files_search") }
    @Test fun settings() { on(Screen.Settings); shot("files_settings") }
    @Test fun text() { on(Screen.TextFile(runBlocking { vm.repo.files(listOf("$root/Documents/Notes.txt")) }.first())); shot("files_text") }
    @Test fun permission() = shot("files_permission", ThemeMode.GALAXY) { PermissionScreen {} }

    @Test fun bin() {
        runBlocking { vm.repo.moveToBin(listOf("$root/Documents/old.tmp", "$root/Music/Album")); vm.loadOverview() }
        on(Screen.Bin)
        shot("files_bin")
    }

    @Test fun privateFolder() {
        runBlocking { vm.repo.hide(listOf("$root/Documents/Notes.txt", "$root/Documents/Letter.docx")) { _, _ -> }.getOrThrow() }
        vm.openPrivate()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        var waited = 0
        while (vm.stack.value.last() != Screen.Private && waited++ < 100) { Thread.sleep(20); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        org.junit.Assert.assertEquals(2, vm.privateItems.value.size)
        shot("files_private_reggae", ThemeMode.REGGAE)
        vm.lockPrivate()
        org.junit.Assert.assertEquals(Screen.Root(Tab.BROWSE), vm.stack.value.last())
        org.junit.Assert.assertTrue(vm.privateItems.value.isEmpty())
        shot("files_private_empty") { PrivateScreen(vm) }
        shot("files_private_ask") { MakePrivateDialog(2, {}, {}) }
    }

    @Test @Config(qualifiers = "w340dp-h620dp-xhdpi") fun small() = shot("files_home_small", textScale = 1.3f)
    @Test @Config(qualifiers = "w340dp-h620dp-xhdpi") fun smallFolder() { on(Screen.Folder(root)); shot("files_folder_small", ThemeMode.NOTHING_LIGHT, 1.3f) }
    @Test @Config(qualifiers = "w1000dp-h700dp-land-xhdpi") fun tablet() = shot("files_home_tablet", ThemeMode.FOREST)
}
