package chimahon.novel.kosync

import chimahon.novel.data.BookStorage
import chimahon.novel.data.Bookmark
import chimahon.novel.source.NovelLocalSource
import tachiyomi.domain.novel.model.Novel
import tachiyomi.domain.novel.model.NovelChapter
import tachiyomi.domain.novel.model.NovelChapterUpdate
import tachiyomi.domain.novel.repository.NovelChapterRepository
import tachiyomi.domain.novel.repository.NovelHistoryRepository
import tachiyomi.domain.novel.repository.NovelRepository
import java.io.File
import java.util.UUID

/**
 * Where a book's reading position lives, keyed by the folder the reader opens. `volumeId` is the
 * DB row of the volume being read, for callers that know it.
 */
interface KosyncPositionStore {
    suspend fun load(bookDir: File, volumeId: Long? = null): Bookmark?
    suspend fun save(bookDir: File, bookmark: Bookmark, volumeId: Long? = null)
}

/** The `bookmark.json` sidecar: what unregistered books and the unit tests use. */
object SidecarPositionStore : KosyncPositionStore {
    override suspend fun load(bookDir: File, volumeId: Long?): Bookmark? = BookStorage.loadBookmark(bookDir)
    override suspend fun save(bookDir: File, bookmark: Bookmark, volumeId: Long?) =
        BookStorage.saveBookmark(bookmark, bookDir)
}

/**
 * The novel's DB rows, which is where the reader resumes registered books from. There are two
 * shapes, and the reader picks between them the same way:
 *
 * - A local EPUB is one row per volume. The row holds the chapter within the EPUB
 *   (`spineIndex`), the fraction and the character count.
 * - A book from a source, and a local book not migrated to volumes yet, is one row per chapter.
 *   The latest history row picks the chapter, in chapter-number order.
 *
 * Books without a row fall back to the sidecar.
 */
class NovelDbPositionStore(
    private val novels: NovelRepository,
    private val chapters: NovelChapterRepository,
    private val history: NovelHistoryRepository,
) : KosyncPositionStore {

    override suspend fun load(bookDir: File, volumeId: Long?): Bookmark? {
        val rows = rowsFor(bookDir, volumeId) ?: return SidecarPositionStore.load(bookDir)
        rows.volume?.let { volume ->
            val lastRead = history.getHistoryByChapterId(volume.id)?.lastRead?.takeIf { it > 0L }
            // Never opened here, so any remote position is news.
            if (lastRead == null && volume.spineIndex == 0 && volume.progress <= 0.0) return null
            return Bookmark(
                chapterIndex = volume.spineIndex,
                progress = volume.progress.coerceIn(0.0, 1.0),
                characterCount = volume.lastPageRead.toInt(),
                lastModified = lastRead,
            )
        }
        val latest = history.getLatestHistoryByNovelId(rows.novelId) ?: return null
        val index = rows.chapters.indexOfFirst { it.id == latest.chapterId }.takeIf { it >= 0 } ?: return null
        val chapter = rows.chapters[index]
        return Bookmark(
            chapterIndex = index,
            progress = chapter.progress.coerceIn(0.0, 1.0),
            characterCount = chapter.lastPageRead.toInt(),
            lastModified = latest.lastRead,
        )
    }

    override suspend fun save(bookDir: File, bookmark: Bookmark, volumeId: Long?) {
        val rows = rowsFor(bookDir, volumeId) ?: return SidecarPositionStore.save(bookDir, bookmark)
        val progress = bookmark.progress.coerceIn(0.0, 1.0)
        val volume = rows.volume
        val row = volume ?: rows.chapters.getOrNull(bookmark.chapterIndex) ?: return
        chapters.update(
            NovelChapterUpdate(
                id = row.id,
                // The end of a chapter is the end of a chapter row, not of a volume. The reader
                // marks a volume read itself once it is turned past the last page.
                read = if (volume == null && progress >= 1.0) true else null,
                lastPageRead = bookmark.characterCount.toLong(),
                progress = progress,
                spineIndex = if (volume != null) bookmark.chapterIndex else null,
            ),
        )
        // A zero visit only moves the resume pointer; it adds no reading time.
        history.upsertHistory(
            chapterId = row.id,
            lastRead = bookmark.lastModified ?: System.currentTimeMillis(),
            timeRead = 0L,
        )
    }

    private class Rows(val novelId: Long, val chapters: List<NovelChapter>, val volume: NovelChapter?)

    private suspend fun rowsFor(bookDir: File, volumeId: Long?): Rows? {
        volumeId?.let { chapters.getChapterById(it) }?.let { return Rows(it.novelId, emptyList(), it) }

        // One volume of several is extracted to `<folder>/volumes/<hash of its file name>`.
        val volumeHash = bookDir.name.takeIf { bookDir.parentFile?.name == VOLUMES_DIR }
        val folder = (if (volumeHash != null) bookDir.parentFile?.parentFile else bookDir)?.name ?: return null
        val novel = novelFor(folder) ?: return null
        val sorted = chapters.getChaptersByNovelId(novel.id).sortedBy { it.chapterNumber }
        val volume = if (volumeHash != null) {
            // Without its row the position would land on another volume, so leave the DB alone.
            sorted.firstOrNull { volumeHashOf(it.url) == volumeHash } ?: return null
        } else if (sorted.any { NovelLocalSource.isVolumeChapterUrl(it.url) }) {
            val latest = history.getLatestHistoryByNovelId(novel.id)?.chapterId
            sorted.firstOrNull { it.id == latest } ?: sorted.first()
        } else {
            null
        }
        return Rows(novel.id, sorted, volume)
    }

    private suspend fun novelFor(folder: String): Novel? =
        runCatching { novels.getNovelByLocalFolder(folder) }.getOrNull()
            ?: runCatching { novels.getNovelByUrlAndSourceId("local://$folder", Novel.LOCAL_SOURCE_ID) }.getOrNull()

    /** The folder name `LocalNovelFiles.volumeCacheDir` gives the volume. */
    private fun volumeHashOf(url: String): String? {
        if (!NovelLocalSource.isVolumeChapterUrl(url)) return null
        val fileName = NovelLocalSource.splitChapterUrl(url).second
        return UUID.nameUUIDFromBytes(fileName.toByteArray()).toString()
    }

    private companion object {
        const val VOLUMES_DIR = "volumes"
    }
}
