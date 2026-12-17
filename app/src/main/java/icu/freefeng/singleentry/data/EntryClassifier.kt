package icu.freefeng.singleentry.data

// Keep both under medical in single-level mode, but separate them for multi-tag matching.
internal val eyeDropExpenseKeywords = listOf("眼药水", "滴眼液", "滴眼剂", "眼药液", "人工泪液", "润眼液")
internal val medicineExpenseKeywords = listOf(
    "药物", "药品", "药膏", "买药", "开药", "处方药", "非处方药", "中成药", "中药",
    "感冒药", "胃药", "退烧药", "退热药", "止咳药", "止咳糖浆", "眼药膏",
    "止痛药", "止疼药", "抗过敏药", "消炎药", "抗生素", "药片",
    "布洛芬", "对乙酰氨基酚", "阿司匹林", "阿莫西林", "奥美拉唑", "蒙脱石散",
    "感冒灵", "氯雷他定", "西替利嗪", "红霉素软膏"
)
private val bareMedicinePurchase = Regex("""^药(?:\s*[一二两三四五六七八九十0-9]+\s*[盒瓶片袋罐支])?$""")

internal fun isBareMedicinePurchase(text: String): Boolean = bareMedicinePurchase.matches(text.trim())

object EntryClassifier {
    private val convenienceSnackNames = listOf("泡面", "方便面", "方便粉丝", "无骨鸡爪", "即食鸡爪", "魔芋爽") +
        spicyWheatSnackAliases

    private val expenseRules = linkedMapOf(
        "vpn" to listOf("vpn", "梯子", "机场订阅", "机场节点", "代理订阅", "代理服务", "科学上网", "翻墙"),
        "token" to listOf("token", "api", "chatgpt", "gpt", "claude", "deepseek", "mimo", "中转站", "算力", "模型"),
        "transaction_fee" to listOf("手续费", "服务费", "平台费", "提现费", "转账费", "交易费", "支付通道费"),
        "agency_fee" to listOf("中介费", "居间费", "介绍费", "代理费", "经纪服务费"),
        "grain" to listOf(
            "粮食", "大米", "小米", "糙米", "杂粮", "面粉", "低筋粉", "低筋面粉", "玉米面", "糯米",
            "面条", "挂面", "麦片", "燕麦", "燕麦片", "燕麦米"
        ),
        "drink" to listOf(
            "奶茶", "果茶", "果汁", "咖啡", "拿铁", "美式", "瑞幸", "星巴克", "甜啦啦", "蜜雪冰城",
            "霸王茶姬", "古茗", "茶百道", "沪上阿姨", "益禾堂", "一点点", "饮料", "可乐", "雪碧",
            "气泡水", "豆浆", "酸奶", "牛奶", "鲜奶", "豆奶", "乳饮料", "啤酒", "瓶装茶", "冰淇淋", "雪糕"
        ) + specialtyFruitJuiceAliases,
        "fruit" to listOf(
            "买菜", "生鲜", "水果", "西瓜", "苹果", "香蕉", "橙", "柚", "草莓", "芒果", "葡萄", "提子", "青提", "红提",
            "菠萝", "凤梨", "菠萝蜜", "波罗蜜", "哈密瓜", "榴莲", "荔枝",
            "柠檬", "番茄", "西红柿", "茄子", "青菜", "绿叶菜", "辣椒", "青椒", "香菇", "蘑菇", "口蘑",
            "平菇", "杏鲍菇", "猪肉", "牛肉", "羊肉", "鲜虾", "螃蟹"
        ) + freshProduceTerms,
        "junk_food" to convenienceSnackNames,
        "bread" to listOf("面包", "吐司", "法棍", "欧包", "贝果", "可颂"),
        "cake" to listOf("蛋糕", "生日糕", "慕斯", "提拉米苏"),
        "snack" to listOf("零食", "薯片", "饼干", "曲奇", "糖果", "软糖", "巧克力", "芝士", "奶酪", "果冻", "布丁", "瓜子", "坚果"),
        "seasoning" to listOf("调料", "调味料", "酱油", "食醋", "白醋", "陈醋", "味精", "鸡精", "蚝油", "料酒", "辣椒酱", "芝麻", "花椒", "八角"),
        "household" to listOf("家用", "居家用品", "收纳盒", "收纳架", "衣架", "垃圾桶", "拖把", "扫把", "簸箕", "晾衣架", "钥匙扣", "胶带", "胶布") + keychainNames,
        "souvenir" to listOf("纪念品", "伴手礼", "纪念章", "纪念币", "明信片"),
        "accessories" to listOf(
            "装饰品", "装饰", "饰品", "耳环", "耳钉", "手镯", "手链", "项链", "戒指", "吊坠", "首饰",
            "发卡", "发夹", "发箍", "头箍", "簪子", "胸针", "别针"
        ),
        "hat" to listOf("帽子", "鸭舌帽", "棒球帽", "渔夫帽", "毛线帽", "遮阳帽"),
        "shoes" to listOf("鞋子", "运动鞋", "皮鞋", "凉鞋", "拖鞋", "球鞋", "板鞋", "帆布鞋", "靴子", "鞋带", "鞋垫") + shoelaceNames + insoleNames,
        "digital_accessory" to listOf("数码配件", "手机壳", "手机膜", "钢化膜", "电脑壳", "电脑膜", "键盘膜", "保护壳", "保护膜", "屏幕膜", "镜头膜", "电脑支架", "手机支架"),
        "digital" to listOf("照相机", "相机", "电脑", "笔记本电脑", "手机", "耳机", "键盘", "鼠标", "u盘", "优盘", "硬盘", "平板", "显示器", "充电器", "数据线", "充电宝", "数码", "手写板") + writingTabletNames,
        "kitchenware" to listOf(
            "厨具", "炒锅", "汤锅", "蒸锅", "平底锅", "高压锅", "锅盖", "炉子", "燃气灶", "煤气灶", "卡式炉",
            "砧板", "菜刀", "漏勺", "刮勺", "刮刀", "食品夹", "食物夹", "削皮器"
        ) + conventionalPotNames + cookwareNames + namedSpatulas,
        "consumables" to listOf("耗材", "墨盒", "墨粉", "硒鼓", "碳粉", "色带", "打印纸", "复印纸"),
        "stationery" to listOf("文具", "文具盒", "笔袋", "中性笔", "圆珠笔", "钢笔", "铅笔", "橡皮", "尺子", "订书机", "便签", "本子", "记事本", "笔记本", "草稿本", "草稿纸", "演算纸", "粉笔", "黑板擦", "透明胶", "双面胶", "美纹纸") + chalkHolderNames,
        "fitness" to listOf("健身", "健身房", "私教", "瑜伽", "哑铃", "跑步机", "运动器材"),
        "red_packet" to listOf("红包", "礼金", "份子钱", "随礼"),
        "furniture" to listOf("家具", "桌子", "餐桌", "书桌", "椅子", "沙发", "床垫", "衣柜", "书柜", "书架", "茶几", "床头柜"),
        "tools" to listOf("工具", "螺丝刀", "扳手", "钳子", "电钻", "锤子", "卷尺", "美工刀", "工具箱", "螺丝钉"),
        "laundry" to listOf("洗衣机洗衣", "洗衣服", "自助洗衣", "洗衣店", "洗鞋", "刷鞋", "干洗", "烘干衣服", "烘衣服", "衣物烘干"),
        "appliance" to listOf(
            "家电", "冰箱", "空调", "洗衣机", "烘干机", "电视机", "热水器", "电饭煲", "微波炉", "电磁炉",
            "电煮锅", "电热锅", "高压锅", "压力锅", "油烟机", "抽油烟机", "燃气灶", "煤气灶",
            "空气炸锅", "吹风机", "电风扇", "吸尘器", "除螨仪", "加湿器", "空气净化器", "净水器", "电瓶", "热水壶"
        ) + hairDryerNames + electricKettleNames,
        "tableware" to listOf("餐具", "饭碗", "汤碗", "盘子", "餐盘", "碟子", "筷子", "勺子", "汤勺", "叉子", "玻璃杯", "马克杯", "保温杯", "水杯"),
        "tissue" to listOf("纸巾", "卫生纸", "抽纸", "抽纸盒", "卷纸", "厨房纸", "湿巾", "手帕纸", "棉柔巾", "湿厕纸") + wetToiletPaperNames,
        "mobile" to listOf("话费", "流量包", "手机充值", "通信费", "电话费"),
        "membership" to listOf("会员", "vip", "续费", "月卡", "季卡", "年卡"),
        "mending" to listOf("缝补", "裁缝", "改衣", "补衣", "补裤", "裤脚", "锁边", "换拉链", "钉纽扣"),
        "clothing" to listOf(
            "衣服", "上衣", "外套", "毛衣", "罩衫", "罩衣", "卫衣", "衬衫", "马甲", "无袖马甲", "羽绒服",
            "裤子", "短裤", "裙子", "睡裙", "袜子", "内衣", "内裤", "文胸", "胸罩", "睡衣", "睡衣套装", "围巾", "服装",
            "秋衣", "秋裤", "保暖上衣", "保暖裤", "线裤", "帆布包"
        ) + canvasBagNames,
        "r18" to listOf("r18", "杜蕾斯", "冈本", "安全套", "避孕套", "避孕药", "润滑液", "成人用品", "情趣用品"),
        "health_supplement" to listOf("保健品", "维生素", "复合维生素", "钙片", "鱼油", "叶黄素", "辅酶q10", "益生菌", "蛋白粉", "营养补充剂"),
        "medical" to (listOf("医院", "挂号", "诊所", "体检", "牙科", "眼科", "药店", "药房", "碘伏", "棉签",
            "创可贴", "绷带", "纱布", "口罩", "体温计", "血压计", "医用", "医疗用品") + medicineExpenseKeywords + eyeDropExpenseKeywords),
        "makeup" to listOf("化妆品", "化妆", "口红", "粉底", "粉饼", "眼影", "睫毛膏", "腮红", "眉笔", "遮瑕", "卸妆"),
        "skincare" to listOf("护肤", "面膜", "精华", "爽肤水", "乳液", "面霜", "防晒", "洁面", "洗面奶", "眼霜", "化妆水"),
        "haircut" to listOf("理发", "剪发", "烫发", "染发", "洗剪吹", "发型设计"),
        "shower" to listOf("淋浴", "洗澡", "浴室", "澡堂", "澡票", "浴资"),
        "daily" to listOf("卫生巾", "护垫", "洗衣液", "洗发", "沐浴", "牙膏", "牙刷", "清洁", "日用品"),
        "meal" to listOf(
            "餐", "饭", "面", "凉皮", "米线", "米粉", "螺蛳粉", "麻辣烫", "火锅", "外卖", "食堂", "饭店",
            "老乡鸡", "kfc", "肯德基", "麦当劳", "mcdonald", "必胜客", "pizzahut", "pizza hut", "汉堡王", "德克士", "华莱士", "塔斯汀",
            "海底捞", "烧烤", "烤肉", "烤鱼", "酸菜鱼", "酸汤鱼", "烤鸭", "烤肠", "淀粉肠", "鸡腿", "鸡肉卷", "锅贴", "煎饺",
            "包子", "饺子", "馄饨", "关东煮", "卤菜", "卤味", "卷馍", "格拉条", "粉鸡", "牛肉汤"
        ),
        "transport" to listOf("公交", "地铁", "打车", "滴滴", "出租车", "高铁", "火车", "机票", "车票", "加油", "停车", "过路费", "共享单车"),
        "express" to listOf("快递", "快递费", "运费", "邮费", "寄件", "邮寄"),
        "exam_registration" to listOf(
            "考试报名", "报名费", "cet4", "cet-4", "cet6", "cet-6", "英语四级", "英语六级", "四六级",
            "雅思", "托福", "教师资格证", "教资考试", "教资报名", "国考报名", "省考报名", "考研报名"
        ) + examFeeNames,
        "study" to listOf("书", "教材", "课程", "考试资料", "打印", "论文", "词汇"),
        "utilities" to listOf("水电", "水费", "电费", "燃气", "宽带", "网费"),
        "housing" to listOf("房租", "物业", "房屋维修", "住房维修"),
        "shopping" to listOf("手机壳", "淘宝", "京东", "拼多多", "超市", "购物"),
        "travel" to listOf("旅游", "旅行", "景区", "景点", "酒店", "民宿", "度假", "跟团", "行李", "旅行社"),
        "lottery" to listOf("彩票", "体育彩票", "福利彩票", "体彩", "福彩", "刮刮乐", "足彩", "双色球", "大乐透"),
        "fun" to listOf("电影", "游戏", "ktv", "娱乐", "演出")
    )

    private val incomeRules = linkedMapOf(
        "salary" to listOf("工资", "薪资", "薪水", "兼职", "劳务"),
        "tutoring" to listOf("家教", "补课"),
        "lottery" to listOf("彩票", "体彩", "中奖"),
        "scholarship" to listOf("奖学金", "助学金"),
        "second_hand" to listOf("二手", "闲鱼卖", "转转卖", "转卖", "出售闲置", "旧物出售", "卖旧", "卖出"),
        "refund" to listOf("退款", "退货", "返现"),
        "gift" to listOf("红包", "礼金", "转账"),
        "investment" to listOf("理财", "利息", "投资", "分红", "基金"),
        "invoice_reimbursement" to listOf("发票报销", "费用报销", "差旅报销", "报销款"),
        "entertainment" to listOf("娱乐收入", "娱乐"),
        "allowance" to listOf("零花钱", "生活费")
    )

    fun classifyExpense(text: String): String {
        if (bareMealMarker(text) != null) return "meal"
        val normalized = text.lowercase()
        if (normalized.isParcelLockerStorageExpense() ||
            looksLikeExpressShippingCharge(normalized.withoutSpecializedFreightFees())) return "express"
        if (normalized.uppercase().isGameBuyoutExpense()) return "fun"
        if (underwearLaundryNames.any(normalized::contains)) return "daily"
        if (rentalDepositNames.any(normalized::contains) || housekeepingNames.any(normalized::contains)) return "housing"
        if (interestExpenseNames.any(normalized::contains)) return "transaction_fee"
        if (deviceRepairNames.any(normalized::contains)) return "digital"
        if (normalized.uppercase().isHandicraftExpense()) return "fun"
        if (toothpickDishNames.any(normalized::contains)) return "meal"
        if (homeToothpickNames.any(normalized::contains)) return "household"
        if (cannedPorridgeNames.any(normalized::contains)) return "shopping"
        if (normalized.isStandaloneFoodName("粥") || coverageAliases.getValue("meals:粥").any(normalized::contains)) return "meal"
        if (bedDeskNames.any(normalized::contains)) return "furniture"
        if (stationeryTapeNames.any(normalized::contains)) return "stationery"
        if (normalized.isTeacherExamStagePayment() || examFeeNames.any(normalized::contains)) return "exam_registration"
        normalized.recognizeServiceExpenseCategory()?.let { return it }
        if (frozenDumplingNames.any(normalized::contains)) return "shopping"
        if (normalized.withoutPackagedChickenWings() != normalized) return "snack"
        if (normalized.hasSnackChickenClaws() && convenienceSnackNames.none(normalized::contains)) return "snack"
        if (normalized.looksLikePreparedAuditMeat()) return "meal"
        if (normalized.looksLikeRawAuditMeat()) return "fruit"
        if (looksLikePreparedDish(normalized) || normalized.looksLikePreparedProduce() || dumplingNames.any(normalized::contains) ||
            wontonNames.any(normalized::contains) || preparedPotDishes.any(normalized::contains)
        ) return "meal"
        if (supplementCandyNames.any { it.lowercase() in normalized }) return "health_supplement"
        if (convenienceSnackNames.any(normalized::contains)) return "junk_food"
        if (isPackagedSnack(normalized)) return "snack"
        if (normalized.isStandaloneFoodName("茶") || coverageAliases.getValue("drinks:茶").any(normalized::contains)) return "drink"
        if (coverageAliases.getValue("appliances:净水器").any(normalized::contains)) return "appliance"
        if (electricBlanketNames.any(normalized::contains)) return "appliance"
        if (coverageAliases.getValue("health:医疗器械").any(normalized::contains)) return "medical"
        if (petBoardingNames.any(normalized::contains)) return "pet"
        if (isBareMedicinePurchase(normalized)) return "medical"
        if (vehicleFuelNames.any(normalized::contains) ||
            vehicleChargingNames.any(normalized.withoutNonVehicleCharging()::contains)
        ) return "transport"
        if (normalized.isBarePotPurchase()) return "kitchenware"
        if (normalized.containsStandaloneSalt() || "食盐" in normalized || cookingSaltNames.any(normalized::contains)) {
            return "seasoning"
        }
        if (normalized.matchesGoods("groceries:其他调料")) return "seasoning"
        if (normalized.matchesGoods("fashion:衣物洗护")) return "laundry"
        if (normalized.matchesGoods("home_daily:纸尿裤", "home_daily:牙线", "home_daily:洗衣粉")) return "daily"
        if (normalized.withoutPrinterSupplies().matchesGoods("digital:打印机") ||
            normalized.matchesGoods("digital:充电器")
        ) return "digital"
        if (normalized.matchesGoods("appliances:洗碗机")) return "appliance"
        if (normalized.matchesGoods("appliances:椅子")) return "furniture"
        if (normalized.matchesGoods("drinks:酒饮")) return "drink"
        if (normalized.matchesGoods("meals:轻食沙拉", "meals:三明治")) return "meal"
        if (normalized.matchesGoods("groceries:面粉", "groceries:杂粮")) return "grain"
        return classify(normalized.withoutNonFeeTeacherExamStages(), expenseRules) ?: "other"
    }

    private fun String.matchesGoods(vararg keys: String): Boolean =
        keys.any { key -> contains(key.substringAfter(':')) || goodsAuditAliases.getValue(key).any(::contains) }

    fun classifyIncome(text: String): String? = classify(text, incomeRules)

    internal fun supportedExpenseCategories(): Set<String> = expenseRules.keys

    internal fun supportedIncomeSources(): Set<String> = incomeRules.keys

    private fun classify(text: String, rules: Map<String, List<String>>): String? {
        val normalized = text.lowercase()
        return rules.entries.firstOrNull { (category, keywords) ->
            if (category == "fruit") keywords.any(normalized::containsFreshProduceKeyword)
            else keywords.any(normalized::contains)
        }?.key
    }

    private fun looksLikePreparedDish(text: String): Boolean = listOf(
        "辣椒炒肉", "青椒肉丝", "番茄炒蛋", "西红柿炒蛋", "牛肉面", "鸡蛋面", "番茄面",
        "炒肉", "炒蛋", "炒饭", "炒面", "炒菜", "盖浇饭", "盖饭", "红烧", "黄焖",
        "水煮", "清蒸", "凉拌", "炖肉", "烤肉", "烧肉", "汤面", "拌面", "麻辣拌", "麻辣香锅"
    ).any(text::contains)

    private fun looksLikeExpressShippingCharge(text: String): Boolean = listOf(
        "运费", "快递", "快递费", "邮费", "寄件费", "寄件", "邮寄",
        "京东快递", "菜鸟快递", "德邦快递", "顺丰快递", "顺丰速运"
    ).any(text::contains)
}
