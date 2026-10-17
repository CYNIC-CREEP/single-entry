# Project Context

## 项目名称

single entry（小橘账本），本地优先的 Android 记账应用。

## 项目目的与场景

帮助个人快速记录日常支出与收入，按日、周、月查看账单和分析；支持自定义标签、地点、预算、主题及数据备份，适合主要在手机上离线使用。

## 技术栈

- Kotlin + Android Gradle Plugin + Gradle Kotlin DSL
- Jetpack Compose、Material 3、Compose Foundation Pager
- Java 17 / JDK 17，compileSdk/targetSdk 36，minSdk 26
- SQLite（`SQLiteOpenHelper`）持久化账单与地点；`SharedPreferences` 持久化偏好、反馈历史和共享记录
- Android `AlarmManager`、通知渠道与 `BroadcastReceiver` 实现每日提醒

## 主要模块

- `MainActivity`：系统夜间模式监听、窗口边到边和 Compose 入口
- `ui/SingleEntryApp.kt`：首页、分析、我的三页横向导航与底栏
- `ui/screens/HomeOverviewCards.kt`、`data/HomeOverviewSnapshot.kt`：首页正方形周期卡、预算摘要、日期刷新及统计聚合
- `LedgerAssistantViewModel.kt`、`data/AssistantSettingsStore.kt`、`LedgerAssistantFacts.kt`、`LedgerAssistantClient.kt`、`AssistantProviders.kt`、`AssistantReport.kt`、`ui/screens/AssistantScreens.kt`：本地统计与预测、预置/检测模型、加密配置、前台主动分析、报告缓存与模块化展示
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

应用以单 Activity + Compose 为核心，三页通过 `HorizontalPager` 切换；账单和地点保存在本地 SQLite，设置保存在偏好存储。首页正方形卡片左右切换今日/本周/本月/本年度支出，下方显示预算余额、置顶备注及最近三笔收支，完整明细进入现有账单页；首页内通过 `VerticalPager` 上下切换概览与智能助手。已完成支出/收入、每日账目、预算与收入目标、地点管理、多级标签和店铺识别、合并同类统计、其他账单、撤销/回收站、导入导出、PDF/Markdown 分享、共享账单、反馈历史、纯色主题、平滑深色模式、系统夜间模式跟随、字体/布局设置、每日自定义提醒等能力。默认主题槽位 0 为暖米白，其余主题编号保持兼容；所有配色均不再绘制背景图案。

智能助手使用本地核算和消费趋势估算作为事实输入，再向用户配置的 HTTPS Chat Completions 兼容接口请求解读。发送分类汇总、收支、预算与预测口径；仅在助手前台可见时主动分析。首次无报告可生成一次；后续自动刷新须同时满足上次成功报告超过12小时与退出后重新进入应用，在重进时判断时长，不用页面计时器。翻页、账目变化或持续停留不触发新报告；保留上次结果并标注账目变化，允许手动刷新。失败在本次前台会话不重试，下一次重进也遵守12小时冷却；更换连接清缓存，只调整自动开关不清缓存。API Key 由 Android Keystore 加密并与普通偏好分开保存，配置及报告缓存不进入备份或迁移。内置 DeepSeek 与 MiMo 预设，模型识别调用对应服务的 models 列表接口，检测失败时仍可手动选择预置或填写。账单仍然本地优先，助手只读，不执行账单修改。

“问一问”使用独立简短身份，默认直接回答，明确要求详细分析才展开。问答汇总覆盖主账本全部历史有效收支、全部月份、收入来源、已保存单级/多级标签和内置标签目录，金额本地核算，隐藏标签不剔除历史记录，多标签重叠不重复加进总额。问答指纹独立覆盖历史变更；首页报告仍只使用原本月分析摘要与原缓存规则。回收站、备注、未来记录和隔离的其他账单不混入主账本合计；不发送逐笔标题/备注/店铺或个人资料。

## 网络与发布

应用内存在版本检查、共享账单、反馈和地点目录等网络功能；其服务端点和公开路径以当前源码为准。Android APK 通过 Gradle 生成，GitHub 使用 tag 和 Release 分发，OpenList 用于公开版本清单和 APK 分发。具体命令与路径见 `RELEASE_PROCESS.md`，不要把凭据写入项目文档。

反馈/纠错日志使用独立的公开提交账户运行时会话，API路径相对账户根目录；管理员凭据只供本机维护，绝不进入APK。反馈处理状态由云端维护，同步失败会显示缓存提示，不因软件升级自动完成。历史状态请求优先走本站代理，下载不传认证头。共享渐隐顶栏严格裁剪安全区内滚动内容，防止绘制到状态栏。

1.3.11起更新检查也复用myapp免密公开项目会话，用相对路径读取版本清单和安装包元数据；只用于网盘访问，不改变本地账本用户身份，令牌仅在内存。游客根目录受限时旧版匿名更新协议不可用，必须先手动升级一次；不擅自放开游客根目录。

“我”页设置及其子页面复用 `SettingsScaffold` 的渐隐顶栏与安全区裁剪，普通列表将顶栏高度并入滚动内容留白，固定筛选布局保留固定区域。账本分析页和每月预算容器采用无新增描边的分层柔和外阴影；分页/动画容器独占阴影，内部Card不重复绘制，避免底角叠影被裁剪。结余卡保留主题协调的浅棕色，预算输入框原有细线保留，不改变无关页面卡片或主题编号。首页只有三个固定概览区块，由 `HomeOverviewLayout` 一次测量内容和提示区域：短内容时提示填入剩余空间并居中，长内容时仅保留紧凑提示和实际底栏避让，不依赖大段固定留白。

支出/收入录入提供名称末尾金额的手动下移箭头：用户点击才拆分，已有不同金额先确认替换；备注不解析。独立纯函数约束正数、两位以内小数和现有金额上限，不改变剪贴板解析、账单存储及保存逻辑。
