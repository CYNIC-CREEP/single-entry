package icu.freefeng.singleentry.data

/** Classify server errors without mistaking them for Android storage permission failures. */
internal fun cloudSubmissionError(httpCode: Int, apiCode: Int?, message: String): String {
    val text = message.lowercase()
    return when {
        httpCode == 401 || httpCode == 403 || apiCode == 401 || apiCode == 403 ||
            "permission denied" in text || "permission" in text && "without" in text ->
            "云端拒绝上传：反馈目录未开放提交权限。不是手机存储权限问题，请联系作者恢复服务；本次内容未清空。"
        "object not found" in text || "storage not found" in text || httpCode == 404 ->
            "云端反馈目录暂不可用，请联系作者检查目录配置；本次内容未清空。"
        else -> "云端暂时无法保存（HTTP $httpCode），请稍后重试；本次内容未清空。"
    }
}
