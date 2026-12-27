# 安全检查 · Windows 桌面版

和安卓版同一个思路：只读取系统允许普通程序读取的公开信息，**不做病毒判定**，读不到的项标「未知」，不写「正常」。

## 跑起来

```powershell
# 需要 JDK 17+（要带 jpackage，JetBrains Runtime 不含 jpackage）
$env:JAVA_HOME = 'C:\Java\jdk-17.0.2'
C:\Gradle\gradle-8.7\bin\gradle.bat run
```

## 打包成 exe（免安装）

```powershell
C:\Gradle\gradle-8.7\bin\gradle.bat createDistributable -x downloadWix -x unzipWix
```

产物：`build/compose/binaries/main/app/SecurityCheck/SecurityCheck.exe`
（同目录下的 `runtime/` 是自带的 Java 运行时，必须一起拷贝才能运行。）

`-x downloadWix -x unzipWix` 是为了跳过 Compose 插件下载 WiX（国内网络经常被重置）。
如果必须做 MSI 安装包，要先手动装好 WiX 3.11 并保证 `build/wix311` 存在。

## 六个检查项与实现方式

| 检查项 | 读取方式 |
|---|---|
| 登录密码 / 锁屏 | 注册表 `HKLM\SOFTWARE\Microsoft\Windows NT\CurrentVersion\Winlogon` 的 `AutoAdminLogon` |
| 开发者模式 | 注册表 `HKLM\SOFTWARE\Microsoft\Windows\CurrentVersion\AppModelUnlock` 的 `AllowDevelopmentWithoutDevLicense` |
| 当前 Wi‑Fi | `netsh wlan show interfaces` 解析 SSID 与「身份验证」 |
| 本机相机权限 | 注册表 `...\CapabilityAccessManager\ConsentStore\webcam` 的 `Value` |
| 本机定位权限 | 注册表 `...\CapabilityAccessManager\ConsentStore\location` 的 `Value` |
| 防火墙 | `netsh advfirewall show allprofiles state` 统计三个配置的开关 |

## 能力边界

- 读不到密码本身，只能判断「是否开启自动登录」。
- 读不到其他程序的权限授予状态，只能看系统级全局开关；逐应用的开关在 `ConsentStore\<类别>\NonPackaged` 下，未做解析。
- 不是杀毒软件，无法扫描进程行为或文件内容。
- 命令输出按 GBK 解码（中文 Windows 的控制台代码页）；英文系统只会出现 ASCII，不受影响。
