# 项目交接

交接核对日期为 2026-12-17。

## 当前版本 / 分支

- 正式版为 `1.5.2`（`versionCode=77`、`betaIteration=null`），包名为 `icu.freefeng.singleentry`。构建 77 在公开发布前按用户要求保留版号重建，替换本地验收包。上一公开版本为 `1.5.1`（构建 65）。
- 发布源码提交 `0bbb8cf`，标签 `v1.5.2`。GitHub、百度网盘和蓝奏云均已发布同一构建。

## 1.5.2 正式版

- 本版包括 beta1 至 beta11 的更新。常去地点列表滚动时，上下缘融入主题背景，首尾和分类、索引不受遮挡。首次打开时更新弹窗使用四个左对齐段落，去掉项目符号，段间距 8dp，标题与正文间距 10dp，正文可滚动。沿用按正式版号记录已读的规则。
- 预检云端 25 条问题反馈和 6 份附件，未发现新增。沿用已验收的内置词库，私有资料不进入分发文件。
- JDK 17 下 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 成功，92 个测试套件共 519 项全部通过，失败、错误和跳过均为 0。构建日志为 `tmp/gradle-1.5.2-build77-publish.log`。
- 签名包 `output/single-entry-v1.5.2-build77.apk` 共 20,218,511 字节。SHA-256 为 `2EC6F95CB073471B7D61A19B123951DF3C597D01B9E51250F7BAC26F318E9D08`。已核对安装包完整性、内置字体及许可、非调试标志、包名、版本、APK v2 签名及交付副本哈希，证书与 beta11 和 1.5.1 正式版一致。
- 发布说明为 `tmp/release-1.5.2/RELEASE_NOTES_1.5.2.md`。百度网盘与蓝奏云原有清单已备份。APK、源码包和说明文件的回读均已通过，清单已切换到 1.5.2。

## 1.5.2 发布核验

- [GitHub 正式发布](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.2) 已设为最新版本。APK 及源码 ZIP 已下载并与本地逐字节核对，公开 Release 的两个资产摘要也一致。源码归档由发布提交生成，295 个文件与对应 Git 对象一致。
- [百度网盘版本目录](https://pan.freefeng.icu/24.Personal/3_SingleEntry/1.5.2) 和蓝奏云均已上传 APK、源码 ZIP 和更新说明。两端新文件回读一致后，切换 `update.json` 和 `version.json`。已核对上一版 APK 元数据仍可用。
- `tmp/release-1.5.2/single-entry-v1.5.2-source.zip` 共 20,478,017 字节，SHA-256 为 `854595486B351A85EF0371B26A09F940466E172FFFC512C10FE9EF20253C9A3A`。旧清单、远端回读与校验记录保存在同目录。原验收包仅在本机留存备份。
- 在本地 JVM 分别用应用的更新检查逻辑访问百度、蓝奏云和 GitHub，验证 65 可发现 77，77 无需升级，六项均通过。见 `update-client-check.txt` 和 `update-protocol-check.json`。未运行设备安装测试。
- 已在验收包关闭过 1.5.2 更新说明的设备，覆盖同版本后沿用已读状态。已发布的构建 77 不再原位替换。

## 1.5.2beta11 标签、字体与预算细节

- 标签选择器右上角的放大镜从 30dp 缩至 25dp，上移 3dp，去掉圆形底色。仍保留 48dp 点击区。每款可用字体有独立的预览短句，尚未下载的字体只展示名称及下载操作。
- 每月预算概览恢复一行三列，标签与金额居中，支出按负值显示。横滑切换月份，历史月份支持回到本月。金额或「未设置」与图标、左侧标题及进度说明整体对齐。删除平均预算标题下的说明，保留分组和金额编辑功能。
- 复查云端 25 条反馈、6 份附件，未发现新增。两张验收截图已校验并保存在 `tmp/feedback-1.5.2beta11/`。
- JDK 17 执行 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 成功，91 个套件共 517 项通过，无失败、错误和跳过。日志在 `tmp/gradle-1.5.2beta11-build76.log`。
- 独立 Android 36.1 模拟器从 beta10 覆盖升级，测试支出 ¥3,396.53 保留。已验证搜索、左右滑动切月、日夜模式和字体预览。悠哉手写未下载时没有示例，实际下载成功后出现独立短句。1080×2400、440 dpi 下本月两行金额与左侧文字组中心偏差为 0.5 像素。未发现应用崩溃日志。临时模拟器已清理，未操作用户手机。截图在 `output/single-entry-v1.5.2beta11-preview/`。
- 本地签名包 `output/single-entry-v1.5.2beta11-build76.apk` 共 20,202,132 字节，SHA-256 为 `10F00819C8749821A5180DA2C1B1E3FFF07C86CAD1ECAF113E884BC9225D239E`。包名、版本、v2 签名、交付文件哈希已核对，证书与 beta10 和正式版 1.5.1 相同。未公开发布。

## 1.5.2beta10 标签搜索、字体与预算候选版

- 支出标签选择器增加彩色放大镜，支持一级、二级名称及别名搜索，同名结果带所属大类。隐藏项只在输入关键词后出现在结果中，保留原隐藏偏好。选择沿用已有单选和多选逻辑。
- 字体选择器精简为字体名、统一示例、选中或下载状态。字体来源只列可点击名称，原链接和许可保留。
- 每月预算页沿用设置卡片，概览、所选月份、平均预算上下分组，移除两点分页。顶部点箭头或滑动切月，点金额编辑并确认，可将支出或收入单独恢复为沿用平均值。预算金额统一按分换算，旧 Float 键继续兼容。
- 检查中修复同名共享账单密码对应错误、接收共享时重复写入及覆盖已有日记的风险。备份按数据库快照读取账目与地点，写入前检查上限，避免生成自身无法恢复的大文件。
- 开工核对云端 25 条反馈及 6 份附件，没有新增。用户的四张截图已按哈希核对，保存在 `tmp/feedback-1.5.2beta10/`。
- JDK 17 执行 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 成功，91 个套件 515 项全部通过，无失败、错误和跳过。日志为 `tmp/gradle-1.5.2beta10-build75.log`。已核对归档完整性、字体和许可、包名、版本、APK v2 签名及交付哈希。证书与 beta9、1.5.1 一致。
- 在独立 Android 36.1 模拟器中，先用 beta9 记一笔 ¥87.29 支出，再覆盖安装 beta10。验证搜索、一级跳转、跨组多选、切换字体、字体来源、夜间模式、预算编辑、切月和恢复平均值。重启后保存的三个标签和平均收入预算 ¥1,234,567.89 仍在，导出的本地备份内容一致。未发现应用崩溃记录。临时模拟器已关闭并清理。截图位于 `output/single-entry-v1.5.2beta10-preview/`。
- 仅本地交付 `output/single-entry-v1.5.2beta10-build75.apk`，20,218,519 字节，SHA-256 为 `34B1A6D7474745664E3C79B873FFA6C9DCB0A493C4E564948C52E964786B3E9E`。未提交、未创建正式版或更新远端清单。

## 1.5.2beta9 空账日、云服务与数据保护

- 「每日账目」没有账目时，提示在小账本标题下方的剩余空间水平、垂直居中。日期、周汇总与有记录的列表保持原位。用户截图已校验并存放在 `tmp/feedback-1.5.2beta9/`。
- 开工时核对云端 25 条反馈和 6 份附件。唯一新增项要求增加「眼药水」，没有新附件。已通过维护脚本审阅、实现、核验并标记为已解决。原始问题和附件字段在状态更新前后一致。新增医疗健康二级标签及图标，识别滴眼液、人工泪液等名称，区分宠物用药。旧账可用「一键识别标签」预览。
- 复查 beta7 高优先级清单并补齐边界情况。混合日期不再把开头缺日期的记录记到今天，收支方向与金额列分别识别。文本流式解码，限制 Excel 共享字符串的重复展开。备份和共享账单边读边校验大小。启动快照并发回归通过。一键识别地点在事务中核对账目与目标地点，跳过手工标记或预览后变化的记录，仅写地点字段。
- 匿名请求字体和共享目录失败，改用公开项目会话。反馈、共享账单及地点与标签同步无法连接时提示暂停开放，字体提示暂不支持下载。允许重试，保留本地反馈和共享记录、已下载字体。应用更新的 GitHub 回退和自选模型独立工作。
- JDK 17 下执行 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 成功。89 套件共 500 项通过，失败、错误和跳过均为 0。日志在 `tmp/gradle-1.5.2beta9-build74.log`。本地 JVM 用编译后的客户端实测可以读取反馈、共享、贡献、地点目录和字体 HTTPS 地址。停服与重连使用模拟响应验证。未用真实账本做上传、删除或接收测试，未模拟线上停服，未进行本轮设备安装与界面实测。
- 本地签名 APK 为 `output/single-entry-v1.5.2beta9-build74.apk`，共 20,202,132 字节，SHA-256 为 `D5592B89517E05463D2E29F1A1AAC9BD5C9B6F005C5ADDD662C09C1A1C560FAD`。已核对包名、版本、APK v2 签名和交付副本，签名证书与 beta8 和 1.5.1 正式版相同。未公开发布。

## 1.5.2beta8 恢复设置页的原有风格

- 根据用户对 beta7 的反馈，恢复 beta6 的左上角大号「我」、浅色名片、六个入口的顺序、圆角图标底和较宽松的行距。保留两组无标题卡片和浅色内缩分隔线，去掉外框。子页采用左侧箭头和标题。地点和标签列表保留侧滑、拖动与按需加载。
- 关于页恢复原手账插画与短句，版本号回到检查新版本下方。保留新版更新图标和独立的 GitHub 猫形图标入口。每月预算复用首页样式。首页、概览卡、主题、底栏等 9 个文件哈希与本轮开始时一致。
- 开工前只读核对云端目录，仍有 24 条反馈、6 份附件，较上轮无新增。两张用户截图已按原文件校验并存放在 `tmp/feedback-1.5.2beta8/`。
- JDK 17 执行 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 成功。86 个套件共 476 项通过，失败、错误、跳过均为 0。`git diff --check` 通过。日志在 `tmp/gradle-1.5.2beta8-build73.log`。
- 在独立的 Android 36.1 模拟器上依次安装 beta6、beta7、beta8，验证覆盖升级、首页、「我」的六个入口、字体来源、日夜切换和「分析与标签」。在 1080×2400、440 dpi 下，个性化页最后一项在初始位置与浮动底栏重叠，向上滚动后完整可见且能点开。日夜截图在 `output/single-entry-v1.5.2beta8-preview/`。临时模拟器已关闭并清理，未操作用户手机。
- 本地签名 APK 为 `output/single-entry-v1.5.2beta8-build73.apk`，共 20,202,137 字节，SHA-256 为 `8B5BA6F5305F9F9AD392040461436B39CF2AFDEFBEEBBFC34F69B4F7C1482085`。核对包名、版本、v2 签名与交付文件哈希，证书与 beta7、1.5.1 正式版一致。

## 1.5.2beta7 设置改版、零食识别与上轮清单

- 「我」把个人名片、常去地点及预算和数据、个性化及更多功能、关于各自成组。子页使用居中标题、圆角细边框、行分隔线和线性图标，取消分组标题和阴影。关于页重绘图标，GitHub 猫形图标独立成行。每月预算只在「我」入口启用设置样式。首页、概览卡、底栏、主题等 7 个文件的 SHA-256 与本轮开始时相同。
- 包装零食增加「鸡爪」「鸡翅」两种标签和独立图标。佤味和瓦味两种写法均支持。只对完整匹配品牌商品名的已有误标做定向修正，保留附加标签、手工修改和已忽略的建议。单独的「鸡翅」按同名零食识别，明确的生鲜、炸鸡和烧烤仍可分别匹配。
- 移除构建 71 的首次全量识别，保留「一键识别标签」。启动读取与后台维护结束后的读取使用版本检查，期间发生新增、编辑、删除或恢复时丢弃旧快照并重读。
- 导入无效日期时提示原始行号。缺少年份的日期先判断跨年，再校验闰日。文件读取上限为 20 MB，Office 只展开所需 XML 并限制累计 32 MB。Excel 稀疏行保留列号，账单预览缓存汇总、排序和按天分组，延迟创建可见明细。
- 保存助手配置前先完成一次无账目的工具调用与确认码回传。模型标记最后一组工具且执行成功后可流式显示正文。工具中间轮继续缓冲，接口不支持禁用工具或不支持流式时可兼容重试。
- 开工前核对云端 24 条反馈和 6 份附件，较 beta6 无新增。界面修改依据会话中提供的三张截图，微信临时路径已不可读，未复制原图。
- 首次全量测试发现单独输入「鸡翅」仍命中「鲜鸡翅」。修正后复测共 86 个套件、476 项通过，失败、错误、跳过均为 0。覆盖零食和生鲜同笔、旧账保护、异步读写、日期错误、压缩包限制、稀疏表格、工具调用及流式输出。
- 构建完成后用 JDK 17、64 MiB 堆运行 2,000 行 XLSX 用例，包含生成工作簿、导入、断言及无效日期用例。首次 424.2 ms，后两次 49.4 ms 和 34.2 ms。各堆池峰值之和最高 21.59 MiB。记录在 `tmp/beta7-import-regression/final-results.log`，仅代表本地 JVM。
- JDK 17 下 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 均成功。日志为 `tmp/gradle-1.5.2beta7-build72-final.log`。本地签名包 `output/single-entry-v1.5.2beta7-build72.apk` 共 20,073,799 字节，SHA-256 为 `8CB2AE6B88DDBBF8A0C8FB5F861403C2045D954AEAEA469D2BDB12F31EB569BC`。包名和版本正确，APK v2 签名有效，证书与 beta6、1.5.1 一致，交付副本与构建产物哈希相同。

## 1.5.2beta6 多标签、助手和服务器反馈

- 账单识别预览的汇总行只显示支出与收入。「我 → 应用」将「关于 single entry」放在「更多功能」下方。软件数据已移除危险操作分组和清空记账记录入口。个性化内置「霞鹜漫黑」，字体及许可按用户提供的 TTF 和随附 OFL 核对，来源取自字体目录的项目说明。
- 多标签在本轮首次打开时统一开启。构建 71 首次显示账本后，后台扫描主账本已有支出，在事务中更正标签并跳过手工标注、已忽略的建议和期间被修改的账目。完成后记录扫描状态。关闭多标签时，新账随机保留一个命中项；重扫会保留仍匹配的单选。构建 72 起自动扫描条件失效，「一键识别标签」仍可手动核对。
- 聊天增加识别标题标签、按日期或关键词准备标签核对、月度预算和上月同期分析、打开应用页面这四项工具。工具返回预览入口，实际标签调整经用户确认才写入。模型选择器增加当前服务模型发现入口，显示名称与 API 请求 ID 分开。官方 `deepseek-flash` 在 12 月 14 日更新至 DeepSeek-V4.1-Flash-1214。[官方更新日志](https://api-docs.deepseek.com/zh-cn/updates/)
- 更新依次检查百度网盘、蓝奏云和 GitHub 最新正式版。网盘检查失败且 GitHub 网络不可达时，按用户指定显示「当前已是最新版本」。已发现新版但无法取得安装包时保留失败提示。
- 云端共 24 条记录。本次复查并解决 4 条新增反馈和 1 条历史反馈，原文与附件核对一致。已补齐奥乐齐超市、电热毯、瓦味鸡爪、铁锅和食盐识别。剪贴板按复制时间和文本去重；无待处理项目提示两秒后关闭。最终回读为 22 条已解决、2 条已删除、待处理和处理中均为 0。原始记录和处理前后校验留在 `tmp/feedback-reviews/`，截图及相关附件在 `tmp/feedback-1.5.2beta6/`。
- 使用 JDK 17 执行 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 均成功。85 个套件共 458 项通过，失败、错误、跳过均为 0。首轮发现中转站 API 被额外计入 AI 订阅，修复后完整重跑，日志为 `tmp/gradle-1.5.2beta6-build71-final.log`。
- 本地签名包为 `output/single-entry-v1.5.2beta6-build71.apk`，大小 20,185,741 字节，SHA-256 为 `62FE1B63F67BD1272DBCE291124268DC9581D6F5404BE549B1BA81A9330FF67A`。已核对包名、版本、APK v2 签名和交付文件哈希，证书与 beta5、1.5.1 相同。已按字节比对 APK 内字体和许可。

## 1.5.2beta5 同步建议和识别设置

- 「同步标签」支持逐条点 × 忽略，预览和实际写入都会去掉该项。同一笔账的相同建议会记住忽略选择。标题已经明确命中当前二级标签时，旧规则不能用不匹配的二级标签替换它。「淀粉肠」按烤肠识别，单独购买的淀粉仍可识别。
- 「录入与识别」中开启自动识别提示栏后，轻触该行进入设置，开关前的箭头已移除。子页首项是「识别标注日期」，其次是独立的「不限笔数」。关闭不限笔数会显示并恢复上次的「账单笔数上限」。旧版未记录上限时按五笔处理。
- 共享顶栏的起始留白覆盖 18dp 渐隐区。每月预算、关于、字体来源、个性化等页面的首项移到渐隐区下方。关于页 GitHub 入口只显示标题。
- 开工前只读核对云端 20 条反馈和 5 张附件，没有新增反馈。旧「两秒提示」按此前约定保留。用户提供的五张截图已原样归档至 `tmp/feedback-1.5.2beta5/`。
- 使用 JDK 17 运行 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 均成功。84 个测试套件共 439 项通过，失败、错误和跳过均为 0。回归包括四条错误同步建议、同名账目单项忽略、切换不限笔数和备份恢复。构建日志为 `tmp/gradle-1.5.2beta5-build70.log`。
- 本地交付包为 `output/single-entry-v1.5.2beta5-build70.apk`，大小 18,183,870 字节，SHA-256 为 `E78127B9492DC14CED62CB44C4E35BE985FB7E4BE0765830C7A066AAE79894EB`。已核对包名、版本、APK v2 签名和交付包哈希，签名证书与 beta4 和 1.5.1 正式包相同。

## 1.5.2beta4 录入设置与标签同步

- 「选择地点」移除可选字样。「添加到常去地点」移至地点弹窗，放在「不标注地点」下方。
- 生鲜水果新增莲雾、番石榴、杨桃、番荔枝、红毛丹，支持名称和常用别名识别。
- 删除合并支出相似关键词、跳转每日账目与记账触感设置。分析记录可点进对应日期，记账反馈遵循系统触感设置。
- 「自动识别提示栏」打开后可从该行进入详情。默认至多五笔，可设为不限。换行和加号可分隔多笔，其他标点按设置识别。可使用标注日期，确认前显示入账日期。
- 同步标签、新增账目和一键识别共用旧标题规则的精度检查。旧规则只有一级分类时，优先保留已有细标签或从同组明确名称补出二级标签。同步确认时在同一数据库事务中核对预览快照，跳过后续改动和手动标记的账目，提交前若取消或出错则回滚。
- 开工前只读核对云端 20 条反馈和 5 张附件，没有新增反馈。旧「两秒提示」按此前约定继续保留。验收截图共七张，存放在 `tmp/feedback-1.5.2beta4/`。
- JDK 17 下 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 均成功。84 个测试套件、436 项单元测试全部通过，失败、错误及跳过均为 0。构建日志为 `tmp/gradle-1.5.2beta4-build69-verified.log`。
- 本地交付包为 `output/single-entry-v1.5.2beta4-build69.apk`，大小 18,183,873 字节，SHA-256 为 `3A32570A04655B6118D1B5E0301CFB53F3DB01E56927FBDC9DB6D7854E5C5936`。已核对包名、版本、APK v2 签名和交付包哈希，签名证书与 beta3 和 1.5.1 正式包相同。

## 1.5.2beta3 模型主导查账

- beta2 在模型条件失效后把「垃圾食品」猜成了「日用百货」。beta3 的问答改走原生工具调用，由已选模型决定是否调用日期、标签、店铺及账本。工具仅按校验过的条件执行，返回汇总或可修正的错误。需要名称时，由模型调用带日期范围的查询并请求有限样本。
- 只有模型调用成功才生成相应的结果卡。已选模型可显式继承已核验的筛选条件，也可为新对象重新发现标签。未选模型、工具协议不支持或执行未完成时给出对应提示。
- 开工前只读检查云端 20 条反馈和 5 张附件，未发现新增反馈。验收截图归档在 `tmp/feedback-1.5.2beta3/`。
- JDK 17 下 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 成功，85 套件共 428 项通过，失败、错误和跳过均为 0。测试覆盖多轮工具调用、垃圾食品的具体标签取并集、错误参数回传、按指定范围取名称样本及同店换时段。工具协议测试覆盖 SSE 分片和调用 ID。正文在确认模型这一轮没有后续工具调用后显示。
- 本地签名 APK 为 `output/single-entry-v1.5.2beta3-build68.apk`，18,183,872 字节，SHA-256 为 `6DD4195E8A39E9D097B597AAE1778D7BB787C89F42A56432E617FA1D5EEF3BB0`。已核对包名、版本、APK v2 签名，证书与 beta2 相同。构建日志为 `tmp/gradle-1.5.2beta3-build68.log`。

## 1.5.2beta2 问小橘

- 依据验收截图修复 beta1 的本机直答捷径。已选模型时，单店笔数和多时段金额均交给已选模型根据核验数字流式回答。模型不可用时显示本机结果。
- 「请思考后回答」沿用已核验的统计。「那最近一周呢，最近一年呢」沿用已确认的店铺和餐饮口径，分别统计含今天的 7 天和 365 天。问本周、本月、本年时按自然周期分别统计。明确问到店吃喝时，笔数只统计餐饮账目。整店支出仍统计所有匹配消费。
- 开工前只读检查云端 20 条反馈和 5 张附件。没有新增反馈记录，两张验收截图已保存到 `tmp/feedback-1.5.2beta2/`。
- JDK 17 下 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 成功，83 套件共 430 项通过，失败、错误和跳过均为 0。回归覆盖已选模型调用、餐饮和会员拆分、三轮截图对话、beta1 历史恢复及模型失败后的本机结果。真实模型与用户账本待真机验收。
- 本地签名 APK 为 `output/single-entry-v1.5.2beta2-build67.apk`，18,183,862 字节，SHA-256 为 `5670FA8F43EFFF822722D2224ACE341E7F330C379F049C263EE84BC88349C5C7`。已核对包名、版本和 APK v2 签名，证书与 beta1 一致。日志为 `tmp/gradle-1.5.2beta2-build67.log`。

## 1.5.2beta1 问小橘

- 用户反馈「最近吃了几次老乡鸡呀」时，1.5.1 的结果卡查了全历史，模型又请用户自行查看明细。Beta 优先处理可明确识别的店铺笔数与金额，未另行指定日期的「最近」按含今天的 30 个自然日计算。小橘直接报账本里记了几笔和总花费，统计覆盖全部匹配账目。
- 一次提问可分别汇总本周、本月、本年，范围按本地周一、月初、元旦至当天计算。可继续问已确认的店铺。跨周期或不同对象的查询各自核对范围并逐项回答。需要解读的回复仍走已配置模型的流式接口。
- 开工前只读核对云端 20 条反馈和 5 张附件。没有新增反馈记录。旧「两秒提示」按此前约定保留；云端原件及既有归档均保留。本轮聊天截图备份在 `tmp/feedback-1.5.2beta1/assistant-count.jpg`。

### 验证与安装包

- JDK 17 下 `:app:testDebugUnitTest` 和 `:app:assembleRelease` 均成功，82 个测试套件共 426 项通过，失败、错误及跳过均为 0。回归覆盖原提问、目录外店铺、跨月的本周、同一起点的两个周期及继承店铺的追问。构建日志为 `tmp/gradle-1.5.2beta1-build66-final.log`。
- 本地签名 APK 为 `output/single-entry-v1.5.2beta1-build66.apk`，大小 18,183,866 字节，SHA-256 为 `039C610688B39DFDDED24FF4A6EFC7F3A2C2FB4325AF6325815202901D20556E`。已核对包名、版本名、versionCode 和 APK v2 签名，证书与 1.5.1 正式包一致。本包供本地 Beta 验收。

## 1.5.1 归档时的项目状态

- 这是本地优先的 Android 记账应用，使用 Kotlin、Jetpack Compose、SQLite 和 SharedPreferences。构建使用 JDK 17、Gradle Wrapper 和 Android SDK 36，最低支持 API 26。
- 归档时 GitHub 正式版为 1.5.1。OpenList 百度网盘和蓝奏云均已同步 APK、源码和发布说明。百度 `update.json` 与蓝奏云 `version.json` 均指向构建 65。[GitHub Release v1.5.1](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.1) · [百度网盘版本目录](https://pan.freefeng.icu/24.Personal/3_SingleEntry/1.5.1)
- 本地归档保留当前发行资产、工作源码、Git 历史、交付说明、反馈原件和正式测试记录。已清理旧 APK、旧源码包及旧 Beta 的临时构建，共约 2.94 GB。

| 本地交付物 | 路径或校验值 |
| --- | --- |
| 签名 APK | `output/single-entry-v1.5.1-build65.apk` |
| APK SHA-256 | `F6BDFBBE4C9C3E0A6D6D98BC08BAB919273C48D7CEAABC36322F1421853D5641` |
| 源码 ZIP | `tmp/release-1.5.1/single-entry-v1.5.1-source.zip` |
| 源码 ZIP SHA-256 | `B85CDAA92F47E1B82A3C210C67D04F486838745835435FEFBA4F8841D791403B` |
| 发布说明与更新清单备份 | `tmp/release-1.5.1/RELEASE_NOTES_1.5.1.md` 和同目录下的两端清单、校验与协议验证记录 |

## 1.5.1 已完成

- **首页、账单和外观**。首页默认显示今日支出，预算卡从支出卡背后跟手抽出，周期卡横滑延伸到屏幕边缘。主要页面采用同一留白，统一卡片阴影和弹窗样式，调整日夜切换、每月预算及其他账本布局。关于页提供字体来源，设置入口按功能分组。
- **标签和数据兼容**。支出统一使用多级标签，标签管理直达一级列表。扩充识别词并重绘图标，兼容旧标签、手工分类、备份恢复及共享账单的多个二级标签。收入来源继续作为收入记录字段。
- **小橘**。支持流式回复和按账目、店铺及类别查账，近期追问可继承已确认的范围。查找与金额核算在本机完成。改标签先预览，再由用户确认保存。
- **反馈和社区数据**。历史反馈读取云端的待处理、处理中和已解决状态。维护端审阅后标记处理中，修复并核验后标记已解决。「更多功能」可预览并提交地点和标签识别词，已复核的通用词和公开地点可随版本内置。
- **正式交付**。升级或新装 1.5.1 后首次打开显示更新内容，关闭后记录已读。已发布 GitHub Release 和 OpenList 双盘，按旧客户端的读取方式核对更新清单。

### 测试与构建

- 正式包使用 JDK 17 构建。`:app:testDebugUnitTest` 与 `:app:assembleRelease` 均成功，82 个测试套件共 420 项通过，失败、错误和跳过均为 0。日志为 `tmp/gradle-1.5.1-build65.log`，JUnit 报告位置见 `tmp/single-entry-1.5.1-build65-location.txt`。
- 已核对包内版本、APK v2 签名及哈希。签名证书与 1.5.0 和 beta22 一致。GitHub 和两端 OpenList 的 APK、源码均完成回读校验。1.3.11 的项目会话和百度游客协议可读取构建 65。
- 本次交接复读了正式构建和测试报告，并重新核对本地文件、Git 状态及公开发布。交接是文档整理，沿用正式版构建结果。

## 当前仍在进行

1.5.2 已完成分发，暂无待上传项目。

## 尚未完成

- 当前记录没有 Codex 的真机覆盖升级或 UI 验收结果。可在授权的验收环境核对旧账目和标签、首次更新弹窗、首页抽拉与横滑、字体和日夜模式。
- 本次正式包按发布流程未使用 ADB 或模拟器，实际覆盖升级、首次更新弹窗和常去地点滚动效果待设备验收。此前 beta11 的模拟器验证见对应章节。未用真实云端共享账单进行写入、删除或接收验证。个性化页末项在部分屏幕上仍需上滑避开底栏。助手工具链使用模拟模型请求验证，未使用用户真实密钥调用模型。

## 已知问题

- 1.3.9 等早期版本的匿名 OpenList 更新接口在当前游客隔离配置下无法使用。已安装的旧版无法由新版修复，暂不处理。仍可从正式发布页下载签名 APK 覆盖安装并保留账本。[官方下载](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.1)

## 当前任务相关文件

下表 Kotlin 路径以 `app/src/main/java/icu/freefeng/singleentry/` 为根。

| 范围 | 主要入口 |
| --- | --- |
| 首页与预算 | `ui/screens/TodayScreen.kt`、`ui/screens/HomeOverviewCards.kt`、`ui/screens/BudgetManagementScreen.kt` |
| 每日账目与空白提示 | `ui/screens/LedgerManagerScreen.kt` |
| 标签搜索及字体 | `data/ExpenseTagSearch.kt`、`ui/screens/ExpenseTagSearchView.kt`、`ui/screens/LedgerComponents.kt`、`ui/screens/PersonalizationScreen.kt`、`ui/screens/AboutSingleEntryScreen.kt` |
| 云服务与本地缓存 | `data/ProjectCloudService.kt`、`data/CloudSubmissionClient.kt`、`data/SharedBillManager.kt`、`data/DownloadableFontManager.kt`、`ui/screens/CloudServiceCheck.kt` |
| 我与设置子页 | `ui/screens/ProfileScreen.kt`、`ui/screens/SettingsComponents.kt`、`ui/screens/SettingsListItem.kt`、`ui/screens/SettingsGlyphs.kt` |
| 启动与导入 | `LedgerReadGuard.kt`、`LedgerViewModel.kt`、`data/BillImportManager.kt`、`ui/screens/SoftwareDataScreen.kt` |
| 包装零食 | `data/PackagedSnackNames.kt`、`data/MultiLevelCategories.kt`、`ui/screens/SavorySnackIllustrations.kt`、`TagSync.kt` |
| 录入和自动识别 | `ui/screens/EntryEditorSheet.kt`、`ui/screens/PlacePickerDialog.kt`、`ui/screens/PersonalizationScreen.kt`、`ui/SingleEntryApp.kt`、`data/ClipboardExpenseParser.kt`、`data/PreferencesStore.kt` |
| 标签同步与识别 | `TagSync.kt`、`LedgerViewModel.kt`、`data/ExpenseTagRecognition.kt`、`data/EntryRuleMemory.kt`、`data/FreshProduceCatalog.kt`、`ui/screens/FreshProduceIllustrations.kt` |
| 布局、弹窗与转场 | `ui/PageGutter.kt`、`ui/GlassDialog.kt`、`ui/SubpageTransition.kt`、`ui/ThemeReveal.kt` |
| 标签与历史数据 | `data/MultiLevelCategories.kt`、`data/EntryClassifier.kt`、`data/LedgerDatabase.kt`、`data/DataTransferManager.kt`、`ui/screens/TagManagementScreens.kt` |
| 小橘与店铺 | `LedgerAssistantViewModel.kt`、`data/AssistantAgent.kt`、`data/AssistantAppAction.kt`、`data/LedgerAssistantClient.kt`、`data/AssistantToolProtocol.kt`、`data/AssistantLedgerTools.kt`、`data/AssistantLedgerTool.kt`、`ui/screens/AssistantChatScreen.kt` |
| 反馈和贡献 | `data/ProblemHistoryRefresh.kt`、`data/UserCloudSubmissionManager.kt`、`data/PlaceCloudCatalogManager.kt`、`data/ReviewedCommunityCatalog.kt` |
| 关于与正式更新 | `ui/screens/AboutSingleEntryScreen.kt`、`ui/screens/MoreFeaturesScreen.kt`、`update/UpdateChecker.kt`、`update/ReleaseHighlights.kt` |
| 构建、测试与维护工具 | 仓库根下的 `app/build.gradle.kts`、`app/src/test/`、`tools/review_feedback.py`、`tools/collect_community_candidates.py` |

## 下一任 Codex 需要注意的事项

- 先读 `AGENTS.md`、`PROJECT_CONTEXT.md`、`DECISIONS.md` 和 `RELEASE_PROCESS.md`，再检查 `git status`、`git diff` 和相关代码。以当前源码、Git 和已验证产物为准。
- 如需新构建交付，`versionCode` 须大于 77。已公开的版本不得被同名不同内容的文件替换。两个网盘的 APK 回读通过后再切换正式清单。
- 设备、模拟器和 ADB 验证按用户授权执行。保留已存多级标签、旧备份兼容字段和原有签名链。
- 云端反馈状态以实际审阅和核验结果为准。原件与本地备份应保留，`.codex-attachments/`、本地反馈原文和受控配置排除在发布范围之外。
