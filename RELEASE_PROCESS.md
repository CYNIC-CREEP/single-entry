# Release Process

## Beta 与正式版

- 每个对话只负责一个目标正式版。验收期间先交付本地签名 APK，版本名按 `X.Y.Zbeta1`、`X.Y.Zbeta2` 递增。
- `app/build.gradle.kts` 中的 `releaseVersion` 是目标版本，`betaIteration` 是本轮编号。每次交付可安装 APK 都递增 `apkVersionCode`，以便直接覆盖已安装的上一个包。
- Beta 只在本地 `output/` 交付，例如 `single-entry-v1.5.0beta1-build27.apk`。不创建 Release、tag、更新说明或公开安装包，公开 `version.json` 和 `update.json` 记录正式版。检查更新只消费 `X.Y.Z` 格式的正式版，正式版仍可覆盖升级已有 Beta。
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

0. 检查云端项目反馈及附件，按下方「维护反馈状态」审阅和处理可核验的问题。完成并验证处理结果后更新对应状态。
1. 确认 `app/build.gradle.kts` 中 `versionCode` 递增、`versionName` 正确。
2. 运行单元测试和 Release 构建；检查 `git diff --check`、`git status`。
3. 对 APK 运行：

```powershell
Get-FileHash app\build\outputs\apk\release\app-release.apk -Algorithm SHA256
```

4. 确认 Release 说明只描述本版本功能，不泄露内部凭据、服务细节或用户数据。
5. 比较远端正式版本、已交付 Beta 和待发布包。正式包的 versionCode 必须高于已交付 Beta 与远端正式版。验证APK签名与旧正式版证书一致，上传新文件不覆盖旧APK。
6. OpenList 两端的新 APK 都上传并回读校验后，再更新对应正式清单。保留旧清单备份，确认远端旧 versionCode 小于新 versionCode。蓝奏云自 1.3.11 起使用公开项目会话和账户相对路径读取清单及 APK 元数据，JSON 优先走本站代理。下载时不传会话认证头，继续按已有游客权限和本地账本身份运行。
7. 验证当前项目会话和百度游客公开入口。1.3.9 等旧客户端在当前游客隔离配置下无法用匿名接口读取更新，已安装旧版无法由后续版本修复，暂不处理。受影响的用户可从百度项目目录或 GitHub Release 下载较新的官方签名 APK 覆盖安装，保留现有账本。1.3.11 起可以用公开项目会话读取更新。

## 维护反馈状态

- 审阅前可核对云端记录的目录和状态。开始审阅某条反馈正文时运行 `python tools/review_feedback.py read <反馈ID>`。工具会把该条待处理记录切换为处理中，回读确认后显示正文。
- 核验处理结果后运行 `python tools/review_feedback.py resolve <反馈ID> --resolution "处理结果"`，回读确认为已解决。已删除的记录保留其终态。
- 每次按精确 ID 处理一条记录。原始 JSON 及回读结果留在 Git 忽略的本地备份目录。历史反馈页刷新后显示最新云端状态。

## GitHub 发布

```powershell
git add <明确的文件>
git commit -m "Release X.Y.Z"
git push origin <branch>
git tag -a vX.Y.Z -m "Release X.Y.Z"
git push origin vX.Y.Z
gh release create vX.Y.Z output\single-entry-vX.Y.Z-buildN.apk --title "vX.Y.Z" --notes-file <notes-file>
```

GitHub 仓库和默认分支应以 `git remote -v` / GitHub 当前状态为准；不要假定分支名。文件名中的 X.Y.Z 和 N 分别替换为实际正式版本和构建号，供客户端识别。用户要求先验收时，等待确认上传后再执行发布，使用与验收包 SHA-256 一致的文件。若上传带有用户数据或敏感文件，先停止并确认范围。

## OpenList 同步上传

收到用户上传 OpenList 的指令后，同批写入蓝奏云和百度网盘对应目录。使用同一份交付文件，百度按版本号归档。现有服务为 `https://pan.freefeng.icu`。

| 渠道 | 正式 APK 与配套资料位置 | 正式清单 |
| --- | --- | --- |
| 蓝奏云 | `/lanzou/Myapp/single entry/apk/` 放 APK，源码与适用资料按现有项目目录归档 | `/lanzou/Myapp/single entry/version.json` |
| 百度网盘 | `/baidu/03.工具/24.Personal/3_SingleEntry/<版本号>/` 下放 `apk`、`源码`、`文档` | 项目根的 `update.json`，游客读取路径为 `/24.Personal/3_SingleEntry/update.json` |

1. 比对两端现有正式版号，保留两份原始清单。确认待交付 APK 的签名、包名、版本号、实际字节数和 SHA-256。
2. 用本地安全凭据取得 OpenList 会话，上传到对应目录。先上传包和资料，再按两端各自的读取方式回读。同步未完成时保留旧清单可用并记录哪一端待补。凭据保存在本机受控配置。
3. 两端新 APK 都回读验证后再切换各自的正式清单。两份清单指向同版、同一字节的 APK。蓝奏云沿用现有 `versionCode`、`versionName`、`apkPath`、`notes`、`publishedAt`。百度沿用现有归档结构，写入游客可解析的 `apkPath`、`apkSize`、`sha256` 和数组形式的 `notes`。GitHub 资产地址可以在百度清单中作为补充字段。
4. 用蓝奏云公开项目会话和百度游客入口各验证一次清单、可下载地址、实际字节数和 SHA-256。旧 APK 和上次清单的备份应可回读。

需供客户端下载的字体和已公布的店铺目录可按项目实际结构放进 `项目资料` 或独立目录。字体随附适用的来源与许可证。待处理反馈及附件使用受限权限位置，保留原始备份和处理状态，并按本文件的发布检查核对范围。与蓝奏云下线相关的路径切换和旧版升级验证见 `CURRENT_TASK.md`。

## 版本前整理内置词库

1. 在项目根目录运行 `python tools/collect_community_candidates.py`，它通过 OpenList 项目会话只读获取常去地点清单和标签纠错，生成 Git 忽略的 `tmp/community-candidates.json`。读取失败记入 `unreadLogFiles`，回读失败的文件留待重试。
2. 核对候选中的词义、现行标签 ID 和原有别名。地点选用对其他用户有用的公开店铺名称与类型。把批准项加入 `data/ReviewedCommunityCatalog.kt` 并测试离线识别和搜索。
3. 原始日志、候选导出、私人地点和账目备注留在受控本地或原云端路径，发布与源码归档使用经过核对的词库源文件。

## 当前发布状态

2026-12-20 已发布 [v1.5.3](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.3)（构建 89，源码提交 `f12fde0`）。GitHub、百度网盘和蓝奏云三个渠道的 APK 和源码包均逐字节核对哈希。APK SHA-256 为 `EEABD2EDD3F571EB2CE05E08FBAD9FFF03F75263A9B326525F9761768601F827`。OpenList 两端说明文件也已回读。两端切换清单后，应用更新代码逐渠道验证 77、88、89 三种已装构建，结果均符合预期。清单备份、读回记录和本地清理清单保存在 `tmp/release-1.5.3/`。

2026-12-17 已发布 [v1.5.2](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.2)（构建 77，源码提交 `0bbb8cf`）。GitHub、百度网盘和蓝奏云的安装包 SHA-256 均为 `2EC6F95CB073471B7D61A19B123951DF3C597D01B9E51250F7BAC26F318E9D08`。同一版号的早期验收包从未公开分发。两端清单备份与发布回读记录在 `tmp/release-1.5.2/`。

本次归档使用 `git -c core.autocrlf=false archive`，逐项核对源码压缩包内文件与 Git 对象，保留第三方字体和原始许可。百度代理若把 Markdown 说明返回为 HTML，在其下载链接的查询参数追加 `raw=1` 读取原文件，再比对哈希。

2026-12-04 已发布 `v1.5.1`（versionCode 65）。源码提交为 `5b17188`。GitHub、蓝奏云和百度网盘的 APK 回读 SHA-256 均为 `F6BDFBBE4C9C3E0A6D6D98BC08BAB919273C48D7CEAABC36322F1421853D5641`。蓝奏云和百度网盘清单均可按客户端读取流程取得 1.5.1。原清单与回读文件保存在 `tmp/release-1.5.1/`。[GitHub Release v1.5.1](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.1) [百度网盘 1.5.1](https://pan.freefeng.icu/24.Personal/3_SingleEntry/1.5.1)

2026-11-30 已在 GitHub 发布 `v1.5.0`（versionCode 42），发布源码提交为 `434d8ec`。公开下载的 APK 与本地签名包 `output/single-entry-v1.5.0-build42.apk` 校验一致，校验值及验证范围见 `CURRENT_TASK.md`。[GitHub Release v1.5.0](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.5.0)

2026-11-30 已将同一 APK 发布到 OpenList 原蓝奏云目录，并更新原位置的 `version.json` 至 1.5.0 / 42。应用公开账号可读取清单并解析 APK 下载地址。按下载地址分段读回全部字节，SHA-256 与 GitHub 和本地签名包一致。蓝奏云刷新后的目录大小按取整值显示，本次校验采用实际下载字节。

同一正式包已归档至百度网盘 `3_SingleEntry/1.5.0/apk/`，游客入口完成分段下载和 SHA-256 校验。根目录的 `update.json` 已登记 `1.5.0 / 42`，可作为 beta1 的接入基线。[百度网盘游客入口](https://pan.freefeng.icu/24.Personal/3_SingleEntry)

`v1.3.11`（versionCode 25）于2026-10-17正式发布并附带APK；Release源码提交为 `1d60705`。GitHub地址：[single entry 1.3.11](https://github.com/CYNIC-CREEP/single-entry/releases/tag/v1.3.11)。原OpenList的apk目录已新增 `single-entry-v1.3.11-build25.apk`，原version.json已切到1.3.11 /25，旧APK保留。

正式APK 3,126,116字节；SHA-256：`8E623D288610A33ABB6EB8C138F9CD4C7410CCE7779790C8EAB0EB7E8C718AC8`。GitHub和OpenList完整下载回读均一致，v2签名与旧v1.3.9正式包一致。更新采用myapp免密会话，不放开游客目录；旧版需手动升级一次。桌面核验底层CDN如遇默认TLS握手失败，可使用curl的TLS1.2和IPv4选项，不能关闭证书校验。
