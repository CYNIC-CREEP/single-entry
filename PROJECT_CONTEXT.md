# Project Context

## 项目名称

single entry（小橘账本），本地优先的 Android 记账应用。

## 项目目的与场景

帮助个人快速记录日常支出与收入，按日、周、月查看账单和分析；支持自定义标签、地点、预算、主题及数据备份，适合主要在手机上离线使用。

## 1.5.0 开发与交付

1.5.0 已在 GitHub 发布，Android versionCode 为 42，OpenList 发布等待用户指令。每个对话只负责一个目标正式版，正式包经用户验收确认后重建，并在切换对话前完成交接。构建与分发口径见 `RELEASE_PROCESS.md`。[GitHub Release v1.5.0](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.0)

应用内更新摘要由 `update/ReleaseHighlights.kt` 按正式版本提供。关闭摘要后，本地偏好记录已读版本。

1.5.0 的问答流水线由 `AssistantQueryPlan`、`AssistantLedgerTool` 和 `AssistantAgent` 负责，将自然语言转成受限的查询计划，再从主账本 SQLite 快照本地核算并交给模型解读。结果区按范围呈现本地金额与可展开账目。

根分页的请求和水滴镜片位于 `LedgerBottomBar.kt` 与 `SingleEntryApp.kt`。主要首页和设置子页用 `SubpageTransitionHost` 加 `subpageOrigin` 接入可逆容器变换，源与目标无法测量到同一宿主时直接路由。分析明细和原有弹窗保留当前交互。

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

应用以单 Activity + Compose 为核心，根页通过 `HorizontalPager` 在首页与我的之间切换。首页默认显示今日支出，点开查看收入和结余，左滑查看本周、本月与年度。今日卡右滑出现账单分析入口，点击后通过 `SubpageTransitionHost` 打开独立子页，返回收回原卡。首页下方保留置顶备注、最近六笔收支与预算进度，顶部书本进入账单。默认字体为内置小赖手写，SQLite、偏好存储、主题槽位和备份结构沿用原有方案。

智能助手把主账本查询计划送回本机筛选与核算，再让用户配置的 HTTPS Chat Completions 兼容接口解读统计结果。API Key 由 Android Keystore 加密保存，配置不进入备份。内置 DeepSeek 与 MiMo 预设，可识别 models 列表或手填模型。beta7 起主动报告页面及开关移除，查账只由用户提问触发。

“问一问”使用独立简短身份，默认直接回答，明确要求详细分析才展开。问答汇总覆盖主账本全部历史有效收支、月份、收入来源和已保存的单级、多级标签。金额由本地核算，隐藏标签不剔除已有记录，多标签交易不会重复计入总额。回收站、备注、未来记录和隔离的其他账单不混入主账本合计。逐笔明细只在设备上展开。

问答可按标签、收入来源和账目名称筛选。模型失败会清楚标记本机查询，已取得的本机结果仍可展开。相关账目按日期分组，金额和日期以本地交易为准。

提问浮层采用屏幕约束内的固定高度与内部滚动，发送期间保留上一条回答并标注对应问题，避免清空回复引起浮层锚点跳动；账本上下文或连接改变仍清理过期回答。餐次汉字通过Compose当前字体解析器使用所选主题字体，保留Canvas尺寸及字体度量居中，不再强制系统粗体。

## 网络与发布

应用内存在版本检查、共享账单、反馈和地点目录等网络功能；其服务端点和公开路径以当前源码为准。Android APK 通过 Gradle 生成，GitHub 使用 tag 和 Release 分发，OpenList 用于公开版本清单和 APK 分发。具体命令与路径见 `RELEASE_PROCESS.md`，不要把凭据写入项目文档。

反馈/纠错日志使用独立的公开提交账户运行时会话，API路径相对账户根目录；管理员凭据只供本机维护，绝不进入APK。反馈处理状态由云端维护，同步失败会显示缓存提示，不因软件升级自动完成。历史状态请求优先走本站代理，下载不传认证头。共享渐隐顶栏严格裁剪安全区内滚动内容，防止绘制到状态栏。

1.3.11起更新检查也复用myapp免密公开项目会话，用相对路径读取版本清单和安装包元数据；只用于网盘访问，不改变本地账本用户身份，令牌仅在内存。游客根目录受限时旧版匿名更新协议不可用，必须先手动升级一次；不擅自放开游客根目录。

“我”页设置及其子页面复用 `SettingsScaffold` 的渐隐顶栏与安全区裁剪，普通列表将顶栏高度并入滚动内容留白，固定筛选布局保留固定区域。账本分析页和每月预算容器采用无新增描边的分层柔和外阴影；分页/动画容器独占阴影，内部Card不重复绘制，避免底角叠影被裁剪。结余卡保留主题协调的浅棕色，预算输入框原有细线保留，不改变无关页面卡片或主题编号。首页滚动内容到预算卡结束，尾部仅留浮动操作和底栏所需的滚动空间。

支出/收入录入提供名称末尾金额的手动下移箭头：用户点击才拆分，已有不同金额先确认替换；备注不解析。独立纯函数约束正数、两位以内小数和现有金额上限，不改变剪贴板解析、账单存储及保存逻辑。
