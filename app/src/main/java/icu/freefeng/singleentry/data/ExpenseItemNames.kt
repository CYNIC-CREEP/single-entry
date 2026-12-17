package icu.freefeng.singleentry.data

internal val dumplingNames = listOf("饺子", "水饺", "煎饺", "蒸饺", "烫面饺", "锅边蒸饺", "灌汤水饺")
internal val wontonNames = listOf("馄饨", "云吞", "餛飩", "雲吞", "抄手", "扁食")
internal val frozenDumplingNames = listOf(
    "速冻水饺", "冷冻水饺", "冰冻水饺", "速冻饺子", "冷冻饺子",
    "速冻蒸饺", "冷冻蒸饺", "速冻煎饺", "冷冻煎饺"
)

internal val vehicleFuelNames = listOf("汽油费", "加油", "加油费", "燃油费", "汽车油费", "摩托车油费", "柴油费", "92号汽油", "95号汽油", "98号汽油", "汽油", "加柴油")
internal val vehicleChargingNames = listOf(
    "充电费", "充电服务费", "充电桩服务费", "充电桩电费", "充电站缴费", "超充服务费",
    "汽车充电", "车子充电", "车辆充电", "电动车充电", "电瓶车充电", "电动自行车充电",
    "电单车充电", "电摩充电", "电车充电"
)

private val chargingHardware = Regex("充电(?:器|线|枪|头|口|底座|模块|桩(?!服务费|电费|缴费))")
private val portableCharging = Regex("(?:手机|平板|手表|耳机|充电宝)充电(?:服务)?费")

internal fun String.withoutNonVehicleCharging(): String =
    replace(chargingHardware, " ").replace(portableCharging, " ")

internal val conventionalPotNames = listOf(
    "煎锅", "平底锅", "不粘锅", "蒸锅", "砂锅", "珐琅锅", "奶锅", "煎蛋锅",
    "铁锅", "铸铁锅", "生铁锅", "熟铁锅", "精铁锅", "不锈钢锅", "陶瓷锅", "搪瓷锅", "铝锅"
)
internal val cookwareNames = listOf("锅具", "炊具套装", "厨房炊具", "锅铲套装", "烹饪工具套装", "锅夹", "隔热锅垫")
internal val preparedPotDishes = listOf(
    "砂锅米线", "砂锅米粉", "砂锅面", "砂锅粥", "砂锅饭", "砂锅焖饭", "砂锅粉",
    "铁锅炖", "铁锅焖", "铁锅炒饭", "铁锅烧", "铁锅烙饼"
)

internal val cookingSaltNames = listOf("食用盐", "加碘盐", "无碘盐", "低钠盐", "碘盐", "精制盐", "精盐", "细盐", "粗盐", "井盐", "岩盐")
private val standaloneSalt = Regex("""(?:^|[\s，,、;；+＋和与及]|买了?|购入|购买|一包|一袋|一罐)海?盐(?=$|[\s，,、;；+＋和与及\d¥￥]|[一二两三四五六七八九十]+[包袋罐])""")
internal fun String.containsStandaloneSalt(): Boolean = standaloneSalt.containsMatchIn(this)
internal val namedSpatulas = listOf("锅铲", "炒菜铲", "硅胶铲", "饭铲")

private val barePotPurchase = Regex("^(?:(?:买(?:了)?|购买)\\s*)?锅$")
internal fun String.isBarePotPurchase(): Boolean = barePotPurchase.matches(trim())

internal val hairDryerNames = listOf("电吹风", "吹风筒", "电吹风筒")
internal val electricKettleNames = listOf("烧水壶", "电水壶", "电热水壶", "电热壶", "烧水电壶")
internal val electricBlanketNames = listOf("电热毯", "电暖毯", "电褥子", "电热褥", "电热被", "电加热毯")
internal val bedDeskNames = listOf(
    "床上笔记本电脑桌", "床上折叠电脑桌", "床上电脑桌", "床上折叠桌", "床上小桌", "床上学习桌",
    "床上写字桌", "床上书桌", "床上餐桌", "床用小桌", "床上桌"
)
internal val underwearLaundryNames = listOf(
    "内衣内裤专用洗衣液", "内衣内裤洗衣液", "内衣专用洗衣液", "内裤专用洗衣液",
    "内衣洗衣液", "内裤洗衣液", "内衣洗涤液", "内衣清洗液", "内衣洗护液"
)
internal val shoelaceNames = listOf("运动鞋鞋带", "运动鞋带", "帆布鞋鞋带", "皮鞋鞋带", "球鞋鞋带", "鞋带扣")
internal val insoleNames = listOf("运动鞋鞋垫", "运动鞋垫", "帆布鞋鞋垫", "皮鞋鞋垫", "球鞋鞋垫", "增高鞋垫", "软鞋垫")
internal val canvasBagNames = listOf("帆布手提袋", "帆布单肩包", "帆布托特包", "帆布挎包", "帆布背包", "帆布袋")
internal val wetToiletPaperNames = listOf("湿厕纸湿巾", "湿式卫生纸", "湿卫生纸", "湿式厕纸", "厕纸湿巾", "如厕湿巾", "湿厕巾")
internal val keychainNames = listOf("钥匙链", "钥匙环", "钥匙挂扣", "钥匙圈")
internal val chalkHolderNames = listOf("粉笔保护套", "粉笔延长器", "粉笔笔套", "粉笔夹")
internal val writingTabletNames = listOf(
    "平板电脑手写板", "电脑手写板", "数位绘画板", "电子写字板", "液晶手写板", "电子手写板",
    "数位板", "手绘板", "绘图板"
)
internal val clearTapeNames = listOf("透明胶带", "透明胶布")
internal val doubleTapeNames = listOf("双面胶带", "双面胶布")
internal val maskingTapeNames = listOf("美纹纸胶带", "美纹胶带")
internal val stationeryTapeNames = maskingTapeNames + clearTapeNames + doubleTapeNames

internal val examFeeNames = listOf(
    "教资面试报名", "教资笔试报名", "教师资格证面试报名", "教师资格证笔试报名", "考试费",
    "考试费用", "考试缴费", "面试费用", "笔试费用", "面试费", "笔试费", "面试报名费", "笔试报名费",
    "报名费", "报名费用", "报名缴费", "报考费", "报考费用", "报考缴费"
)
private val teacherExamStage = Regex("(?:教师资格证|教资)\\s*(?:面试|笔试)")
private val bareTeacherExamStagePayment = Regex(
    """^(?:20\d{2}(?:年)?\s*)?(?:(?:报名|报考|交了?|缴纳|缴费|支付|付了?)\s*)?(?:教师资格证|教资)\s*(?:面试|笔试)(?:\s*(?:报名|缴费|支付))?(?:\s*[¥￥]?\d+(?:\.\d+)?元?)?$"""
)

internal fun String.isTeacherExamStagePayment(): Boolean = bareTeacherExamStagePayment.matches(trim())

/** A mentioned exam stage alone does not turn clothes or supplies into a registration fee. */
internal fun String.withoutNonFeeTeacherExamStages(): String =
    if (isTeacherExamStagePayment() || examFeeNames.any(::contains) || contains("报名费")) this
    else replace(teacherExamStage, " ")
