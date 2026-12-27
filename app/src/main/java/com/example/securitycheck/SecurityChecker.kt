package com.example.securitycheck

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 真实安全状态检查。
 * 注意：普通应用只能读取系统允许公开的信息，无法全盘查杀病毒，
 * 也无法读取其他应用的权限授予状态；拿不到的结果一律标记为「未知」，不写「正常」。
 */
class SecurityChecker(private val context: Context) {

    /** 检查结果：passed = true 通过 / false 风险 / null 未知或无法判断 */
    data class CheckResult(
        val title: String,
        val passed: Boolean?,
        val detail: String
    )

    companion object {
        /** 敏感权限 -> 中文标签（仅读取“声明了哪些权限”，不读取授予状态） */
        private val SENSITIVE_PERMISSIONS = mapOf(
            "android.permission.CAMERA" to "相机",
            "android.permission.RECORD_AUDIO" to "麦克风",
            "android.permission.ACCESS_FINE_LOCATION" to "定位",
            "android.permission.ACCESS_COARSE_LOCATION" to "定位",
            "android.permission.READ_CONTACTS" to "通讯录",
            "android.permission.WRITE_CONTACTS" to "通讯录",
            "android.permission.READ_SMS" to "短信",
            "android.permission.SEND_SMS" to "短信",
            "android.permission.RECEIVE_SMS" to "短信",
            "android.permission.CALL_PHONE" to "通话",
            "android.permission.READ_CALL_LOG" to "通话记录",
            "android.permission.READ_EXTERNAL_STORAGE" to "存储",
            "android.permission.WRITE_EXTERNAL_STORAGE" to "存储",
            "android.permission.READ_PHONE_STATE" to "设备标识",
            "android.permission.BODY_SENSORS" to "传感器",
            "android.permission.READ_CALENDAR" to "日历"
        )

        /** root 常见痕迹（只查这几条路径，查不到不代表绝对干净） */
        private val ROOT_PATHS = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/system/xbin/daemonsu",
            "/system/app/Superuser.apk"
        )
    }

    /** 运行全部本地检查项（共 12 项） */
    fun runAll(): List<CheckResult> = listOf(
        checkLockScreen(),
        checkDeveloperOptions(),
        checkAdbDebugging(),
        checkUnknownSources(),
        checkSecurityPatch(),
        checkRootTraces(),
        checkScreenTimeout(),
        checkAccessibility(),
        checkWifiSecurity(),
        checkSelfPermission("相机", android.Manifest.permission.CAMERA),
        checkSelfPermission("定位", android.Manifest.permission.ACCESS_FINE_LOCATION),
        checkSelfPermission("通讯录", android.Manifest.permission.READ_CONTACTS)
    )

    private fun checkLockScreen(): CheckResult {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val secure = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            km.isDeviceSecure
        } else {
            km.isKeyguardSecure
        }
        return CheckResult(
            title = "锁屏密码",
            passed = secure,
            detail = if (secure) "已设置安全锁屏（密码 / 指纹 / 面容）"
            else "未检测到安全锁屏，建议设置密码或生物识别"
        )
    }

    private fun checkDeveloperOptions(): CheckResult {
        val enabled = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
            0
        ) == 1
        return CheckResult(
            title = "开发者选项",
            passed = !enabled,
            detail = if (enabled) "开发者选项已开启，普通用户建议关闭"
            else "开发者选项未开启"
        )
    }

    /** USB 调试：开着时，连着数据线的电脑可以直接操作本机 */
    private fun checkAdbDebugging(): CheckResult {
        val enabled = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.ADB_ENABLED,
            0
        ) == 1
        return CheckResult(
            title = "USB 调试",
            passed = !enabled,
            detail = if (enabled) "USB 调试已开启，接上电脑后对方可直接操作本机，日常使用建议关闭"
            else "USB 调试未开启"
        )
    }

    /** 是否允许「安装未知来源应用」 */
    private fun checkUnknownSources(): CheckResult {
        val pm = context.packageManager
        val allowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pm.canRequestPackageInstalls()
        } else {
            @Suppress("DEPRECATION")
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.INSTALL_NON_MARKET_APPS,
                0
            ) == 1
        }
        return CheckResult(
            title = "未知来源安装",
            passed = !allowed,
            detail = if (allowed) "已允许安装未知来源应用，容易装上仿冒或捆绑软件，建议关闭"
            else "未允许安装未知来源应用"
        )
    }

    /** 系统安全补丁级别：太旧说明长期没打补丁 */
    private fun checkSecurityPatch(): CheckResult {
        val patch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.orEmpty()
        } else {
            ""
        }
        if (patch.isBlank()) {
            return CheckResult("系统补丁", null, "系统没有提供安全补丁级别，无法判断")
        }
        val date = try {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(patch)
        } catch (e: Exception) {
            null
        } ?: return CheckResult("系统补丁", null, "补丁日期「$patch」无法解析，请自行到系统更新里确认")

        val days = (System.currentTimeMillis() - date.time) / (1000L * 60 * 60 * 24)
        val months = days / 30
        return when {
            months > 12 -> CheckResult(
                "系统补丁",
                false,
                "补丁级别 $patch，距今约 $months 个月，已明显落后，建议尽快检查系统更新"
            )
            else -> CheckResult(
                "系统补丁",
                true,
                "补丁级别 $patch，距今约 $months 个月"
            )
        }
    }

    /** root 痕迹：只查常见 su 路径 */
    private fun checkRootTraces(): CheckResult {
        val found = ROOT_PATHS.filter { path ->
            try {
                File(path).exists()
            } catch (e: Exception) {
                false
            }
        }
        return if (found.isEmpty()) {
            CheckResult(
                "root 迹象",
                true,
                "常见 su 路径均不存在（只能说明这几处没有，不代表绝对没 root）"
            )
        } else {
            CheckResult(
                "root 迹象",
                false,
                "发现可疑文件：${found.joinToString("、")}，设备可能已被 root"
            )
        }
    }

    /** 自动锁屏时间：越短越不容易被旁人翻看 */
    private fun checkScreenTimeout(): CheckResult {
        val ms = Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_OFF_TIMEOUT,
            -1
        )
        if (ms <= 0) {
            return CheckResult("自动锁屏", null, "读取不到自动锁屏时间，请到「显示 → 休眠」里自查")
        }
        val seconds = ms / 1000
        val desc = if (seconds < 60) "$seconds 秒" else "${seconds / 60} 分钟"
        return when {
            seconds <= 60 -> CheckResult("自动锁屏", true, "屏幕 $desc 后自动锁定")
            seconds <= 300 -> CheckResult("自动锁屏", null, "屏幕 $desc 后自动锁定，建议缩到 1 分钟以内")
            else -> CheckResult("自动锁屏", false, "屏幕 $desc 后自动锁定，离开时很容易被旁人翻看，建议缩短")
        }
    }

    /** 无障碍服务：能读取屏幕内容，只报数量与来源，不替用户判断可信与否 */
    private fun checkAccessibility(): CheckResult {
        val raw = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val services = raw.split(':').map { it.trim() }.filter { it.isNotEmpty() }
        if (services.isEmpty()) {
            return CheckResult("无障碍服务", true, "没有启用任何无障碍服务")
        }
        val names = services
            .map { it.substringBefore('/') }
            .distinct()
            .take(3)
            .joinToString("、")
        val more = if (services.size > 3) " 等 ${services.size} 个" else ""
        return CheckResult(
            "无障碍服务",
            null,
            "已启用：$names$more。无障碍能读取屏幕内容，不是自己装的建议逐项确认来源"
        )
    }

    private fun checkWifiSecurity(): CheckResult {
        @Suppress("DEPRECATION")
        val wifi = context.applicationContext
            .getSystemService(Context.WIFI_SERVICE) as? WifiManager
        @Suppress("DEPRECATION")
        val ssid = wifi?.connectionInfo?.ssid?.removeSurrounding("\"") ?: "未知"
        return CheckResult(
            title = "当前 Wi‑Fi",
            passed = null,
            detail = "当前网络：$ssid。开放网络下不建议进行支付等敏感操作；是否加密需结合路由器配置判断。"
        )
    }

    /** 检查本机自身某项危险权限是否已授予（读不到其他应用的授予状态） */
    private fun checkSelfPermission(label: String, permission: String): CheckResult {
        val granted = ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
        return CheckResult(
            title = "本机 $label 权限",
            passed = granted,
            detail = if (granted) "已授予「$label」权限" else "未授予「$label」权限"
        )
    }

    /** 列出第三方已安装应用，并标注其声明的敏感权限 */
    fun getInstalledApps(): List<AppInfo> {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)

        return packages
            .filter { !it.applicationInfo.isSystemApp }
            .map { pkg ->
                val tags = pkg.requestedPermissions
                    ?.mapNotNull { SENSITIVE_PERMISSIONS[it] }
                    ?.distinct()
                    .orEmpty()
                AppInfo(
                    name = pkg.applicationInfo.loadLabel(pm).toString(),
                    packageName = pkg.packageName,
                    icon = pkg.applicationInfo.loadIcon(pm),
                    sensitiveTags = tags
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    private val android.content.pm.ApplicationInfo.isSystemApp: Boolean
        get() = flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
}
