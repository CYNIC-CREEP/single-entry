package icu.freefeng.singleentry.data

private val gameBuyoutNames = listOf(
    "买断游戏", "游戏买断", "买断制游戏", "买断版游戏", "买游戏本体", "游戏本体",
    "STEAM买游戏", "STEAM买断", "EPIC买游戏", "购入数字版游戏", "买数字版游戏"
)

internal val digitalSubscriptionAliases = mapOf(
    "subscriptions:AI订阅" to listOf(
        "GPT订阅", "CHATGPT", "CHAT GPT", "CHATGPT PLUS", "OPENAI订阅", "CLAUDE PRO", "CLAUDE MAX",
        "CLAUDE订阅", "GEMINI ADVANCED", "GEMINI订阅", "GOOGLE AI PRO", "GOOGLE AI ULTRA",
        "PERPLEXITY PRO", "DEEPSEEK会员", "豆包会员", "KIMI会员", "智谱清言会员", "GROK订阅"
    ),
    "subscriptions:游戏订阅" to listOf(
        "游戏会员", "游戏库订阅", "XBOX GAME PASS", "GAME PASS", "XGP", "PLAYSTATION PLUS",
        "PS PLUS", "PSN会员", "SWITCH ONLINE", "任天堂会员", "EA PLAY"
    ),
    "subscriptions:新闻订阅" to listOf(
        "新闻会员", "电子报订阅", "数字报订阅", "财经新闻订阅", "财新通", "财新会员", "纽约时报订阅"
    ),
    "subscriptions:学习会员" to listOf(
        "学习订阅", "语言学习会员", "题库会员", "网课会员", "多邻国会员", "粉笔会员", "粉笔公考会员", "知识付费订阅"
    ),
    "subscriptions:开发订阅" to listOf(
        "开发工具订阅", "开发者订阅", "JETBRAINS订阅", "JETBRAINS续费", "GITHUB PRO", "GITHUB COPILOT",
        "CURSOR PRO", "CURSOR订阅", "苹果开发者年费", "APPLE DEVELOPER PROGRAM"
    ),
    "subscriptions:网络服务" to listOf(
        "VPN订阅", "VPN续费", "代理订阅", "代理服务", "机场订阅", "机场节点", "梯子续费", "加速器会员", "游戏加速器续费"
    ),
    "subscriptions:邮箱会员" to listOf(
        "邮箱订阅", "邮箱续费", "企业邮箱续费", "企业邮箱订阅", "QQ邮箱会员", "PROTON MAIL PLUS"
    ),
    "subscriptions:购物会员" to listOf(
        "京东PLUS", "京东会员", "淘宝88VIP", "88VIP", "淘宝会员", "唯品会超级VIP", "美团神会员", "外卖会员"
    ),
    "subscriptions:安全软件" to listOf(
        "安全软件订阅", "杀毒软件订阅", "杀毒软件续费", "密码管理器订阅", "1PASSWORD", "BITWARDEN PREMIUM"
    )
)

internal fun String.isGameBuyoutExpense(): Boolean = gameBuyoutNames.any(::contains)
