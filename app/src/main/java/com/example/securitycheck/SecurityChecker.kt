package com.example.securitycheck

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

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
    }

    /** 运行全部本地检查项 */
    fun runAll(): List<CheckResult> = listOf(
        checkLockScreen(),
        checkDeveloperOptions(),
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
            detail = if (granted) "已授予「$label」权限"
            else "未授予「$label」权限"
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
