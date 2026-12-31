package com.centimusic.files

import com.centimusic.files.data.Category
import com.centimusic.files.data.DateFilter
import com.centimusic.files.data.FileItem
import com.centimusic.files.data.FileKind
import com.centimusic.files.data.PrivateStore
import com.centimusic.files.data.RecycleBin
import com.centimusic.files.data.SearchFilter
import com.centimusic.files.data.SizeFilter
import com.centimusic.files.data.Snapshot
import com.centimusic.files.data.Total
import com.centimusic.files.data.Zips
import com.centimusic.files.data.batchNames
import com.centimusic.files.data.findDuplicates
import com.centimusic.files.data.isInside
import com.centimusic.files.data.matchesName
import com.centimusic.files.data.searchWords
import com.centimusic.files.data.withFolderSizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class StorageTest {
    @get:Rule val temp = TemporaryFolder()

    private fun file(path: String, size: Long, modified: Long = 0) = FileItem(path, path.substringAfterLast('/'), false, size, modified)

    private val files = listOf(
        file("/s/DCIM/Camera/a.jpg", 100, 5),
        file("/s/DCIM/Camera/b.mp4", 1000, 9),
        file("/s/DCIM/c.png", 10, 1),
        file("/s/Download/d.pdf", 50, 7),
        file("/s/Downloads old/e.pdf", 7, 2),
        file("/card/f.mp3", 3, 8),
    )
    private val snapshot = Snapshot.of(files, listOf("/s", "/card"), "/s/Download")

    @Test fun addsUpEveryFolder() {
        assertEquals(Total(2, 1100), snapshot.folders["/s/DCIM/Camera"])
        assertEquals(Total(3, 1110), snapshot.folders["/s/DCIM"])
        assertEquals(Total(5, 1167), snapshot.folders["/s"])
        assertEquals(Total(1, 3), snapshot.folders["/card"])
        assertNull(snapshot.folders[""])
        assertEquals(listOf("/s/DCIM", "/s/Download", "/s/Downloads old"), snapshot.largestFolders("/s", 9).map { it.first })
    }

    @Test fun countsCategories() {
        assertEquals(Total(2, 110), snapshot.categories[Category.IMAGES])
        assertEquals(Total(1, 50), snapshot.categories[Category.DOWNLOADS]) // not "Downloads old"
        assertEquals(Total(2, 57), snapshot.categories[Category.DOCUMENTS])
        assertEquals(listOf("a.jpg", "c.png"), snapshot.category(Category.IMAGES).map { it.name })
        assertEquals("b.mp4", snapshot.recent.first().name)
        assertEquals("b.mp4", snapshot.largest.first().name)
        assertEquals(listOf(FileKind.AUDIO to Total(1, 3)), snapshot.kinds("/card"))
    }

    @Test fun changesWithoutReadingEverythingAgain() {
        val moved = snapshot.changed(listOf("/s/DCIM/Camera"), listOf(file("/s/Camera/a.jpg", 100, 5)))
        assertEquals(Total(1, 10), moved.folders["/s/DCIM"])
        assertEquals(Total(1, 100), moved.folders["/s/Camera"])
        // A file written again is replaced, not counted twice.
        val grown = snapshot.changed(emptyList(), listOf(file("/s/Download/d.pdf", 80, 9)))
        assertEquals(Total(1, 80), grown.folders["/s/Download"])
    }

    @Test fun givesFoldersTheirSizes() {
        val rows = listOf(FileItem("/s/DCIM", "DCIM", true, 0, 0), files[3]).withFolderSizes(snapshot)
        assertEquals(listOf(1110L, 50L), rows.map { it.size })
    }

    @Test fun knowsWhatIsInsideAFolder() {
        assertTrue(isInside("/a/b/c", "/a/b"))
        assertTrue(isInside("/a/b", "/a/b"))
        assertFalse(isInside("/a/bc", "/a/b"))
    }

    @Test fun searchesByWordsAndFilters() {
        assertTrue(matchesName("Trip to Osaka 2026.mp4", searchWords(" osaka  trip ")))
        assertFalse(matchesName("Trip.mp4", searchWords("trip osaka")))
        val day = 86_400_000L
        val big = SearchFilter(FileKind.VIDEO, SizeFilter.MB10, DateFilter.WEEK)
        assertTrue(big.accepts(file("/x.mp4", 20_000_000, 95 * day), 100 * day))
        assertFalse(big.accepts(file("/x.mp4", 20_000_000, 90 * day), 100 * day))
        assertFalse(big.accepts(file("/x.mp4", 1_000, 99 * day), 100 * day))
        assertFalse(big.accepts(file("/x.jpg", 20_000_000, 99 * day), 100 * day))
        assertFalse(SearchFilter().isActive)
    }

    @Test fun readsWholeFilesOnlyWhenSamplesMatch() {
        val a = file("/1", 10); val b = file("/2", 10); val c = file("/3", 10); val alone = file("/4", 11)
        val read = ArrayList<String>()
        val groups = findDuplicates(listOf(a, b, c, alone), sample = { if (it === c) "other" else "same" }) { read += it.path; "h" }
        assertEquals(1, groups.size)
        assertEquals(listOf("/1", "/2"), read)
    }

    @Test fun numbersFilesInOrder() {
        assertEquals(listOf("Trip 1.jpg", "Trip 2.png", "Trip 3"), batchNames(listOf("x.jpg", "y.png", "z"), "Trip"))
        assertEquals("Trip 01.jpg", batchNames(List(10) { "a.jpg" }, "Trip").first())
    }

    @Test fun binKeepsAndRestores() {
        val root = temp.root
        val bin = RecycleBin { listOf(root.path) }
        val folder = File(root, "Docs").apply { mkdir() }
        val note = File(folder, "note.txt").apply { writeText("hello") }
        val item = bin.put(note, 5, now = 1000)
        assertFalse(note.exists())
        assertEquals(listOf(item), bin.items())

        // The folder is gone and something new has the old name: both are handled.
        folder.deleteRecursively()
        assertEquals(note.path, bin.restore(item))
        assertEquals("hello", note.readText())
        assertTrue(bin.items().isEmpty())
        val again = bin.put(note, 5, now = 2000)
        note.writeText("new")
        assertEquals("note (1).txt", File(bin.restore(again)).name)
        assertEquals("new", note.readText())
    }

    @Test fun binErasesOnlyWhatIsOld() {
        val bin = RecycleBin { listOf(temp.root.path) }
        val day = 86_400_000L
        bin.put(temp.newFile("old"), 0, now = 0)
        bin.put(temp.newFolder("full").also { File(it, "x").writeText("x") }, 1, now = 20 * day)
        assertEquals(1, bin.eraseOld(now = 31 * day))
        assertEquals(listOf("full"), bin.items().map { it.name })
        assertEquals(1, bin.eraseOld(now = 60 * day))
        assertEquals(listOf(".nomedia"), File(temp.root, RecycleBin.FOLDER).list()!!.toList())
    }

    @Test fun zipsAndUnzips() {
        val folder = temp.newFolder("Trip")
        File(folder, "a.txt").writeText("aaa")
        File(folder, "deep").mkdir()
        File(folder, "deep/b.txt").writeText("bb")
        File(folder, "empty").mkdir()
        val zip = File(temp.root, "Trip.zip")
        var bytes = 0L
        Zips.compress(listOf(folder), zip) { bytes += it }
        assertEquals(5, bytes)
        assertEquals(5, Zips.unpackedSize(zip))
        val out = File(temp.root, "out")
        Zips.extract(zip, out)
        assertEquals("aaa", File(out, "Trip/a.txt").readText())
        assertEquals("bb", File(out, "Trip/deep/b.txt").readText())
        assertTrue(File(out, "Trip/empty").isDirectory)
    }

    @Test fun refusesZipsThatEscapeTheirFolder() {
        val zip = File(temp.root, "bad.zip")
        ZipOutputStream(zip.outputStream()).use { it.putNextEntry(ZipEntry("../evil.txt")); it.write(1); it.closeEntry() }
        val out = File(temp.root, "out")
        try {
            Zips.extract(zip, out)
            fail("should refuse")
        } catch (e: IllegalArgumentException) {
            assertFalse(File(temp.root, "evil.txt").exists())
            assertFalse(out.exists())
        }
    }

    @Test fun neverReplacesAnExistingFolderWhenExtracting() {
        val zip = File(temp.root, "a.zip")
        Zips.compress(listOf(temp.newFile("a.txt")), zip)
        val out = temp.newFolder("out").also { File(it, "keep.txt").writeText("keep") }
        try { Zips.extract(zip, out); fail("should refuse") } catch (e: IllegalStateException) { assertEquals("keep", File(out, "keep.txt").readText()) }
    }

    @Test fun saysWhenAnArchiveIsBroken() {
        val zip = temp.newFile("broken.zip").apply { writeText("not a zip") }
        try { Zips.unpackedSize(zip); fail() } catch (e: IllegalStateException) { assertTrue(e.message!!.contains("damaged")) }
    }

    @Test fun privateFilesGoAndComeBackWhole() {
        val store = PrivateStore(File(temp.root, "app/private"))
        val photo = File(temp.newFolder("DCIM"), "a.jpg").apply { writeBytes(ByteArray(700_000) { it.toByte() }); setLastModified(1_600_000_000_000) }
        val bytes = photo.readBytes()
        val item = store.put(photo)
        assertFalse(photo.exists())
        assertEquals(listOf(item), store.items())
        assertTrue(store.owns(item.file.path))
        assertEquals(1_600_000_000_000, item.file.modified)

        // Its old name is taken and its folder is gone, or both: it still comes back.
        photo.writeText("another")
        val back = File(store.takeOut(item))
        assertEquals("a (1).jpg", back.name)
        assertTrue(bytes.contentEquals(back.readBytes()))
        assertTrue(store.items().isEmpty())
        assertEquals("another", photo.readText())
    }

    @Test fun stoppingLeavesTheOriginal() {
        val store = PrivateStore(File(temp.root, "app/private"))
        val video = temp.newFile("v.mp4").apply { writeBytes(ByteArray(900_000)) }
        try { store.put(video) { throw InterruptedException() }; fail() } catch (_: InterruptedException) {}
        assertEquals(900_000, video.length())
        assertTrue(store.items().isEmpty())
        assertEquals(0, File(temp.root, "app/private").listFiles()!!.size)

        val item = store.put(video)
        try { store.takeOut(item) { throw InterruptedException() }; fail() } catch (_: InterruptedException) {}
        assertFalse(video.exists())
        assertEquals(listOf(item), store.items())
        assertEquals(900_000, item.file.size)
    }
}
