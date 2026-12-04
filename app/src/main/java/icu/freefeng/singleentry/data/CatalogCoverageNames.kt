package icu.freefeng.singleentry.data

internal val rentalDepositNames = listOf("租房押金", "住房押金", "房屋押金", "房租押金", "租房保证金")
internal val housekeepingNames = listOf("家政保洁", "家政费", "家政服务", "保洁费", "上门保洁", "开荒保洁")
internal val interestExpenseNames = listOf("利息支出", "贷款利息", "借款利息", "信用卡利息", "分期利息", "房贷利息")
internal val deviceRepairNames = listOf("数码维修", "手机维修", "电脑维修", "手机换屏", "换手机屏幕", "电脑清灰", "笔记本电脑维修", "笔记本维修")
internal val petBoardingNames = listOf("宠物寄养", "猫咪寄养", "狗狗寄养", "猫寄养", "狗寄养", "宠物托管", "宠物托养", "寄养费", "寄养")
internal val homeToothpickNames = listOf("牙签", "竹制牙签", "木牙签", "竹牙签", "牙签盒")
internal val cannedPorridgeNames = listOf("罐装八宝粥", "八宝粥罐头")
internal val toothpickDishNames = listOf("牙签牛肉", "牙签羊肉", "牙签肉", "牙签鸡")
private val storageTerms = listOf("快递保管", "快递寄存费", "快递柜超时", "快递柜保管", "快递柜寄存", "快递柜存放", "快递柜滞留", "丰巢超时", "丰巢存放")
private val lockerShippingTerms = listOf("寄件", "邮费", "运费", "邮寄", "面单", "会员")

internal fun String.isParcelLockerStorageExpense(): Boolean =
    storageTerms.any(::contains) ||
        ("快递柜" in this && ("超时" in this || "滞留" in this)) ||
        ("丰巢" in this && lockerShippingTerms.none(::contains))

internal fun String.isHandicraftExpense(): Boolean =
    trim() in setOf("手工", "做手工", "买手工") ||
        coverageAliases.getValue("entertainment:手工").any(::contains)

internal val coverageAliases = mapOf(
    "meals:粥" to listOf("白粥", "稀饭", "小米粥", "八宝粥", "杂粮粥", "南瓜粥", "皮蛋瘦肉粥", "皮蛋粥", "砂锅粥", "海鲜粥"),
    "drinks:茶" to listOf("茶叶", "茶包", "袋泡茶", "纯茶", "花茶", "普洱茶", "普洱茶饼", "龙井茶", "铁观音", "乌龙茶叶", "红茶叶", "绿茶叶"),
    "home_daily:牙签" to homeToothpickNames,
    "appliances:净水器" to listOf("净水机", "净饮机", "反渗透净水器", "净水机滤芯", "净水器滤芯"),
    "digital:数码维修" to deviceRepairNames,
    "health:医疗器械" to listOf("血压计", "血糖仪", "血氧仪", "电子体温计", "体温计", "体温枪", "医用雾化器", "雾化器"),
    "housing:租房押金" to rentalDepositNames,
    "housing:家政保洁" to housekeepingNames,
    "finance:利息支出" to interestExpenseNames,
    "entertainment:手工" to listOf("拼豆", "拼拼豆", "熔豆", "烫豆", "拼豆手工", "钻石画", "数字油画", "串珠手工", "折纸套装", "手工材料", "手工课", "手工体验", "手工DIY", "滴胶手工", "手作体验"),
    "pets:宠物寄养" to petBoardingNames,
    "misc:快递保管" to (storageTerms + "丰巢"),
    "study:笔记本" to listOf("本子", "记事本", "笔记本子", "线圈本", "记录本", "练习本", "作业本", "书写本"),
    "study:草稿本" to listOf("草稿纸", "演算纸", "演草纸", "打草稿用纸", "打草稿本"),
    "fashion:罩衫" to listOf("罩衣", "罩衫上衣", "薄款罩衫", "防晒罩衫", "夏季罩衫", "薄款防晒衫")
)

internal val coverageShadowing = mapOf(
    "multi:meals:粥" to cannedPorridgeNames,
    "multi:drinks:茶" to listOf("茶叶蛋", "茶叶罐"),
    "multi:home_daily:牙签" to toothpickDishNames,
    "multi:study:笔记本" to listOf(
        "笔记本电脑", "笔记本电脑膜", "笔记本维修", "床上笔记本电脑桌",
        "草稿本子", "活页本子", "手账本子", "单词本子"
    ),
    "multi:housing:房租" to rentalDepositNames,
    "multi:housing:房贷" to interestExpenseNames,
    "multi:pets:宠物" to (petBoardingNames + petExpenseNames.values.flatten())
)

private val compactStandaloneFood = mapOf("粥" to listOf("粥", "买粥", "喝粥", "打粥"), "茶" to listOf("茶", "买茶", "喝茶", "泡茶"))
internal fun String.isStandaloneFoodName(word: String): Boolean = trim() in compactStandaloneFood.getValue(word)
