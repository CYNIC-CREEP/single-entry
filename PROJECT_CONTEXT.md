# Project Context

## 项目名称

single entry（小橘账本），本地优先的 Android 记账应用。

## 项目目的与场景

帮助个人快速记录日常支出与收入，按日、周、月查看账单和分析；支持自定义标签、地点、预算、主题及数据备份，适合主要在手机上离线使用。

## 当前正式版本

1.5.1 已在 GitHub 和 OpenList 发布，Android versionCode 为 65。百度网盘与蓝奏云的正式清单均可读。1.3.11 的更新检查通过公开项目会话读取蓝奏云清单。沿用匿名接口的早期版本可以从 GitHub 下载 APK 覆盖安装。[GitHub Release v1.5.1](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.1)

## 1.5.0 开发与交付

1.5.0 已在 GitHub 和 OpenList 发布，Android versionCode 为 42。每个对话只负责一个目标正式版，正式包经用户验收确认后重建，并在切换对话前完成交接。构建与分发口径见 `RELEASE_PROCESS.md`。[GitHub Release v1.5.0](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.0)

应用内更新摘要由 `update/ReleaseHighlights.kt` 按正式版本提供。关闭摘要后，本地偏好记录已读版本。

1.5.0 的问答流水线由 `AssistantQueryPlan`、`AssistantLedgerTool` 和 `AssistantAgent` 负责，将自然语言转成受限的查询计划，再从主账本 SQLite 快照本地核算并交给模型解读。结果区按范围呈现本地金额与可展开账目。

根分页的请求和水滴镜片位于 `LedgerBottomBar.kt` 与 `SingleEntryApp.kt`。主要首页和设置子页用 `SubpageTransitionHost` 加 `subpageOrigin` 接入四边展开、收拢的可逆容器变换。模块外阴影随原卡片绘制，转场呈现卡面与页面内容。源与目标无法测量到同一宿主时直接路由。

独立聊天页由账单分析右下角的“问”开启。当天聊天可继续提问，过去日期由左上角历史菜单回看、长按确认删除。会话写入应用私有 no-backup 目录，按本地自然日存档。同日的追问使用当前连接和账本快照能验证的上一轮查询；历史模型回复和本机统计保留，逐笔账目需与当前记录修订一致才能展开。

## 技术栈

- Kotlin + Android Gradle Plugin + Gradle Kotlin DSL
- Jetpack Compose、Material 3、Compose Foundation Pager
- Java 17 / JDK 17，compileSdk/targetSdk 36，minSdk 26
- SQLite（`SQLiteOpenHelper`）持久化账单与地点；`SharedPreferences` 持久化偏好、反馈历史和共享记录
- Android `AlarmManager`、通知渠道与 `BroadcastReceiver` 实现每日提醒

## 主要模块

- `MainActivity`：系统夜间模式监听、窗口边到边和 Compose 入口
- `ui/SingleEntryApp.kt`：首页和我的两页横向导航与图标底栏
- `ui/screens/HomeOverviewCards.kt`、`data/HomeOverviewSnapshot.kt`：首页可收起的周期统计行、预算摘要、日期刷新及统计聚合
- `LedgerAssistantViewModel.kt`、`data/AssistantSettingsStore.kt`、`LedgerAssistantFacts.kt`、`LedgerAssistantClient.kt`、`AssistantProviders.kt`、`ui/screens/AssistantScreens.kt`：对话、本地统计、预置/检测模型与加密配置
- `ui/screens/`：今日账目、分析、个人设置、预算、地点、标签、其他账单、反馈和提醒页面
- `LedgerViewModel` / `OtherLedgerViewModel`：账单状态、保存/修改/删除、导入导出、更新检查和提醒同步
- `data/Models.kt`、`LedgerDatabase.kt`：账单、地点、分类及 SQLite 存储
- `PreferencesStore.kt`：预算、主题、深色模式、布局、合并统计、标签、提醒和个人资料偏好
- `data/EntryClassifier.kt`、`PlaceRecognizer.kt`、`MultiLevelCategories.kt`：关键词/地点识别与多级标签
- `data/DataTransferManager.kt`、`ExcelBillManager.kt`、`MarkdownBillManager.kt`、`PdfReportGenerator.kt`：备份、恢复及多格式导入导出
- `data/SharedBillManager.kt`、`UserCloudSubmissionManager.kt`、`PlaceCloudCatalogManager.kt`：共享账单、反馈和地点目录的网络交互
- `data/DailyReminderManager.kt`、`ui/screens/DailyReminderSettingsScreen.kt`：每日通知提醒
- `update/UpdateChecker.kt`：读取版本清单并解析更新 APK 地址

## 重要目录

- `app/src/main/java/icu/freefeng/singleentry/`：生产代码
- `app/src/main/res/`：Android 资源、主题和图标
- `app/src/test/java/icu/freefeng/singleentry/`：本地单元测试
- `app/build/outputs/apk/`：Gradle APK 输出
- `keystore.properties`、`local.properties`：本机配置，禁止写入文档或提交秘密内容

## 当前架构与已完成能力

应用以单 Activity + Compose 为核心，根页通过 `HorizontalPager` 在首页与我的之间切换。首页初始显示今日支出，点开查看收入和结余。今日、本周、本月和年度在支出卡循环排列，共用预算卡的展开状态。完整预算卡默认叠在支出卡背后，从任意周期支出卡向下拖即可抽出，从支出卡或预算卡向上拖可收回。支出和预算的分页视口延伸至屏幕两侧，卡片静止时按同一左右边距对齐。显示预算时可左右循环切到分析入口，点击后通过 `SubpageTransitionHost` 打开分析页，返回收回原卡。下方保留今日账目及置顶备注和最近六笔收支，顶部书本进入账单。默认字体为内置小赖手写，SQLite、偏好存储、主题槽位和备份结构沿用原有方案。

智能助手把主账本查询计划送回本机筛选与核算，再让用户配置的 HTTPS Chat Completions 兼容接口解读统计结果。API Key 由 Android Keystore 加密保存，配置不进入备份。内置 DeepSeek 与 MiMo 预设，可识别 models 列表或手填模型。beta7 起主动报告页面及开关移除，查账只由用户提问触发。

“问一问”使用独立简短身份，默认直接回答，明确要求详细分析才展开。问答汇总覆盖主账本全部历史有效收支、月份、收入来源和当前多级标签，包括从旧账目分类转换的标签。金额由本地核算，隐藏标签不剔除已有记录，多标签交易不会重复计入总额。回收站、备注、未来记录和隔离的其他账单不混入主账本合计。逐笔明细只在设备上展开。

问答可按标签、收入来源、账目名称和店铺筛选。本机聚合已记店铺、自定义地点与别名、内置店铺目录和餐饮标签来识别地点类型。店铺近期问题未明确日期时按含当天 30 个自然日计算，追问可沿用已有时间范围。明确询问店铺或商品时，设备可在匹配结果中取限量名称摘要供本轮模型回答，区分已记店铺和从标题识别的店铺。普通统计问题使用聚合结果。模型失败时已取得的本机结果仍可展开。相关账目按日期分组，金额和日期以本地交易为准。

独立聊天页按天呈现问题和回复，请求中保留既有消息。账本快照与模型连接状态用于判断当前结果是否仍可用。餐次汉字通过 Compose 当前字体解析器使用所选主题字体，按画布尺寸及字体度量居中。

## 网络与发布

应用内存在版本检查、共享账单、反馈和地点目录等网络功能；其服务端点和公开路径以当前源码为准。Android APK 通过 Gradle 生成，GitHub 使用 tag 和 Release 分发，OpenList 用于公开版本清单和 APK 分发。具体命令与路径见 `RELEASE_PROCESS.md`，不要把凭据写入项目文档。

反馈/纠错日志使用独立的公开提交账户运行时会话，API路径相对账户根目录；管理员凭据只供本机维护，绝不进入APK。反馈处理状态由云端维护，依次为待处理、处理中和已解决。维护端审阅正文和结束处理时回写对应状态，App 历史刷新读取该状态，同步失败时显示缓存提示。历史状态请求优先走本站代理，下载不传认证头。共享渐隐顶栏严格裁剪安全区内滚动内容，防止绘制到状态栏。

1.3.11起更新检查也复用myapp免密公开项目会话，用相对路径读取版本清单和安装包元数据；只用于网盘访问，不改变本地账本用户身份，令牌仅在内存。游客根目录受限时旧版匿名更新协议不可用，可用官方签名包覆盖升级一次。当前启动与手动检查都按百度网盘、蓝奏云、GitHub 的顺序回退。

「更多功能 → 同步地点与标签到云端」可在一次预览中选择并提交标签识别词和常去地点。候选先在设备上预览，标签提交只有词与类别，地点提交只有名称与类型。发布维护者通过本地回读工具整理候选，复核通过的词与店铺随下一个包内置。

“我”页设置及其子页面复用 `SettingsScaffold` 的渐隐顶栏与安全区裁剪，普通列表将顶栏高度并入滚动内容留白，固定筛选布局保留固定区域。设置分组、账单摘要、标签、常去地点、回收站和共享账单等模块复用首页账目卡的柔和外阴影，独立账目行使用较轻阴影。分页与可滑动容器在内容裁剪外绘制阴影。每月预算顶部的概览、支出状态和收入状态各占一行。下方同一容器左右切换本月与平均预算，点按金额框编辑，改动后用确认勾保存。首页尾部仅留浮动操作和底栏所需的滚动空间。

支出/收入录入提供名称末尾金额的手动下移箭头：用户点击才拆分，已有不同金额先确认替换；备注不解析。独立纯函数约束正数、两位以内小数和现有金额上限，不改变剪贴板解析、账单存储及保存逻辑。
