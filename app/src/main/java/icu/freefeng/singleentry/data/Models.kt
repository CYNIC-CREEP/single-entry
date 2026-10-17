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
    BAKERY("bakery", "烘焙", "🥐"),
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
    val timestamp: Long = System.currentTimeMillis(),
    val singleLevelCategory: String? = null,
    val multiLevelCategory: String? = null,
    /** Ordered secondary labels; [category] remains the primary label for compatibility. */
    val multiLevelCategories: List<String> = emptyList(),
    /** Optional rail journey endpoints. They stay empty for non-rail expenses. */
    val routeOrigin: String? = null,
    val routeDestination: String? = null
)

data class Place(
    val id: Long = 0,
    val name: String,
    val kind: PlaceKind,
    val createdAt: Long = System.currentTimeMillis(),
    val aliases: List<String> = emptyList()
)

data class RecycleBinEntry(
    val recycleId: Long,
    val entry: LedgerEntry,
    val deletedAt: Long
)

data class CategoryInfo(val value: String, val label: String, val emoji: String)

data class IncomeSourceInfo(val value: String, val label: String, val emoji: String)

val defaultCategories = listOf(
    CategoryInfo("meal", "餐食", "🍱"),
    CategoryInfo("snack", "零食", "🍪"),
    CategoryInfo("drink", "饮品", "🧋"),
    CategoryInfo("grain", "粮食", "🌾"),
    CategoryInfo("cake", "蛋糕", "🍰"),
    CategoryInfo("bread", "面包", "🍞"),
    CategoryInfo("fruit", "水果", "🍊"),
    CategoryInfo("seasoning", "调料", "🧂"),
    CategoryInfo("shopping", "购物", "🛍️"),
    CategoryInfo("souvenir", "纪念品", "🎁"),
    CategoryInfo("accessories", "装饰", "💎"),
    CategoryInfo("household", "家用", "🪩"),
    CategoryInfo("clothing", "服装", "👕"),
    CategoryInfo("mending", "缝补", "🧵"),
    CategoryInfo("hat", "帽子", "🎩"),
    CategoryInfo("shoes", "鞋子", "👟"),
    CategoryInfo("digital", "数码", "💻"),
    CategoryInfo("digital_accessory", "数码配件", "🎧"),
    CategoryInfo("appliance", "家电", "🗄️"),
    CategoryInfo("furniture", "家具", "🪑"),
    CategoryInfo("tools", "工具", "🛠️"),
    CategoryInfo("kitchenware", "厨具", "🍳"),
    CategoryInfo("tableware", "餐具", "🍽️"),
    CategoryInfo("consumables", "耗材", "🖨️"),
    CategoryInfo("stationery", "文具", "✏️"),
    CategoryInfo("tissue", "纸巾", "🧻"),
    CategoryInfo("mobile", "话费", "📱"),
    CategoryInfo("membership", "会员", "🎫"),
    CategoryInfo("transport", "出行", "🚌"),
    CategoryInfo("express", "快递", "📦"),
    CategoryInfo("junk_food", "垃圾食品", "🥓"),
    CategoryInfo("daily", "日用", "🧴"),
    CategoryInfo("skincare", "护肤品", "🫧"),
    CategoryInfo("makeup", "化妆", "💄"),
    CategoryInfo("haircut", "理发", "💇"),
    CategoryInfo("lottery", "彩票", "🎟️"),
    CategoryInfo("vpn", "VPN", "🛡️"),
    CategoryInfo("shower", "淋浴", "🚿"),
    CategoryInfo("laundry", "洗衣", "🧺"),
    CategoryInfo("fitness", "健身", "🏋️"),
    CategoryInfo("fun", "娱乐", "🎈"),
    CategoryInfo("travel", "旅游", "🧳"),
    CategoryInfo("medical", "医用", "💊"),
    CategoryInfo("health_supplement", "保健品", "🫐"),
    CategoryInfo("r18", "R18", "🌹"),
    CategoryInfo("study", "资料", "📑"),
    CategoryInfo("exam_registration", "考试报名", "🪪"),
    CategoryInfo("housing", "房租", "🏠"),
    CategoryInfo("utilities", "水电燃气", "🚰"),
    CategoryInfo("transaction_fee", "手续费", "🧾"),
    CategoryInfo("agency_fee", "中介费", "🤝"),
    CategoryInfo("token", "Token", "🪙"),
    CategoryInfo("red_packet", "红包", "🧧"),
    CategoryInfo("income", "收入", "🌱"),
    CategoryInfo("other", "其他", "✨")
)

fun categoryOf(value: String): CategoryInfo =
    multiExpenseItemOf(value)?.let { CategoryInfo(it.id, it.label, "") }
        ?: multiExpenseGroupIdOfCategory(value)?.let { groupId ->
            multiExpenseGroupOf(groupId)?.let { CategoryInfo(value, it.label, "") }
        }
        ?: defaultCategories.firstOrNull { it.value == if (value == "food") "meal" else value }
        ?: defaultCategories.last()

val defaultIncomeSources = listOf(
    IncomeSourceInfo("salary", "工资", "💼"),
    IncomeSourceInfo("tutoring", "家教", "🧑‍🏫"),
    IncomeSourceInfo("lottery", "彩票", "🎟️"),
    IncomeSourceInfo("refund", "退款", "↩️"),
    IncomeSourceInfo("entertainment", "娱乐", "🎮"),
    IncomeSourceInfo("second_hand", "二手", "🏷️"),
    IncomeSourceInfo("other", "其他", "💰"),
    IncomeSourceInfo("allowance", "零花钱", "🪙"),
    IncomeSourceInfo("scholarship", "奖学金", "🎓"),
    IncomeSourceInfo("gift", "红包礼金", "🧧"),
    IncomeSourceInfo("investment", "投资理财", "📈"),
    IncomeSourceInfo("invoice_reimbursement", "发票报销", "🧾")
)

/** Removed income labels remain readable and merge into their replacement. */
fun canonicalIncomeSource(value: String?): String? = when (value) {
    "part_time" -> "salary"
    else -> value
}

fun incomeSourceOf(value: String?): IncomeSourceInfo? =
    defaultIncomeSources.firstOrNull { it.value == canonicalIncomeSource(value) }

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
    EntryType.EXPENSE -> entry.multiLevelCategories
        .filter(::isMultiExpenseCategory)
        .ifEmpty { listOf(entry.category) }
        .distinct()
        .joinToString("、") { entryExpenseMarkerLabel(entry, it) }
        .takeUnless { entry.category == "other" }
    EntryType.NOTE -> "备注"
}
