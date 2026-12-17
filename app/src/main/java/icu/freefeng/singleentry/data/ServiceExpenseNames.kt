package icu.freefeng.singleentry.data

private val baggageFeeNames = listOf(
    "飞机行李托运费", "飞机行李托运", "机场行李托运", "机票行李托运", "航班行李托运",
    "行李托运运费", "托运行李运费", "行李托运费", "托运行李费", "托运行李",
    "超额行李费", "超限行李费", "超重行李费", "行李超重费", "额外行李费"
).sortedByDescending(String::length)

private val driverServiceNames = listOf("代驾费", "代驾服务", "滴滴代驾", "酒后代驾", "e代驾")
private val sportsTicketNames = listOf(
    "体育赛事门票", "比赛门票", "球赛门票", "足球比赛门票", "篮球比赛门票", "赛事票"
)

private val petMedicineNames = listOf(
    "宠物药", "兽药", "兽医处方药", "宠物用药", "宠物药膏", "宠物消炎药",
    "宠物眼药水", "宠物滴眼液", "猫用眼药水", "猫用滴眼液", "犬用眼药水", "犬用滴眼液", "狗用眼药水", "狗用滴眼液",
    "猫药", "猫用药", "猫咪用药", "猫咪药膏", "猫咪消炎药", "给猫买药",
    "狗药", "狗用药", "狗狗用药", "狗狗药膏", "狗狗消炎药", "给狗买药", "犬用药"
)

internal val petClinicalServiceNames = listOf(
    "宠物验血", "猫咪验血", "狗狗验血", "猫验血", "狗验血", "宠物化验",
    "宠物抽血", "宠物检查费", "宠物尿检"
)

internal val serviceExpenseAliases = mapOf(
    "travel:行李托运" to baggageFeeNames,
    "travel:代驾" to driverServiceNames,
    "travel:过路费" to listOf("通行费", "高速路费", "高速费"),
    "health:检查检验" to listOf(
        "检查费", "检验费", "化验费", "医学检查", "医院化验", "验血", "血常规",
        "尿常规", "核磁共振", "磁共振", "超声检查", "彩超", "B超", "CT检查", "拍CT",
        "心电图", "胃镜", "肠镜", "X光检查", "拍片检查"
    ),
    "health:住院费" to listOf("住院费用", "住院治疗费", "住院预交款", "住院押金", "住院床位费", "病房费", "病房床位费"),
    "housing:搬家费" to listOf("搬家费用", "搬家服务", "搬家公司", "搬家运费", "搬家运输费"),
    "housing:装修费" to listOf("装修款", "装修费用", "装修工程款", "房屋装修", "家装工程款"),
    "social:节日礼物" to listOf("节日礼品", "春节礼物", "中秋礼物", "过年礼物", "新年礼物", "圣诞礼物", "七夕礼物", "端午礼物", "母亲节礼物", "父亲节礼物"),
    "entertainment:运动场地费" to listOf(
        "体育场地费", "球场场地费", "球馆场地费", "场地租赁费", "羽毛球馆订场",
        "羽毛球场地费", "篮球场地费", "足球场地费", "网球场地费", "乒乓球场地费"
    ),
    "entertainment:赛事门票" to sportsTicketNames,
    "study:学费" to listOf("学杂费", "学年度学费", "学校学费", "学期学费", "教育学费"),
    "pets:宠物用药" to petMedicineNames,
    "pets:笼具" to listOf("宠物笼", "猫笼", "狗笼", "犬笼", "鸟笼", "兔笼", "仓鼠笼", "宠物围栏", "猫围栏", "狗围栏"),
    "finance:银行手续费" to listOf("分期手续费", "信用卡手续费", "信用卡分期服务费", "账单分期服务费", "分期服务费"),
    "misc:办证费" to listOf("办理证件费", "证件办理费", "护照办理费", "护照工本费", "通行证办理费", "换证费", "补证费", "证件工本费")
)

internal val serviceExpenseShadowing = mapOf(
    "multi:travel:飞机" to baggageFeeNames,
    "multi:travel:网约车" to driverServiceNames,
    "multi:travel:门票" to (sportsTicketNames + "赛事门票"),
    "multi:travel:ETC" to listOf("ETC过路费", "ETC通行费", "ETC高速费"),
    "multi:health:检查检验" to petClinicalServiceNames,
    "multi:appliances:床" to (bedDeskNames + serviceExpenseAliases.getValue("health:住院费")),
    "multi:pets:宠物" to (petBoardingNames + petExpenseNames.values.flatten() +
        petMedicineNames + serviceExpenseAliases.getValue("pets:笼具") + petClinicalServiceNames)
)

private val specializedFreightFeeNames =
    (baggageFeeNames + serviceExpenseAliases.getValue("housing:搬家费")).sortedByDescending(String::length)

internal fun String.withoutSpecializedFreightFees() = specializedFreightFeeNames.fold(this) { original, phrase ->
    original.replace(phrase, " ")
}

private val expenseItemSeparator = Regex("""[、，,；;+＋/
]""")

/** Preserve independent purchases on either side of an item separator. */
internal fun String.withoutPetMedicineItems(): String =
    split(expenseItemSeparator).joinToString(" ") { item ->
        if (petMedicineNames.any(item::contains)) " " else item
    }

internal fun String.recognizeServiceExpenseCategory(): String? {
    val service = serviceExpenseAliases.entries.firstOrNull { (id, names) ->
        id.substringAfter(':') in this || names.any { contains(it, ignoreCase = true) }
    }?.key ?: return null
    return when (service.substringBefore(':')) {
        "travel" -> "transport"
        "health" -> "medical"
        "housing" -> "housing"
        "social" -> "gift"
        "entertainment" -> "fun"
        "study" -> "study"
        "pets" -> "pet"
        "finance" -> "transaction_fee"
        else -> null
    }
}
