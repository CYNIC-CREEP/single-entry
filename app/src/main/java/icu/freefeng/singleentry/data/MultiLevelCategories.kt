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
        MultiExpenseItem(id, label, multiExpenseAliases["$id:$label"] ?: multiExpenseAliases[label].orEmpty())
    } }
}

private fun section(vararg labels: String): List<String> = labels.toList()

private fun orderMultiExpenseLabels(groupId: String, labels: List<String>): List<String> {
    val stableLengthOrder = labels.sortedBy(String::length)
    val pinned = when (groupId) {
        "subscriptions" -> listOf("GPT订阅", "API调用")
        "travel" -> listOf("地铁", "公交", "火车", "高铁", "飞机", "客车")
        else -> return stableLengthOrder
    }
    return pinned.mapNotNull { label -> labels.firstOrNull { it == label } } +
        stableLengthOrder.filterNot { it in pinned }
}

val defaultMultiExpenseGroups: List<MultiExpenseGroup> = listOf(
    MultiExpenseGroup("meals", "正餐主食", "meal", listOf(
        section("盖浇饭", "煲仔饭", "炒饭", "寿司"),
        section("汤面", "拌面", "炒面", "米粉", "凉皮", "螺蛳粉", "酸辣粉", "花甲粉"),
        section("麻辣烫", "炸鸡", "烧烤", "炸串"),
        section("汉堡", "披萨", "意面", "薯条"),
        section("饺子", "馄饨", "包子", "馒头", "小笼包", "关东煮"),
        section("烤冷面", "卷馍", "手抓饼", "鸡蛋饼", "切饼", "烧饼", "其他餐食")
    )),
    MultiExpenseGroup("drinks", "饮品甜品", "drink", listOf(
        section("奶茶", "果茶", "咖啡", "果汁", "酸奶", "柠檬茶"),
        section("碳酸饮料", "功能饮料", "矿泉水", "气泡水", "椰子水"),
        section("蛋糕", "面包", "饼干", "马卡龙", "泡芙", "冰淇淋", "其他饮品")
    )),
    MultiExpenseGroup("groceries", "日用百货", "cart", listOf(
        section("纯牛奶", "牛奶", "豆奶", "乳饮料", "芝士"),
        section("大米", "面条", "麦片"),
        section("薯片", "巧克力", "辣条", "糖果", "坚果", "芝麻"),
        section("方便面", "米线", "米粉", "自热锅", "罐头", "火腿肠", "午餐肉"),
        section("速冻水饺", "冷冻披萨", "冰淇淋", "汤圆"),
        section("纸巾", "抽纸盒", "洗脸巾", "卫生巾", "湿巾", "垃圾袋", "洗洁精", "保鲜"),
        section("食盐", "白糖", "红糖", "黄糖", "白醋", "陈醋", "蚝油", "料酒", "淀粉"),
        section("香油", "酱油", "花生油", "菜籽油", "玉米油", "其他油", "辣椒油", "花椒", "八角", "香叶", "桂皮"),
        section("酵母粉", "泡打粉", "低筋粉", "黄油", "奶油", "可可粉", "抹茶粉", "其他调料"),
        section("锅盖", "食品夹", "收纳架", "其他百货")
    )),
    MultiExpenseGroup("fresh", "生鲜水果", "fresh", listOf(
        section("苹果", "香蕉", "西瓜", "葡萄", "芒果", "草莓", "桃子", "橘子", "梨子", "柠檬", "榴莲", "哈密瓜", "火龙果", "猕猴桃"),
        section("猪肉", "牛肉", "羊肉", "猪五花", "牛腩", "羊排", "鸡胸肉", "鸭腿"),
        section("新鲜鱼", "鲜虾", "螃蟹", "贝类"),
        section("白菜", "生菜", "青菜", "番茄", "茄子", "辣椒", "油麦菜", "空心菜", "芹菜", "韭菜"),
        section("香菇", "金针菇", "豆腐", "腐竹", "千张", "鸡蛋", "卤菜", "其他生鲜")
    )),
    MultiExpenseGroup("home_daily", "家居日用", "home", listOf(
        section("洗发水", "沐浴露", "牙膏", "牙刷", "漱口水"),
        section("护发素", "发膜", "洗手液", "洗面奶", "卸妆水"),
        section("洗衣液", "柔顺剂", "消毒液", "洗衣凝珠", "肥皂", "香皂", "衣领净"),
        section("卷纸", "纸巾", "厨房纸", "湿巾"),
        section("炒锅", "汤锅", "保温杯", "玻璃杯", "马克杯"),
        section("餐盘", "碟子", "餐具"),
        section("菜刀", "砧板", "铲子", "汤勺", "漏勺", "刮勺", "削皮刀"),
        section("炉子"),
        section("拖把", "扫帚", "簸箕", "抹布", "钢丝球", "马桶刷"),
        section("收纳盒", "收纳箱", "衣架", "晾衣架", "挂钩"),
        section("螺丝刀", "扳手", "胶带", "剪刀", "美工刀", "手套"),
        section("针线盒", "纽扣", "保护套", "特殊用品", "其他用品", "其他工具")
    )),
    MultiExpenseGroup("appliances", "家电家具", "appliance", listOf(
        section("冰箱", "洗衣机", "电视机", "空调", "热水器"),
        section("电饭煲", "微波炉", "烤箱", "豆浆机", "破壁机"),
        section("吸尘器", "扫地机", "加湿器", "空气净化"),
        section("床", "床垫", "衣柜", "书桌", "餐桌", "沙发"),
        section("鞋柜", "置物架", "书架", "电视柜"),
        section("台灯", "插排", "灯泡", "插座", "其他家具", "其他家电")
    )),
    MultiExpenseGroup("fashion", "穿衣打扮", "fashion", listOf(
        section("外套", "毛衣", "罩衫", "马甲", "T恤", "衬衫", "卫衣", "风衣", "羽绒服"),
        section("裤子", "裙子", "睡裙", "睡衣", "鞋子", "拖鞋"),
        section("袜子", "内裤", "秋裤", "打底裤"),
        section("背包", "帽子", "皮带", "围巾", "手套"),
        section("洗面奶", "水乳", "面霜", "眼霜", "精华"),
        section("粉底液", "口红", "香水", "眼影"),
        section("理发", "美甲", "美容", "烫染", "特殊服饰")
    )),
    MultiExpenseGroup("travel", "出行旅游", "travel", listOf(
        section("地铁", "公交", "火车", "高铁", "飞机", "客车", "船票"),
        section("出租车", "网约车", "租车费", "渡轮"),
        section("公交卡", "地铁卡", "共享单车", "共享电车"),
        section("汽油费", "充电费", "洗车费", "停车费"),
        section("过路费", "ETC", "年检费", "修车费", "车保养"),
        section("改签费", "退票费"),
        section("酒店", "民宿", "青旅"),
        section("门票", "缆车", "游乐园票", "水上乐园"),
        section("纪念品", "特产", "免税品", "旅游团费", "其他旅费")
    )),
    MultiExpenseGroup("digital", "数码通讯", "digital", listOf(
        section("手机", "平板", "电脑", "手表", "手环", "相机", "摄像机"),
        section("充电器", "数据线", "耳机", "充电宝", "无线充"),
        section("手机壳", "平板壳", "手机膜", "电脑膜", "散热背夹"),
        section("键盘", "鼠标", "鼠标垫", "显示器"),
        section("蓝牙音箱", "麦克风", "声卡"),
        section("硬盘", "U盘", "TF卡", "读卡器", "移动硬盘", "U盘套"),
        section("墨盒", "硒鼓", "A4纸", "相纸", "标签纸", "打印头"),
        section("手机支架", "平板支架", "电脑支架", "车充", "扩展坞"),
        section("话费", "流量", "宽带", "路由器", "网线"),
        section("VR设备", "云台", "其他配件")
    )),
    MultiExpenseGroup("health", "医疗健康", "health", listOf(
        section("挂号", "诊疗费", "体检", "疫苗", "牙科"),
        section("感冒药", "胃药", "退烧药", "止咳药", "眼药水"),
        section("创可贴", "碘伏", "绷带", "口罩", "棉签"),
        section("保健品", "钙片", "维生素", "鱼油", "蛋白粉"),
        section("推拿", "针灸", "拔罐", "理疗", "按摩"),
        section("健身卡", "私教费", "瑜伽垫", "哑铃", "其他医疗")
    )),
    MultiExpenseGroup("housing", "居住物业", "housing", listOf(
        section("房租", "房贷", "水费", "电费", "燃气费"),
        section("暖气费", "物业费", "垃圾清运"),
        section("换锁", "修水管", "灯具维修", "疏通", "开锁"),
        section("窗帘", "窗纱", "地毯", "门禁卡", "其他居住")
    )),
    MultiExpenseGroup("social", "人情往来", "gift", listOf(
        section("压岁钱", "随礼", "份子钱", "慰问金"),
        section("请客吃饭", "家庭聚餐", "朋友聚餐", "团建"),
        section("婚宴", "寿宴", "满月酒", "升学宴"),
        section("生日礼物", "结婚礼物", "伴手礼", "鲜花"),
        section("其他社交", "祝福红包")
    )),
    MultiExpenseGroup("entertainment", "娱乐休闲", "fun", listOf(
        section("电影票", "演出票", "演唱会", "话剧"),
        section("KTV", "桌游", "密室逃脱", "剧本杀"),
        section("电玩城", "网吧", "棋牌室", "台球室"),
        section("彩票", "双色球", "大乐透"),
        section("手游", "端游", "买断游戏", "卡带"),
        section("动漫周边", "手办", "模型", "拼装", "其他娱乐")
    )),
    MultiExpenseGroup("study", "学习文具", "study", listOf(
        section("签字笔", "圆珠笔", "铅笔", "钢笔"),
        section("橡皮", "修正带", "尺子", "圆规", "量角器"),
        section("笔记本", "草稿本", "活页本", "单词本", "手账本"),
        section("文件夹", "文件袋", "档案盒", "票据夹"),
        section("标签纸", "便利贴", "荧光笔"),
        section("订书机", "订书钉", "回形针", "长尾夹"),
        section("透明胶", "双面胶", "美纹纸", "胶水"),
        section("教科书", "课外书", "小说", "漫画", "杂志"),
        section("考研资料", "考公资料", "教辅", "试卷"),
        section("网课", "培训班", "驾校", "兴趣班"),
        section("报名费", "资料费", "指导费", "打印复印", "装订", "其他文具")
    )),
    MultiExpenseGroup("pets", "宠物生活", "pet", listOf(
        section("宠物"),
        section("猫粮", "狗粮", "罐头", "零食", "羊奶粉"),
        section("猫砂", "猫抓板", "狗绳", "宠物窝", "尿垫"),
        section("宠物玩具", "咬胶", "逗猫棒", "飞盘"),
        section("疫苗", "驱虫", "绝育", "看病", "体检"),
        section("宠物洗澡", "美容", "特殊费用")
    )),
    MultiExpenseGroup("finance", "金融保险", "finance", listOf(
        section("保险费", "车险", "寿险", "医疗险", "意外险"),
        section("股票", "基金", "虚拟货币", "理财"),
        section("银行手续费", "外币兑换", "其他财务")
    )),
    MultiExpenseGroup("subscriptions", "数字订阅", "subscription", listOf(
        section("GPT订阅", "API调用", "其他会员"),
        section("视频会员", "音乐会员", "网文订阅", "游戏月卡"),
        section("云盘会员", "云服务器", "软件订阅"),
        section("软件买断", "其他订阅")
    )),
    MultiExpenseGroup("misc", "其他杂项", "misc", listOf(
        section("快递运费"),
        section("数字藏品", "加密资产"),
        section("捐款", "水滴筹", "慈善"),
        section("罚款", "滞纳金", "赔偿"),
        section("备用金", "备忘支出", "漏记补录")
    ))
)

private val multiExpenseAliases: Map<String, List<String>> by lazy { mapOf(
    "盖浇饭" to listOf("猪脚饭", "隆江猪脚饭", "黄焖鸡", "黄焖鸡米饭"),
    "凉皮" to listOf("擀面皮", "秦镇米皮", "陕西凉皮"),
    "切饼" to listOf("葱油饼"),
    "烤冷面" to listOf("冷面饼"),
    "卷馍" to listOf("卷膜", "卷饼馍"),
    "手抓饼" to listOf("手抓饼夹菜"),
    "鸡蛋饼" to listOf("鸡蛋煎饼"),
    "烧饼" to listOf("香酥烧饼"),
    "关东煮" to listOf("关东煮串", "日式关东煮"),
    "meals:其他餐食" to listOf("煎饼果子", "肉夹馍"),
    "端游" to listOf("网游", "电脑游戏", "PC游戏"),
    "彩票" to listOf("刮刮乐", "即开票"),
    "方便面" to listOf("泡面", "桶面", "杯面", "泡面桶", "红烧牛肉泡面", "牛肉泡面", "牛肉方便面"),
    "牛奶" to listOf("整箱牛奶", "一箱牛奶", "箱装牛奶", "牛奶整箱"),
    "芝士" to listOf("奶酪", "芝士片", "奶酪片", "奶酪棒"),
    "大米" to listOf("袋装大米", "一袋大米", "整袋大米"),
    "面条" to listOf("挂面", "干面条", "面条挂面"),
    "麦片" to listOf("燕麦", "燕麦片", "早餐麦片", "即食燕麦"),
    "芝麻" to listOf("黑芝麻", "白芝麻", "熟芝麻"),
    "纸巾" to listOf("抽纸", "抽取式纸巾"),
    "抽纸盒" to listOf("盒装抽纸", "盒装纸巾", "纸巾盒", "抽纸盒装"),
    "白醋" to listOf("白米醋"),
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
    "番茄" to listOf("西红柿", "圣女果"),
    "茄子" to listOf("长茄子", "圆茄子"),
    "卤菜" to listOf("卤味", "熟食卤菜", "卤菜熟食"),
    "青菜" to listOf("绿叶菜", "小青菜"),
    "辣椒" to listOf("青椒", "红椒", "小米椒", "菜椒"),
    "餐盘" to listOf("盘子", "饭盘", "托盘"),
    "碟子" to listOf("小碟", "小碟子", "蘸料碟"),
    "炉子" to listOf("燃气灶", "煤气灶", "卡式炉", "便携炉"),
    "刮勺" to listOf("刮刀", "硅胶刮刀", "烘焙刮刀"),
    "餐具" to listOf("筷子", "叉子", "勺子", "筷勺", "刀叉勺"),
    "罩衫" to listOf("罩衣", "罩衫上衣"),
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
    "炸鸡" to listOf("鸡排", "鸡米花", "鸡翅", "炸鸡腿"),
    "矿泉水" to listOf("纯净水", "饮用水", "农夫山泉", "怡宝"),
    "网课" to listOf("在线课程", "线上课程", "录播课", "直播课"),
    "教辅" to listOf("讲义", "数学讲义", "辅导讲义", "复习讲义", "课程讲义", "课堂讲义"),
    "GPT订阅" to listOf("CHATGPT", "CHAT GPT", "CHATGPT PLUS", "OPENAI订阅", "CLAUDE PRO", "GEMINI ADVANCED"),
    "视频会员" to listOf("腾讯视频", "爱奇艺", "优酷", "芒果TV", "哔哩哔哩会员", "B站会员", "NETFLIX"),
    "音乐会员" to listOf("SPOTIFY", "QQ音乐", "网易云音乐", "酷狗音乐", "APPLE MUSIC"),
    "网文订阅" to listOf("小说订阅", "起点币", "晋江币", "番茄小说会员", "网文付费"),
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
    "报名费" to listOf("CET4", "CET6", "四级报名", "六级报名", "雅思报名", "托福报名", "教师资格证", "教资报名"),
    "空气净化" to listOf("空气净化器"),
    "铅笔" to listOf("自动铅", "自动铅笔", "机械铅笔"),
    "打印复印" to listOf("A4打印", "A4打印纸", "打印A4"),
    "手机膜" to listOf("钢化膜"),
    "电脑" to listOf("笔记本电脑", "台式电脑", "台式机", "电脑主机"),
    "pets:罐头" to listOf("猫罐头", "狗罐头"),
    "pets:零食" to listOf("猫零食", "狗零食"),
    "pets:看病" to listOf("宠物看病", "宠物医院"),
    "pets:疫苗" to listOf("宠物疫苗"),
    "pets:体检" to listOf("宠物体检"),
    "pets:美容" to listOf("宠物美容"),
    "pets:宠物" to listOf("寄养", "宠物寄养"),
    "外币兑换" to listOf("换汇", "兑换外币")
) }

/** Keeps categories saved by older versions readable after leaf labels merge or rename. */
private val legacyMultiExpenseItemIds: Map<String, String> = mapOf(
    "multi:groceries:抽纸" to "multi:groceries:纸巾",
    "multi:home_daily:抽纸" to "multi:home_daily:纸巾",
    "multi:fashion:球鞋" to "multi:fashion:鞋子",
    "multi:fashion:皮鞋" to "multi:fashion:鞋子",
    "multi:fashion:凉鞋" to "multi:fashion:鞋子",
    "multi:travel:高铁票" to "multi:travel:高铁",
    "multi:travel:火车票" to "multi:travel:火车",
    "multi:travel:飞机票" to "multi:travel:飞机",
    "multi:travel:客车票" to "multi:travel:客车",
    "multi:travel:退款手续费" to "multi:travel:退票费"
)

/** Normalizes IDs written by older releases before they are compared or persisted again. */
fun canonicalMultiExpenseCategory(id: String): String = legacyMultiExpenseItemIds[id] ?: id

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
    return applySavedOrder(group.items, savedOrder) { it.id }
}

fun orderedExpenseCategories(preferences: AppPreferences): List<CategoryInfo> =
    applySavedOrder(defaultCategories.filter { it.value != "income" }, preferences.expenseCategoryOrder) { it.value }

fun orderedIncomeSources(preferences: AppPreferences): List<IncomeSourceInfo> =
    applySavedOrder(defaultIncomeSources, preferences.incomeSourceOrder) { it.value }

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
    if (normalized.looksLikeExpressShippingCharge()) return listOf("multi:misc:快递运费")
    val preparedDish = normalized.looksLikePreparedDish()
    return allMultiExpenseItems.asSequence()
        .filterNot { item -> preparedDish && item.isRawIngredientLeaf() }
        .flatMap { item ->
            sequenceOf(item.label).plus(item.keywords.asSequence())
                .filter { it.isNotBlank() }
                .filter { normalized.containsMultiKeyword(it) }
                .map { keyword -> item.id to keyword.length }
        }
        .groupBy({ it.first }, { it.second })
        .map { (id, lengths) -> id to lengths.maxOrNull().orEmptyLength() }
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        .map { it.first }
}

private fun Int?.orEmptyLength(): Int = this ?: 0

private fun String.looksLikeExpressShippingCharge(): Boolean =
    listOf(
        "运费", "快递", "快递费", "邮费", "寄件费", "寄件", "邮寄",
        "京东快递", "菜鸟快递", "德邦快递", "顺丰快递", "顺丰速运"
    ).any(::contains)

/** Returns a stable `multi:` id and covers every leaf label supplied by the taxonomy. */
fun classifyMultiExpense(text: String): String? {
    val normalized = text.trim().uppercase()
    if (normalized.isBlank()) return null
    classifyMultiExpenseLeaves(text).firstOrNull()?.let { return it }

    if (normalized.looksLikePreparedDish()) return multiExpenseGroupCategory("meals")

    classifyMultiExpenseGroup(normalized)?.let { return multiExpenseGroupCategory(it) }

    val fallback = when (EntryClassifier.classifyExpense(text)) {
        "meal" -> "multi:meals:其他餐食"
        "drink", "cake", "bread" -> "multi:drinks:其他饮品"
        "grain", "snack", "junk_food", "seasoning", "tissue", "shopping" -> "multi:groceries:其他百货"
        "fruit" -> "multi:fresh:其他生鲜"
        "household", "daily", "tools", "kitchenware", "tableware", "mending", "r18" -> "multi:home_daily:其他用品"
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
    return fallback?.takeIf { multiExpenseItemOf(it) != null }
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
    "空心菜", "芹菜", "韭菜", "猪肉", "牛肉", "羊肉", "猪五花", "牛腩", "羊排", "鸡胸肉", "鸭腿"
)

private fun MultiExpenseItem.isRawIngredientLeaf(): Boolean =
    (groupId == "fresh" || groupId == "groceries") && label in rawIngredientLeafLabels

/** Prevents ingredient words inside a cooked dish from taking over the meal category. */
private fun String.looksLikePreparedDish(): Boolean = listOf(
    "辣椒炒肉", "青椒肉丝", "番茄炒蛋", "西红柿炒蛋", "牛肉面", "鸡蛋面", "番茄面",
    "炒肉", "炒蛋", "炒饭", "炒面", "炒菜", "盖浇饭", "盖饭", "红烧", "黄焖",
    "水煮", "清蒸", "凉拌", "炖肉", "烤肉", "烧肉", "汤面", "拌面"
).any(::contains)

/** Broad fallback used when a saved single-level choice has no literal leaf keyword. */
fun singleCategoryToMultiExpense(category: String): String {
    if (category == "express") return "multi:misc:快递运费"
    return multiExpenseGroupCategory(when (category) {
        "meal" -> "meals"
        "drink", "cake", "bread" -> "drinks"
        "fruit" -> "fresh"
        "grain", "seasoning", "snack", "junk_food", "shopping", "daily", "tissue", "consumables" ->
            "groceries"
        "household", "tools", "kitchenware", "tableware", "mending", "r18" ->
            "home_daily"
        "appliance", "furniture" -> "appliances"
        "clothing", "hat", "shoes", "skincare", "makeup", "haircut", "accessories" ->
            "fashion"
        "transport", "souvenir", "travel" -> "travel"
        "digital", "digital_accessory", "mobile" -> "digital"
        "medical", "health", "medicine", "health_supplement", "supplement", "fitness" -> "health"
        "housing", "rent", "utilities", "agency_fee" -> "housing"
        "red_packet", "gift", "social" -> "social"
        "fun", "lottery", "entertainment" -> "entertainment"
        "study", "stationery", "exam_registration" -> "study"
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
