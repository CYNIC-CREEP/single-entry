# single entry

一款本地优先、可爱而克制的 Android 记账应用。

## 已实现

- “今日 / 分析 / 我”左右滑动切换，底栏指示背景跟手移动
- 支出与收入记账，长按多选删除并可撤销，轻触左侧图标修改标记
- 今日、本周、本月统计卡左右滑动，点击进入每日账目管理
- 单笔剪贴板消费自动建议：内容不超过四行且能安全识别时，启动应用可一键加入今日账单
- 关键词自动分类（含 Token），餐饮细分餐食与饮品，并新增护肤、旅游标记
- 自定义餐厅、茶饮、超市和其他地点，记账时可关联具体地点
- 月份小书柜、月度分析、每日完整账单，以及消费预算与收入目标
- 每日备注、当日结余、禁止进入未来日期的整页跟手横滑，以及多选批量删除
- 圆角地点选择器、搜索与可拖动 A–Z 字母索引
- 内置 1100 余个餐厅、茶饮与超市词条，含 140 个阜阳餐饮美食和 35 个阜阳商超选项
- 月度分析页支持滑动查看历史月份，优先展示前五个高频关键词，并包含预算、去向、趋势和结余率
- 最近常记可快速回填项目、金额与地点，共享账单接收自动跳过重复记录
- 可上传头像、编辑昵称，并提供内置头像与昵称；另有四套主题、夜间模式和字体布局设置
- XLSX/CSV/TSV/DOCX/TXT/粘贴板智能账单导入
- Markdown 账单双向导入导出，自动跳过空日期并排版每日备注
- PDF 与 Markdown 导出完成后可直接调用系统分享
- 导出带月度洞察、分类去向和完整明细的精美 PDF
- 按日期范围创建共享账单；PBKDF2 + AES-256-GCM 本地加密后上传，名称和密码共同验证
- 备份到公共 `Download/single entry/`，支持 JSON 导入恢复
- 本地 SQLite 持久化与系统备份
- 启动时自动检查更新，也可在“我”页面手动检查

## 构建

项目使用 JDK 17、Android SDK 36 和 Gradle Wrapper。

```powershell
$env:JAVA_HOME='C:\path\to\jdk-17'
.\gradlew.bat :app:assembleRelease
```

正式 APK 使用 `keystore/single-entry-release.jks` 签名，密码配置保存在被 Git 忽略的 `keystore.properties`。发布后请同时备份这两个文件；后续版本必须使用同一证书签名，Android 才能覆盖升级。

## 发布新版本

1. 在 `app/build.gradle.kts` 增加 `versionCode`；`versionName` 只递增最后一位小版本号，例如 `1.3.2 → 1.3.3`。
2. 用同一签名证书构建 APK。
3. 把 APK 上传到 OpenList 目录 `lanzou/Myapp/single entry/`。
4. 修改并最后上传 `version.json`。应用通过 OpenList 匿名文件 API 解析下列虚拟路径，不会在 APK 中保存 OpenList 账号或密码：

   `/lanzou/Myapp/single entry/version.json`

`version.json` 示例：

```json
{
  "versionCode": 9,
  "versionName": "1.3.5",
  "apkPath": "/lanzou/Myapp/single entry/single-entry-v1.3.5.apk",
  "notes": "新增了……",
  "publishedAt": "2026-08-01"
}
```
