package com.example.securitycheck

import android.graphics.drawable.Drawable

/** 一个已安装应用的可读信息 */
data class AppInfo(
    val name: String,
    val packageName: String,
    val icon: Drawable?,
    /** 该应用声明的敏感权限中文标签，已去重 */
    val sensitiveTags: List<String>
)
