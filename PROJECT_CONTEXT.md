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
- `ui/SingleEntryApp.kt`：今日、分析、我的三页横向导航与底栏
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

应用以单 Activity + Compose 为核心，三页通过 `HorizontalPager` 切换；账单和地点保存在本地 SQLite，设置保存在偏好存储。已完成支出/收入、日周月统计、每日账目、预算与收入目标、地点管理、多级标签和店铺识别、合并同类统计、其他账单、撤销/回收站、导入导出、PDF/Markdown 分享、共享账单、反馈历史、主题配色/背景图案、平滑深色模式、系统夜间模式跟随、字体/布局设置、每日自定义提醒等能力。

## 网络与发布

应用内存在版本检查、共享账单、反馈和地点目录等网络功能；其服务端点和公开路径以当前源码为准。Android APK 通过 Gradle 生成，GitHub 使用 tag 和 Release 分发，OpenList 用于公开版本清单和 APK 分发。具体命令与路径见 `RELEASE_PROCESS.md`，不要把凭据写入项目文档。
