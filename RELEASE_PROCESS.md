# Release Process

## Beta 与正式版

- 每个对话只负责一个目标正式版。验收期间先交付本地签名 APK，版本名按 `X.Y.Zbeta1`、`X.Y.Zbeta2` 递增。当前目标为 `1.5.0`。
- `app/build.gradle.kts` 中的 `releaseVersion` 是目标版本，`betaIteration` 是本轮编号。每次交付可安装 APK 都递增 `apkVersionCode`，以便直接覆盖已安装的上一个包。
- Beta 只在本地 `output/` 交付，例如 `single-entry-v1.5.0beta1-build27.apk`。不创建 Release、tag、更新说明或公开安装包，不改公开 `version.json`。检查更新只消费 `X.Y.Z` 格式的正式版，正式版仍可覆盖升级已有 Beta。
- 用户明确确认正式化时，将 `betaIteration` 设为 `null`，使用更高的 `apkVersionCode` 重新构建。此时才准备更新说明，公开分发和更新同步按用户授权范围执行。
- 正式版更新弹窗的简短亮点保存在 `update/ReleaseHighlights.kt`，键为对应的正式版本号。应用在关闭弹窗时记录已读版本。本地正式包交付可独立完成，GitHub 和 OpenList 的公开发布按用户指令另行处理。
- 正式 APK 出来后，在本对话结束前更新 `CURRENT_TASK.md`（源码基线、版本、测试、APK 路径和 SHA-256、分发状态、未验证项和下一轮入口），按实际变更更新 `PROJECT_CONTEXT.md`、`DECISIONS.md` 和本文件，作为下一次新对话的交接材料。
- 默认只构建和核验安装包。仅在用户专门要求时使用 ADB、模拟器或真机。

## 构建环境

- 项目使用 Gradle Wrapper、JDK 17、Android SDK 36。
- PowerShell 示例：

```powershell
$env:JAVA_HOME='C:\path\to\jdk-17'
.\gradlew.bat :app:testDebugUnitTest --no-daemon
```

## 构建 APK

- Debug：`.\gradlew.bat :app:assembleDebug --no-daemon`
- Release：`.\gradlew.bat :app:assembleRelease --no-daemon`
- 输出目录：`app/build/outputs/apk/debug/` 与 `app/build/outputs/apk/release/`
- 当前 Release 文件：`app/build/outputs/apk/release/app-release.apk`
- 签名配置从根目录 `keystore.properties` 读取；不要在文档、命令历史或仓库中记录其密码。

## 测试与可选设备验证

```powershell
$env:JAVA_HOME='C:\path\to\jdk-17'
.\gradlew.bat :app:testDebugUnitTest --no-daemon
```

设备验证仅在用户提出要求时运行。

```powershell
adb devices
adb install -r app\build\outputs\apk\release\app-release.apk
adb shell monkey -p icu.freefeng.singleentry 1
adb logcat -d -t 300 | Select-String 'AndroidRuntime|singleentry'
```

只有在用户要求 Android 设备验证、且设备已连接时执行安装/启动；UI 反馈应结合截图或层级检查。没有设备时只报告未验证。

## 正式发布前检查

0. 检查云端项目反馈及其附件，修复并回归可核验问题；用户忽略/信息不足的反馈记录原因，不标为已完成。更新已核验反馈状态前备份原JSON，只改处理状态与说明，不改正文/附件。每次更新均执行这一步，不创建后台监控。
1. 确认 `app/build.gradle.kts` 中 `versionCode` 递增、`versionName` 正确。
2. 运行单元测试和 Release 构建；检查 `git diff --check`、`git status`。
3. 对 APK 运行：

```powershell
Get-FileHash app\build\outputs\apk\release\app-release.apk -Algorithm SHA256
```

4. 确认 Release 说明只描述本版本功能，不泄露内部凭据、服务细节或用户数据。
5. 比较远端正式版本、已交付 Beta 和待发布包。正式包的 versionCode 必须高于已交付 Beta 与远端正式版。验证APK签名与旧正式版证书一致，上传新文件不覆盖旧APK。
6. 新APK上传并回读校验后才更新原位置version.json；保留旧清单备份。1.3.11起通过内置公开账户myapp免密获取运行时会话，用账户相对路径读取清单/安装包元数据；JSON优先本站代理、下载不传认证头，不改变系统游客根目录或本地账本身份。确认远端旧versionCode小于新versionCode。该机制是启动/手动检查提示更新，不是后台消息推送或强制安装。
7. 当前游客根目录已受限，旧正式客户端的匿名绝对路径请求会失败；不能靠更新安装包改变旧客户端代码。按用户选择保持游客隔离，1.3.9用户须先手动安装1.3.11一次，后续使用免密会话检查更新。发布时分别验证myapp协议与游客旧协议，不把二者混淆，也不擅自恢复游客根目录为/。

## GitHub 发布

```powershell
git add <明确的文件>
git commit -m "Release X.Y.Z"
git push origin <branch>
git tag -a vX.Y.Z -m "Release X.Y.Z"
git push origin vX.Y.Z
gh release create vX.Y.Z app\build\outputs\apk\release\app-release.apk --title "vX.Y.Z" --notes-file <notes-file>
```

GitHub 仓库和默认分支应以 `git remote -v` / GitHub 当前状态为准；不要假定分支名。若上传带有用户数据或敏感文件，先停止并确认范围。

## OpenList 发布

当前应用的公开版本清单路径和 APK 目录可从 `app/src/main/java/icu/freefeng/singleentry/update/UpdateChecker.kt` 与最近的发布记录确认；当前已知路径为：

- Base URL：`https://pan.freefeng.icu`
- APK 目录：`/lanzou/Myapp/single entry/apk/`
- 版本清单：`/lanzou/Myapp/single entry/version.json`

上传方式是 OpenList API：先用本地安全凭据调用 `/api/auth/login`，再使用 `PUT /api/fs/put`，请求头包含 `Authorization`、URL 编码的 `File-Path` 和覆盖参数；覆盖前应确认目标路径。凭据、Token、Cookie 不写入本文件或脚本。

发布清单至少保持以下字段一致：`versionCode`、`versionName`、`apkPath`、`notes`、`publishedAt`。上传后用 `/api/fs/list` 或 `/api/fs/get` 只读核对文件名、大小、更新时间和清单内容；必要时用 SHA-256 与本地 APK 对照。

如果 OpenList API、目录或覆盖参数发生变化，以当前源码/服务端实际响应为准，并在确认长期变化后更新本文件；无法确认时标记待确认，不凭空补充。

## 当前发布状态

2026-11-30 已在 GitHub 发布 `v1.5.0`（versionCode 42），发布源码提交为 `434d8ec`。公开下载的 APK 与本地签名包 `output/single-entry-v1.5.0-build42.apk` 校验一致，校验值及验证范围见 `CURRENT_TASK.md`。[GitHub Release v1.5.0](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.0)

OpenList 公开更新清单为 1.3.11 / 25，发布等待用户指令。

`v1.3.11`（versionCode 25）于2026-10-17正式发布并附带APK；Release源码提交为 `1d60705`。GitHub地址：[single entry 1.3.11](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.3.11)。原OpenList的apk目录已新增 `single-entry-v1.3.11-build25.apk`，原version.json已切到1.3.11 /25，旧APK保留。

正式APK 3,126,116字节；SHA-256：`8E623D288610A33ABB6EB8C138F9CD4C7410CCE7779790C8EAB0EB7E8C718AC8`。GitHub和OpenList完整下载回读均一致，v2签名与旧v1.3.9正式包一致。更新采用myapp免密会话，不放开游客目录；旧版需手动升级一次。桌面核验底层CDN如遇默认TLS握手失败，可使用curl的TLS1.2和IPv4选项，不能关闭证书校验。
