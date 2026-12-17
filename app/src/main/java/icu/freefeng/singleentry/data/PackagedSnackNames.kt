package icu.freefeng.singleentry.data

// Match only the packaged cut, so a separately named fresh or cooked wing can still match.
private const val SnackPoultryPrefix = """(?:[佤瓦]味|即食|零食|袋装|小包装|独立包装|真空包装|一袋|一包)"""
private const val SnackPoultryFlavor = """(?:[\s·：:_-]|香辣|麻辣|酸辣|卤味|泡椒|无骨|脱骨|藤椒|酱香|香卤|微辣)*"""
private val packagedWing = Regex(
    """$SnackPoultryPrefix${SnackPoultryFlavor}鸡翅(?:尖|中|根)?|鸡翅(?:尖|中|根)?(?:零食|小包装|独立包装)"""
)
private val packagedClaw = Regex(
    """$SnackPoultryPrefix${SnackPoultryFlavor}鸡爪|(?:泡椒|无骨|卤味|脱骨|香辣|麻辣)鸡爪|鸡爪(?:零食|小包装|独立包装)"""
)

internal fun String.withoutPackagedChickenWings(): String = when {
    "鸡翅" !in this -> this
    trim() == "鸡翅" -> "" // The literal snack label, distinct from “鲜鸡翅”.
    else -> replace(packagedWing, " ")
}

internal fun String.hasSnackChickenClaws(): Boolean =
    "鸡爪" in this && (trim() == "鸡爪" || packagedClaw.containsMatchIn(this))

/** Automatic repairs are deliberately limited to complete, branded titles from the affected releases. */
internal fun brandedChickenSnackTag(title: String): String? {
    val product = title.trim()
    if (!product.startsWith("佤味") && !product.startsWith("瓦味")) return null
    return when {
        packagedClaw.matches(product) -> "multi:groceries:鸡爪"
        packagedWing.matches(product) -> "multi:groceries:鸡翅"
        else -> null
    }
}

// Stable food-type labels with store and package names as aliases.
private val snackSections = listOf(
    linkedMapOf(
        "锅巴" to listOf("小米锅巴", "糯米锅巴", "大黄米锅巴", "花椒锅巴", "手工锅巴"),
        "米饼" to listOf("仙贝", "雪饼", "米果", "小小酥", "十蔬米饼"),
        "虾条" to listOf("虾味条", "鲜虾条", "虾条豆果"),
        "虾片" to listOf("龙虾片", "鲜虾片", "炸虾片", "鲜虾酥"),
        "爆米花" to listOf("爆玉米花", "焦糖爆米花", "奶油爆米花"),
        "干脆面" to listOf("干吃面", "即食脆面", "小浣熊干脆面", "小当家干脆面"),
        "威化" to listOf("威化饼", "威化饼干", "夹心威化", "芝士威化"),
        "蛋卷" to listOf("手工蛋卷", "芝麻蛋卷", "凤凰卷", "鸡蛋卷"),
        "麻花" to listOf("小麻花", "蜂蜜麻花", "天津麻花", "手工麻花"),
        "沙琪玛" to listOf("萨其马", "沙其玛", "萨琪玛", "蛋酥沙琪玛")
    ),
    linkedMapOf(
        "素毛肚" to listOf("魔芋素毛肚", "香辣素毛肚", "小魔女素毛肚", "魔芋毛肚"),
        "魔芋零食" to listOf("魔芋丝", "魔芋爽", "魔芋素板筋", "香辣魔芋", "魔芋丝零食"),
        "豆干" to listOf("豆腐干", "豆干辣片", "香干", "五香豆干", "卤味豆干", "卤豆干", "手撕豆干"),
        "鱼豆腐" to listOf("鳕鱼豆腐", "鱼肉豆腐", "即食鱼豆腐"),
        "海带零食" to listOf("香辣海带", "劲爽海带", "风吃海带", "即食海带", "海带结零食"),
        "海苔" to listOf("夹心海苔", "芝麻海苔", "烤海苔", "海苔脆", "紫菜片")
    ),
    linkedMapOf(
        "牛肉干" to listOf("牛肉脯", "灯影牛肉", "手撕牛肉干", "风干牛肉", "牛肉粒"),
        "猪肉脯" to listOf("猪肉干", "猪肉片脯", "风琴猪肉脯", "迷你猪肉脯", "手撕猪肉脯"),
        "肉松" to listOf("猪肉松", "鸡肉松", "海苔肉松", "酥肉松"),
        "凤爪" to listOf("无骨凤爪", "泡椒凤爪", "即食凤爪", "卤味凤爪", "脱骨凤爪"),
        "鸡爪" to listOf("佤味鸡爪", "瓦味鸡爪", "无骨鸡爪", "泡椒鸡爪", "即食鸡爪", "卤味鸡爪", "鸡爪零食"),
        "鸡翅" to listOf("佤味鸡翅尖", "瓦味鸡翅尖", "佤味鸡翅", "瓦味鸡翅", "即食鸡翅", "袋装鸡翅", "鸡翅尖零食"),
        "鸭脖" to listOf("卤鸭脖", "卤味鸭脖", "麻辣鸭脖", "甜辣鸭脖"),
        "卤蛋" to listOf("卤鸡蛋", "卤味鸡蛋", "卤鹌鹑蛋", "茶叶蛋", "即食卤蛋"),
        "鱿鱼丝" to listOf("手撕鱿鱼", "鱿鱼干", "烤鱿鱼丝", "鱿鱼仔"),
        "小鱼干" to listOf("小鱼仔", "香辣鳀鱼", "鱼仔零食", "即食小鱼干"),
        "蟹味棒" to listOf("蟹柳", "蟹棒", "手撕蟹柳", "即食蟹味棒")
    ),
    linkedMapOf(
        "果干" to listOf("芒果干", "葡萄干", "榴莲干", "菠萝干", "苹果干", "草莓干", "冻干草莓", "香蕉干", "蓝莓干", "蔓越莓干", "无花果干", "黄桃干", "冻干水果"),
        "蜜饯" to listOf("果脯", "话梅", "九制话梅", "西梅干", "陈皮梅", "杏脯", "梅饼", "青梅蜜饯"),
        "山楂片" to listOf("果丹皮", "山楂条", "山楂卷", "山楂棒", "山楂糕"),
        "果蔬脆" to listOf("蔬菜脆片", "果蔬脆片", "综合果蔬脆", "秋葵脆", "紫薯脆", "红薯脆片", "水果脆片", "冻干水果脆"),
        "果冻" to listOf("蒟蒻果冻", "魔芋果冻", "吸吸果冻", "可吸果冻", "果肉果冻"),
        "软糖" to listOf("QQ糖", "小熊软糖", "果汁软糖", "夹心软糖", "水果软糖"),
        "棉花糖" to listOf("夹心棉花糖", "绵花糖", "夹馅棉花糖"),
        "布丁" to listOf("鸡蛋布丁", "焦糖布丁", "牛奶布丁", "芒果布丁"),
        "零食礼包" to listOf("零食大礼包", "零食组合装", "混合零食礼包", "休闲零食礼盒")
    )
)

internal val packagedSnackSections: List<List<String>> = snackSections.map { it.keys.toList() }

internal val spicyWheatSnackAliases = listOf("辣条", "麻辣王子", "地道辣条", "卫龙辣条", "大面筋", "小面筋", "亲嘴烧")

internal val packagedSnackAliases: Map<String, List<String>> = buildMap {
    snackSections.forEach { putAll(it) }
    put("辣条", spicyWheatSnackAliases)
    put("火腿肠", listOf("火腿肠", "鸡肉肠", "午餐肠", "玉米肠", "双汇火腿肠", "王中王火腿肠"))
    put("坚果", listOf("每日坚果", "腰果", "开心果", "巴旦木", "碧根果", "夏威夷果", "核桃仁", "松子", "瓜子", "兰花豆"))
}

internal val supplementCandyNames = listOf("维生素软糖", "维C软糖", "钙软糖", "益生菌软糖")
private val edibleKonjacTripeVariant = Regex("魔芋爽[\\s（(·：:_-]*(?:香辣|麻辣|酸辣|麻酱)?素毛肚")

internal fun String.withoutKonjacTripeVariant(): String = replace(edibleKonjacTripeVariant, " ")

private val packagedSnackTerms = packagedSnackAliases.flatMap { (label, aliases) ->
    val names = if (label == "鸡翅" || label == "鸡爪") aliases else listOf(label) + aliases
    names.map { it.lowercase() }
}.distinct()

internal fun isPackagedSnack(text: String): Boolean = packagedSnackTerms.any(text::contains)

internal val packagedSnackShadowing = mapOf(
    "multi:meals:烤肠" to listOf("火腿肠", "午餐肠"),
    "multi:fresh:鸡蛋" to listOf("卤鸡蛋", "卤味鸡蛋", "鸡蛋布丁", "鸡蛋卷"),
    "multi:fresh:豆腐" to listOf("豆腐干", "鳕鱼豆腐", "鱼肉豆腐", "鱼豆腐"),
    "multi:fresh:鲜虾" to listOf("鲜虾条", "鲜虾片", "鲜虾酥", "虾条", "虾片"),
    "multi:groceries:糖果" to listOf("软糖", "果冻布丁"),
    "multi:groceries:芝麻" to listOf("芝麻蛋卷", "芝麻海苔"),
    "multi:groceries:软糖" to supplementCandyNames,
    "multi:groceries:海苔" to listOf(
        "海苔米饼", "海苔味米饼", "海苔饼干", "海苔味饼干", "海苔薯片", "海苔锅巴", "海苔虾片", "海苔肉松"
    ),
    "multi:drinks:牛奶" to listOf("牛奶布丁"),
    "multi:groceries:奶油" to listOf("奶油爆米花"),
    "multi:groceries:芝士" to listOf("芝士威化"),
    "multi:groceries:果干" to listOf("冻干水果脆"),
    "multi:drinks:饼干" to listOf("威化饼干"),
    "multi:meals:卤菜" to listOf("卤味鸭脖", "卤味鸡爪", "卤味凤爪", "卤味鸡翅", "卤味豆干", "卤味鸡蛋"),
    "multi:fresh:苹果" to listOf("苹果干"),
    "multi:fresh:芒果" to listOf("芒果干", "芒果布丁"),
    "multi:fresh:葡萄" to listOf("葡萄干"),
    "multi:fresh:菠萝" to listOf("菠萝干"),
    "multi:fresh:香蕉" to listOf("香蕉干"),
    "multi:fresh:草莓" to listOf("冻干草莓", "草莓干"),
    "multi:fresh:榴莲" to listOf("榴莲干"),
    "multi:fresh:桃子" to listOf("黄桃干")
)
