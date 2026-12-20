package icu.freefeng.singleentry.data

import android.net.Uri

data class ExportedDocument(
    val displayPath: String,
    /** Original download. Used only if Android has evicted the private reader copy. */
    val uri: Uri,
    val mimeType: String,
    val copyUri: Uri? = null,
    val byteCount: Long = -1,
    val sha256: String? = null
) {
    // The result dialog can stay open across several viewer/share launches.
    @Volatile internal var readerUri: Uri? = copyUri
}
