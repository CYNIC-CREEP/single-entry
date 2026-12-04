package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

internal data class TagAliasSuggestion(val keyword: String, val entryType: String, val categoryId: String)

private val aliasCharacters = Regex("[\\p{L}\\p{M}\\p{N} +－-]{2,32}")
private val longNumber = Regex("[0-9]{5,}")
private val privateAliasTerms = listOf("密码", "验证码", "手机号", "住址", "身份证", "微信号", "账户", "账号", "私钥", "secret", "password")

internal fun TagCorrectionRecord.toAliasSuggestion(): TagAliasSuggestion? {
    val keyword = title.trim().replace(Regex(" +"), " ")
    if (!aliasCharacters.matches(keyword) || longNumber.containsMatchIn(keyword) || keyword.none(Char::isLetter)) return null
    val folded = keyword.lowercase(Locale.ROOT)
    if (privateAliasTerms.any(folded::contains)) return null

    val proposedId = afterCategories.singleOrNull()?.let(::canonicalMultiExpenseCategory) ?: return null
    val isKnown = when (entryType) {
        EntryType.EXPENSE.value -> multiExpenseItemOf(proposedId) != null || defaultCategories.any { it.value == proposedId }
        EntryType.INCOME.value -> defaultIncomeSources.any { it.value == proposedId }
        else -> false
    }
    if (!isKnown) return null
    return TagAliasSuggestion(keyword, entryType, proposedId)
}

internal data class TagAliasUpload(val fileName: String, val bytes: ByteArray)

internal fun buildTagAliasUpload(records: List<TagCorrectionRecord>): TagAliasUpload {
    val suggestions = records.mapNotNull(TagCorrectionRecord::toAliasSuggestion)
        .distinct()
        .sortedWith(compareBy(TagAliasSuggestion::entryType, TagAliasSuggestion::categoryId, TagAliasSuggestion::keyword))
    require(suggestions.isNotEmpty()) { "没有可提交的标签识别词" }
    val bytes = JSONObject().put("schemaVersion", 2).put("kind", "tag-alias-suggestions")
        .put("suggestions", JSONArray().apply {
            suggestions.forEach { value ->
                put(JSONObject().put("keyword", value.keyword)
                    .put("entryType", value.entryType).put("categoryId", value.categoryId))
            }
        }).toString().toByteArray(Charsets.UTF_8)
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    return TagAliasUpload("tag-aliases-$digest.json", bytes)
}
