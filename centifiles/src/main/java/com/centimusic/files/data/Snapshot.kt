package com.centimusic.files.data

/** A number of files and their size together. */
data class Total(val count: Int = 0, val size: Long = 0)

/**
 * Everything the app knows about storage at one moment, worked out in a single pass over the files:
 * category totals, the size of every folder, and the newest files. Screens read from this, so sizes
 * are there at once instead of being measured folder by folder. Pure Kotlin, unit tested.
 */
class Snapshot private constructor(
    val files: List<FileItem>,
    val categories: Map<Category, Total>,
    /** Folder path → everything inside it, at any depth. */
    val folders: Map<String, Total>,
    /** Newest first. */
    val recent: List<FileItem>,
    /** Largest first. */
    val largest: List<FileItem>,
    private val kindsByRoot: Map<String, List<Pair<FileKind, Total>>>,
    private val roots: List<String>,
    private val downloads: String,
) {
    fun category(category: Category): List<FileItem> =
        files.filter { if (category == Category.DOWNLOADS) isInside(it.path, downloads) else it.kind.category() == category }
            .sortedByDescending { it.modified }

    /** Size by kind of file on the volume at [root], largest first. */
    fun kinds(root: String): List<Pair<FileKind, Total>> = kindsByRoot[root].orEmpty()

    /** The folders directly inside [parent], largest first. */
    fun largestFolders(parent: String, limit: Int): List<Pair<String, Total>> =
        folders.entries.filter { (path, _) -> path.length > parent.length && path.substringBeforeLast('/') == parent }
            .sortedByDescending { it.value.size }
            .take(limit)
            .map { it.key to it.value }

    /** This snapshot after files changed: everything at or under [removed] gone, [added] put in. */
    fun changed(removed: Collection<String>, added: List<FileItem>): Snapshot {
        val gone = removed.toHashSet()
        val replaced = added.mapTo(HashSet()) { it.path }
        val kept = files.filter { it.path !in replaced && !isUnderAny(it.path, gone) }
        return of(kept + added, roots, downloads)
    }

    private fun isUnderAny(path: String, folders: Set<String>): Boolean {
        if (folders.isEmpty()) return false
        if (path in folders) return true
        var slash = path.lastIndexOf('/')
        while (slash > 0) {
            if (path.substring(0, slash) in folders) return true
            slash = path.lastIndexOf('/', slash - 1)
        }
        return false
    }

    companion object {
        const val RECENT = 100

        fun of(files: List<FileItem>, roots: List<String>, downloads: String): Snapshot {
            val catCount = IntArray(Category.entries.size)
            val catSize = LongArray(Category.entries.size)
            // Sum each file into its own folder first; then add folders into their parents.
            val direct = HashMap<String, LongArray>()
            for (f in files) {
                f.kind.category()?.let { catCount[it.ordinal]++; catSize[it.ordinal] += f.size }
                if (isInside(f.path, downloads)) {
                    catCount[Category.DOWNLOADS.ordinal]++
                    catSize[Category.DOWNLOADS.ordinal] += f.size
                }
                val t = direct.getOrPut(f.parent) { LongArray(2) }
                t[0]++
                t[1] += f.size
            }
            val all = HashMap<String, LongArray>()
            for ((folder, t) in direct) {
                val root = roots.firstOrNull { isInside(folder, it) } ?: continue
                var path = folder
                while (true) {
                    val sum = all.getOrPut(path) { LongArray(2) }
                    sum[0] += t[0]
                    sum[1] += t[1]
                    if (path.length <= root.length) break
                    path = path.substringBeforeLast('/')
                }
            }
            return Snapshot(
                files = files,
                categories = Category.entries.associateWith { Total(catCount[it.ordinal], catSize[it.ordinal]) },
                folders = all.mapValues { (_, t) -> Total(t[0].toInt(), t[1]) },
                recent = files.asSequence().filter { it.kind != FileKind.OTHER }.sortedByDescending { it.modified }.take(RECENT).toList(),
                largest = files.asSequence().filter { it.size > 0 }.sortedByDescending { it.size }.take(RECENT).toList(),
                kindsByRoot = roots.associateWith { kindsOn(it, files) },
                roots = roots,
                downloads = downloads,
            )
        }

        private fun kindsOn(root: String, files: List<FileItem>): List<Pair<FileKind, Total>> {
            val count = IntArray(FileKind.entries.size)
            val size = LongArray(FileKind.entries.size)
            for (f in files) if (isInside(f.path, root)) {
                count[f.kind.ordinal]++
                size[f.kind.ordinal] += f.size
            }
            return FileKind.entries.map { it to Total(count[it.ordinal], size[it.ordinal]) }
                .filter { it.second.count > 0 }
                .sortedByDescending { it.second.size }
        }
    }
}

/** Folders in this list with the size of what's inside them, from [snapshot]. */
fun List<FileItem>.withFolderSizes(snapshot: Snapshot?): List<FileItem> {
    if (snapshot == null || none { it.isDirectory }) return this
    return map { item ->
        val size = if (item.isDirectory) snapshot.folders[item.path]?.size ?: 0 else item.size
        if (size == item.size) item else item.copy(size = size)
    }
}

// ---- Search -------------------------------------------------------------------------------------

enum class SizeFilter(val label: String, val min: Long) {
    ANY("Any size", 0), MB10("Over 10 MB", 10_000_000), MB100("Over 100 MB", 100_000_000), GB1("Over 1 GB", 1_000_000_000),
}

enum class DateFilter(val label: String, val days: Int) {
    ANY("Any date", 0), DAY("Last 24 hours", 1), WEEK("Last 7 days", 7), MONTH("Last 30 days", 30), YEAR("Last year", 365),
}

data class SearchFilter(val kind: FileKind? = null, val size: SizeFilter = SizeFilter.ANY, val date: DateFilter = DateFilter.ANY) {
    val isActive: Boolean get() = this != SearchFilter()

    fun accepts(item: FileItem, now: Long): Boolean =
        (kind == null || item.kind == kind) &&
            item.size >= size.min &&
            (date == DateFilter.ANY || now - item.modified <= date.days * 86_400_000L)
}

/** Every word of [query] has to be in the name, in any order. */
fun matchesName(name: String, words: List<String>): Boolean = words.all { name.contains(it, ignoreCase = true) }

fun searchWords(query: String): List<String> = query.trim().split(' ').filter { it.isNotEmpty() }
