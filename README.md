# SecurityCheck · 安卓安全检查 App（学习版）

一个 Kotlin 原生安卓示例项目，**只读取系统允许公开的真实信息**，不做全盘查杀、不判定病毒。

仓库里有两端，同一套检查思路：

| 版本 | 目录 | 说明 |
|---|---|---|
| **安卓版**（本文档） | 仓库根目录 | Kotlin + AppCompat，minSdk 26 / targetSdk 34，**12 项检查** |
| 桌面版（Windows） | `desktop/` | Compose Desktop，可打包免安装 exe，6 项检查，见 `desktop/README.md` |

## 能真实检查什么（安卓版共 12 项）

| # | 检查项 | 读的是什么 | 判定 |
|---|---|---|---|
| 1 | 锁屏密码 | `KeyguardManager.isDeviceSecure` | 没设锁屏＝建议处理 |
| 2 | 开发者选项 | `Settings.Global.DEVELOPMENT_SETTINGS_ENABLED` | 开启＝建议处理 |
| 3 | USB 调试 | `Settings.Global.ADB_ENABLED` | 开启＝建议处理 |
| 4 | 未知来源安装 | `PackageManager.canRequestPackageInstalls` | 允许＝建议处理 |
| 5 | 系统补丁 | `Build.VERSION.SECURITY_PATCH` | 超过 12 个月＝建议处理 |
| 6 | root 迹象 | 6 条常见 su 路径是否存在 | 命中＝建议处理 |
| 7 | 自动锁屏 | `SCREEN_OFF_TIMEOUT` | >5 分钟＝建议处理，1–5 分钟＝提示 |
| 8 | 无障碍服务 | `ENABLED_ACCESSIBILITY_SERVICES` | 有启用＝未知（列出前 3 个来源） |
| 9 | 当前 Wi‑Fi | `WifiManager.connectionInfo.ssid` | 只报名字，不下结论 |
| 10–12 | 相机 / 定位 / 通讯录权限 | `checkSelfPermission` | 已授予＝通过（本机自身权限） |

结果分三档：**通过 / 风险 / 未知**。系统不返回、普通应用读不到的，一律标「未知」，不硬写成「正常」。

另外还会列出**第三方已安装应用**，并标注它们**声明**了哪些敏感权限（相机、麦克风、定位、通讯录、短信、通话、存储、设备标识、传感器、日历）。

## 明确做不到（不要在界面上假装能做到）

- 全盘扫描病毒 / 木马
- 读取其他应用的权限**授予**状态（只能读到它们声明的权限，系统隐私保护）
- 删除、禁用其他应用
- 修改系统防火墙或关闭其他应用的摄像头
- 给某个应用贴「病毒 / 安全」标签

> 普通应用能做的只是基础状态与权限梳理；真正的恶意软件检测需要系统级能力或正规安全厂商 SDK。

## 如何运行

1. 安装 Android Studio（建议 Hedgehog 或更新版本）。
2. 打开本目录（包含 `settings.gradle` 的根目录）。
3. 等待 Gradle 同步完成，用真机运行（minSdk 26 / Android 8.0）。

### 命令行构建

```bash
chmod +x gradlew            # 首次 clone 后执行一次：接口推送不带可执行位
./gradlew assembleDebug     # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug      # 已连真机时直接安装
```

Windows 用 `gradlew.bat`。Gradle Wrapper 与 `gradle-wrapper.jar` 已随仓库提供（Gradle 8.7），不需要再本地生成。

### 自动构建（GitHub Actions）

推送到 `main`、提 PR，或在 Actions 页手动运行 `Android CI`，都会用 JDK 17 编译一次 debug APK：

- 构建完成后在 **Actions → 对应运行记录 → Artifacts** 下载 `security-check-debug-apk`（保留 14 天）
- 工作流文件：`.github/workflows/android.yml`；它会顺带核对产物里有没有 `AndroidManifest.xml` 和 `classes*.dex`，不合格直接判失败
- 只出 debug 包，不做 Release 发布（发布需要人工定版本号）

### 构建结果参考

| 项 | 值 |
|---|---|
| 包名 | `com.example.securitycheck` |
| 当前版本 | 1.1（versionCode 2），12 项检查 |
| 上一版实测（1.0） | 5.31 MB（5,568,289 B）、4 个 `classes*.dex`、`resources.arsc` 齐全、884 条目 |
| 签名 | debug 签名（只有 v2，没有 v1 —— 正常，能装） |

## 权限说明

- `QUERY_ALL_PACKAGES`：用于读取已安装应用列表。**Google Play 对该权限审核很严**，学习调试可以用；若打算上架，需要确认用途符合商店政策，或改用 `<queries>` 按包名可见性声明。
- `ACCESS_FINE_LOCATION`：读取当前 Wi‑Fi 名称时系统要求定位权限。

## 项目结构

```
SecurityCheck/
├── settings.gradle
├── build.gradle                      # AGP 8.2.2 + Kotlin 1.9.22
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/wrapper/                   # Gradle 8.7
├── LICENSE                           # MIT
├── .github/workflows/android.yml     # 自动编译 debug APK
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/securitycheck/
│       │   ├── MainActivity.kt        # 界面与检查流程
│       │   ├── SecurityChecker.kt     # 12 项真实状态检查
│       │   ├── AppInfo.kt             # 应用信息数据类
│       │   └── AppAdapter.kt          # 应用列表适配器
│       └── res/layout/                # 卡片式界面布局
└── desktop/                           # Windows 桌面版（Compose Desktop）
```

## 许可证

MIT，见 `LICENSE`。

## 合规提醒

不要把本 App 伪装成系统自带安全中心，不要用吓人的红色警告诱导用户；展示的每一项结果都必须来自系统真实返回，拿不到就标「未知」。
