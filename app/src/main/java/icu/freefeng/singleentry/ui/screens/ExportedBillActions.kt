package icu.freefeng.singleentry.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import icu.freefeng.singleentry.data.ExportedDocument
import icu.freefeng.singleentry.data.readerForBill
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

internal enum class BillFileAction { OPEN, SHARE }

internal fun billViewerTypes(mime: String): List<String> = when (mime) {
    "text/markdown", "text/csv" -> listOf(mime, "text/plain")
    else -> listOf(mime)
}

private fun billIntent(action: BillFileAction, uri: Uri, mime: String): Intent {
    val clip = ClipData("single entry 账单", arrayOf(mime), ClipData.Item(uri))
    val target = when (action) {
        BillFileAction.OPEN -> Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
        BillFileAction.SHARE -> Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
    }.apply {
        clipData = clip
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    if (action == BillFileAction.OPEN) return target
    return Intent.createChooser(target, "分享账单").apply {
        clipData = clip
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/** Returns a user-facing error only. Never include exception messages, paths or URIs in logs. */
internal suspend fun launchExportedBill(
    activity: Activity, document: ExportedDocument, action: BillFileAction, resumed: () -> Boolean
): String? = withContext(Dispatchers.IO) {
    val context = activity.applicationContext
    val job = currentCoroutineContext()
    try {
        val uri = context.readerForBill(document) { job.ensureActive() }
        withContext(Dispatchers.Main.immediate) {
            if (activity.isFinishing || activity.isDestroyed || !resumed()) "请回到账单导出页面重试。"
            else startBillAction(activity, uri, document.mimeType, action)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: FileNotFoundException) {
        "临时副本已失效，暂时无法从下载目录读取原件，请重新导出。"
    } catch (_: SecurityException) {
        "系统拒绝读取账单副本和下载原件，请重新导出。"
    } catch (_: IOException) {
        "未能核验账单副本或恢复原件，请检查剩余空间后重新导出。"
    } catch (_: RuntimeException) {
        "无法准备只读账单副本，请从下载目录查看已保存的文件。"
    }
}

private fun startBillAction(activity: Activity, uri: Uri, mimeType: String, action: BillFileAction): String? {
    val types = if (action == BillFileAction.OPEN) billViewerTypes(mimeType) else listOf(mimeType)
    for (mime in types) {
        try {
            activity.startActivity(billIntent(action, uri, mime))
            return null
        } catch (_: ActivityNotFoundException) {
            // Try plain text only for CSV and Markdown. Do not treat arbitrary files as text.
            continue
        } catch (_: SecurityException) {
            return "系统拒绝了账单的临时读取授权，文件已保存在下载目录。"
        } catch (_: RuntimeException) {
            return if (action == BillFileAction.OPEN) "查看器启动失败，请从下载目录打开已保存的账单。"
            else "系统分享面板启动失败，请从下载目录分享已保存的账单。"
        }
    }
    return if (action == BillFileAction.OPEN) "没有可打开这份账单的应用，文件已保存在下载目录。"
    else "没有可用的系统分享面板，文件已保存在下载目录。"
}
