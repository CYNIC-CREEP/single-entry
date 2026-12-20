package icu.freefeng.singleentry.data

import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.nio.file.Files

class LegacyBillPublicationTest {
    @get:Rule val temp = TemporaryFolder()
    private val downloads get() = File(temp.root, "Download/single entry")
    private val receipts get() = File(temp.root, "private")
    private val name = "2026年12月账单.pdf"
    private fun stage(content: String) = stageBill(temp.root, name) { it.write(content.toByteArray()) }
    private fun publish(content: String) = publishLegacyBill(downloads, receipts, stage(content))

    @After fun restorePermissions() {
        temp.root.walkTopDown().filter { it.isFile }.forEach { it.setWritable(true, true) }
    }

    @Test fun exactNameIsReplacedAndHistoricalNumberedFilesAreLeftIntact() {
        val first = publish("old bytes")
        val numbered = File(downloads, "2026年12月账单 (1).pdf").apply { writeText("historical") }
        assertEquals(first, publish("new"))
        assertEquals("new", first.readText())
        assertEquals(first, publish("third version"))
        assertEquals("third version", first.readText())
        assertEquals("historical", numbered.readText())
        assertEquals(setOf(name, numbered.name), downloads.list().orEmpty().toSet())
    }

    @Test fun noReceiptOrSameSizeModifiedContentCannotBeOverwritten() {
        downloads.mkdirs()
        val target = File(downloads, name).apply { writeText("other") }
        assertThrows(BillNameConflict::class.java) { publish("mine") }
        assertEquals("other", target.readText())
        assertTrue(target.delete())
        publish("mine")
        val time = target.lastModified()
        target.writeText("edit")
        assertTrue(target.setLastModified(time))
        assertThrows(BillNameConflict::class.java) { publish("again") }
        assertEquals("edit", target.readText())
        assertEquals(listOf(name), downloads.list().orEmpty().toList())
    }

    @Test fun corruptStagingDoesNotDamageOriginalOrPreventRetry() {
        val target = publish("original")
        val bad = stage("new")
        val damaged = StagedBill(bad.file, bad.byteCount, "incorrect")
        assertThrows(IOException::class.java) { publishLegacyBill(downloads, receipts, damaged) }
        assertEquals("original", target.readText())
        assertEquals(listOf(name), downloads.list().orEmpty().toList())
        assertEquals("retry", publish("retry").readText())
    }

    @Test fun linkOrDirectoryAtTheDestinationIsNeverFollowed() {
        val target = publish("original")
        assertTrue(target.delete())
        val victim = temp.newFile("unrelated").apply { writeText("original") }
        val linked = runCatching { Files.createSymbolicLink(target.toPath(), victim.toPath()) }.isSuccess
        if (!linked) assertTrue(target.mkdir()) // Windows may require elevated rights to create links.
        try {
            assertThrows(BillNameConflict::class.java) { publish("new") }
            assertEquals("original", victim.readText())
        } finally {
            if (linked) Files.delete(target.toPath())
        }
    }
}
