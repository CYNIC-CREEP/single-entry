package icu.freefeng.singleentry.data

import java.io.File
import java.io.IOException
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.WRITE
import java.nio.file.attribute.BasicFileAttributes

/** Android 8–9 has no reliable owner column. Bind a private receipt to this exact file and content. */
private fun legacyIdentity(file: File): String {
    val info = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java, NOFOLLOW_LINKS)
    if (!info.isRegularFile) throw BillNameConflict()
    return "${info.fileKey()}|${info.size()}|${info.lastModifiedTime().toMillis()}"
}

private fun requireLegacyOwner(file: File, receipt: String?) {
    try {
        if (receipt == null || receipt.substringBeforeLast('\n') != legacyIdentity(file)) throw BillNameConflict()
        val digest = receipt.substringAfterLast('\n')
        Files.newInputStream(file.toPath(), NOFOLLOW_LINKS).use { transferBill(it, null, file.length(), digest) }
    } catch (_: IOException) {
        throw BillNameConflict()
    }
}

private fun writeReceipt(file: File, value: String) {
    val pending = File.createTempFile("receipt-", ".tmp", file.parentFile)
    try {
        pending.outputStream().use { stream ->
            stream.write(value.toByteArray())
            stream.fd.sync()
        }
        Files.move(pending.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    } finally {
        pending.delete()
    }
}

@Synchronized
internal fun publishLegacyBill(directory: File, receipts: File, staged: StagedBill): File {
    if (directory.parentFile?.let { Files.isSymbolicLink(it.toPath()) } == true) throw BillNameConflict()
    for (folder in listOf(directory, receipts)) {
        if (!folder.mkdirs() && !Files.isDirectory(folder.toPath(), NOFOLLOW_LINKS)) throw BillNameConflict()
    }
    val target = File(directory, staged.file.name)
    val receipt = File(receipts, "${target.name}.sha256")
    if (Files.isSymbolicLink(receipt.toPath())) throw BillNameConflict()
    val previous = receipt.takeIf { it.isFile && it.length() in 1L..1024L }?.readText()
    val existing = Files.exists(target.toPath(), NOFOLLOW_LINKS)
    if (existing) requireLegacyOwner(target, previous)

    // Build on the destination volume. Never truncate an existing download or fall back to a
    // non-atomic copy on filesystems that cannot replace it in one move.
    val pending = File.createTempFile(".single-entry-", ".tmp", directory)
    var reservation: String? = null
    var published = false
    try {
        FileChannel.open(pending.toPath(), WRITE, NOFOLLOW_LINKS).use { channel ->
            staged.publishTo(Channels.newOutputStream(channel))
            channel.force(true)
        }
        val pendingIdentity = legacyIdentity(pending)
        Files.newInputStream(pending.toPath(), NOFOLLOW_LINKS).use {
            transferBill(it, null, staged.byteCount, staged.sha256)
        }
        if (!existing) {
            // ATOMIC_MOVE alone can overwrite a racing creator. Reserve the name exclusively.
            if (!target.createNewFile()) throw BillNameConflict()
            reservation = legacyIdentity(target)
        }
        writeReceipt(receipt, pendingIdentity + "\n" + staged.sha256)
        try {
            if (legacyIdentity(pending) != pendingIdentity) throw BillNameConflict()
            if (existing) requireLegacyOwner(target, previous)
            else if (legacyIdentity(target) != reservation) throw BillNameConflict()
            Files.move(pending.toPath(), target.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
            published = true
        } finally {
            if (!published) {
                if (previous == null) receipt.delete() else writeReceipt(receipt, previous)
            }
        }
        return target
    } finally {
        if (!published) {
            pending.delete()
            if (reservation != null && runCatching { legacyIdentity(target) }.getOrNull() == reservation) target.delete()
        }
    }
}
