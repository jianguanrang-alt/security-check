# SecurityCheck · 安卓安全检查 App（学习版）

一个 Kotlin 原生安卓示例项目，**只读取系统允许公开的真实信息**，不做全盘查杀、不判定病毒。

## 能真实检查什么

- 锁屏是否设置了安全密码 / 生物识别
- 开发者选项是否开启
- 当前连接的 Wi‑Fi 名称
- 本机自身的相机、定位、通讯录权限是否已授予
- 列出第三方已安装应用，并标注其**声明**的敏感权限（相机、定位、麦克风、通讯录、短信等）

## 明确做不到（不要在界面上假装能做到）

- 全盘扫描病毒 / 木马
- 读取其他应用的权限授予状态（系统隐私保护，普通应用拿不到）
- 删除、禁用其他应用
- 修改系统防火墙或关闭其他应用的摄像头
- 给某个应用贴「病毒 / 安全」标签

> 普通应用能做的只是基础状态与权限梳理；真正的恶意软件检测需要系统级能力或正规安全厂商 SDK。

## 如何运行

1. 安装 Android Studio（建议 Hedgehog 或更新版本）。
2. 打开本目录 `SecurityCheck`（包含 `settings.gradle` 的根目录）。
3. 等待 Gradle 同步完成，用真机或模拟器运行（minSdk 26 / Android 8.0）。

### 命令行构建

```bash
chmod +x gradlew            # 首次 clone 后执行一次：接口推送不带可执行位
./gradlew assembleDebug     # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug      # 已连真机或模拟器时直接安装
```

Windows 用 `gradlew.bat`。`gradle/wrapper/gradle-wrapper.jar` 是二进制文件，需要在本地生成后提交（`gradle wrapper --gradle-version 8.2`）；缺这个 jar 时 `./gradlew` 会明确提示缺失并退出 1，不会静默失败。

## 权限说明

- `QUERY_ALL_PACKAGES`：用于读取已安装应用列表。**Google Play 对该权限审核很严**，学习调试可以用；若打算上架，需要确认用途符合商店政策，或改用 `<queries>` 按包名可见性声明。
- `ACCESS_FINE_LOCATION`：读取当前 Wi‑Fi 名称时系统要求定位权限。

## 项目结构

```
SecurityCheck/
├── settings.gradle
├── build.gradle
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/wrapper/
└── app/
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/example/securitycheck/
        │   ├── MainActivity.kt        # 界面与检查流程
        │   ├── SecurityChecker.kt     # 真实状态检查逻辑
        │   ├── AppInfo.kt            # 应用信息数据类
        │   └── AppAdapter.kt          # 应用列表适配器
        └── res/layout/               # 卡片式界面布局
```

## 合规提醒

不要把本 App 伪装成系统自带安全中心，不要用吓人的红色警告诱导用户；展示的每一项结果都必须来自系统真实返回，拿不到就标「未知」。
