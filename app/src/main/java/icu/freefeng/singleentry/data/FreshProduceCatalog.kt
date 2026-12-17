package icu.freefeng.singleentry.data

internal val additionalFruitAliases = linkedMapOf(
    "蓝莓" to listOf("蓝莓果", "鲜蓝莓"),
    "樱桃" to listOf("车厘子", "大樱桃"),
    "荔枝" to listOf("妃子笑", "糯米糍荔枝", "桂味荔枝"),
    "龙眼" to listOf("鲜桂圆", "新鲜桂圆", "龙眼果", "桂圆"),
    "橙子" to listOf("脐橙", "血橙", "甜橙", "赣南橙", "赣南橙子"),
    "柚子" to listOf("蜜柚", "文旦", "西柚", "红心柚", "葡萄柚"),
    "柿子" to listOf("脆柿", "甜柿", "软柿", "火晶柿"),
    "石榴" to listOf("软籽石榴", "红石榴"),
    "李子" to listOf("西梅", "红布林", "黑布林", "青脆李", "三华李"),
    "牛油果" to listOf("鳄梨", "油梨"),
    "山竹" to listOf("山竹果"),
    "百香果" to listOf("西番莲", "黄金百香果"),
    "枇杷" to listOf("白沙枇杷", "大五星枇杷"),
    "椰子" to listOf("鲜椰", "椰青", "毛椰", "老椰"),
    "莲雾" to listOf("蓮霧", "琏雾", "洋蒲桃", "爪哇蒲桃"),
    "番石榴" to listOf("芭乐", "芭樂"),
    "杨桃" to listOf("阳桃", "洋桃"),
    "番荔枝" to listOf("释迦果", "释迦", "佛头果"),
    "红毛丹" to listOf("毛荔枝", "红毛果")
)

internal val additionalVegetableAliases = linkedMapOf(
    "土豆" to listOf("马铃薯", "洋芋", "洋山芋", "荷兰薯", "洋番薯"),
    "红薯" to listOf("地瓜", "番薯", "山芋", "甘薯", "蜜薯"),
    "胡萝卜" to listOf("红萝卜", "胡萝卜根"),
    "白萝卜" to listOf("青萝卜", "水萝卜", "萝卜"),
    "黄瓜" to listOf("青瓜", "水果黄瓜", "小黄瓜"),
    "西兰花" to listOf("西蓝花", "绿花椰菜", "青花菜"),
    "花菜" to listOf("花椰菜", "白花菜", "菜花", "有机花菜"),
    "玉米" to listOf("苞米", "棒子玉米", "甜玉米", "糯玉米"),
    "西葫芦" to listOf("角瓜", "节瓜西葫芦", "嫩西葫芦"),
    "冬瓜" to listOf("白冬瓜", "小冬瓜"),
    "南瓜" to listOf("贝贝南瓜", "板栗南瓜", "老南瓜"),
    "莲藕" to listOf("新鲜藕", "粉藕", "脆藕", "藕节"),
    "洋葱" to listOf("圆葱", "洋葱头", "紫皮洋葱"),
    "豆角" to listOf("豇豆", "四季豆", "长豆角", "扁豆角", "芸豆角"),
    "豌豆" to listOf("青豌豆", "鲜豌豆", "荷兰豆"),
    "毛豆" to listOf("枝豆", "毛豆米", "鲜毛豆"),
    "菠菜" to listOf("红根菠菜", "嫩菠菜"),
    "大蒜" to listOf("蒜头", "蒜瓣", "独头蒜", "紫皮蒜"),
    "生姜" to listOf("鲜姜", "小黄姜", "老姜", "嫩姜", "仔姜")
)

private val produceAliases = additionalFruitAliases + additionalVegetableAliases + mapOf(
    "根茎蔬菜" to listOf("山药", "紫薯", "芋头", "荸荠", "菊芋", "芜菁", "牛蒡"),
    "橘子" to listOf("桔子", "蜜桔", "蜜橘", "砂糖橘", "砂糖桔", "沃柑", "丑橘", "耙耙柑"),
    "桃子" to listOf("水蜜桃", "油桃", "黄桃", "蟠桃"),
    "梨子" to listOf("雪梨", "香梨", "鸭梨", "皇冠梨", "秋月梨"),
    "猕猴桃" to listOf("奇异果", "奇异果绿果"),
    "火龙果" to listOf("红心火龙果", "白心火龙果")
)

internal val freshProduceAliases = produceAliases.mapKeys { (label, _) -> "fresh:$label" }
internal val freshProduceTerms = produceAliases.flatMap { (label, names) -> listOf(label) + names }
internal val specialtyFruitJuiceAliases = listOf("莲雾汁", "芭乐汁", "番石榴汁")

internal val freshProduceLabels = produceAliases.keys + setOf(
    "苹果", "香蕉", "西瓜", "葡萄", "提子", "菠萝", "芒果", "草莓", "柠檬", "榴莲", "哈密瓜", "菠萝蜜",
    "白菜", "生菜", "青菜", "番茄", "茄子", "辣椒", "油麦菜", "空心菜", "芹菜", "韭菜", "香菇", "蘑菇", "金针菇"
)

internal val freshProduceShadowing = mapOf(
    "multi:fresh:土豆" to listOf("土豆酥", "土豆薯片", "土豆片零食"),
    "multi:fresh:红薯" to listOf("洋山芋", "洋番薯", "红薯脆片"),
    "multi:fresh:根茎蔬菜" to listOf("紫薯脆", "山药脆片", "山药薯片", "山药片"),
    "multi:fresh:白萝卜" to listOf("胡萝卜", "红萝卜"),
    "multi:fresh:葡萄" to listOf("葡萄柚"),
    "multi:fresh:菠萝" to listOf("菠萝蜜", "木菠萝"),
    "multi:fresh:樱桃" to listOf("樱桃番茄"),
    "multi:fresh:荔枝" to listOf("番荔枝", "毛荔枝"),
    "multi:fresh:石榴" to listOf("番石榴"),
    "multi:fresh:花菜" to listOf("青花菜", "绿花椰菜", "黄花菜"),
    "multi:fresh:椰子" to listOf("椰子水", "椰青水")
)

internal val otherPreparedProduceNames = listOf(
    "酸辣土豆丝", "醋溜土豆丝", "炒土豆丝", "土豆烧牛肉", "土豆炖牛肉", "土豆炖排骨", "土豆烧排骨",
    "土豆烧鸡", "干锅土豆", "狼牙土豆", "土豆泥", "烤土豆", "炸土豆", "炸洋芋", "蒜蓉西兰花", "清炒西兰花",
    "清炒菠菜", "蒜蓉菠菜", "红烧冬瓜", "南瓜饼", "拔丝红薯", "玉米排骨汤"
)

internal fun String.looksLikePreparedProduce(): Boolean =
    contains("拍黄瓜") || otherPreparedProduceNames.any(::contains)

private val packagedProducePrefixes = listOf("冻干", "脱水", "罐装")
private val packagedProduceSuffixes = listOf(
    "味", "汁", "果汁", "茶", "果茶", "奶茶", "奶昔", "牛奶", "鲜奶", "酸奶", "沙冰", "冰激凌", "冰淇淋", "汽水", "饮料",
    "果冻", "布丁", "软糖", "蛋糕", "面包", "罐头", "果脯", "干", "脆片", "薯片", "粉", "汁液", "面",
    "油", "酱", "酒", "片零食", "种子", "香肠", "火腿肠", "手机", "色"
)

/** Filter a qualified occurrence while keeping independent produce in the same title. */
internal fun String.containsFreshProduceKeyword(keyword: String): Boolean {
    var start = indexOf(keyword)
    while (start >= 0) {
        val end = start + keyword.length
        if (packagedProducePrefixes.none { startsWith(it, start - it.length) } &&
            packagedProduceSuffixes.none { startsWith(it, end) }
        ) return true
        start = indexOf(keyword, end)
    }
    return false
}
