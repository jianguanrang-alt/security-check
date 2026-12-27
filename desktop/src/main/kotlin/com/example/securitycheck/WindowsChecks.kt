package com.example.securitycheck

import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

/** 单项检查结果：passed = true 通过 / false 风险 / null 未知或无法判断 */
data class CheckResult(
    val title: String,
    val passed: Boolean?,
    val detail: String
)

/**
 * Windows 本机的真实安全检查。
 * 只读取系统允许普通程序读取的信息（注册表、netsh 输出），
 * 读不到或无权判断的一律标记为「未知」，不写「正常」。
 */
object WindowsChecks {

    fun runAll(): List<CheckResult> = listOf(
        checkAutoLogon(),
        checkDeveloperMode(),
        checkWifi(),
        checkConsent("相机", "webcam"),
        checkConsent("定位", "location"),
        checkFirewall()
    )

    /** 执行外部命令并按 GBK 解码（中文 Windows 的控制台代码页） */
    private fun sh(vararg cmd: String): String = try {
        val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val bytes = p.inputStream.readBytes()
        p.waitFor(15, TimeUnit.SECONDS)
        p.destroy()
        String(bytes, Charset.forName("GBK"))
    } catch (e: Exception) {
        ""
    }

    /** reg query 取某个值，返回 REG_xxx 之后的“数据”部分 */
    private fun regValue(path: String, name: String): String? {
        val out = sh("reg", "query", path, "/v", name)
        val line = out.lineSequence().firstOrNull { it.contains(name) && it.contains("REG_") } ?: return null
        val parts = line.trim().split(Regex("\\s{2,}"))
        return parts.lastOrNull()?.trim()
    }

    private fun checkAutoLogon(): CheckResult {
        val path = "HKLM\\SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion\\Winlogon"
        val auto = regValue(path, "AutoAdminLogon")
        return when (auto) {
            "1" -> CheckResult(
                title = "登录密码 / 锁屏",
                passed = false,
                detail = "检测到系统自动登录已开启，任何人开机即可进入桌面，建议关闭自动登录"
            )
            "0" -> CheckResult(
                title = "登录密码 / 锁屏",
                passed = true,
                detail = "未检测到自动登录（说明：程序无法读取密码本身，只判断自动登录开关）"
            )
            else -> CheckResult(
                title = "登录密码 / 锁屏",
                passed = null,
                detail = "未能读取自动登录设置，请到「netplwiz」中自行确认是否设置了密码"
            )
        }
    }

    private fun checkDeveloperMode(): CheckResult {
        val path = "HKLM\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\AppModelUnlock"
        val v = regValue(path, "AllowDevelopmentWithoutDevLicense")
        return when (v) {
            "1" -> CheckResult(
                title = "开发者模式",
                passed = false,
                detail = "Windows 开发者模式已开启（允许旁加载应用），普通用户建议关闭"
            )
            "0" -> CheckResult(title = "开发者模式", passed = true, detail = "开发者模式未开启")
            else -> CheckResult(
                title = "开发者模式",
                passed = null,
                detail = "注册表中没有该键，通常是默认关闭状态；需要时可到「设置→系统→开发者选项」确认"
            )
        }
    }

    private fun checkWifi(): CheckResult {
        val out = sh("netsh", "wlan", "show", "interfaces")
        if (out.isBlank() || out.contains("没有运行") || out.contains("not running")) {
            return CheckResult(title = "当前 Wi‑Fi", passed = null, detail = "本机未检测到无线网卡或 WLAN 服务未启动")
        }
        fun pick(vararg keys: String): String? = out.lineSequence()
            .firstOrNull { l -> keys.any { l.trim().startsWith(it) && l.contains(":") } }
            ?.substringAfter(":")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val ssid = pick("SSID")
            ?: return CheckResult(title = "当前 Wi‑Fi", passed = null, detail = "无线网卡存在，但当前未连接任何 Wi‑Fi")
        val auth = pick("身份验证", "Authentication") ?: "未知"
        val open = auth.contains("开放") || auth.equals("Open", ignoreCase = true)
        return CheckResult(
            title = "当前 Wi‑Fi",
            passed = if (open) false else null,
            detail = if (open)
                "当前网络：$ssid（开放网络，无加密）。不建议在此网络下支付或登录重要账号"
            else
                "当前网络：$ssid（加密方式：$auth）。是否安全还需结合路由器密码强度判断"
        )
    }

    /** 读取 Windows「隐私和安全性」里的全局开关：webcam / location */
    private fun checkConsent(label: String, key: String): CheckResult {
        val path = "HKLM\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\CapabilityAccessManager\\ConsentStore\\$key"
        val v = regValue(path, "Value")
        return when (v) {
            "Allow" -> CheckResult(title = "本机 $label 权限", passed = true, detail = "系统级「$label」访问已允许")
            "Deny" -> CheckResult(
                title = "本机 $label 权限",
                passed = false,
                detail = "系统级「$label」访问已被禁止，相关功能无法使用"
            )
            else -> CheckResult(
                title = "本机 $label 权限",
                passed = null,
                detail = "未能读取「$label」权限状态，请到「设置→隐私和安全性」中自查"
            )
        }
    }

    private fun checkFirewall(): CheckResult {
        val out = sh("netsh", "advfirewall", "show", "allprofiles", "state")
        if (out.isBlank()) {
            return CheckResult(title = "防火墙", passed = null, detail = "未能读取防火墙状态（可能需要管理员权限）")
        }
        val onCount = Regex("(?im)^\\s*(State|状态)\\s*:?\\s*(ON|启用)\\s*$").findAll(out).count()
        val offCount = Regex("(?im)^\\s*(State|状态)\\s*:?\\s*(OFF|关闭)\\s*$").findAll(out).count()
        return when {
            onCount >= 1 && offCount == 0 -> CheckResult(
                title = "防火墙",
                passed = true,
                detail = "域 / 专用 / 公用 三种网络配置的防火墙均已启用"
            )
            offCount >= 1 -> CheckResult(
                title = "防火墙",
                passed = false,
                detail = "有 $offCount 个网络配置的防火墙处于关闭状态，建议在「Windows 安全中心」中开启"
            )
            else -> CheckResult(title = "防火墙", passed = null, detail = "防火墙状态解析失败，请手动确认")
        }
    }
}
