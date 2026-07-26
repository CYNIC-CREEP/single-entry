package icu.freefeng.singleentry.data

import android.net.Uri

data class ExportedDocument(
    val displayPath: String,
    val uri: Uri,
    val mimeType: String
)
