package icu.freefeng.singleentry.data

enum class EntryType(val value: String) {
    EXPENSE("expense"),
    INCOME("income"),
    NOTE("note");

    companion object {
        fun from(value: String) = entries.firstOrNull { it.value == value } ?: EXPENSE
    }
}

enum class PlaceKind(val value: String, val label: String, val emoji: String) {
    RESTAURANT("restaurant", "餐厅", "🍜"),
    TEA_DRINK("tea_drink", "茶饮", "🧋"),
    SUPERMARKET("supermarket", "超市", "🛒"),
    OTHER("other", "其他", "📍");

    companion object {
        fun from(value: String) = entries.firstOrNull { it.value == value } ?: OTHER
    }
}

data class LedgerEntry(
    val id: Long = 0,
    val title: String,
    val amountCents: Long,
    val type: EntryType = EntryType.EXPENSE,
    val category: String = "food",
    val incomeSource: String? = null,
    val placeId: Long? = null,
    val placeName: String? = null,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class Place(
    val id: Long = 0,
    val name: String,
    val kind: PlaceKind,
    val createdAt: Long = System.currentTimeMillis()
)

data class RecycleBinEntry(
    val recycleId: Long,
    val entry: LedgerEntry,
    val deletedAt: Long
)

data class CategoryInfo(val value: String, val label: String, val emoji: String)

data class IncomeSourceInfo(val value: String, val label: String, val emoji: String)

val defaultCategories = listOf(
    CategoryInfo("meal", "餐食", "🍚"),
    CategoryInfo("drink", "饮品", "🧋"),
    CategoryInfo("snack", "零食", "🍪"),
    CategoryInfo("junk_food", "垃圾食品", "🍜"),
    CategoryInfo("shopping", "购物", "🛍️"),
    CategoryInfo("clothing", "服装", "👕"),
    CategoryInfo("digital", "数码", "💻"),
    CategoryInfo("appliance", "家电", "🔌"),
    CategoryInfo("furniture", "家具", "🪑"),
    CategoryInfo("tools", "工具", "🛠️"),
    CategoryInfo("tableware", "餐具", "🍽️"),
    CategoryInfo("tissue", "纸巾", "🧻"),
    CategoryInfo("mobile", "话费", "📱"),
    CategoryInfo("membership", "会员", "🎫"),
    CategoryInfo("transport", "交通", "🚌"),
    CategoryInfo("fruit", "水果", "🍓"),
    CategoryInfo("daily", "日用", "🧴"),
    CategoryInfo("skincare", "护肤", "🫧"),
    CategoryInfo("haircut", "理发", "💇"),
    CategoryInfo("lottery", "彩票", "🎟️"),
    CategoryInfo("vpn", "VPN", "🛡️"),
    CategoryInfo("shower", "淋浴", "🚿"),
    CategoryInfo("laundry", "洗衣", "🧺"),
    CategoryInfo("fun", "娱乐", "🎈"),
    CategoryInfo("travel", "旅游", "🧳"),
    CategoryInfo("medical", "医用", "💊"),
    CategoryInfo("study", "学习", "📚"),
    CategoryInfo("housing", "居住", "🏠"),
    CategoryInfo("token", "Token", "🪙"),
    CategoryInfo("income", "收入", "🌱"),
    CategoryInfo("other", "其他", "✨")
)

fun categoryOf(value: String): CategoryInfo =
    defaultCategories.firstOrNull { it.value == if (value == "food") "meal" else value }
        ?: defaultCategories.last()

val defaultIncomeSources = listOf(
    IncomeSourceInfo("allowance", "零花钱", "🪙"),
    IncomeSourceInfo("part_time", "兼职", "🧰"),
    IncomeSourceInfo("tutoring", "家教", "🧑‍🏫"),
    IncomeSourceInfo("salary", "工资", "💼"),
    IncomeSourceInfo("lottery", "彩票", "🎟️"),
    IncomeSourceInfo("scholarship", "奖学金", "🎓"),
    IncomeSourceInfo("refund", "退款", "↩️"),
    IncomeSourceInfo("gift", "红包礼金", "🧧"),
    IncomeSourceInfo("investment", "投资理财", "📈"),
    IncomeSourceInfo("other", "其他", "💰")
)

fun incomeSourceOf(value: String?): IncomeSourceInfo? =
    defaultIncomeSources.firstOrNull { it.value == value }

/**
 * The marker shown beside a ledger entry must be chosen from the entry type
 * first.  Income sources and expense categories intentionally use separate
 * namespaces (both contain values such as `lottery` and `other`), so looking
 * only at [LedgerEntry.category] makes an income look like an expense tagged
 * "其他".
 */
fun markerEmojiOf(entry: LedgerEntry): String = when (entry.type) {
    EntryType.INCOME -> incomeSourceOf(entry.incomeSource)?.emoji ?: categoryOf("income").emoji
    EntryType.EXPENSE -> categoryOf(entry.category).emoji
    EntryType.NOTE -> "📝"
}

fun markerLabelOf(entry: LedgerEntry): String? = when (entry.type) {
    EntryType.INCOME -> incomeSourceOf(entry.incomeSource)?.label ?: "收入"
    EntryType.EXPENSE -> categoryOf(entry.category).label.takeUnless { entry.category == "other" }
    EntryType.NOTE -> "备注"
}
