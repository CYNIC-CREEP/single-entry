package icu.freefeng.singleentry.data

private const val PoultryCuts = "鸡(?:全翅|中翅|翅根|翅中|翅尖|翅|琵琶腿|大腿|小腿|腿)|翅中|翅根|全翅|琵琶腿"
private val rawPoultry = Regex("(?:新鲜|生鲜|生|鲜|冷冻|冰冻|冰鲜|冷鲜|速冻)(?:[的\\s]|去骨|腌制|奥尔良|香辣|蜜汁){0,4}(?:$PoultryCuts)")
private val cookedMeat = Regex(
    "(?:油炸|香炸|炸|炭烤|烧烤|烤|红烧|清蒸|糖醋|椒盐|炖|卤|可乐|照烧|蜜汁|奥尔良|香辣|肯德基|麦当劳)" +
        "(?:[的\\s])*(?:$PoultryCuts|(?:猪|牛|羊)?排骨)|鸡腿堡|排骨汤|排骨饭"
)
private val straightFlourDescriptions = listOf("低筋面粉", "低筋全麦面粉")
private val drinkingAlcoholDescriptions = listOf("白酒", "葡萄酒", "红酒", "威士忌", "鸡尾酒", "清酒", "黄酒", "香槟", "果酒")
private val printerSupplyTerms = listOf("打印机墨盒", "打印机硒鼓", "打印机色带", "打印机打印头", "打印机耗材", "打印机标签纸")
private val dryCleaningTerms = listOf("干洗", "洗衣店", "衣物清洗", "洗鞋", "衣物烘干", "自助洗衣", "衣物护理")

internal val goodsAuditAliases = mapOf(
    "meals:轻食沙拉" to listOf("沙拉", "轻食餐", "低卡轻食"),
    "meals:三明治" to listOf("三文治", "三明治套餐"),
    "meals:炸鸡" to listOf("鸡排", "鸡米花", "炸鸡腿", "炸翅", "炸鸡翅", "香辣鸡翅", "肯德基鸡翅", "麦当劳鸡翅"),
    "meals:烧烤" to listOf("烤翅", "烤鸡翅", "烤鸡腿", "烤排骨"),
    "drinks:酒饮" to drinkingAlcoholDescriptions,
    "groceries:面粉" to listOf("小麦粉", "高筋粉", "中筋粉", "全麦粉"),
    "groceries:杂粮" to listOf("杂粮米", "糙米", "燕麦米", "玉米糁", "高粱米", "荞麦仁", "黄小米"),
    "groceries:其他调料" to listOf("沙拉酱", "凯撒沙拉汁"),
    "fresh:排骨" to listOf("小排", "肋排", "猪排骨", "猪肋骨", "龙骨"),
    "fresh:鲜鸡腿" to listOf("鸡腿", "鸡琵琶腿", "琵琶腿", "鸡大腿", "鸡小腿"),
    "fresh:鲜鸡翅" to listOf("鸡翅", "鸡翅中", "鸡翅根", "鸡翅尖", "鸡中翅", "鸡全翅", "翅中", "翅根", "全翅"),
    "home_daily:纸尿裤" to listOf("尿不湿", "拉拉裤", "婴儿尿裤", "成人尿裤"),
    "home_daily:垃圾桶" to listOf("废纸篓", "垃圾筐", "感应废物桶"),
    "home_daily:牙线" to listOf("牙线棒", "齿间清洁线", "水牙线"),
    "home_daily:洗衣粉" to listOf("衣物洗涤粉", "洗涤衣物粉"),
    "appliances:椅子" to listOf("餐椅", "办公椅", "折叠椅", "电竞椅", "靠背椅", "凳子"),
    "appliances:洗碗机" to listOf("自动洗碗机", "台式洗碗机", "洗碟机"),
    "fashion:防晒" to listOf("防晒霜", "防晒喷雾", "防晒乳", "防晒露"),
    "fashion:衣物洗护" to dryCleaningTerms,
    "digital:打印机" to listOf("喷墨打印机", "激光打印机", "标签机", "打印一体机", "复印机"),
    "digital:充电器" to listOf("充电头", "电源适配器", "充电适配器")
)

internal val goodsAuditShadowing = mapOf(
    "multi:meals:轻食沙拉" to listOf("沙拉酱", "沙拉汁"),
    "multi:drinks:面包" to listOf("面包三明治", "面包三文治", "面包糠"),
    "multi:drinks:碳酸饮料" to listOf("可乐鸡翅", "可乐鸡腿"),
    "multi:groceries:面粉" to straightFlourDescriptions,
    "multi:groceries:杂粮" to listOf("杂粮粥", "杂粮煎饼", "杂粮包子", "杂粮面包"),
    "multi:fashion:防晒" to listOf("防晒罩衫", "薄款防晒衫", "防晒伞", "防晒衣", "防晒帽", "防晒手套", "防晒袖套"),
    "multi:appliances:洗碗机" to listOf("洗碗机清洁剂", "洗碗机专用盐", "洗碗机洗涤剂", "洗碗机洗涤块"),
    "multi:appliances:椅子" to listOf("椅子坐垫", "餐椅坐垫", "办公椅坐垫", "电竞椅坐垫", "折叠椅坐垫", "椅子套"),
    "multi:digital:打印机" to (printerSupplyTerms + printerLabelPaperNames)
)

internal fun String.withoutPrinterSupplies(): String =
    (printerSupplyTerms + printerLabelPaperNames).fold(this) { title, term -> title.replace(term, " ") }

internal fun String.withoutExplicitRawPoultry(): String = rawPoultry.replace(this, " ")

private fun String.preparedMeatOccurrences(): Sequence<MatchResult> {
    val raw = rawPoultry.findAll(this).map { it.range }.toList()
    return cookedMeat.findAll(this).filter { cooked -> raw.none { cooked.range.first in it } }
}

internal fun String.looksLikePreparedAuditMeat(): Boolean = preparedMeatOccurrences().any()

internal fun String.withoutPreparedAuditMeat(): String {
    val cooked = preparedMeatOccurrences().map { it.range }.toList()
    return if (cooked.isEmpty()) this else buildString {
        var start = 0
        for (range in cooked) {
            append(this@withoutPreparedAuditMeat, start, range.first)
            append(' ')
            start = range.last + 1
        }
        append(this@withoutPreparedAuditMeat, start, this@withoutPreparedAuditMeat.length)
    }
}

internal fun String.looksLikeRawAuditMeat(): Boolean = listOf("排骨", "鲜鸡腿", "鲜鸡翅").any { label ->
    contains(label) || goodsAuditAliases.getValue("fresh:$label").any(::contains)
}
