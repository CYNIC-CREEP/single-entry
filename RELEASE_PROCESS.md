# Release Process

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

## 测试与 adb

```powershell
$env:JAVA_HOME='C:\path\to\jdk-17'
.\gradlew.bat :app:testDebugUnitTest --no-daemon
adb devices
adb install -r app\build\outputs\apk\release\app-release.apk
adb shell monkey -p icu.freefeng.singleentry 1
adb logcat -d -t 300 | Select-String 'AndroidRuntime|singleentry'
```

只有在用户要求 Android 设备验证、且设备已连接时执行安装/启动；UI 反馈应结合截图或层级检查。没有设备时只报告未验证。

## 发布前检查

1. 确认 `app/build.gradle.kts` 中 `versionCode` 递增、`versionName` 正确。
2. 运行单元测试和 Release 构建；检查 `git diff --check`、`git status`。
3. 对 APK 运行：

```powershell
Get-FileHash app\build\outputs\apk\release\app-release.apk -Algorithm SHA256
```

4. 确认 Release 说明只描述本版本功能，不泄露内部凭据、服务细节或用户数据。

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

`v1.3.9` 已发布并附带 APK；当前文档只记录流程，不执行新的发布操作。
