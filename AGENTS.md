# Codex 工作规则

- 技术栈：Kotlin、Android、Jetpack Compose、Material 3；Gradle Kotlin DSL，JDK 17，Android SDK 36。数据层以 SQLite/`SQLiteOpenHelper` 与 `SharedPreferences` 为主，导入导出使用本地文件与系统分享能力。
- 目录约定：业务代码在 `app/src/main/java/icu/freefeng/singleentry/`；资源在 `app/src/main/res/`；单元测试在 `app/src/test/`；构建入口是根目录 `gradlew` / `gradlew.bat`。
- 修改前先阅读 `README.md`、本文件、`PROJECT_CONTEXT.md`、`CURRENT_TASK.md`、`DECISIONS.md`，再阅读与任务直接相关的 ViewModel、数据类、屏幕和测试；先理解现有实现，再改代码。
- 尊重当前架构，优先最小必要修改；不进行无理由的大型重构，不随意删除已有功能，不把临时方案扩散成全局架构。
- 修改完成后至少运行相关单元测试；涉及整体构建时运行 `:app:testDebugUnitTest` 和目标 APK 构建任务。构建应使用 JDK 17。
- Android 交互、启动性能、夜间模式、通知、Manifest 或安装包相关功能，在有设备且用户要求时用 `adb devices`、安装/启动和必要的 `logcat` 验证；无设备时记录为未验证，不伪造结果。
- 遇到复杂架构问题、状态竞态或连续修补仍无效时，停止机械修改，重新梳理状态流、生命周期和数据边界后再行动。
- 发布前检查版本号、构建产物、测试结果、`git diff --check`、Git 工作区、Release 说明和 APK SHA-256；确认没有把调试文件或秘密带入发布内容。
- 每轮任务结束必须更新 `CURRENT_TASK.md`；产生长期技术决策时更新 `DECISIONS.md`；发布流程发生长期变化时更新 `RELEASE_PROCESS.md`。
- 每轮软件更新先检查项目云端反馈及附件，并处理可核验问题；无法读取或用户要求忽略的反馈明确记录，不猜测完成。只有已修复且测试通过的条目才更新处理状态，保留正文/图片与原始备份。此规则是更新流程，不代表可以在后台定时访问或擅自发布。
- 绝不把密码、Token、API Key、签名密码、Cookie 或其他秘密写入 Markdown 文件或 Git 仓库；命令示例使用占位符或环境变量名。
