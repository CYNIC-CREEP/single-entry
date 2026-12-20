package icu.freefeng.singleentry.data

import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.CancellationException

class BillExportFilesTest {
    @get:Rule val temporary = TemporaryFolder()
    private val cache get() = temporary.root
    private val name = "2026年12月账单.pdf"
    private val bytes = ByteArray(131_075) { (it * 23).toByte() }
    private fun stage() = stageBill(cache, name) { it.write(bytes) }
    private fun verify(file: File, staged: StagedBill) {
        file.inputStream().use { transferBill(it, null, staged.byteCount, staged.sha256) }
    }

    @After fun clearWindowsReadOnlyAttribute() {
        cache.walkTopDown().filter { it.isFile }.forEach { it.setWritable(true, true) }
    }

    @Test fun sameNameCopiesSurviveAnUnreadableDownloadWithoutAttemptingToOpenIt() {
        val first = stage()
        val duplicate = stageBill(cache, name) { it.write(bytes.reversedArray()) }
        assertNotEquals(first.file.parentFile, duplicate.file.parentFile)
        assertNotEquals(first.sha256, duplicate.sha256)
        val published = ByteArrayOutputStream()
        duplicate.publishTo(published)
        assertArrayEquals(bytes.reversedArray(), published.toByteArray())
        assertEquals(published.size().toLong(), duplicate.byteCount)
        val savedName = exportedFileName("Download/single entry/2026年12月账单 (2).pdf", "application/pdf")
        assertEquals("2026年12月账单 (2).pdf", savedName)
        repeat(2) {
            val reader = verifiedBillReader(duplicate.file, verify = { verify(it, duplicate) }) {
                throw FileNotFoundException("Downloads URI cannot be reopened")
            }
            assertArrayEquals(published.toByteArray(), reader.readBytes())
        }
        assertArrayEquals(bytes, first.file.readBytes())
    }

    @Test fun evictedCopyIsRestoredOnceAndVerifiedBeforeReuse() {
        val staged = stage()
        staged.discard()
        val restored = verifiedBillReader(staged.file, verify = { verify(it, staged) }) {
            copyExportForReader(cache, name, bytes.inputStream(), staged.byteCount, staged.sha256)
        }
        assertNotEquals(staged.file, restored)
        assertArrayEquals(bytes, restored.readBytes())
        assertEquals(restored, verifiedBillReader(restored, verify = { verify(it, staged) }) {
            error("The second launch must use the restored reader")
        })
    }

    @Test fun aDifferentDownloadOfTheSameLengthCannotBeSharedAsTheOriginal() {
        val staged = stage()
        staged.discard()
        val replacement = bytes.clone().also { it[17] = (it[17] + 1).toByte() }
        assertThrows(IOException::class.java) {
            copyExportForReader(cache, name, replacement.inputStream(), staged.byteCount, staged.sha256)
        }
        assertTrue(File(cache, "export_copies").listFiles().orEmpty().isEmpty())
        assertThrows(FileNotFoundException::class.java) {
            verifiedBillReader(staged.file, verify = { verify(it, staged) }) { staged.file }
        }
    }

    @Test fun interruptedRendererEmptyFileAndCancelledReadCannotReportSuccess() {
        assertThrows(IOException::class.java) { stageBill(cache, name) {} }
        assertThrows(IOException::class.java) {
            stageBill(cache, name) { it.write(bytes); throw IOException() }
        }
        assertTrue(File(cache, "export_copies").listFiles().orEmpty().isEmpty())
        val staged = stage()
        assertThrows(CancellationException::class.java) {
            verifiedBillReader(staged.file, verify = { throw CancellationException() }) {
                error("Cancellation must not attempt recovery")
            }
        }
        assertThrows(IOException::class.java) {
            staged.publishTo(object : OutputStream() {
                override fun write(value: Int) { throw IOException() }
            })
        }
        staged.discard()
        assertFalse(staged.file.exists())
        assertTrue(File(cache, "export_copies").listFiles().orEmpty().isEmpty())
    }
}
