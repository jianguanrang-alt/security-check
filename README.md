# security-check

安卓安全检查示例 App（Kotlin 原生）。只读取系统允许公开的状态与权限信息，**不做全盘查杀、不判定病毒**。

## 状态

仓库已初始化，源码将分批推送。

## 计划结构

```
app/
├── build.gradle
└── src/main/
    ├── AndroidManifest.xml
    ├── java/com/example/securitycheck/   # MainActivity、SecurityChecker、AppAdapter 等
    └── res/                              # 布局与字符串
build.gradle
settings.gradle
```

## 边界

普通应用能做的只是基础状态与权限梳理：锁屏与生物识别、开发者选项、当前 Wi-Fi、自身权限授予情况、第三方应用的**声明**权限。以下能力普通应用拿不到，界面里不会假装能做：全盘病毒扫描、读取其他应用的实际权限授予状态、删除或禁用其他应用、修改系统防火墙。

## 本地运行

1. 安装 Android Studio（Hedgehog 或更新版本）
2. 用 Android Studio 打开本工程根目录
3. 连真机或启动模拟器后直接运行 `app` 模块

签名文件、`local.properties` 不入库，见 `.gitignore`。
