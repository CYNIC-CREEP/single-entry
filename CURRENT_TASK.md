# single entry 项目交接

核对日期为 2026-12-20。

## 当前版本 / 分支

- 已公开正式版 **1.5.3**，包名 `icu.freefeng.singleentry`，`versionCode=89`，`betaIteration=null`。GitHub、百度网盘、蓝奏云均已完成上传、回读与更新检查。
- 发布前源码基线为 `main` 分支的 `e03854c`。正式源码与标签 `v1.5.3` 对应 `f12fde0b51717e8d4f9696948d6680bb256e7169`。后续版本构建号须高于 89。

## 1.5.3 正式发布包

- [GitHub Release](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.3) 提供签名包和源码包。[百度网盘 1.5.3](https://pan.freefeng.icu/24.Personal/3_SingleEntry/1.5.3) 与蓝奏云项目目录同时保留安装包、源码包及更新说明。OpenList 两端旧清单 1.5.2（77）已备份，在各文件回读成功后切换到 1.5.3（89）。
- 源码包 `output/single-entry-v1.5.3-source.zip`，20,685,744 字节，SHA-256 为 `B08B8BA22A8F0059959110F1ABC688EA2264BB824AD43342792F5B4722A4F5A0`。源码包中的 361 个文件与发布提交逐项一致。对外更新说明位于 `output/RELEASE_NOTES_1.5.3.md`。
- `tmp/release-1.5.3/` 保存发布记录、清单备份与下载校验。应用更新检查代码按渠道分别验证构建 77 和 88 能发现 89，89 不重复提示，9 项均通过。旧版记录中的本地 APK 路径为历史路径，本次发布后已按要求清除项目内 29 个旧安装包，保留源码、交付文档、反馈与原始备份。未清理云端历史版本。

- `output/single-entry-v1.5.3-build89.apk`，20,382,392 字节，SHA-256 为 `EEABD2EDD3F571EB2CE05E08FBAD9FFF03F75263A9B326525F9761768601F827`。已核对应用 ID、版本、正式签名、交付哈希、ZIP、DEX 和文件清单，证书与历次包一致。
- 修复首次更新弹窗的均衡折行，四条短句使用正常正文换行。按 1080 像素屏宽及 2.75 倍密度测算，两款内置字体在应用内最大字号下均可在 848 像素宽度内逐条单行显示。更大的系统字体仍可完整换行。保留按版本记已读的行为。无 ADB 验证。
- JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功。124 个套件，719 项通过，无失败、错误或跳过。日志 `tmp/gradle-1.5.3-build89.log`。反馈服务恢复后核对 25 条反馈及 6 份图片，23 条已完成，2 条已删除，无待处理或处理中记录，未修改反馈状态。

## 1.5.3 构建 88 历史验收

- APK 为 `output/single-entry-v1.5.3-build88.apk`，20,382,401 字节，SHA-256 为 `88C9A69CADE1E6AD7E29A0728E3B4AE6CA0FF457C7B1D5F11013F2BB823F332C`。说明为 `tmp/release-1.5.3/RELEASE_NOTES_1.5.3.md`。内置四条 1.5.3 更新亮点。包名和版本已从实际 APK 核对，通过非调试标志、ZIP、DEX、文件名和交付副本检查。APK v2 签名证书与 1.5.2、历次 1.5.3 Beta 及修订包一致。
- 普通查收支默认附带明细。只要总额时可省略，再说「给我账单」能重新核算。按天留存聊天记录，追问可参考同一模型配置下最近八轮有效问答，过滤异常回复和私人明细，沿用可核验的日期、店铺及分类条件。卡片超过五笔后，竖向拖动与甩动在卡片内完成。日常回答按场景加少量表情，模型提示限制普通回复一个、较长回复最多两个，不增加额外段落。
- 主要改动见 `AssistantChatHistory.kt`、`AssistantChatRequests.kt`、`AssistantAgent.kt`、`AssistantReplyTone.kt`、`LedgerAssistantViewModel.kt`、`AssistantChatScreen.kt`、`AssistantScreens.kt`、`AssistantBillScroll.kt` 及 `update/ReleaseHighlights.kt`。
- JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，124 套件、718 项测试通过，无失败、错误或跳过。日志 `tmp/gradle-1.5.3-build88.log`。涵盖上下文恢复、真实查询条件重算、明细、滚动边界、语气、版本弹窗等。本轮未操作 ADB、未进行真机及线上模型验证。
- 构建 88 为本地验收版本，未对外分发。后续发布使用构建 89。

## 1.5.2 公开发布记录

[GitHub Release v1.5.2](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.2) 为上一个正式版。当时已核验各渠道的 APK 和源码包。

| 发布文件 | 本地位置 | SHA-256 |
| --- | --- | --- |
| 签名 APK | `output/single-entry-v1.5.2-build77.apk` | `2EC6F95CB073471B7D61A19B123951DF3C597D01B9E51250F7BAC26F318E9D08` |
| 源码 ZIP | `tmp/release-1.5.2/single-entry-v1.5.2-source.zip` | `854595486B351A85EF0371B26A09F940466E172FFFC512C10FE9EF20253C9A3A` |

## 1.5.2 已经完成

- **更新弹窗**保留四条文案，去掉圆点和空行，改为左对齐段落，段间距 8dp，标题与正文间距 10dp。关闭后仍按正式版号记录已读。
- **账目与设置**支持跨级搜索标签、一笔多标签、剪贴板日期和笔数设置、按月及平均预算分组。常去地点列表上下缘随滚动渐隐，字母索引保持清晰。
- **问小橘**由所选模型调用账本工具，支持多时段查账、预算分析、标签核对和页面入口。批量修改需用户确认。
- **数据保护**覆盖导入日期与金额校验、启动期间的旧数据覆盖、备份完整性、共享账单去重与同日备注保护。云服务不可用时支持提示与重试。
- **构建与核验**使用 JDK 17，`:app:testDebugUnitTest`、`:app:assembleRelease` 成功。92 个套件共 519 项通过，失败、错误、跳过均为 0。APK v2 签名有效，证书与 1.5.1 和 beta11 一致。交接时已复核最终构建日志、JUnit 报告、签名、交付哈希及源码归档内全部 295 个文件。
- **更新检查**在 JVM 上分别核验三个渠道。构建 65 可发现构建 77，构建 77 不重复提示升级。发布前核对了 25 条云端反馈、6 份附件，无新增。

## 1.5.3beta9 修订构建 87 历史验收

- 本地交付 `output/single-entry-v1.5.3beta9-build87.apk`，20,366,023 字节，SHA-256 为 `1D0BDA13977D7EEE0DB5772481F26EA03A89672BA43A232CC9988868A4A736D0`。已核对版本、包名、非调试标志、签名、ZIP、DEX、交付哈希及归档内容。v2 签名证书与 1.5.2、beta1 至 beta9 原版和 beta8 B 一致。继续本地验收，用户确认后才能转正式，后续构建号须高于 87。
- 修复「你好 → 快餐查询异常 → 继续回答」错误回到问候的问题。按当日用户原问重新查账，跳过连续重试短句，遇到新主题停止。保留原气泡，模型重试限制为只读，查询不走写入、撤销、导出路径。相关代码在 `AssistantChatHistory.kt`、`AssistantChatScreen.kt`、`LedgerAssistantViewModel.kt`。
- 按用户要求将老乡鸡、乡村基从快餐和汉堡合计中排除，标题、地点、分店、别名与多标签均覆盖。单独问任一家仍可查询，不修改原账目和标签。可核验的旧本机快餐卡在显示、选用时重算，不覆盖历史文件。新增 `AssistantResumeQueryTest.kt`，同步更新快餐匹配和工具测试。
- 使用 JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，122 套件、708 项全部通过，失败、错误和跳过均为 0，日志 `tmp/gradle-1.5.3beta9-build87.log`。使用模拟账目和聊天记录，未操作手机，未读取用户账本或调用真实模型。云端反馈列表与附件核对遇 TLS 失败（curl 35，独立 HTTPS 重试 SSLEOFError），未更改反馈状态。两张截图原件在忽略目录 `tmp/feedback-1.5.3beta9-build87/` 已核对哈希。

## 1.5.3beta9 原构建 86 历史验收

- 本地交付 `output/single-entry-v1.5.3beta9-build86.apk`，20,366,031 字节，SHA-256 为 `459D19AE1AA26E5F16AAB87EF6367E716CD74B6C1519735FF2963CFB318E3E6B`。已核对 APK 包名、版本、非调试标记、签名、ZIP 与交付哈希，检查 DEX 和包内文件名。APK v2 证书与 1.5.2、beta1 至 beta8 及 beta8 B 一致。未发布，未切换更新清单，保留 beta8 B 的导出栏圆角。
- 明确问「我最近快餐花了多少钱」时，本机按含今天的近 30 个自然日查找快餐支出。肯德基/KFC、麦当劳、华莱士、塔斯汀、必胜客、牛约堡等品牌，地点、分店、别名、标题、汉堡等标签均可命中。同笔只计一次，排除未来记录、收入、备注。只问单个品牌时收窄范围。默认给出金额和可滚动明细，明确要求仅总额时不附明细。按日期追问、上一结果导出和复杂模型查询可复用已核验条件。
- 处理模型将 DSML 工具请求作为正文返回的问题。普通和流式路径都不展示或执行这类正文，符合条件的只读请求最多纠正重试一次。旧记录按展示和上下文分别过滤，不批量改写聊天存档。主要代码在 `AssistantFastFood.kt`、`AssistantChatRequests.kt`、`AssistantLedgerTool.kt`、`AssistantLedgerTools.kt`、`AssistantToolProtocol.kt`、`AssistantAgent.kt`、`LedgerAssistantViewModel.kt` 和 `AssistantChatScreen.kt`。
- JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，121 个套件共 701 项测试全部通过，失败、错误、跳过均为 0。日志 `tmp/gradle-1.5.3beta9-build86.log`。用合成账目和模拟模型响应验证原问、日期边界、按品牌与标签查询、去重、导出、DSML 分片与安全重试。本次未使用 ADB、用户账本或线上模型。
- 本轮云端反馈列表及附件因 TLS 握手失败（curl 35，独立 HTTPS 重试为 SSLEOFError）无法核对，未更改状态。用户截图原件已在 `tmp/feedback-1.5.3beta9/` 核对哈希。仅在用户明确确认后进入 1.5.3 正式发布流程，正式构建号须高于 86。

## 1.5.3beta8 历史验收

- **圆角已选 B。** 格式栏外角 31dp、选中底板内角 24dp，日期卡保持 28dp。按用户要求同版本构建并通过 ADB 覆盖安装 `output/single-entry-v1.5.3beta8-build85-B.apk`，未另做测试。下方原版验收记录及摘要对应调整前的包。
- **问小橘待修。** 用户问「我最近快餐花了多少钱」时界面出现 DSML 形式的商家和标签查找指令。核对 `AssistantToolProtocol.kt` 和 `AssistantAgent.kt`，正文中的 DSML 不会被当作结构化调用执行，也不会被现有文本过滤器拦截。本轮只诊断，未改应用。后续需覆盖普通与流式回复、分片标记、无有效查询时的安全重试与提示，避免把正文直接当作可执行指令。

- 交付 `output/single-entry-v1.5.3beta8-build85.apk`，20,366,033 字节，SHA-256 为 `A1F80A882043822D8CA1B2CA9C65C4DFC36DF8CEDE3DD4C62BA452169DF0EA67`。实际包名、版本、非调试标志、DEX、ZIP 与签名核对通过，APK v2 证书与正式版 1.5.2、beta1 至 beta7 一致。通过 ADB 读取真机已安装 APK 的摘要与交付件相同。仅本地验收，下一包构建号须高于 85，未获确认不转正式。
- 导出预览时间同时遵循首页设置与字段选择，实际文件独立按字段输出。金额在整行居中，设置及导出栏均显示 MD。格式切换复用账目，日期切换保留上一份完整预览，双重核对后才允许导出。真机检查后将格式栏改为 24dp 外角、17dp 内角，单块选中底色 230ms 平移，无内阴影。手机实录覆盖 PDF 切 MD、TXT 等格式和往返切月。选中项位置连续变化。最终截图及仅含格式栏的短片在忽略目录 `output/single-entry-v1.5.3beta8-preview/`。
- Android 设备验证了旧版汇总校验问题及修复。按冻结汇总生成可选重点，模型选取并撰写，手机逐条核对，已验证 PDF 解读和数字排版。
- 规范文件名、只读副本和回滚保护已在设备验证。连续导出保持下载记录 ID，内容摘要变化，无新增编号文件。系统分享面板显示规范文件名。Android 8–9 分支仅跑单测，极端情况下回滚失败会保留保护副本。
- JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，119 套件 685 项通过，失败、错误与跳过均为 0，日志 `tmp/gradle-1.5.3beta8-build85-final.log`。主要代码在 `BillExportScreen.kt`、`BillPublication.kt`、`LegacyBillPublication.kt`、`PdfAnalysis.kt` 和 `LedgerViewModel.kt`。开工与结束重试云端反馈服务均遇到 TLS 握手失败（curl 35），未能读取反馈列表和附件，未改变状态。用户 3 张截图在 `tmp/feedback-1.5.3beta8/` 留存并核对。

## 1.5.3beta7 历史验收

- 本地签名包 `output/single-entry-v1.5.3beta7-build84.apk`，20,366,021 字节，SHA-256 为 `D7847079E7387154A18187567157F6B2E3A144F3CE2D0B2825ECF22CA9B4AC78`。已核对包名、版本、非调试标志、DEX、ZIP 完整性、交付哈希与 APK v2 签名，证书和 1.5.2、beta1 至 beta6 一致。未发布。下一包构建号须高于 84，用户确认前只交付本地 Beta。
- PDF 风格面板改用圆角闪电，触控范围 48dp，蓝色代表本次启用。移除「全部字段」「数据分析」预设，保留手动勾选。PDF 有五项，CSV 不含汇总，有四项。实际取消 CSV 所有选项并回读，只有日期、账单名、收入金额、支出金额四列，五笔收支完整。
- 图 4 可由 Android ICU 拒绝未转义的右花括号触发。已在 Android API 36、ICU 76.1 复现旧表达式第 11 位语法错误。修正占位符、单位、数字核验，兼容常规文本、分段正文和服务端返回的事件流，按原因区分失败提示。未配置模型时实测须用户明确选择「仅导出账单」才保存普通文件。摘要排版按中文断行，避免标点孤行。
- 图 3 命中准备查看副本时原文件读取失败的分支，截图不足以确定设备的下载目录失效原因。改为导出时直接准备并核验独立只读副本，再写入下载目录。打开和分享先用副本，缓存被清理后再从下载原件恢复，校验大小和 SHA-256。相关代码在 `data/BillExportFiles.kt`、`data/BillExport.kt`、`ui/screens/ExportedBillActions.kt`。
- 经用户允许，在独立 Android 36 模拟器使用 5 笔合成记录从 beta6 覆盖升级至 beta7，聊天发起导出，三份同名 PDF 生成不同摘要。外部测试查看器通过授权读取并渲染「2026年12月账单 (2).pdf」，与下载原件的 SHA-256 相同。移走演示原件后从完成弹窗再次打开，哈希仍一致。系统分享面板显示正确文件，未发送。旧版在该模拟器可打开第一份，无法复现用户机型特有的回读失败。
- 同一模拟器用独立离线测试包、最终 debug 数据层和模拟模型回复运行 `preparePdfAnalysis`。42 笔合成支出合计 650.43 元，正确回复通过，虚构金额被拦截。A/B/C 原生 PDF 共 10 页已渲染检查。样稿及界面截图位于 `output/single-entry-v1.5.3beta7-preview/`，测试记录 `tmp/beta7-analysis-device/instrument.txt`。未接触用户手机、真实账目或模型密钥，未联调真实在线服务。
- JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，116 套件 668 项测试通过，无失败、错误或跳过。日志 `tmp/gradle-1.5.3beta7-build84-final.log`。开工检查和重试云端反馈列表均遇到 TLS 握手失败（curl 35），未能核对新增反馈或附件，未改反馈状态，待恢复后补查。本轮 4 张截图原件已在忽略目录 `tmp/feedback-1.5.3beta7/` 留存核对。

## 1.5.3beta6 历史验收

- 本地签名包 `output/single-entry-v1.5.3beta6-build83.apk`，20,349,646 字节，SHA-256 为 `52E489887637B1F6346B5BA660795BE607E0F8FB35C21EF7B5DDEAF4446F50A9`。已核对实际包名与版本、非调试标志、ZIP 完整性、FileProvider、文件哈希及 APK v2 签名。证书与 1.5.2、beta1 至 beta5 一致。下一包构建号须高于 83，继续本地 Beta，未获确认前不转正式。
- 按用户偏好将「导出字段」移入「导出」左边的圆形三横线按钮。移除独立店铺分析卡片和常驻说明。选择 PDF 风格时点击标题右边的小闪电，蓝色为开启，只对本次确认生效。关闭汇总时只导出明细。
- 旧版本可能因为无店铺、无模型或回复未通过校验而直接导出，且旧分析只涉及店铺。新版本基于所选区间的收支汇总，允许没有地点、仅收入或关闭分类的账单使用 AI。成功后封面有 AI 账单解读；未生成时提示原因，由用户取消或明确选择「仅导出账单」。
- B 和 C 最后一页增加本地短评。关闭汇总时只保留明细，已用样稿核对金额、备注与分页。
- 「打开」和「分享」的旧错误处理未保存具体异常，不能从截图确认设备异常类型。已改由前台 Activity 启动，先准备独立只读副本，通过应用 FileProvider 临时授权，明确区分读取、授权和启动失败。下载目录的原文件不变。
- 开工时云端仍为 25 条反馈、6 份附件，未发现新增。用户四张截图已在忽略目录中核对哈希。JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，114 套件共 658 项通过，失败、错误与跳过均为 0，日志 `tmp/gradle-1.5.3beta6-build83.log`。未实际连接用户模型或操作手机。本轮尚未进行设备端界面、查看器和系统分享联调。
- 主要改动在 `ui/screens/BillExportScreen.kt`、`ui/screens/PdfStyleSheet.kt`、`ui/screens/SoftwareDataScreen.kt`、`ui/screens/ExportedBillActions.kt`、`LedgerViewModel.kt`、`data/PdfAnalysis.kt`、`data/PdfClosingNote.kt` 和 PDF 绘制层。后续优先确认设备打开与分享、模型兼容及 PDF 导出体验。

## 1.5.3beta5 历史验收

- 签名包 `output/single-entry-v1.5.3beta5-build82.apk`，20,349,585 字节，SHA-256 为 `8A5BAD2C5399E44A0CF5795090D10F66A7504C124EC1427292EC1E8664C42380`。已核对版本、包名、非调试标志、APK 内容、ZIP 完整性、交付哈希和 v2 签名。证书与 1.5.2 正式版及 beta1 至 beta4 一致。下一包构建号须高于 82。仅本地验收，未经用户确认不转正式。
- 用户选定三种 PDF 样式都可用，默认 C 松绿手账。软件数据与聊天入口共用先点「导出」、从底部选风格、再「确认导出」的流程。取消不写文件或发送模型请求。其余格式沿用直接导出。账单预览卡移除底部天数、笔数、日均支出与分隔线，保留日期和收支结余。
- A 橘色月刊去掉两处观察式文案，改用支出柱图、分类金额和店铺笔数。B 靛蓝对账单保留专业统计和分色表格。C 保留小店插画、日历及双栏手账。主动开启的 AI 店铺解读仍可使用。关闭汇总直接预览和导出明细，「数据分析」保留四列。
- 先核对了云端 25 条反馈和 6 份附件，未发现新增。三张用户截图已核对原件哈希，保存在 Git 忽略目录。JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功。112 套件、643 项通过，0 失败、错误或跳过。日志 `tmp/gradle-1.5.3beta5-build82.log`。Git 空白检查通过。
- A、B、C 三种样稿的金额、备注和分页均已在本机核对，样稿与原件不进入源码包。
- 重点文件包括 `ui/screens/PdfStyleSheet.kt`、`ui/screens/BillExportScreen.kt`、`data/BillExport.kt`、`data/PdfReportGenerator.kt`、`data/PdfInk.kt`、`data/PdfSeries.kt`、`data/PdfIllustrations.kt`、`data/PdfWarmCovers.kt`、`data/PdfBlueCover.kt`、`data/PdfLedgerDetails.kt`、`data/PdfNotebookDetails.kt`。

## 1.5.3beta4 历史验收

- 签名包 `output/single-entry-v1.5.3beta4-build81.apk` 共 20,316,819 字节，SHA-256 为 `B6849A1937BE2B5DF373321241E02DA3D37E11B34B279363EA10CF4B1077C07E`。已核对包名、非调试标志、版本、ZIP、交付哈希和 APK v2 签名，证书与 1.5.2、beta1 至 beta3 一致。未发布或切换更新清单。下一包构建号须高于 81，用户确认前不转正式。
- 单笔改名用带日期的确认问句。改标签在同名开关下显示前后标签，日期置下、金额右侧居中。导出完成弹窗在「分享」左侧新增「打开」，系统查看器可只读打开本地文件。
- 增加 CSV 和导出字段选择，聊天支持 CSV、数据分析预设和去掉备注或标签。PDF 合并重复总结，隐藏无意义的零值分析，按实际行高绘制每日明细，日期与小计垂直居中，备注独立换行。可选开启小橘店铺分析，匿名代号发给模型，店名在本地填入。
- 当时提供 A 橘色月刊、B 靛蓝对账单、C 松绿手账三份初稿，已在 beta5 按用户选择内置并调整。初稿、比较页及示例 CSV 只供本地检查。
- 开工核对云端 25 条反馈和 6 份附件，未见新增，未更改反馈状态。四张图与原 PDF 备份在忽略目录。JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，108 个套件 625 项通过，无失败、错误和跳过。日志 `tmp/gradle-1.5.3beta4-build81.log`。AI 测试使用模拟服务，未调用真实模型。尚未进行 beta4 设备端覆盖安装、界面、系统查看器和实际 Android PDF 渲染验收。
- 重点文件为 `data/BillExport.kt`、`data/CsvBillManager.kt`、`data/BillShopInsights.kt`、`data/PdfReportLayout.kt`、`data/PdfReportGenerator.kt`、`ui/screens/AssistantMutationDialogs.kt`、`ui/screens/BillExportScreen.kt` 和 `ui/screens/SoftwareDataScreen.kt`。

## 1.5.3beta3 历史验收

- 终端交付 `output/single-entry-v1.5.3beta3-build80.apk`，20,300,434 字节，SHA-256 为 `C583B49E1D3962CF08BBDACCAB509FBEF59A35049A70B8EB681F996558BE2179`。已核对包名、版本、非调试标志、ZIP 完整性、交付哈希及 APK v2 签名，证书与 1.5.2、beta1 和 beta2 一致。未发布或切换更新清单。下一包构建号须高于 80，用户确认前不转正式。
- 闲聊可以直接流式输出，工具轮分离可显示正文与工具内容。兼容接口一次返回时逐步显示。加粗文字不再露出星号。设置中隐藏标签规则和底部说明。修改名称和标签均合理时，先简短询问用户，之后仍需核对。
- 查账和实际修改结果使用默认展开的独立可滚动明细窗口，同屏最多五行。闲聊和纯汇总不附明细。四格式导出共用按月、按年、自定义日期和逐日预览。可以从「软件数据」和聊天进入，选择上次结果时仅在匹配子集中筛选。点「导出」才写文件。
- 开工核对云端 25 条反馈和 6 份附件，无新增，不改反馈状态。用户三张截图已在 `tmp/feedback-1.5.3beta3/` 核对哈希。共享账单名称差异尚未确认，本轮使用自行录入的演示数据。
- JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，105 个套件共 607 项通过，失败、错误和跳过均为 0。日志 `tmp/gradle-1.5.3beta3-build80.log`，单测结果在 `app/build/test-results/testDebugUnitTest/`。模型使用模拟服务回归，未调用真实模型或发送文件。
- 独立 Android 36.1 模拟器由 beta2 覆盖升级，19 笔演示账目保留。试验包导出 PDF、Excel、Markdown、TXT 并回读，7 笔老乡鸡支出均为 196 元。发现延迟加载历史卡片会挤走新消息，增加跟随保护。最终包验证了名称与标签分流、改名保留 8 元、改标签后显示记录、打车 3 笔 57.52 元、商家明细、聊天导出上次 7 笔并保留 30 日口径。自定义 12 月 1 日至 17 日，预览和 3 页 PDF 核对相符，14 笔支出 297.62 元、1 笔收入 5000 元。未发现应用崩溃日志。临时模拟器已清理。
- 使用图解 `output/single-entry-v1.5.3beta3-guide.html`，最终包 14 张截图位于 `output/single-entry-v1.5.3beta3-preview/`，另有 `output/single-entry-v1.5.3beta3-screenshots.zip`。本轮未在用户手机运行。

## 1.5.3beta2 历史验收

- 按用户截图更正了「把早餐改为咖啡」误判为分类的问题。普通单笔改名保留金额与标签，优先查找刚才新增的同名记录，支持「把早餐8元改成咖啡8元」「我说的是名字，不是标签」「第二笔改成16元」和省略主语的追问。历史操作不自动回写。
- 智能助手设置使用普通保存，取消模型保存前的远程测试请求。示例移入设置，从聊天进入可回填草稿。移除常驻撤销栏，保留文字撤销。消息区上下缘按滚动距离渐隐。收支弹窗保留逐笔选择，去掉全选栏，主按钮为「保存」。
- 「智能助手 → 标签规则」管理同名支出多标签和收入来源，可搜索、新增、修改和删除。保留手动修改和历史记录，撤销检查规则的新旧版本。时段分析增加最大单笔影响、笔均、高频小额和可比主类变化。
- 开发前核对云端 25 条反馈和 6 份附件，未发现新增，未修改状态。三张用户截图在忽略的 `tmp/feedback-1.5.3beta2/` 按哈希核对。此前共享账单名称仍待用户确认，未读取其内容。
- JDK 17 下 `:app:testDebugUnitTest :app:assembleRelease` 成功，101 个套件 576 项全部通过，失败、错误和跳过均为 0。日志为 `tmp/gradle-1.5.3beta2-build79.log`。本轮未进行设备覆盖安装、滚动视觉验收、真实账本写入和真实模型联调。
- 交付 `output/single-entry-v1.5.3beta2-build79.apk`，20,267,676 字节，SHA-256 为 `2C3390A7ADFB05736CE65173DFC575A6526C40AF6CC4A8CF714B315788A36741`。已核对包名、版本、非调试标志、ZIP 完整性、交付副本和 APK v2 签名。证书与 beta1、1.5.2 一致。仅供本地验收。下一包构建号须高于 79。

## 1.5.3beta1 历史验收

beta1 按用户要求合并原计划 beta1 和 beta2，集中开发「问小橘」账本操作。每次更新都需交付本地签名 APK 和后续文字路线。未经用户明确确认，不转正式版，不创建正式标签、公开发布或切换更新清单。

开工时检查了云端反馈目录，仍为 25 条记录、6 份图片，最近变动的记录与已解决备份一致。未发现新增，未更改反馈状态。

共享账单测试没有向主账本导入其他记录。

### beta1 构建与核验

- 本地签名包 `output/single-entry-v1.5.3beta1-build78.apk`，20,251,283 字节，SHA-256 为 `F953FDEAD07C9FAC8A5D01B99D24BD7E55790A457F76459B302670107BA20E3F`。实际包名、版本、非调试状态、ZIP 完整性、v2 签名与复制后的哈希已核对。签名证书与 1.5.2 正式包一致。
- JDK 17 执行 `:app:testDebugUnitTest :app:assembleRelease` 成功，97 个套件、554 项测试全部通过，失败、错误和跳过均为 0。日志 `tmp/gradle-1.5.3beta1-build78.log`。其中 35 项新增测试覆盖指令分流、权限、跨年和多标签、预算、同日重复、撤销冲突、显示与全部范围、模拟模型调用。Gradle 提示 SDK XML 版本兼容和弃用警告。
- 尚未在设备上验证覆盖安装、聊天界面、SQLite 实际写入与撤销或真实模型。建议先在隔离测试环境试「今天早餐8元，午餐15元」「把昨天的拿铁标签改成咖啡」「把下个月预算调整为2000元」，核对权限、选中项、撤销及重启后的保存结果。

### 1.5.3 Beta 开发清单

- [x] **按指令改分类。** 按日期、标题、店铺、原分类或上轮结果指定目标，支持替换、追加、移除标签，保留其他标签。预览可勾选以后同名沿用。模型生成的操作只能进入核对界面。
- [x] **明确操作范围。** 区分展示的子集和全部匹配。过期结果无法完整还原时需要重新查询。歧义单选、批量勾选，预览前后差异。示例入口在智能助手设置。
- [x] **操作权限和撤销。** 「更多功能 → 智能助手 → 账本操作权限」有仅查询、确认后执行（默认）、允许直接执行三档。仅明确唯一的本地单笔标签修改可直接保存。当前进程可撤销最近一次助手操作，变化的条目会跳过。删除保留回收站记录。
- [x] **更多聊天操作。** 单笔及多笔收支、修改名称、金额、日期、地点和备注、添加每日备注、调整平均与指定月份的支出预算及收入目标、批量删除和同日重复项核对。
- [x] **对话和分析。** beta2 已补充改口纠正、连续操作、规则管理和消费分析。后续根据验收反馈继续调整。
- [x] **转正式版。** beta9 为最后一个计划内 Beta，1.5.3 正式版使用构建 89。
- [x] **统一导出范围。** PDF、CSV、TXT、Markdown 和 Excel 共用所选月份、年份或自选日期范围及同一份本地统计。未结束的周期显示实际截止日，按已覆盖的自然日算日均。备注单列，多标签只计一次金额。
- [ ] **小橘总结。** 以可核验的汇总数据说明主要去向、同期变化和大额支出影响。缺少同期或预算时不猜测。支持预览、修改、重新生成或关闭。模型不可用时保留本地摘要及纯明细导出。
- [x] **三种 PDF 版式。** 首页和明细均随风格变化。自定义字段和纯数据模式沿用同一批记录。
- [ ] **回归验收。** 使用隔离的测试账单验证改标签前后总额不变、操作撤销、各格式统计一致、导入时跳过总结中的金额与日期，以及长账单跨页和离线导出。私有测试数据、密码和导出文件不进入 Git、APK 或源码包。

## 1.5.2 待验收

- 正式包尚未进行设备端覆盖安装、首次更新弹窗和常去地点长列表的滚动验收。此前模拟器验证针对 Beta 版本。
- 助手使用模拟模型完成回归，尚未接入真实模型做端到端验收。共享账单未使用线上真实数据验证写入、接收和删除。

## 已知问题

- 部分屏幕上，个性化页末项「分析与标签」在初始位置会被浮动底栏部分遮挡，上滑后可完整显示并点击。
- 1.3.9 等依赖旧匿名 OpenList 接口的已安装版本无法正常检查更新，按既定决定暂不处理。可从[最新正式版](https://github.com/CYNIC-CREEP/single-entry/releases/latest)下载签名 APK 覆盖安装，无需卸载。

## 当前任务相关文件

Kotlin 主源码以 `app/src/main/java/icu/freefeng/singleentry/` 为根，对应单测位于 `app/src/test/java/icu/freefeng/singleentry/`。

| 范围 | 核对入口 |
| --- | --- |
| 版本与正式更新 | 根目录 `app/build.gradle.kts`、`update/UpdateChecker.kt`、`update/ReleaseHighlights.kt`、`ui/SingleEntryApp.kt` |
| 弹窗与已读状态 | `ui/GlassDialog.kt`、`LedgerViewModel.kt`、`data/PreferencesStore.kt`、测试 `update/ReleaseHighlightsTest.kt` |
| 滚动与底栏 | `ui/screens/PlaceManagerScreen.kt`、`ui/screens/PersonalizationScreen.kt`、`ui/LedgerBottomBar.kt`、测试 `ui/screens/PlaceListEdgeTest.kt` |
| 账本与助手 | `data/LedgerDatabase.kt`、`data/DataTransferManager.kt`、`data/SharedBillManager.kt`、`LedgerAssistantViewModel.kt`、`data/AssistantAgent.kt` |
| Beta 聊天操作 | `data/AssistantLedgerActions.kt`、`data/AssistantLedgerTools.kt`、`ui/screens/AssistantChatScreen.kt`、`data/EntryRuleMemory.kt`、`TagSync.kt` |
| Beta2 对话、规则和分析 | `data/AssistantFollowUps.kt`、`data/AssistantChatHistory.kt`、`data/AssistantRules.kt`、`data/AssistantSpendingInsights.kt`、`ui/screens/AssistantScreens.kt`、`ui/screens/AssistantRuleManager.kt` |
| Beta 导出与回读 | `ui/screens/SoftwareDataScreen.kt`、`data/PdfReportGenerator.kt`、`data/TextBillManager.kt`、`data/MarkdownBillManager.kt`、`data/ExcelBillManager.kt`、`data/BillImportManager.kt` |
| Beta3 入口 | `data/AssistantChatRequests.kt`、`data/AssistantAgent.kt`、`data/AssistantToolProtocol.kt`、`data/LedgerAssistantClient.kt`、`ui/screens/AssistantChatScreen.kt`、`ui/screens/AssistantScreens.kt`、`data/BillExport.kt`、`ui/screens/BillExportScreen.kt` |
| Beta 写入与验证 | `AssistantBookkeeper.kt`、`data/AssistantMutation.kt`、`data/AssistantMutationStorage.kt`、`data/AssistantCommands.kt`、`data/AssistantEntryCommands.kt`、`data/AssistantTagCommands.kt`、`ui/screens/AssistantMutationDialogs.kt`、`app/build/test-results/testDebugUnitTest/` |
| 正式版历史验证记录 | `tmp/gradle-1.5.2-build77-publish.log`、`tmp/release-1.5.2/update-protocol-check.json`、`tmp/release-1.5.2/update-client-check.txt` |

## 1.5.2 设备验收建议

优先在获授权的测试设备上用 1.5.1 升级到公开的 1.5.2，核对账目、地点和标签保留情况，确认更新弹窗首次显示、关闭后重启不再显示。随后检查列表首尾渐隐、字母跳转和小屏底栏遮挡。

## 下一任 Codex 需要注意的事项

- 按 `AGENTS.md` 先读项目文档，再核对 Git 与相关代码。新一轮软件更新先检查云端反馈，按 `RELEASE_PROCESS.md` 处理。仅在用户要求时使用设备或模拟器。
- 早期本地验收包与公开包同为 1.5.2（77），以本页 APK 哈希识别公开包。已关闭过同版弹窗的设备不会因覆盖安装再次展示。新交付包的 `versionCode` 必须大于已交付的 Beta，不覆盖已发布资产。
- 不提交本地附件、反馈原文、构建产物或受控配置。发布归档从正式源码提交生成，按发布流程核验。
