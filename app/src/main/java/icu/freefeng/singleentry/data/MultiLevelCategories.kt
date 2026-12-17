package icu.freefeng.singleentry.data

/**
 * The optional two-level expense taxonomy.  It deliberately uses its own
 * namespace (`multi:`) so switching the feature off never rewrites or damages
 * the original one-level category setup.
 */
data class MultiExpenseItem(
    val groupId: String,
    val label: String,
    val keywords: List<String> = emptyList()
) {
    val id: String = "multi:$groupId:$label"
}

data class MultiExpenseGroup(
    val id: String,
    val label: String,
    val iconKind: String,
    val sections: List<List<String>>
) {
    val items: List<MultiExpenseItem> by lazy { orderMultiExpenseLabels(id, sections.flatten().distinct())
        // Keep related labels in their original section order, while making the
        // picker scan naturally from short names to long names.
        .map { label ->
            val key = "$id:$label"
            val builtIn = multiExpenseAliases[key] ?: multiExpenseAliases[label].orEmpty()
            MultiExpenseItem(id, label, builtIn + reviewedCommunityExpenseAliases[key].orEmpty())
    } }
}

private fun section(vararg labels: String): List<String> = labels.toList()

private fun orderMultiExpenseLabels(groupId: String, labels: List<String>): List<String> {
    val stableLengthOrder = labels.sortedBy(String::length)
    if (groupId == "groceries") {
        // The catch-all belongs at the visual end even though its four-character
        // name would otherwise be mixed into the other four-character leaves.
        return stableLengthOrder.filterNot { it == "其他用品" } +
            stableLengthOrder.filter { it == "其他用品" }
    }
    val pinned = when (groupId) {
        "subscriptions" -> listOf("AI订阅", "API调用")
        "travel" -> listOf("地铁", "公交", "火车", "高铁", "飞机", "客车")
        else -> return stableLengthOrder
    }
    return pinned.mapNotNull { label -> labels.firstOrNull { it == label } } +
        stableLengthOrder.filterNot { it in pinned }
}

val defaultMultiExpenseGroups: List<MultiExpenseGroup> = listOf(
    MultiExpenseGroup("meals", "正餐主食", "meal", listOf(
        section("盖浇饭", "煲仔饭", "家常餐", "炒饭", "寿司", "粥"),
        section("汤面", "拌面", "炒面", "米粉", "凉皮", "螺蛳粉", "酸辣粉", "花甲粉"),
        section("麻辣烫", "麻辣拌", "麻辣香锅", "炸鸡", "烤鸭", "烤肉", "烤鱼", "酸菜鱼", "火锅", "烧烤", "炸串", "烤肠"),
        section("汉堡", "披萨", "意面", "薯条", "轻食沙拉", "三明治"),
        section("饺子", "锅贴", "馄饨", "包子", "馒头", "大馍", "小笼包", "关东煮", "鸡肉卷"),
        section("烤冷面", "卷馍", "手抓饼", "鸡蛋饼", "切饼", "烧饼", "卤菜", "凉菜", "瘦肉丸", "其他餐食")
    )),
    MultiExpenseGroup("drinks", "饮品甜品", "drink", listOf(
        section("奶茶", "果茶", "咖啡", "果汁", "酸奶", "柠檬茶", "茶"),
        section("碳酸饮料", "功能饮料", "矿泉水", "气泡水", "椰子水", "瓶装饮料"),
        section("牛奶", "豆奶", "乳饮料", "啤酒", "酒饮"),
        section("蛋糕", "面包", "饼干", "马卡龙", "泡芙", "冰淇淋", "其他饮品")
    )),
    MultiExpenseGroup("groceries", "日用百货", "cart", listOf(
        section("芝士"),
        section("大米", "面条", "麦片", "面粉", "杂粮"),
        section("薯片", "巧克力", "辣条", "糖果", "坚果", "芝麻", "雪花酥", "肉纸"),
        *packagedSnackSections.toTypedArray(),
        section("方便面", "米线", "米粉", "自热锅", "罐头", "火腿肠", "午餐肉"),
        section("速冻水饺", "冷冻披萨", "汤圆"),
        section("食盐", "白糖", "红糖", "黄糖", "白醋", "陈醋", "蚝油", "料酒", "淀粉"),
        section("香油", "酱油", "花生油", "菜籽油", "玉米油", "其他油", "辣椒油", "花椒", "八角", "香叶", "桂皮"),
        section("酵母粉", "泡打粉", "低筋粉", "黄油", "奶油", "可可粉", "抹茶粉", "其他调料"),
        section("其他用品")
    )),
    MultiExpenseGroup("fresh", "生鲜水果", "fresh", listOf(
        section(
            "苹果", "香蕉", "西瓜", "葡萄", "提子", "菠萝", "芒果", "草莓", "桃子", "橘子", "梨子", "柠檬", "榴莲",
            "哈密瓜", "火龙果", "猕猴桃", "菠萝蜜"
        ),
        additionalFruitAliases.keys.toList(),
        section("猪肉", "牛肉", "羊肉", "猪五花", "牛腩", "羊排", "排骨", "鸡胸肉", "鲜鸡腿", "鲜鸡翅", "鸭腿"),
        section("新鲜鱼", "鲜虾", "螃蟹", "贝类"),
        section("白菜", "生菜", "青菜", "番茄", "茄子", "辣椒", "油麦菜", "空心菜", "芹菜", "韭菜", "根茎蔬菜"),
        additionalVegetableAliases.keys.toList(),
        section("香菇", "蘑菇", "金针菇", "豆腐", "腐竹", "千张", "鸡蛋", "其他生鲜")
    )),
    MultiExpenseGroup("home_daily", "家居日用", "home", listOf(
        section("洗发水", "沐浴露", "牙膏", "牙刷", "牙签", "牙线", "漱口水"),
        section("护发素", "发膜", "洗手液", "卸妆水"),
        section("洗衣液", "洗衣粉", "柔顺剂", "消毒液", "洗衣凝珠", "肥皂", "香皂", "衣领净", "除螨喷雾"),
        section("卷纸", "纸巾", "抽纸盒", "厨房纸", "湿巾", "湿厕纸", "洗脸巾", "卫生巾", "纸尿裤"),
        section("洗洁精", "垃圾袋", "垃圾桶", "保鲜"),
        section("锅", "炒锅", "汤锅", "锅具", "保温杯", "玻璃杯", "马克杯"),
        section("餐盘", "碟子", "餐具", "锅盖", "食品夹"),
        section("菜刀", "砧板", "铲子", "汤勺", "漏勺", "刮勺", "削皮刀"),
        section("炉子"),
        section("拖把", "扫帚", "簸箕", "抹布", "钢丝球", "马桶刷"),
        section("收纳盒", "收纳箱", "收纳架", "衣架", "晾衣架", "挂钩"),
        section("床单", "被套", "坐垫", "桶盆", "伞", "眼罩", "香薰"),
        section("螺丝刀", "扳手", "胶带", "贴纸", "剪刀", "美工刀", "手套", "钥匙扣"),
        section("针线盒", "纽扣", "保护套", "特殊用品", "其他用品", "其他工具")
    )),
    MultiExpenseGroup("appliances", "家电家具", "appliance", listOf(
        section("冰箱", "洗衣机", "烘干机", "电视机", "空调", "热水器", "洗碗机"),
        section("电饭煲", "电煮锅", "高压锅", "微波炉", "烤箱", "油烟机", "燃气灶", "空气炸锅", "豆浆机", "破壁机"),
        section("吸尘器", "除螨仪", "扫地机", "加湿器", "空气净化", "电风扇", "电热毯", "吹风机", "热水壶", "净水器"),
        section("床", "床垫", "衣柜", "桌子", "床上桌", "椅子", "沙发", "画"),
        section("鞋柜", "置物架", "书架", "电视柜"),
        section("台灯", "插排", "灯", "插座", "电瓶", "其他家具", "其他家电")
    )),
    MultiExpenseGroup("fashion", "穿衣打扮", "fashion", listOf(
        section("外套", "毛衣", "罩衫", "马甲", "T恤", "衬衫", "卫衣", "风衣", "羽绒服"),
        section("裤子", "裙子", "睡裙", "睡衣", "鞋子", "拖鞋", "鞋带", "鞋垫"),
        section("袜子", "内衣", "内裤", "秋衣", "秋裤", "打底裤"),
        section("背包", "帆布包", "帽子", "皮带", "围巾", "手套"),
        section("洗面奶", "水乳", "面霜", "眼霜", "精华", "剃须泡沫", "防晒"),
        section("粉底液", "口红", "香水", "眼影", "指甲油"),
        section("理发", "美甲", "美容", "烫染", "衣物洗护", "特殊服饰")
    )),
    MultiExpenseGroup("travel", "出行旅游", "travel", listOf(
        section("地铁", "公交", "火车", "高铁", "飞机", "客车", "船票"),
        section("出租车", "网约车", "租车费", "代驾", "渡轮"),
        section("公交卡", "地铁卡", "共享单车", "共享电车"),
        section("汽油费", "充电费", "洗车费", "停车费"),
        section("过路费", "ETC", "年检费", "修车费", "车保养"),
        section("改签费", "退票费", "行李托运"),
        section("酒店", "民宿", "青旅"),
        section("门票", "缆车", "游乐园票", "水上乐园", "地图"),
        section("纪念品", "特产", "免税品", "旅游团费", "其他旅费")
    )),
    MultiExpenseGroup("digital", "数码通讯", "digital", listOf(
        section("手机", "平板", "电脑", "手表", "手环", "表带", "相机", "摄像机"),
        section("充电器", "数据线", "耳机", "充电宝", "无线充"),
        section("手机壳", "平板壳", "手机膜", "电脑膜", "散热背夹"),
        section("键盘", "鼠标", "鼠标垫", "显示器", "手写板"),
        section("蓝牙音箱", "麦克风", "声卡"),
        section("硬盘", "U盘", "TF卡", "读卡器", "移动硬盘", "U盘套"),
        section("打印机", "墨盒", "硒鼓", "A4纸", "相纸", "标签纸", "打印头"),
        section("手机支架", "手机底座", "平板支架", "电脑支架", "车充", "扩展坞"),
        section("话费", "流量", "宽带", "路由器", "网线"),
        section("VR设备", "云台", "数码维修", "其他配件")
    )),
    MultiExpenseGroup("health", "医疗健康", "health", listOf(
        section("挂号", "诊疗费", "体检", "检查检验", "住院费", "疫苗", "牙科"),
        section("药物", "眼药水"),
        section("创可贴", "碘伏", "绷带", "口罩", "棉签", "医疗器械"),
        section("保健品", "钙片", "维生素", "鱼油", "蛋白粉"),
        section("推拿", "针灸", "拔罐", "理疗", "按摩"),
        section("健身卡", "私教费", "瑜伽垫", "哑铃", "其他医疗")
    )),
    MultiExpenseGroup("housing", "居住物业", "housing", listOf(
        section("房租", "房贷", "租房押金", "水费", "电费", "燃气费"),
        section("暖气费", "物业费", "垃圾清运", "家政保洁", "搬家费", "装修费"),
        section("换锁", "修水管", "灯具维修", "疏通", "开锁"),
        section("窗帘", "窗纱", "地毯", "门禁卡", "其他居住")
    )),
    MultiExpenseGroup("social", "人情往来", "gift", listOf(
        section("压岁钱", "随礼", "份子钱", "慰问金"),
        section("请客吃饭", "家庭聚餐", "朋友聚餐", "团建"),
        section("婚宴", "寿宴", "满月酒", "升学宴"),
        section("生日礼物", "结婚礼物", "节日礼物", "伴手礼", "鲜花"),
        section("其他社交", "祝福红包")
    )),
    MultiExpenseGroup("entertainment", "娱乐休闲", "fun", listOf(
        section("电影票", "演出票", "演唱会", "话剧"),
        section("KTV", "桌游", "密室逃脱", "剧本杀"),
        section("电玩城", "网吧", "棋牌室", "台球室", "运动场地费", "赛事门票"),
        section("彩票", "双色球", "大乐透"),
        section("手游", "端游", "买断游戏", "卡带"),
        section("动漫周边", "手办", "模型", "拼装", "手工", "其他娱乐")
    )),
    MultiExpenseGroup("study", "学习文具", "study", listOf(
        section("签字笔", "圆珠笔", "铅笔", "钢笔"),
        section("黑板", "黑板擦", "粉笔", "粉笔套"),
        section("橡皮", "修正带", "尺子", "圆规", "量角器"),
        section("笔记本", "草稿本", "活页本", "单词本", "手账本"),
        section("文件夹", "文件袋", "档案盒", "票据夹"),
        section("标签纸", "便利贴", "荧光笔"),
        section("订书机", "订书钉", "回形针", "长尾夹"),
        section("透明胶", "双面胶", "美纹纸", "胶水"),
        section("教科书", "课外书", "小说", "漫画", "杂志"),
        section("考研资料", "考公资料", "教辅", "试卷", "知识清单", "知识图谱"),
        section("网课", "培训班", "驾校", "兴趣班"),
        section("学费", "报名费", "资料费", "指导费", "打印复印", "装订", "其他文具")
    )),
    MultiExpenseGroup("pets", "宠物生活", "pet", listOf(
        section("宠物"),
        section("猫粮", "狗粮", "罐头", "零食", "羊奶粉"),
        section("猫砂", "猫抓板", "狗绳", "宠物窝", "笼具", "尿垫"),
        section("宠物玩具", "咬胶", "逗猫棒", "飞盘"),
        section("疫苗", "驱虫", "绝育", "看病", "体检", "宠物用药"),
        section("宠物洗澡", "美容", "宠物寄养", "特殊费用")
    )),
    MultiExpenseGroup("finance", "金融保险", "finance", listOf(
        section("保险费", "车险", "寿险", "医疗险", "意外险"),
        section("股票", "基金", "虚拟货币", "理财"),
        section("银行手续费", "外币兑换", "利息支出", "其他财务")
    )),
    MultiExpenseGroup("subscriptions", "数字订阅", "subscription", listOf(
        section("AI订阅", "API调用", "开发订阅", "软件订阅", "软件买断"),
        section("视频会员", "音乐会员", "图书订阅", "新闻订阅", "学习会员"),
        section("游戏月卡", "游戏订阅", "购物会员"),
        section("云盘会员", "云服务器", "域名", "网络服务", "邮箱会员", "安全软件"),
        section("其他会员", "其他订阅")
    )),
    MultiExpenseGroup("misc", "其他杂项", "misc", listOf(
        section("快递运费", "快递保管"),
        section("数字藏品", "加密资产"),
        section("捐款", "水滴筹", "慈善"),
        section("罚款", "滞纳金", "赔偿", "办证费"),
        section("备用金", "备忘支出", "漏记补录")
    ))
)

private val multiExpenseAliases: Map<String, List<String>> by lazy { mapOf(
    "drinks:果汁" to specialtyFruitJuiceAliases,
    "fashion:指甲油" to listOf("甲油", "甲油胶", "美甲油"),
    "fashion:剃须泡沫" to listOf("刮胡泡沫", "刮胡膏", "剃须膏", "剃须啫喱"),
    "home_daily:床单" to listOf("床笠", "床罩", "床上床单"),
    "home_daily:被套" to listOf("被罩", "被单", "被子套"),
    "home_daily:坐垫" to listOf("座垫", "椅垫", "椅子垫", "沙发垫"),
    "home_daily:桶盆" to listOf("水桶", "塑料桶", "脸盆", "盆子", "洗衣盆"),
    "home_daily:伞" to listOf("雨伞", "折叠伞", "遮阳伞", "太阳伞"),
    "home_daily:眼罩" to listOf("蒸汽眼罩", "睡眠眼罩", "遮光眼罩", "热敷眼罩", "一次性眼罩"),
    "home_daily:贴纸" to listOf("装饰贴纸", "手账贴纸", "卡通贴纸", "不干胶贴纸"),
    "home_daily:香薰" to listOf("香熏", "扩香石", "扩香棒", "无火香薰", "香薰蜡烛", "香薰精油"),
    "home_daily:除螨喷雾" to listOf("除螨喷剂", "除螨剂", "祛螨喷雾", "杀螨喷雾"),
    "digital:表带" to listOf("手表带", "手环带", "腕带"),
    "digital:手机支架" to listOf("桌面手机架", "手机架", "手机三脚架", "磁吸手机架"),
    "digital:手机底座" to listOf("手机座", "手机托座", "手机充电底座", "手机停靠座"),
    "meals:馒头" to listOf("白馒头", "手工馒头", "奶香馒头", "刀切馒头", "花卷"),
    "meals:大馍" to listOf("大馒头", "大膜", "白馍", "手工大馍", "戗面大馍", "山东大馍"),
    "groceries:雪花酥" to listOf("雪花奶酥", "蔓越莓雪花酥", "坚果雪花酥"),
    "groceries:肉纸" to listOf("肉纸张", "薄肉片", "肉纸片", "肉纸干", "猪肉纸", "牛肉纸", "肉脯薄片", "超薄肉脯"),
    "study:黑板" to listOf("小黑板", "教学黑板", "磁性黑板"),
    "study:黑板擦" to listOf("粉笔擦", "黑板刷", "磁吸黑板擦"),
    "study:粉笔" to listOf("彩色粉笔", "无尘粉笔", "水溶性粉笔"),
    "study:粉笔套" to chalkHolderNames,
    "study:透明胶" to clearTapeNames,
    "study:双面胶" to doubleTapeNames,
    "study:美纹纸" to maskingTapeNames,
    "groceries:罐头" to cannedPorridgeNames,
    "appliances:吹风机" to hairDryerNames,
    "appliances:热水壶" to electricKettleNames,
    "appliances:电热毯" to electricBlanketNames,
    "appliances:床上桌" to bedDeskNames,
    "fashion:内衣" to listOf("文胸", "胸罩", "胸衣"),
    "fashion:鞋带" to shoelaceNames,
    "fashion:鞋垫" to insoleNames,
    "fashion:秋衣" to listOf("保暖上衣", "保暖秋衣", "保暖内衣上衣"),
    "fashion:秋裤" to listOf("保暖秋裤", "保暖裤", "线裤"),
    "fashion:帆布包" to canvasBagNames,
    "home_daily:湿厕纸" to wetToiletPaperNames,
    "home_daily:钥匙扣" to keychainNames,
    "home_daily:胶带" to listOf("胶布"),
    "home_daily:洗衣液" to underwearLaundryNames,
    "digital:手写板" to writingTabletNames,
    "study:知识清单" to listOf("知识点清单", "考点清单", "知识点列表"),
    "study:知识图谱" to listOf("知识关系图", "知识网络图", "知识地图"),
    "travel:地图" to listOf("旅游地图", "纸质地图", "地图册", "城市地图", "景区地图"),
    "盖浇饭" to listOf("猪脚饭", "隆江猪脚饭", "黄焖鸡", "黄焖鸡米饭"),
    "meals:汤面" to listOf("鸡蛋面", "番茄鸡蛋面", "西红柿鸡蛋面"),
    "凉皮" to listOf("擀面皮", "秦镇米皮", "陕西凉皮"),
    "切饼" to listOf("葱油饼"),
    "烤冷面" to listOf("冷面饼"),
    "卷馍" to listOf("卷膜", "卷饼馍"),
    "手抓饼" to listOf("手抓饼夹菜"),
    "鸡蛋饼" to listOf("鸡蛋煎饼"),
    "烧饼" to listOf("香酥烧饼"),
    "关东煮" to listOf("关东煮串", "日式关东煮"),
    "火锅" to listOf("涮锅", "火锅店", "海底捞", "呷哺呷哺", "小龙坎", "巴奴火锅"),
    "烤肉" to listOf("烤肉店", "韩式烤肉", "韩宫宴", "新石器烤肉", "寻江禾烤肉"),
    "烤鱼" to listOf("烤鱼店", "探鱼", "炉鱼", "半天妖烤鱼", "江边城外烤鱼"),
    "酸菜鱼" to listOf("酸汤鱼", "金汤酸菜鱼", "太二酸菜鱼", "有家酸菜鱼", "姚姚酸菜鱼"),
    "meals:饺子" to dumplingNames,
    "meals:馄饨" to wontonNames,
    "groceries:速冻水饺" to frozenDumplingNames,
    "锅贴" to listOf("锅贴饺"),
    "鸡肉卷" to listOf("老北京鸡肉卷", "墨西哥鸡肉卷", "嫩牛五方"),
    "烤肠" to listOf("淀粉肠", "火山石烤肠", "脆皮肠", "热狗肠"),
    "烤鸭" to listOf("北京烤鸭", "全聚德", "便宜坊烤鸭", "大董烤鸭"),
    "家常餐" to listOf("家常菜", "家常餐", "老乡鸡点菜", "老乡鸡家常菜", "几道菜", "几个菜"),
    "meals:其他餐食" to (listOf("煎饼果子", "肉夹馍") + toothpickDishNames + otherPreparedProduceNames),
    "meals:凉菜" to listOf("凉拌菜", "凉拌黄瓜", "拍黄瓜", "凉拌木耳", "凉拌三丝", "凉拌青菜", "凉拌金针菇"),
    "meals:瘦肉丸" to listOf("瘦肉丸", "瘦肉丸子", "瘦肉丸汤", "瘦肉丸粉"),
    "端游" to listOf("网游", "电脑游戏", "PC游戏"),
    "彩票" to listOf("刮刮乐", "即开票"),
    "方便面" to listOf("泡面", "桶面", "杯面", "泡面桶", "红烧牛肉泡面", "牛肉泡面", "牛肉方便面"),
    "牛奶" to listOf(
        "纯牛奶", "鲜牛奶", "鲜奶", "巴氏鲜奶", "整箱牛奶", "一箱牛奶", "箱装牛奶", "牛奶整箱"
    ),
    "drinks:瓶装饮料" to listOf(
        "饮料", "瓶装茶饮料", "罐装饮料", "冰红茶", "绿茶", "绿茶饮料", "茶饮料", "瓶装茶", "瓶装茶饮", "成品茶饮", "无糖茶", "无糖茶饮",
        "原叶茶饮", "乌龙茶饮料", "茉莉茶饮料", "东方树叶", "茶π", "茶PI", "农夫山泉茶PI", "茶派", "三得利乌龙茶",
        "伊藤园绿茶", "茶里王", "燃茶", "康师傅冰红茶", "统一冰红茶", "康师傅绿茶", "统一绿茶",
        "维他柠檬茶", "王老吉", "加多宝", "凉茶饮料", "茉莉蜜茶", "冰糖雪梨"
    ),
    "芝士" to listOf("奶酪", "芝士片", "奶酪片", "奶酪棒"),
    "大米" to listOf("袋装大米", "一袋大米", "整袋大米"),
    "面条" to listOf("挂面", "干面条", "面条挂面"),
    "麦片" to listOf("燕麦", "燕麦片", "早餐麦片", "即食燕麦"),
    "啤酒" to listOf(
        "精酿", "扎啤", "生啤", "白啤", "黑啤", "小麦啤", "果啤",
        "百威", "喜力", "嘉士伯", "科罗娜", "大乌苏", "青岛纯生", "珠江纯生",
        "雪花勇闯天涯", "勇闯天涯", "福佳白", "1664白啤", "健力士",
        "麒麟一番榨", "朝日超爽", "BUDWEISER", "HEINEKEN", "CARLSBERG", "CORONA"
    ),
    "芝麻" to listOf("黑芝麻", "白芝麻", "熟芝麻"),
    "纸巾" to listOf("抽纸", "抽取式纸巾"),
    "digital:标签纸" to printerLabelPaperNames,
    "home_daily:手套" to householdGloveNames,
    "抽纸盒" to listOf("盒装抽纸", "盒装纸巾", "纸巾盒", "抽纸盒装"),
    "白醋" to listOf("白米醋"),
    "groceries:食盐" to cookingSaltNames + "盐",
    "低筋粉" to listOf("低筋面粉", "蛋糕粉"),
    "锅盖" to listOf("玻璃锅盖", "炒锅锅盖"),
    "食品夹" to listOf("食物夹", "厨房夹", "面包夹"),
    "收纳架" to listOf("厨房收纳架", "桌面收纳架"),
    "保鲜" to listOf("保鲜膜", "保鲜袋", "保鲜卷", "保鲜袋子"),
    "香油" to listOf("芝麻香油", "芝麻油"),
    "花生油" to listOf("花生食用油"),
    "菜籽油" to listOf("菜籽食用油"),
    "玉米油" to listOf("玉米胚芽油", "玉米食用油"),
    "其他油" to listOf("食用油", "调和油"),
    "drinks:冰淇淋" to listOf("雪糕", "冰棒", "冰棍", "甜筒"),
    "柠檬" to listOf("鲜柠檬", "黄柠檬", "青柠檬"),
    "榴莲" to listOf("榴莲肉", "榴莲果肉"),
    "提子" to listOf("青提", "绿提", "红提", "青提子", "红提子"),
    "菠萝" to listOf("凤梨", "鲜菠萝"),
    "菠萝蜜" to listOf("波罗蜜", "木菠萝", "菠萝蜜果肉", "波罗蜜果肉"),
    "蘑菇" to listOf("白蘑菇", "口蘑", "双孢菇", "平菇", "杏鲍菇"),
    "fresh:新鲜鱼" to listOf("鲜鱼", "活鱼", "鱼肉", "鲈鱼", "草鱼", "鲫鱼", "鲤鱼", "黑鱼"),
    "groceries:其他用品" to listOf("其他用", "其他百货"),
    "番茄" to listOf("西红柿", "圣女果", "樱桃番茄"),
    "茄子" to listOf("长茄子", "圆茄子"),
    "卤菜" to listOf("卤味", "熟食卤菜", "卤菜熟食"),
    "青菜" to listOf("绿叶菜", "小青菜"),
    "辣椒" to listOf("青椒", "红椒", "小米椒", "菜椒"),
    "餐盘" to listOf("盘子", "饭盘", "托盘"),
    "碟子" to listOf("小碟", "小碟子", "蘸料碟"),
    "炉子" to listOf("燃气灶", "煤气灶", "卡式炉", "便携炉"),
    "刮勺" to listOf("刮刀", "硅胶刮刀", "烘焙刮刀"),
    "餐具" to listOf("筷子", "叉子", "勺子", "筷勺", "刀叉勺", "泡面碗", "方便面碗"),
    "睡裙" to listOf("睡眠裙", "睡觉裙"),
    "马甲" to listOf("背心马甲", "无袖马甲"),
    "睡衣" to listOf("睡衣套装", "家居睡衣", "睡衣裤"),
    "羽绒服" to listOf("羽绒外套", "长款羽绒服", "短款羽绒服"),
    "鞋子" to listOf("球鞋", "皮鞋", "凉鞋", "运动鞋", "板鞋", "帆布鞋", "休闲鞋"),
    "保护套" to listOf("避孕套", "安全套", "套套", "杜蕾斯", "冈本", "杰士邦", "名流", "倍力乐", "第六感", "诺丝"),
    "特殊用品" to listOf("成人用品", "情趣用品"),
    "API调用" to listOf("API", "API费用", "接口调用", "TOKEN", "TOKEN费用", "TOKEN支出", "TOKEN消费", "OPENAI API"),
    "果茶" to listOf("柠檬水", "水果茶", "鲜果茶"),
    "奶茶" to listOf("珍珠奶茶", "伯牙绝弦", "杨枝甘露", "椰果奶茶"),
    "咖啡" to listOf("拿铁", "美式咖啡", "生椰拿铁", "澳白", "馥芮白"),
    "汉堡" to listOf("鸡腿堡", "牛肉堡", "巨无霸", "麦香鸡"),
    "矿泉水" to listOf("纯净水", "饮用水", "农夫山泉", "怡宝"),
    "网课" to listOf("在线课程", "线上课程", "录播课", "直播课"),
    "教辅" to listOf("讲义", "数学讲义", "辅导讲义", "复习讲义", "课程讲义", "课堂讲义"),
    "视频会员" to listOf("腾讯视频", "爱奇艺", "优酷", "芒果TV", "哔哩哔哩会员", "B站会员", "NETFLIX"),
    "音乐会员" to listOf("SPOTIFY", "QQ音乐", "网易云音乐", "酷狗音乐", "APPLE MUSIC"),
    "subscriptions:图书订阅" to listOf(
        "听书会员", "有声书会员", "有声小说会员", "有声书订阅", "有声小说订阅",
        "网文订阅", "小说订阅", "起点币", "晋江币", "番茄小说会员", "网文付费",
        "电子书订阅", "微信读书会员", "微信读书无限卡", "掌阅会员", "KINDLE UNLIMITED"
    ),
    "subscriptions:域名" to listOf("域名注册", "域名续费", "域名购买", "域名转入", "域名托管"),
    "游戏月卡" to listOf("游戏通行证", "BATTLE PASS", "大小月卡", "游戏季票"),
    "云盘会员" to listOf("百度网盘", "夸克网盘", "阿里云盘", "迅雷会员", "ONEDRIVE", "ICLOUD"),
    "云服务器" to listOf("云主机", "VPS", "服务器续费", "阿里云服务器", "腾讯云服务器"),
    "软件订阅" to listOf(
        "APP订阅", "应用订阅", "软件续费", "软件会员", "WPS会员", "WPS订阅",
        "ADOBE订阅", "MICROSOFT 365", "NOTION会员", "OBSIDIAN会员", "印象笔记会员", "有道云笔记会员"
    ),
    "软件买断" to listOf(
        "软件买断", "买断软件", "购买软件", "软件购买", "永久授权", "买断版", "一次性授权",
        "APP买断", "应用买断", "TYPORA", "TYPORA授权", "TYPORA购买"
    ),
    "祝福红包" to listOf("生日红包", "节日红包", "祝福红包", "微信祝福红包"),
    "网约车" to listOf("滴滴", "曹操出行", "T3出行"),
    "出租车" to listOf("打车"),
    "地铁" to listOf("轻轨", "地铁票", "轨道交通"),
    "公交" to listOf("公交车", "公共汽车", "巴士"),
    "火车" to listOf("火车票", "列车票", "普速列车"),
    "travel:汽油费" to vehicleFuelNames,
    "travel:充电费" to vehicleChargingNames,
    "高铁" to listOf("高铁票", "动车票", "动车组"),
    "飞机" to listOf("飞机票", "机票", "航班票"),
    "客车" to listOf("客车票", "汽车票", "大巴票", "长途汽车"),
    "共享电车" to listOf("哈啰", "哈罗", "哈啰电单车", "哈啰助力车", "小遛", "小遛共享", "青桔", "青桔电单车", "青桔助力车"),
    "改签费" to listOf("改签手续费", "车票改签", "高铁改签", "火车改签", "飞机改签", "机票改签", "航班改签"),
    "退票费" to listOf("退票手续费", "退款手续费", "退款服务费", "高铁退票", "火车退票", "飞机退票", "机票退票", "航班退票"),
    "快递运费" to listOf(
        "运费", "快递", "快递费", "邮费", "寄件费", "寄件", "邮寄",
        "京东快递", "菜鸟快递", "德邦快递", "顺丰快递", "顺丰速运"
    ),
    "碳酸饮料" to listOf("可乐", "雪碧", "芬达"),
    "特殊服饰" to listOf("COS服", "洛丽塔", "汉服"),
    "报名费" to (listOf("CET4", "CET6", "四级报名", "六级报名", "雅思报名", "托福报名", "教师资格证", "教资报名",
        "教资面试", "教资笔试", "教师资格证面试", "教师资格证笔试") + examFeeNames),
    "空气净化" to listOf("空气净化器"),
    "电瓶" to listOf("蓄电池", "换电瓶", "电动车电瓶", "电瓶车电池", "电动车换电瓶"),
    "空气炸锅" to listOf("空气炸锅机"),
    "home_daily:锅" to conventionalPotNames,
    "home_daily:锅具" to cookwareNames,
    "home_daily:铲子" to namedSpatulas,
    "电煮锅" to listOf("电热锅", "多功能电煮锅", "多功能电热锅", "电火锅"),
    "高压锅" to listOf("压力锅", "电压力锅", "高压电饭锅"),
    "油烟机" to listOf("抽油烟机", "吸油烟机", "烟机"),
    "燃气灶" to listOf("煤气灶", "天然气灶", "燃气炉灶"),
    "热水器" to listOf("电热水器", "燃气热水器", "即热热水器"),
    "床垫" to listOf("乳胶床垫", "弹簧床垫", "床褥"),
    "衣柜" to listOf("衣橱", "储衣柜"),
    "桌子" to listOf("书桌", "餐桌", "办公桌", "学习桌", "饭桌"),
    "灯" to listOf("灯泡", "照明灯", "LED灯", "LED灯泡"),
    "电风扇" to listOf("风扇", "落地扇", "台扇", "循环扇"),
    "除螨仪" to listOf("除螨器", "除螨机", "床铺除螨"),
    "画" to listOf("挂画", "装饰画", "壁画", "墙画"),
    "烘干机" to listOf("干衣机", "衣物烘干机", "滚筒烘干机"),
    "铅笔" to listOf("自动铅", "自动铅笔", "机械铅笔"),
    "打印复印" to listOf("A4打印", "A4打印纸", "打印A4"),
    "手机膜" to listOf("钢化膜"),
    "电脑" to listOf("笔记本电脑", "台式电脑", "台式机", "电脑主机"),
    "health:药物" to medicineExpenseKeywords,
    "health:眼药水" to eyeDropExpenseKeywords,
    "pets:罐头" to petExpenseNames.getValue("罐头"),
    "pets:零食" to petExpenseNames.getValue("零食"),
    "pets:看病" to (listOf("宠物看病", "宠物医院") + petClinicalServiceNames),
    "pets:疫苗" to petExpenseNames.getValue("疫苗"),
    "pets:体检" to petExpenseNames.getValue("体检"),
    "pets:美容" to petExpenseNames.getValue("美容"),
    "外币兑换" to listOf("换汇", "兑换外币")
) + packagedSnackAliases.mapKeys { (label, _) -> "groceries:$label" } + digitalSubscriptionAliases + coverageAliases + serviceExpenseAliases + freshProduceAliases + goodsAuditAliases }

/** Keeps categories saved by older versions readable after leaf labels merge or rename. */
private const val LegacyWebReadingCategory = "multi:subscriptions:网文订阅"
private const val CurrentBookSubscriptionCategory = "multi:subscriptions:图书订阅"

private val legacyMultiExpenseItemIds: Map<String, String> = mapOf(
    "multi:groceries:纯牛奶" to "multi:drinks:牛奶",
    "multi:groceries:牛奶" to "multi:drinks:牛奶",
    "multi:groceries:豆奶" to "multi:drinks:豆奶",
    "multi:groceries:乳饮料" to "multi:drinks:乳饮料",
    "multi:groceries:啤酒" to "multi:drinks:啤酒",
    "multi:groceries:饮料" to "multi:drinks:瓶装饮料",
    "multi:groceries:冰淇淋" to "multi:drinks:冰淇淋",
    "multi:misc:快递保管费" to "multi:misc:快递保管",
    "multi:home_daily:洗面奶" to "multi:fashion:洗面奶",
    "multi:appliances:书桌" to "multi:appliances:桌子",
    "multi:appliances:餐桌" to "multi:appliances:桌子",
    "multi:appliances:灯泡" to "multi:appliances:灯",
    "multi:groceries:其他百货" to "multi:groceries:其他用品",
    "multi:groceries:其他用" to "multi:groceries:其他用品",
    "multi:groceries:抽纸" to "multi:home_daily:纸巾",
    "multi:home_daily:抽纸" to "multi:home_daily:纸巾",
    "multi:fashion:球鞋" to "multi:fashion:鞋子",
    "multi:fashion:皮鞋" to "multi:fashion:鞋子",
    "multi:fashion:凉鞋" to "multi:fashion:鞋子",
    "multi:travel:高铁票" to "multi:travel:高铁",
    "multi:travel:火车票" to "multi:travel:火车",
    "multi:travel:飞机票" to "multi:travel:飞机",
    "multi:travel:客车票" to "multi:travel:客车",
    "multi:travel:退款手续费" to "multi:travel:退票费",
    "multi:fresh:卤菜" to "multi:meals:卤菜",
    "multi:health:感冒药" to "multi:health:药物",
    "multi:health:胃药" to "multi:health:药物",
    "multi:health:退烧药" to "multi:health:药物",
    "multi:health:止咳药" to "multi:health:药物",
    "multi:subscriptions:GPT订阅" to "multi:subscriptions:AI订阅",
    LegacyWebReadingCategory to CurrentBookSubscriptionCategory
) + formerGroceryHomeLabels.associate { label -> "multi:groceries:$label" to "multi:home_daily:$label" }

/** Normalizes IDs written by older releases before they are compared or persisted again. */
fun canonicalMultiExpenseCategory(id: String): String = legacyMultiExpenseItemIds[id] ?: id

/** Use the current labels for saved rows without changing the underlying transaction. */
internal fun LedgerEntry.withCurrentMultiExpenseCategories(): LedgerEntry {
    val primary = canonicalMultiExpenseCategory(category)
    val multiPrimary = multiLevelCategory?.let(::canonicalMultiExpenseCategory)
    val mappedTags = multiLevelCategories.map(::canonicalMultiExpenseCategory)
    if (primary == category && multiPrimary == multiLevelCategory && mappedTags == multiLevelCategories) return this
    val multiTags = if (mappedTags == multiLevelCategories) mappedTags else mappedTags.distinct()
    return copy(category = primary, multiLevelCategory = multiPrimary, multiLevelCategories = multiTags)
}

/** Accept both storage generations and use the current hierarchy for every expense. */
internal fun LedgerEntry.withMultiExpenseTags(): LedgerEntry {
    if (type != EntryType.EXPENSE) return this
    val current = withCurrentMultiExpenseCategories()
    val stored = current.multiLevelCategories.filter(::isMultiExpenseCategory)
    val legacy = current.category.takeUnless(::isMultiExpenseCategory) ?: current.singleLevelCategory
    val primary = current.category.takeIf { isMultiExpenseCategory(it) && (stored.isEmpty() || it in stored) }
        ?: current.multiLevelCategory?.takeIf { isMultiExpenseCategory(it) && (stored.isEmpty() || it in stored) }
        ?: stored.firstOrNull()
        ?: singleCategoryToMultiExpense(legacy.orEmpty())
    val labels = (listOf(primary) + stored).distinct()
    if (current.category == primary && current.multiLevelCategory == primary && labels == current.multiLevelCategories) {
        return current
    }
    return current.copy(
        category = primary,
        singleLevelCategory = legacy,
        multiLevelCategory = primary,
        multiLevelCategories = labels
    )
}

val allMultiExpenseItems: List<MultiExpenseItem> by lazy {
    defaultMultiExpenseGroups.flatMap(MultiExpenseGroup::items)
}

fun multiExpenseGroupOf(id: String): MultiExpenseGroup? =
    defaultMultiExpenseGroups.firstOrNull { it.id == id }

fun multiExpenseItemOf(id: String): MultiExpenseItem? {
    val currentId = canonicalMultiExpenseCategory(id)
    return allMultiExpenseItems.firstOrNull { it.id == currentId }
}

fun multiExpenseGroupCategory(groupId: String): String = "multi-group:$groupId"

fun multiExpenseGroupIdOfCategory(value: String): String? =
    value.removePrefix("multi-group:").takeIf { value.startsWith("multi-group:") && multiExpenseGroupOf(it) != null }

fun isMultiExpenseGroupCategory(value: String): Boolean = multiExpenseGroupIdOfCategory(value) != null

fun isMultiExpenseCategory(value: String): Boolean = value.startsWith("multi:") || isMultiExpenseGroupCategory(value)

fun orderedMultiExpenseGroups(preferences: AppPreferences): List<MultiExpenseGroup> =
    applySavedOrder(defaultMultiExpenseGroups, preferences.multiExpenseGroupOrder) { it.id }

fun orderedMultiExpenseItems(group: MultiExpenseGroup, preferences: AppPreferences): List<MultiExpenseItem> {
    val savedOrder = preferences.multiExpenseItemOrder[group.id].orEmpty()
        .map(::canonicalMultiExpenseCategory)
    val savedItems = if (isLegacyDefaultMultiExpenseItemOrder(group, savedOrder)) {
        group.items
    } else {
        applySavedOrder(group.items, savedOrder) { it.id }
    }
    return when (group.id) {
        // A saved order from older releases must never put three-character
        // labels before two-character labels again. Kotlin's sort is stable,
        // so equal-length labels retain the user's/current sensible order.
        "meals" -> savedItems.sortedBy { it.label.length }
        // Old devices can persist the former taxonomy order. Re-apply the
        // short-to-long grouping after that order is restored, then keep the
        // catch-all as the final grocery choice.
        "groceries" -> savedItems.sortedBy { it.label.length }.let { sortedItems ->
            sortedItems.filterNot { it.label == "其他用品" } +
                sortedItems.filter { it.label == "其他用品" }
        }
        else -> savedItems
    }
}

/**
 * Early multi-level builds persisted the then-default meal order after a drag.
 * That obsolete default is visually indistinguishable from an untouched picker,
 * but it otherwise keeps overriding the newer short-to-long default forever.
 *
 * Only the two known historical defaults (plus untouched leaves appended by a
 * later build) are migrated. Any actual move changes this exact sequence and is
 * therefore preserved as a genuine user-defined order.
 */
private fun isLegacyDefaultMultiExpenseItemOrder(
    group: MultiExpenseGroup,
    savedOrder: List<String>
): Boolean {
    if (group.id != "meals" || savedOrder.isEmpty()) return false
    val currentIds = group.items.map(MultiExpenseItem::id)
    val normalizedSaved = savedOrder.distinct().filter { it in currentIds }
    return legacyDefaultMealLabelOrders.any { labels ->
        val legacyIds = labels.map { label -> "multi:meals:$label" }
        if (normalizedSaved.size < legacyIds.size || normalizedSaved.take(legacyIds.size) != legacyIds) {
            false
        } else {
            val appendedDefaults = currentIds.filterNot(legacyIds::contains)
            normalizedSaved.drop(legacyIds.size) == appendedDefaults.take(normalizedSaved.size - legacyIds.size)
        }
    }
}

private val legacyDefaultMealLabelOrders: List<List<String>> = listOf(
    listOf(
        "盖浇饭", "煲仔饭", "炒饭", "寿司",
        "汤面", "拌面", "炒面", "米粉", "螺蛳粉", "酸辣粉", "花甲粉",
        "麻辣烫", "炸鸡", "烧烤", "炸串",
        "汉堡", "披萨", "意面", "薯条",
        "饺子", "馄饨", "包子", "馒头", "小笼包", "其他餐食"
    ),
    listOf(
        "煲仔饭", "盖浇饭", "炒饭", "寿司",
        "汤面", "拌面", "炒面", "米粉", "螺蛳粉", "酸辣粉", "花甲粉",
        "麻辣烫", "炸鸡", "烧烤", "炸串",
        "汉堡", "披萨", "意面", "薯条",
        "饺子", "馄饨", "包子", "馒头", "小笼包", "其他餐食"
    ),
    listOf(
        "盖浇饭", "煲仔饭", "炒饭", "寿司",
        "汤面", "拌面", "炒面", "米粉", "凉皮", "螺蛳粉", "酸辣粉", "花甲粉",
        "麻辣烫", "炸鸡", "烧烤", "炸串",
        "汉堡", "披萨", "意面", "薯条",
        "饺子", "馄饨", "包子", "馒头", "小笼包", "关东煮",
        "烤冷面", "卷馍", "手抓饼", "鸡蛋饼", "切饼", "烧饼", "其他餐食"
    ),
    listOf(
        "煲仔饭", "盖浇饭", "炒饭", "寿司",
        "汤面", "拌面", "炒面", "米粉", "凉皮", "螺蛳粉", "酸辣粉", "花甲粉",
        "麻辣烫", "炸鸡", "烧烤", "炸串",
        "汉堡", "披萨", "意面", "薯条",
        "饺子", "馄饨", "包子", "馒头", "小笼包", "关东煮",
        "烤冷面", "卷馍", "手抓饼", "鸡蛋饼", "切饼", "烧饼", "其他餐食"
    )
)

private fun <T> applySavedOrder(source: List<T>, saved: List<String>, key: (T) -> String): List<T> {
    if (saved.isEmpty()) return source
    val byKey = source.associateBy(key)
    return buildList {
        saved.distinct().forEach { byKey[it]?.let(::add) }
        source.forEach { item -> if (none { key(it) == key(item) }) add(item) }
    }
}

/**
 * Returns every explicitly mentioned leaf, most-specific match first.
 * One leaf is returned only once even when both its label and an alias match.
 */
fun classifyMultiExpenseLeaves(text: String): List<String> {
    val normalized = text.trim().uppercase()
    if (normalized.isBlank()) return emptyList()
    // Shipping is the paid service. Do not additionally tag the transported
    // product (for example, "冰箱运费" must not also become "冰箱").
    if (normalized.isParcelLockerStorageExpense()) return listOf("multi:misc:快递保管")
    if (normalized.withoutSpecializedFreightFees().looksLikeExpressShippingCharge()) return listOf("multi:misc:快递运费")
    if (isBareMedicinePurchase(normalized)) return listOf("multi:health:药物")
    if (normalized.isGameBuyoutExpense()) return listOf("multi:entertainment:买断游戏")
    val preparedDish = normalized.looksLikePreparedDish()
    val packagedTeaDrink = normalized.looksLikePackagedTeaDrink()
    val knownPackagedTeaDrink = normalized.looksLikeKnownPackagedTeaDrink()
    val specificLampLeaf = normalized.looksLikeSpecificLampLeaf()
    val handicraft = normalized.isHandicraftExpense()
    val meatSearch = normalized.withoutPackagedChickenWings()
    val freshMeatSearch = meatSearch.withoutPreparedAuditMeat()
    val cookedChickenSearch = meatSearch.withoutExplicitRawPoultry()
    return allMultiExpenseItems.asSequence()
        .filterNot { item ->
            (preparedDish && item.isRawIngredientLeaf()) ||
                (item.id == "multi:drinks:瓶装饮料" && normalized.prefersSpecificDrinkLeaf() && !knownPackagedTeaDrink) ||
                (item.id == "multi:drinks:矿泉水" && packagedTeaDrink) ||
                (item.id == "multi:drinks:柠檬茶" && knownPackagedTeaDrink) ||
                // “柠檬茶” describes a prepared drink, not a purchase of
                // fresh lemons, so it must not receive a produce tag as well.
                (item.id == "multi:fresh:柠檬" && normalized.contains("柠檬茶")) ||
                // A strap may mention the device it belongs to ("手表表带" or
                // "手环带"); the accessory is still the concrete purchase.
                (item.id in setOf("multi:digital:手表", "multi:digital:手环") && normalized.contains("表带")) ||
                (item.id == "multi:appliances:灯" && specificLampLeaf) ||
                (item.id == "multi:entertainment:手工" && !handicraft)
        }
        .flatMap { item ->
            val unshadowed = phrasesShadowingLeaf[item.id]?.fold(normalized) { text, phrase ->
                text.replace(phrase, " ")
            } ?: normalized
            val searchable = when (item.id) {
                "multi:subscriptions:AI订阅" -> unshadowed.replace(relayApiCharge, " ")
                "multi:travel:充电费" -> unshadowed.withoutNonVehicleCharging()
                "multi:study:报名费" -> unshadowed.withoutNonFeeTeacherExamStages()
                "multi:health:药物", "multi:health:眼药水" -> unshadowed.withoutPetMedicineItems()
                "multi:misc:快递运费" -> unshadowed.withoutSpecializedFreightFees()
                "multi:groceries:魔芋零食" -> unshadowed.withoutKonjacTripeVariant()
                "multi:fresh:排骨", "multi:fresh:鲜鸡腿", "multi:fresh:鲜鸡翅" -> freshMeatSearch
                "multi:meals:炸鸡", "multi:meals:烧烤" -> cookedChickenSearch
                else -> freshProduceShadowing[item.id]?.fold(unshadowed) { text, phrase ->
                    text.replace(phrase, " ")
                } ?: unshadowed
            }
            sequenceOf(item.label).plus(item.keywords.asSequence())
                .filter { it.isNotBlank() }
                .filter { keyword ->
                    when {
                        item.id == "multi:meals:大馍" && keyword == "大膜" -> largeBunTypo.matches(searchable)
                        item.id == "multi:home_daily:锅" && keyword == "锅" -> searchable.isBarePotPurchase()
                        item.id == "multi:groceries:食盐" && keyword == "盐" -> searchable.containsStandaloneSalt()
                        item.id == "multi:groceries:鸡翅" && keyword == item.label -> meatSearch != normalized
                        item.id == "multi:groceries:鸡爪" && keyword == item.label -> searchable.hasSnackChickenClaws()
                        item.id == "multi:drinks:茶" && keyword == "茶" -> searchable.isStandaloneFoodName(keyword)
                        item.id == "multi:meals:粥" && keyword == "粥" -> searchable.isStandaloneFoodName(keyword)
                        item.groupId == "fresh" && item.label in freshProduceLabels -> searchable.containsFreshProduceKeyword(keyword)
                        item.groupId == "pets" && item.label in petExpenseNames && keyword == item.label ->
                            petExpenseNames.getValue(item.label).any(searchable::containsMultiKeyword)
                        item.id == "multi:digital:标签纸" && keyword == item.label ->
                            printerLabelPaperNames.any(searchable::containsMultiKeyword)
                        item.id == "multi:home_daily:手套" && keyword == item.label ->
                            householdGloveNames.any(searchable::containsMultiKeyword)
                        item.id == "multi:groceries:米粉" && keyword == item.label ->
                            packedRiceNoodleNames.any(searchable::containsMultiKeyword)
                        else -> searchable.containsMultiKeyword(keyword)
                    }
                }
                .map { keyword -> item.id to keyword.length }
        }
        .groupBy({ it.first }, { it.second })
        .map { (id, lengths) -> id to lengths.maxOrNull().orEmptyLength() }
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        .map { it.first }
}

/** Only mask the qualified occurrence, so independent items in the same title survive. */
private val largeBunTypo = Regex("""^(?:买(?:了)?\s*)?大膜(?:\s*(?:[一二两三四五六七八九十0-9]+[个只块斤袋]|[¥￥]?[0-9]+(?:\.[0-9]+)?元?))?$""")
private val relayApiCharge = Regex("""CHAT\s*GPT\s*中转站?\s*API(?![A-Z0-9])""")

private val phrasesShadowingLeaf = mapOf(
    "multi:groceries:淀粉" to listOf("淀粉肠"),
    "multi:groceries:方便面" to listOf("泡面碗", "方便面碗"),
    "multi:meals:馒头" to listOf("大馒头"),
    "multi:meals:饺子" to frozenDumplingNames,
    "multi:home_daily:锅" to preparedPotDishes + listOf("铁锅盖", "铁锅铲"),
    "multi:home_daily:铲子" to listOf("锅铲套装"),
    "multi:appliances:电瓶" to listOf("电瓶车充电"),
    "multi:digital:车充" to vehicleChargingNames,
    "multi:housing:电费" to listOf("充电电费", "充电费", "充电桩电费"),
    "multi:fresh:猪肉" to listOf("猪肉纸", "猪肉脯", "猪肉干", "猪肉片脯", "猪肉松"),
    "multi:fresh:牛肉" to listOf("牛肉纸", "牛肉干", "牛肉脯", "风干牛肉", "灯影牛肉", "牛肉粒"),
    "multi:digital:手机" to (listOf(
        "手机支架", "手机架", "手机三脚架", "手机底座", "手机座", "手机托座", "手机充电底座", "手机停靠座",
        "手机充电头", "手机充电器", "手机电源适配器", "手机充电适配器"
    ) + deviceRepairNames),
    "multi:study:黑板" to listOf("黑板擦", "黑板刷"),
    "multi:study:粉笔" to (listOf("粉笔擦", "粉笔公考", "粉笔职教", "粉笔会员", "粉笔网课", "粉笔课程", "粉笔套") + chalkHolderNames),
    "multi:home_daily:保护套" to chalkHolderNames,
    "multi:home_daily:胶带" to stationeryTapeNames,
    "multi:appliances:床" to bedDeskNames,
    "multi:appliances:桌子" to bedDeskNames,
    "multi:fashion:内衣" to (underwearLaundryNames + listOf("保暖内衣上衣")),
    "multi:fashion:内裤" to underwearLaundryNames,
    "multi:fashion:鞋子" to (shoelaceNames + insoleNames),
    "multi:fashion:背包" to canvasBagNames,
    "multi:home_daily:纸巾" to (wetToiletPaperNames + listOf("湿厕纸", "厨房纸巾", "纸巾盒", "抽取式纸巾盒")),
    "multi:home_daily:湿巾" to (wetToiletPaperNames + listOf("湿厕纸")),
    "multi:health:疫苗" to petExpenseNames.getValue("疫苗"),
    "multi:health:体检" to petExpenseNames.getValue("体检"),
    "multi:fashion:美容" to petExpenseNames.getValue("美容"),
    "multi:groceries:罐头" to petExpenseNames.getValue("罐头"),
    "multi:study:标签纸" to printerLabelPaperNames,
    "multi:fashion:手套" to householdGloveNames,
    "multi:meals:米粉" to packedRiceNoodleNames,
    "multi:digital:电脑" to (writingTabletNames + bedDeskNames + deviceRepairNames),
    "multi:digital:平板" to writingTabletNames,
    "multi:appliances:画" to (writingTabletNames + listOf("钻石画", "数字油画")),
    "multi:study:小说" to listOf("小说订阅", "番茄小说会员", "有声小说订阅", "有声小说会员"),
    "multi:study:网课" to listOf("网课会员"),
    "multi:subscriptions:AI订阅" to listOf(
        "CHATGPT API", "OPENAI API", "CLAUDE API", "GEMINI API", "DEEPSEEK API", "KIMI API"
    ),
    "multi:travel:地图" to listOf("知识地图", "高德地图打车", "百度地图打车", "腾讯地图打车")
) + packagedSnackShadowing + coverageShadowing + serviceExpenseShadowing + goodsAuditShadowing

private fun Int?.orEmptyLength(): Int = this ?: 0

/** Keeps the generic bottled-drink leaf from shadowing an existing precise drink or milk leaf. */
private fun String.prefersSpecificDrinkLeaf(): Boolean = listOf(
    "奶茶", "果茶", "咖啡", "矿泉水", "牛奶", "鲜奶", "乳饮料", "豆奶", "酸奶", "果汁", "柠檬茶",
    "碳酸饮料", "功能饮料", "气泡水", "椰子水", "啤酒", "可乐", "雪碧", "芬达"
).any(::contains)

/** A water brand in a bottled-tea title describes the maker, not mineral water. */
private fun String.looksLikePackagedTeaDrink(): Boolean = listOf(
    "冰红茶", "绿茶", "乌龙茶", "茉莉茶", "凉茶", "东方树叶", "茶PI", "茶Π", "茶π",
    "茶派", "燃茶", "冰糖雪梨"
).any(::contains)

/** Explicit retail brands/products win over the same flavour served by a tea shop. */
private fun String.looksLikeKnownPackagedTeaDrink(): Boolean = listOf(
    "维他柠檬茶", "康师傅冰红茶", "统一冰红茶", "康师傅绿茶", "统一绿茶",
    "东方树叶", "三得利乌龙茶", "伊藤园绿茶", "茶里王", "燃茶", "茶派",
    "茶PI", "茶Π", "茶π", "王老吉", "加多宝", "茉莉蜜茶", "冰糖雪梨"
).any(::contains)

/** A generic light must not duplicate the dedicated table-lamp or repair leaves. */
private fun String.looksLikeSpecificLampLeaf(): Boolean =
    contains("台灯") || contains("灯具维修")

private fun String.looksLikeExpressShippingCharge(): Boolean =
    listOf(
        "运费", "快递", "快递费", "邮费", "寄件费", "寄件", "邮寄",
        "京东快递", "菜鸟快递", "德邦快递", "顺丰快递", "顺丰速运"
    ).any(::contains)

/** Returns a stable `multi:` id and covers every leaf label supplied by the taxonomy. */
fun classifyMultiExpense(text: String): String? {
    val normalized = text.trim().uppercase()
    if (normalized.isBlank()) return null
    if (bareMealMarker(normalized) != null) return multiExpenseGroupCategory("meals")
    classifyMultiExpenseLeaves(text).firstOrNull()?.let { return it }

    if (normalized.looksLikePreparedDish()) return multiExpenseGroupCategory("meals")

    classifyMultiExpenseGroup(normalized)?.let { return multiExpenseGroupCategory(it) }

    val fallback = when (EntryClassifier.classifyExpense(text)) {
        "meal" -> "multi:meals:其他餐食"
        "drink", "cake", "bread" -> "multi:drinks:其他饮品"
        "snack", "junk_food" -> multiExpenseGroupCategory("groceries")
        "grain", "seasoning", "shopping" -> "multi:groceries:其他用品"
        "fruit" -> "multi:fresh:其他生鲜"
        "household", "daily", "tissue", "tools", "kitchenware", "tableware", "mending", "r18" -> "multi:home_daily:其他用品"
        "appliance" -> "multi:appliances:其他家电"
        "furniture" -> "multi:appliances:其他家具"
        "clothing", "hat", "shoes", "accessories", "skincare", "makeup", "haircut" -> "multi:fashion:特殊服饰"
        "transport", "express", "travel", "souvenir" -> "multi:travel:其他旅费"
        "digital", "digital_accessory", "consumables", "mobile" -> "multi:digital:其他配件"
        "medical", "health_supplement", "fitness" -> "multi:health:其他医疗"
        "housing", "utilities", "agency_fee" -> "multi:housing:其他居住"
        "red_packet" -> "multi:social:其他社交"
        "fun", "lottery" -> "multi:entertainment:其他娱乐"
        "study", "stationery", "exam_registration" -> "multi:study:其他文具"
        "transaction_fee" -> "multi:finance:银行手续费"
        "membership", "token", "vpn" -> "multi:subscriptions:其他订阅"
        else -> null
    }
    return fallback?.takeIf { multiExpenseItemOf(it) != null || isMultiExpenseGroupCategory(it) }
}

fun classifyMultiExpenseGroup(text: String): String? {
    val normalized = text.trim().uppercase()
    if (normalized.isBlank()) return null
    val groupKeywords = linkedMapOf(
        "meals" to listOf(
            "餐厅", "饭店", "饭馆", "食堂", "外卖", "小吃店", "烧烤店", "火锅店",
            "老乡鸡", "乡村基", "大米先生", "真功夫", "肯德基", "麦当劳", "华莱士", "塔斯汀"
        ),
        "drinks" to listOf(
            "奶茶店", "茶饮", "咖啡店", "甜品店", "蜜雪冰城", "古茗", "瑞幸", "星巴克",
            "喜茶", "霸王茶姬", "茶百道", "沪上阿姨", "书亦烧仙草", "甜啦啦"
        ),
        "groceries" to listOf("超市", "便利店", "百货", "杂货店", "小卖部", "生活馆"),
        "fresh" to listOf("买菜", "生鲜水果", "生鲜肉菜", "菜市场", "农贸市场", "生鲜店", "水果店", "肉铺"),
        "home_daily" to listOf("日用品", "家居用品", "五金店"),
        "appliances" to listOf("家电城", "家具城", "宜家"),
        "fashion" to listOf("服装店", "鞋店", "美妆店", "理发店", "美容院"),
        "travel" to listOf("火车站", "机场", "汽车站", "酒店", "民宿", "旅行社"),
        "digital" to listOf("数码店", "手机店", "电脑城", "营业厅"),
        "health" to listOf("医院", "诊所", "药店", "体检中心", "健身房"),
        "housing" to listOf("房东", "物业", "供电", "燃气公司", "自来水"),
        "social" to listOf("随礼", "份子钱", "礼金"),
        "entertainment" to listOf("电影院", "KTV", "网吧", "电玩城", "游乐园"),
        "study" to listOf("学校", "书店", "文具店", "培训机构", "驾校"),
        "pets" to listOf("宠物店", "宠物医院"),
        "finance" to listOf("保险公司", "银行手续费", "证券"),
        "subscriptions" to listOf("订阅", "会员续费", "云服务")
    )
    return groupKeywords.entries.firstOrNull { (_, words) -> words.any(normalized::contains) }?.key
}

/**
 * High-confidence category used by automatic repair and place-aware entry creation.
 * A concrete product always wins; otherwise the known place type supplies a broad
 * first-level category and merchant keywords are used as the final precise fallback.
 */
fun classifyMultiExpenseForPlace(text: String, kind: PlaceKind?): String? {
    classifyMultiExpenseLeaves(text).firstOrNull()?.let { return it }
    when (kind) {
        PlaceKind.RESTAURANT -> return multiExpenseGroupCategory("meals")
        PlaceKind.TEA_DRINK -> return multiExpenseGroupCategory("drinks")
        PlaceKind.SUPERMARKET -> return multiExpenseGroupCategory("groceries")
        PlaceKind.BAKERY -> return multiExpenseGroupCategory("drinks")
        PlaceKind.OTHER, null -> Unit
    }
    return classifyMultiExpenseGroup(text)?.let(::multiExpenseGroupCategory)
}

private val rawIngredientLeafLabels = setOf(
    "大米", "面条", "芝士", "番茄", "茄子", "青菜", "辣椒", "白菜", "生菜", "油麦菜",
    "空心菜", "芹菜", "韭菜", "香菇", "蘑菇", "金针菇", "根茎蔬菜", "猪肉", "牛肉", "羊肉",
    "猪五花", "牛腩", "羊排", "鸡胸肉", "鸭腿", "新鲜鱼", "鸡蛋"
)

private fun MultiExpenseItem.isRawIngredientLeaf(): Boolean =
    (groupId == "fresh" && label in additionalVegetableAliases) ||
        ((groupId == "fresh" || groupId == "groceries") && label in rawIngredientLeafLabels)

/** Prevents ingredient words inside a cooked dish from taking over the meal category. */
private fun String.looksLikePreparedDish(): Boolean = listOf(
    "辣椒炒肉", "青椒肉丝", "番茄炒蛋", "西红柿炒蛋", "牛肉面", "鸡蛋面", "番茄面",
    "炒肉", "炒蛋", "炒饭", "炒面", "炒菜", "盖浇饭", "盖饭", "红烧", "黄焖",
    "水煮", "清蒸", "凉拌", "炖肉", "烤肉", "烧肉", "烤鱼", "酸菜鱼", "酸汤鱼", "汤面", "拌面", "锅贴", "麻辣拌", "麻辣香锅"
).any(::contains) || dumplingNames.any(::contains) || wontonNames.any(::contains) ||
    toothpickDishNames.any(::contains) || looksLikePreparedProduce() || looksLikePreparedAuditMeat()

private val legacyExpenseLeafEquivalents = mapOf(
    "cake" to "multi:drinks:蛋糕",
    "bread" to "multi:drinks:面包",
    "souvenir" to "multi:travel:纪念品",
    "hat" to "multi:fashion:帽子",
    "shoes" to "multi:fashion:鞋子",
    "tableware" to "multi:home_daily:餐具",
    "tissue" to "multi:home_daily:纸巾",
    "mobile" to "multi:digital:话费",
    "express" to "multi:misc:快递运费",
    "haircut" to "multi:fashion:理发",
    "lottery" to "multi:entertainment:彩票",
    "laundry" to "multi:fashion:衣物洗护",
    "health_supplement" to "multi:health:保健品",
    "exam_registration" to "multi:study:报名费"
)

/** Carry forward the explicit legacy label, falling back to its parent when it has no equivalent leaf. */
fun singleCategoryToMultiExpense(category: String): String {
    legacyExpenseLeafEquivalents[category]?.let { return it }
    return multiExpenseGroupCategory(when (category) {
        "food", "meal" -> "meals"
        "drink" -> "drinks"
        "fruit" -> "fresh"
        "grain", "seasoning", "snack", "junk_food", "shopping", "consumables" -> "groceries"
        "household", "daily", "tools", "kitchenware", "mending", "r18", "shower" ->
            "home_daily"
        "appliance", "furniture" -> "appliances"
        "clothing", "skincare", "makeup", "accessories" ->
            "fashion"
        "transport", "travel" -> "travel"
        "digital", "digital_accessory" -> "digital"
        "medical", "health", "medicine", "supplement", "fitness" -> "health"
        "housing", "rent", "utilities", "agency_fee" -> "housing"
        "red_packet", "gift", "social" -> "social"
        "fun", "entertainment" -> "entertainment"
        "study", "stationery" -> "study"
        "pet" -> "pets"
        "transaction_fee", "fee", "finance", "insurance" -> "finance"
        "membership", "token", "vpn", "subscription" -> "subscriptions"
        else -> "misc"
    })
}

private fun String.containsMultiKeyword(keyword: String): Boolean {
    val target = keyword.trim().uppercase()
    if (target.isBlank()) return false
    if (target.any { it.code > 127 }) return contains(target)
    return Regex("(^|[^A-Z0-9])${Regex.escape(target)}([^A-Z0-9]|$)").containsMatchIn(this)
}
