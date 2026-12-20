package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.BillExportFormat
import icu.freefeng.singleentry.data.copyExportForReader
import icu.freefeng.singleentry.data.exportedFileName
import icu.freefeng.singleentry.data.pruneBillCopies
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.CancellationException
import java.util.concurrent.Executors

class ExportedBillActionsTest {
    @get:Rule val temporary = TemporaryFolder()
    private val cache get() = temporary.root
    private val name = "2026年12月账单 (1).pdf"

    @After fun restoreWritableForTemporaryFolder() {
        // Windows test runners cannot remove a read-only file using TemporaryFolder alone.
        cache.walkTopDown().filter { it.isFile }.forEach { it.setWritable(true, true) }
    }

    @Test fun displayNameMatchesTheOriginalDownloadForEveryMimeAndLegacyPath() {
        for (format in BillExportFormat.entries) {
            val file = "2026-12-01至2026-12-17账单 (2).${format.extension}"
            assertEquals(file, exportedFileName("Download/single entry/$file", format.mimeType))
            assertEquals(file, exportedFileName("/storage/emulated/0/Download/single entry/$file", format.mimeType))
            assertEquals(format.mimeType, billViewerTypes(format.mimeType).first())
        }
        for (path in listOf("", "Download/single entry/..", "文件.exe", ".pdf", "不支持\n的名称.pdf", "名".repeat(100) + ".pdf")) {
            assertEquals("账单.pdf", exportedFileName(path, "application/pdf"))
        }
    }

    @Test fun onlyTextFilesCanFallBackToPlainTextViewers() {
        assertEquals(listOf("text/csv", "text/plain"), billViewerTypes("text/csv"))
        assertEquals(listOf("text/markdown", "text/plain"), billViewerTypes("text/markdown"))
        assertEquals(listOf("text/plain"), billViewerTypes("text/plain"))
        assertEquals(listOf("application/pdf"), billViewerTypes("application/pdf"))
        val xlsx = BillExportFormat.EXCEL.mimeType
        assertEquals(listOf(xlsx), billViewerTypes(xlsx))
    }

    @Test fun concurrentCopiesNeverReuseTheSameUriPathOrModifyTheOriginal() {
        val original = temporary.newFile(name).apply { writeText("public download") }
        val pool = Executors.newFixedThreadPool(4)
        val copies = try {
            (1..12).map { index ->
                pool.submit<File> {
                    val bytes = ByteArray(131073) { (it + index).toByte() }
                    copyExportForReader(cache, name, bytes.inputStream(), bytes.size.toLong())
                }
            }.map { it.get() }
        } finally {
            pool.shutdownNow()
        }
        assertEquals(copies.size, copies.map { it.canonicalPath }.distinct().size)
        copies.forEachIndexed { index, file ->
            assertEquals(name, file.name)
            assertEquals(File(cache, "export_copies"), requireNotNull(file.parentFile).parentFile)
            assertArrayEquals(ByteArray(131073) { (it + index + 1).toByte() }, file.readBytes())
        }
        assertEquals("public download", original.readText())
    }

    @Test fun partialEmptyInvalidOrCancelledCopiesAreNeverLeftForAReader() {
        for (path in listOf("../$name", "other/$name", "other\\$name", "..")) {
            assertThrows(IllegalArgumentException::class.java) {
                copyExportForReader(cache, path, "data".byteInputStream(), 4)
            }
        }
        assertThrows(IOException::class.java) { copyExportForReader(cache, name, "data".byteInputStream(), 5) }
        assertThrows(IOException::class.java) { copyExportForReader(cache, name, "".byteInputStream(), -1) }
        var calls = 0
        assertThrows(CancellationException::class.java) {
            copyExportForReader(cache, name, ByteArray(300000).inputStream(), -1) {
                if (++calls == 2) throw CancellationException()
            }
        }
        assertTrue(File(cache, "export_copies").listFiles().orEmpty().isEmpty())
        val unknownSize = copyExportForReader(cache, name, "pipe".byteInputStream(), -1)
        assertEquals("pipe", unknownSize.readText())
    }

    @Test fun pruningExpiresOnlyOldCopiesAndNeverFollowsUnrelatedFolders() {
        val old = copyExportForReader(cache, name, "old".byteInputStream(), 3)
        val current = copyExportForReader(cache, name, "new".byteInputStream(), 3)
        val root = requireNotNull(requireNotNull(current.parentFile).parentFile)
        val elsewhere = File(root, "unrelated").apply { mkdir() }
        val unrelated = File(elsewhere, "private").apply { writeText("kept") }
        val now = System.currentTimeMillis()
        val yesterday = now - 24 * 60 * 60 * 1000L - 5000L
        val oldDirectory = requireNotNull(old.parentFile)
        assertTrue(oldDirectory.setLastModified(yesterday))
        assertTrue(elsewhere.setLastModified(yesterday))
        pruneBillCopies(cache, now)
        assertFalse(old.exists())
        assertFalse(oldDirectory.exists())
        assertEquals("new", current.readText())
        assertEquals("kept", unrelated.readText())
    }
}
