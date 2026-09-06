# 技术决策记录

## 2026-09-05：采用单 Activity + Jetpack Compose 页面架构

决定：应用以单 Activity 承载 Compose，今日、分析、我的使用 `HorizontalPager` 和底栏切换。

原因：当前实现和页面动画已经围绕该结构完成，便于共享状态并保持横向切换体验。

影响：导航、切换动画和冷启动优化应在现有 `SingleEntryApp` / `MainActivity` 内做最小修改；不要为单个页面问题改成多 Activity 或引入完整导航重构。

## 2026-09-05：账单主数据使用 SQLite，偏好使用 SharedPreferences

决定：账单、地点和回收站继续由 `SQLiteOpenHelper` 管理；主题、预算、标签、提醒、个人资料等设置继续由 `PreferencesStore` 封装的 `SharedPreferences` 管理。

原因：这是当前稳定实现，已有数据库版本和备份/恢复兼容逻辑。

影响：新增字段必须考虑数据库升级或偏好默认值与迁移；不要无必要迁移到 Room/DataStore。

## 2026-09-05：主题由 Compose 自己控制，系统夜间模式只作为输入

决定：`MainActivity` 监听系统夜间状态，`SingleEntryTheme` 通过 Compose 颜色插值、背景图案和 `Crossfade` 呈现主题；Android 资源夜间限定保持稳定，避免系统重建造成闪烁。

原因：用户要求跟随系统并平滑、缓慢切换，直接依赖资源重建会产生黑屏/闪烁。

影响：修改主题时必须保留 `resolveDarkTheme`、颜色动画和窗口边到边配置；不要重新启用会触发整 Activity 重建的强制深色方案。

## 2026-09-05：每日提醒使用 AlarmManager + BroadcastReceiver

决定：每日提醒由 `DailyReminderManager` 创建通知渠道、安排不精确每日闹钟，`DailyReminderReceiver` 发出通知；Android 13+ 请求通知权限。

原因：功能需要在应用不在前台时提醒，且当前项目不依赖额外后台服务框架。

影响：提醒开关/时间变化必须调用同步逻辑；Manifest 权限和 receiver 声明、备份字段需保持一致。

## 2026-09-05：版本发布同时维护版本清单与 GitHub Release

决定：版本号位于 `app/build.gradle.kts`；APK 由 Gradle Release 任务生成，GitHub 用 `vX.Y.Z` tag 和 Release 附件分发，公开版本清单与 APK 另按 `RELEASE_PROCESS.md` 的 OpenList 流程维护。

原因：应用内更新检查依赖版本清单，GitHub 用于源码与 Release 分发，两者承担不同用途。

影响：发布时必须保证 versionCode/versionName、APK 文件名、版本清单和 tag 一致；任何凭据只通过本地安全配置提供。
