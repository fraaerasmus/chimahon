package chimahon.novel.kosync

import chimahon.novel.data.Bookmark
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.novel.model.Novel
import tachiyomi.domain.novel.model.NovelChapter
import tachiyomi.domain.novel.model.NovelChapterUpdate
import tachiyomi.domain.novel.model.NovelHistory
import tachiyomi.domain.novel.repository.NovelChapterRepository
import tachiyomi.domain.novel.repository.NovelHistoryRepository
import tachiyomi.domain.novel.repository.NovelRepository
import java.io.File
import java.util.UUID

/** Which DB row a book's position is read from and written to. */
class NovelDbPositionStoreTest {
    private val novels = mockk<NovelRepository>()
    private val chapters = mockk<NovelChapterRepository>()
    private val history = mockk<NovelHistoryRepository>()
    private val store = NovelDbPositionStore(novels, chapters, history)

    private fun volume(id: Long, file: String, spine: Int = 0, progress: Double = 0.0) = NovelChapter.create().copy(
        id = id,
        novelId = 7L,
        url = "local://Series/$file",
        chapterNumber = id.toFloat(),
        spineIndex = spine,
        progress = progress,
        lastPageRead = 900L,
    )

    private fun rows(vararg rows: NovelChapter, lastRead: Map<Long, Long> = emptyMap()) {
        val novel = mockk<Novel> { coEvery { id } returns 7L }
        coEvery { novels.getNovelByLocalFolder(any()) } returns null
        coEvery { novels.getNovelByUrlAndSourceId(any(), any()) } returns null
        coEvery { novels.getNovelByLocalFolder("Series") } returns novel
        coEvery { chapters.getChaptersByNovelId(7L) } returns rows.toList()
        coEvery { chapters.getChapterById(any()) } answers { rows.firstOrNull { it.id == firstArg<Long>() } }
        coEvery { chapters.update(any()) } returns true
        coEvery { history.upsertHistory(any(), any(), any()) } returns true
        fun visit(chapterId: Long, at: Long) = mockk<NovelHistory> {
            coEvery { this@mockk.chapterId } returns chapterId
            coEvery { this@mockk.lastRead } returns at
        }
        val visits = lastRead.mapValues { (id, at) -> visit(id, at) }
        coEvery { history.getHistoryByChapterId(any()) } answers { visits[firstArg<Long>()] }
        coEvery { history.getLatestHistoryByNovelId(7L) } returns
            lastRead.maxByOrNull { it.value }?.let { visits.getValue(it.key) }
    }

    private fun volumeDir(file: String) =
        File("/cache/Series/volumes/${UUID.nameUUIDFromBytes(file.toByteArray())}")

    @Test
    fun `a volume carries its chapter in the row`() = runBlocking {
        rows(volume(1L, "one.epub", spine = 4, progress = 0.25), lastRead = mapOf(1L to 50L))

        assertEquals(Bookmark(4, 0.25, 900, 50L), store.load(File("/cache/Series")))
    }

    @Test
    fun `the row the reader named wins, then the volume folder, then the one last read`() = runBlocking {
        rows(volume(1L, "one.epub", 1), volume(2L, "two.epub", 2), lastRead = mapOf(1L to 50L, 2L to 40L))

        assertEquals(2, store.load(File("/cache/Series"), volumeId = 2L)?.chapterIndex)
        assertEquals(2, store.load(volumeDir("two.epub"))?.chapterIndex)
        assertEquals(1, store.load(File("/cache/Series"))?.chapterIndex)
    }

    @Test
    fun `an unopened volume has no position`() = runBlocking {
        rows(volume(1L, "one.epub"))

        assertNull(store.load(File("/cache/Series")))
    }

    @Test
    fun `saving moves the volume's own row and never marks it read at a chapter's end`() = runBlocking {
        rows(volume(1L, "one.epub"), volume(2L, "two.epub"), lastRead = mapOf(1L to 50L))

        store.save(volumeDir("two.epub"), Bookmark(6, 1.0, 1200, 99L))

        coVerify(exactly = 1) {
            chapters.update(NovelChapterUpdate(id = 2L, lastPageRead = 1200L, progress = 1.0, spineIndex = 6))
            history.upsertHistory(2L, 99L, 0L)
        }
    }

    @Test
    fun `a book with a row per chapter keeps working as before`() = runBlocking {
        val first = volume(1L, "a.xhtml", progress = 1.0)
        val second = volume(2L, "b.xhtml", progress = 0.5)
        rows(first, second, lastRead = mapOf(2L to 50L))

        assertEquals(Bookmark(1, 0.5, 900, 50L), store.load(File("/cache/Series")))
        store.save(File("/cache/Series"), Bookmark(0, 1.0, 10, 60L))

        coVerify { chapters.update(NovelChapterUpdate(id = 1L, read = true, lastPageRead = 10L, progress = 1.0)) }
    }
}
