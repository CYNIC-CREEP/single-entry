package icu.freefeng.singleentry.data

import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile

class BillPublicationTest {
    @get:Rule val folder = TemporaryFolder()
    private val name = "2026年12月账单.pdf"
    private val owner = "icu.freefeng.singleentry"
    private fun stage(text: String) = stageBill(folder.root, name) { it.write(text.toByteArray()) }

    @After fun cleanup() {
        folder.root.walkTopDown().filter { it.isFile }.forEach { it.setWritable(true, true) }
    }

    @Test fun onlyExactPublishedRowsInThisApplicationsDirectoryAreEligible() {
        val own = BillDownloadRow(17, "Download/single entry/", name, owner, false)
        assertTrue(own.ownedBy(owner, name))
        assertTrue(own.copy(path = "Download/single entry").ownedBy(owner, name))
        for (row in listOf(
            own.copy(owner = null), own.copy(owner = "com.other.application"), own.copy(id = 0),
            own.copy(path = null), own.copy(path = "Download/single entry/other/"), own.copy(pending = true),
            own.copy(name = "2026年12月账单 (1).pdf"), own.copy(name = "2026年12月账单 (2).pdf")
        )) assertFalse(row.ownedBy(owner, name))
    }

    private fun replace(file: File, original: StagedBill, next: StagedBill, failRead: Int = 0) {
        var reads = 0
        RandomAccessFile(file, "rw").use { handle ->
            FileOutputStream(handle.fd).use { output ->
                replaceBillBytes(original, next, output) {
                    if (++reads == failRead) throw IOException("verification failed")
                    file.inputStream()
                }
            }
        }
    }

    @Test fun shorterAndLongerWritesKeepThePublicFileAndDoNotChangeOlderPrivateCopies() {
        val old = stage("the first full document")
        val file = folder.newFile(name).apply { writeBytes(old.file.readBytes()) }
        val second = stage("short")
        replace(file, old, second)
        assertEquals("short", file.readText())
        val third = stage("a".repeat(131100))
        replace(file, second, third)
        assertArrayEquals(third.file.readBytes(), file.readBytes())
        assertEquals("the first full document", old.file.readText())
        assertEquals("short", second.file.readText())
        assertEquals(listOf(name), folder.root.listFiles()!!.filter { it.isFile }.map { it.name })
    }

    @Test fun staleSourceOrDamagedRollbackCopyBlocksWrites() {
        val old = stage("before")
        val file = folder.newFile(name).apply { writeText("edited") }
        assertThrows(BillNameConflict::class.java) { replace(file, old, stage("next")) }
        assertEquals("edited", file.readText())
        file.writeText("before")
        val damaged = StagedBill(old.file, old.byteCount, "not-the-old-hash")
        assertThrows(BillNameConflict::class.java) { replace(file, damaged, stage("next")) }
        assertThrows(BillNameConflict::class.java) { replace(file, old, stage("later"), failRead = 1) }
        assertEquals("before", file.readText())
    }

    @Test fun failedVerificationAndPartialWritesRestoreExactPreviousBytes() {
        val old = stage("a safely retained original")
        val file = folder.newFile(name).apply { writeBytes(old.file.readBytes()) }
        val short = stage("tiny")
        assertThrows(BillPublicationFailure::class.java) { replace(file, old, short, failRead = 2) }
        assertArrayEquals(old.file.readBytes(), file.readBytes())
        val long = stage("b".repeat(90_000))
        val damaged = StagedBill(long.file, long.byteCount, "checksum-mismatch")
        assertThrows(BillPublicationFailure::class.java) { replace(file, old, damaged) }
        assertArrayEquals(old.file.readBytes(), file.readBytes())
    }
}
