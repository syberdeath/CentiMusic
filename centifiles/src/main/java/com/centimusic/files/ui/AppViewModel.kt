package com.centimusic.files.ui

import com.centimusic.files.widget.StorageWidget
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.centimusic.files.data.BinItem
import com.centimusic.files.data.Category
import com.centimusic.files.data.CleanReport
import com.centimusic.files.data.FileItem
import com.centimusic.files.data.FileKind
import com.centimusic.files.data.FileRepository
import com.centimusic.files.data.Prefs
import com.centimusic.files.data.PrivateItem
import com.centimusic.files.data.Settings
import com.centimusic.files.data.Snapshot
import com.centimusic.files.data.Thumbnails
import com.centimusic.files.data.Volume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Tab { BROWSE, STORAGE, CLEAN }

enum class CleanKind(val title: String, val blurb: String) {
    JUNK("Junk files", "Thumbnail caches, empty folders and temporary files"),
    DUPLICATES("Duplicate files", "Identical copies. The oldest copy of each is kept unselected"),
    LARGE("Large files", "Files over 100 MB"),
    OLD_DOWNLOADS("Old downloads", "Downloaded more than 90 days ago"),
    OLD_SCREENSHOTS("Old screenshots", "Taken more than 30 days ago"),
}

sealed interface Screen {
    data class Root(val tab: Tab) : Screen
    data class Folder(val path: String) : Screen
    data class CategoryList(val category: Category) : Screen
    data class KindList(val kind: FileKind) : Screen
    data object Recent : Screen
    data object Favourites : Screen
    data object Bin : Screen
    /** Only opened after unlocking. */
    data object Private : Screen
    data object Search : Screen
    data object Settings : Screen
    data class CleanDetail(val kind: CleanKind) : Screen
    /** Pictures full screen, swiping between [items]. */
    data class Pictures(val items: List<FileItem>, val start: Int) : Screen
    data class TextFile(val item: FileItem) : Screen
}

data class Clipboard(val paths: List<String>, val move: Boolean)

data class Operation(val label: String, val fraction: Float?)

/** A short message at the bottom, with an optional button ("Undo"). */
data class Notice(val text: String, val action: String? = null, val run: () -> Unit = {})

data class CleanState(val report: CleanReport? = null, val scanning: Boolean = false)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = FileRepository(app)
    val prefs = Prefs(app)
    val thumbnails = Thumbnails(app)

    val settings: StateFlow<Settings> = prefs.settings

    /** Category totals, folder sizes and recents; null only the very first time the app opens. */
    val snapshot: StateFlow<Snapshot?> = repo.index.snapshot

    private val _volumes = MutableStateFlow<List<Volume>>(emptyList())
    val volumes: StateFlow<List<Volume>> = _volumes.asStateFlow()

    private val _binItems = MutableStateFlow<List<BinItem>>(emptyList())
    val binItems: StateFlow<List<BinItem>> = _binItems.asStateFlow()

    private val _privateItems = MutableStateFlow<List<PrivateItem>>(emptyList())
    val privateItems: StateFlow<List<PrivateItem>> = _privateItems.asStateFlow()

    private val _stack = MutableStateFlow<List<Screen>>(listOf(Screen.Root(Tab.BROWSE)))
    val stack: StateFlow<List<Screen>> = _stack.asStateFlow()

    private val _selection = MutableStateFlow<Set<String>>(emptySet())
    val selection: StateFlow<Set<String>> = _selection.asStateFlow()

    private val _clipboard = MutableStateFlow<Clipboard?>(null)
    val clipboard: StateFlow<Clipboard?> = _clipboard.asStateFlow()

    private val _operation = MutableStateFlow<Operation?>(null)
    val operation: StateFlow<Operation?> = _operation.asStateFlow()
    private var operationJob: Job? = null

    /** Bumped after every change on disk; folders read themselves again when it changes. */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private val _notices = MutableSharedFlow<Notice>(extraBufferCapacity = 4)
    val notices: SharedFlow<Notice> = _notices.asSharedFlow()

    private val _clean = MutableStateFlow(CleanState())
    val clean: StateFlow<CleanState> = _clean.asStateFlow()

    // ---- Navigation ----------------------------------------------------------------------------

    fun open(screen: Screen) {
        clearSelection()
        _stack.value = _stack.value + screen
    }

    fun selectTab(tab: Tab) {
        clearSelection()
        _stack.value = listOf(Screen.Root(tab))
        if (tab == Tab.CLEAN && _clean.value.report == null) scan()
    }

    /** After the fingerprint or screen lock was accepted. */
    fun openPrivate() {
        viewModelScope.launch {
            _privateItems.value = repo.privateItems()
            if (Screen.Private !in _stack.value) open(Screen.Private)
        }
    }

    /** Leaves the private folder and anything opened from it. */
    fun lockPrivate() {
        val at = _stack.value.indexOf(Screen.Private)
        if (at < 0) return
        clearSelection()
        _stack.value = _stack.value.take(at)
        _privateItems.value = emptyList()
    }

    /** Returns false when there's nothing left to go back to. */
    fun back(): Boolean {
        if (_selection.value.isNotEmpty()) { clearSelection(); return true }
        val s = _stack.value
        if (s.size <= 1) {
            if ((s.firstOrNull() as? Screen.Root)?.tab != Tab.BROWSE) { selectTab(Tab.BROWSE); return true }
            return false
        }
        _stack.value = s.dropLast(1)
        return true
    }

    /** Replaces the folder chain so breadcrumb taps jump straight to an ancestor. */
    fun jumpTo(path: String) {
        clearSelection()
        val s = _stack.value
        val idx = s.indexOfLast { it is Screen.Folder && it.path == path }
        _stack.value = if (idx >= 0) s.take(idx + 1) else s.dropLast(1) + Screen.Folder(path)
    }

    // ---- Data ----------------------------------------------------------------------------------

    /** Free space, the bin and the index. Cheap when nothing changed, so it runs on every return to the app. */
    suspend fun loadOverview(force: Boolean = false) {
        _volumes.value = repo.volumes()
        StorageWidget().refresh(getApplication())
        _binItems.value = repo.binItems()
        repo.index.current()
        repo.index.refresh(force)
    }

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            _revision.value++ // Folders on screen read themselves again too.
            loadOverview(force)
        }
    }

    /** Once per launch: old bin items and surplus thumbnails go. */
    fun tidyUp() {
        viewModelScope.launch {
            repo.eraseOldBinItems()
            thumbnails.trim()
            _binItems.value = repo.binItems()
        }
    }

    fun scan() {
        if (_clean.value.scanning) return
        viewModelScope.launch { runScan() }
    }

    suspend fun runScan() {
        _clean.value = _clean.value.copy(scanning = true)
        val first = _clean.value.report == null
        val report = repo.analyse { partial -> if (first) _clean.value = CleanState(partial, scanning = true) }
        _clean.value = CleanState(report, scanning = false)
    }

    // ---- Selection -----------------------------------------------------------------------------

    fun toggleSelect(path: String) {
        val s = _selection.value
        _selection.value = if (path in s) s - path else s + path
    }

    fun selectAll(paths: Collection<String>) { _selection.value = _selection.value + paths }
    fun clearSelection() { _selection.value = emptySet() }

    // ---- Settings ------------------------------------------------------------------------------

    fun updateSettings(transform: (Settings) -> Settings) = prefs.update(transform)

    fun toggleFavourite(paths: Collection<String>) {
        val favs = settings.value.favourites
        val allFav = paths.all { it in favs }
        prefs.update { it.copy(favourites = if (allFav) favs - paths.toSet() else favs + paths) }
        clearSelection()
        say(if (allFav) "Removed from favourites" else "Added to favourites")
    }

    private fun moveFavourites(moved: Map<String, String>) {
        val favs = settings.value.favourites
        if (favs.any { it in moved }) prefs.update { it.copy(favourites = favs.map { f -> moved[f] ?: f }.toSet()) }
    }

    fun rememberSearch(q: String) {
        val t = q.trim()
        if (t.isEmpty()) return
        prefs.update { it.copy(recentSearches = (listOf(t) + it.recentSearches.filter { s -> s != t }).take(8)) }
    }

    fun clearSearches() = prefs.update { it.copy(recentSearches = emptyList()) }

    // ---- Operations ----------------------------------------------------------------------------

    fun say(message: String) { _notices.tryEmit(Notice(message)) }

    fun cut(paths: Collection<String>) { _clipboard.value = Clipboard(paths.toList(), move = true); clearSelection() }
    fun copy(paths: Collection<String>) { _clipboard.value = Clipboard(paths.toList(), move = false); clearSelection() }
    fun cancelClipboard() { _clipboard.value = null }

    fun paste(destDir: String) {
        val clip = _clipboard.value ?: return
        _clipboard.value = null
        run("${if (clip.move) "Moving" else "Copying"} ${count(clip.paths.size)}") { report ->
            repo.transfer(clip.paths, destDir, clip.move, progress(report)).fold(
                onSuccess = { n -> Notice("${if (clip.move) "Moved" else "Copied"} ${count(n)}") },
                onFailure = ::failed,
            )
        }
    }

    /** Deletes to the recycle bin, with Undo, or for good when [forever] or the bin is off. */
    fun delete(paths: Collection<String>, forever: Boolean = false) {
        val list = paths.toList()
        clearSelection()
        if (forever || !settings.value.useBin) {
            run("Deleting ${count(list.size)}") {
                repo.delete(list).fold(
                    onSuccess = { n -> forgetFavourites(list); Notice("Deleted ${count(n)}") },
                    onFailure = ::failed,
                )
            }
        } else {
            run("Deleting ${count(list.size)}") {
                repo.moveToBin(list).fold(
                    onSuccess = { items ->
                        val favs = settings.value.favourites.filter { it in list }.toSet()
                        forgetFavourites(list)
                        Notice("${count(items.size)} moved to the bin", "Undo") {
                            restore(items)
                            prefs.update { it.copy(favourites = it.favourites + favs) }
                        }
                    },
                    onFailure = ::failed,
                )
            }
        }
    }

    private fun forgetFavourites(paths: List<String>) = prefs.update { s -> s.copy(favourites = s.favourites - paths.toSet()) }

    fun restore(items: List<BinItem>) = run("Restoring ${count(items.size)}") {
        repo.restore(items).fold(onSuccess = { Notice("Restored ${count(it.size)}") }, onFailure = ::failed)
    }

    fun erase(items: List<BinItem>) = run("Deleting ${count(items.size)}") {
        repo.erase(items).fold(onSuccess = { Notice("Deleted ${count(it)} for good") }, onFailure = ::failed)
    }

    fun hide(paths: List<String>) {
        clearSelection()
        run("Making ${count(paths.size)} private") { report ->
            repo.hide(paths, progress(report)).fold(
                onSuccess = { n -> forgetFavourites(paths); Notice("Moved ${count(n)} to the private folder") },
                onFailure = ::failed,
            )
        }
    }

    fun unhide(items: List<PrivateItem>) = run("Moving back ${count(items.size)}") { report ->
        repo.unhide(items, progress(report)).fold(onSuccess = { Notice("Moved ${count(it)} back") }, onFailure = ::failed)
    }

    fun erasePrivate(items: List<PrivateItem>) = run("Deleting ${count(items.size)}") {
        repo.erasePrivate(items).fold(onSuccess = { Notice("Deleted ${count(it)} for good") }, onFailure = ::failed)
    }

    fun rename(path: String, name: String) {
        clearSelection()
        run("Renaming") {
            repo.rename(path, name).fold(
                onSuccess = { new -> moveFavourites(mapOf(path to new)); Notice("Renamed") },
                onFailure = ::failed,
            )
        }
    }

    fun renameAll(paths: List<String>, base: String) {
        clearSelection()
        run("Renaming ${count(paths.size)}") {
            repo.renameAll(paths, base).fold(
                onSuccess = { moved -> moveFavourites(moved); Notice("Renamed ${count(moved.size)}") },
                onFailure = ::failed,
            )
        }
    }

    fun createFolder(parent: String, name: String) = run("Creating folder") {
        repo.createFolder(parent, name).fold(onSuccess = { Notice("Folder created") }, onFailure = ::failed)
    }

    fun createTextFile(parent: String, name: String) = run("Creating file") {
        repo.createTextFile(parent, name).fold(onSuccess = { Notice("File created") }, onFailure = ::failed)
    }

    fun compress(paths: List<String>, name: String) {
        clearSelection()
        val folder = paths.first().substringBeforeLast('/')
        run("Compressing ${count(paths.size)}") { report ->
            repo.compress(paths, folder, name, progress(report)).fold(onSuccess = { Notice("Created $it") }, onFailure = ::failed)
        }
    }

    fun extract(item: FileItem) = run("Extracting ${item.name}") { report ->
        repo.extract(item.path, progress(report)).fold(
            onSuccess = { folder -> Notice("Extracted", "Open") { open(Screen.Folder(folder)) } },
            onFailure = ::failed,
        )
    }

    fun cancelOperation() { operationJob?.cancel() }

    /** Reports whole percents only, so a fast copy doesn't redraw the card thousands of times. */
    private fun progress(report: (Float?) -> Unit): com.centimusic.files.data.Progress {
        var last = -1
        return com.centimusic.files.data.Progress { done, total ->
            val percent = if (total > 0) (done * 100 / total).toInt() else 0
            if (percent != last) { last = percent; report(percent / 100f) }
        }
    }

    private fun failed(e: Throwable) = Notice(e.message ?: "Something went wrong")

    private fun run(label: String, block: suspend (report: (Float?) -> Unit) -> Notice) {
        if (operationJob?.isActive == true) { say("Wait for the current task to finish"); return }
        operationJob = viewModelScope.launch {
            _operation.value = Operation(label, null)
            val notice = try {
                block { f -> _operation.value = Operation(label, f) }
            } catch (e: CancellationException) {
                Notice("Stopped")
            }
            _operation.value = null
            _notices.tryEmit(notice)
        }.also { job ->
            // Runs after a cancelled job too: whatever was finished is on disk and should show.
            job.invokeOnCompletion {
                viewModelScope.launch {
                    _revision.value++
                    _volumes.value = repo.volumes()
                    _binItems.value = repo.binItems()
                    if (Screen.Private in _stack.value) _privateItems.value = repo.privateItems()
                    // Drop what's gone from the Clean lists; no need to scan the whole phone again.
                    _clean.value.report?.let { _clean.value = _clean.value.copy(report = repo.stillThere(it)) }
                }
            }
        }
    }

    private fun count(n: Int) = if (n == 1) "1 item" else "$n items"
}
