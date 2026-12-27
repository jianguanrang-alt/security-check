package com.example.securitycheck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Bg = Color(0xFF0E1117)
private val CardBg = Color(0xFF171B24)
private val BorderC = Color(0xFF2A2F3A)
private val Purple = Color(0xFF7C5CFF)
private val Green = Color(0xFF3DDC97)
private val Red = Color(0xFFFF5C5C)
private val Gray = Color(0xFF6B7280)
private val SubText = Color(0xFF9AA3B2)

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "安全检查（Windows 版）",
        state = rememberWindowState(width = 430.dp, height = 640.dp)
    ) {
        SecurityCheckApp()
    }
}

@Composable
fun SecurityCheckApp() {
    var results by remember { mutableStateOf<List<CheckResult>>(emptyList()) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        if (checking) return
        checking = true
        scope.launch {
            val r = withContext(Dispatchers.IO) { WindowsChecks.runAll() }
            results = r
            checking = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val total = results.size
    val passedCount = results.count { it.passed == true }
    val riskCount = results.count { it.passed != true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Text("安全检查", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "本机安全状态 · 真实读取，不做病毒判定",
            color = SubText,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(16.dp))

        // 汇总卡片
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardBg, RoundedCornerShape(18.dp))
                .border(1.dp, BorderC, RoundedCornerShape(18.dp))
                .padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(if (total == 0) "—" else total.toString(), "检查项", Color.White)
            StatItem(if (total == 0) "—" else passedCount.toString(), "通过", Green)
            StatItem(if (total == 0) "—" else riskCount.toString(), "风险/未知", if (riskCount > 0) Color(0xFFFFC24B) else Color.White)
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { refresh() },
            enabled = !checking,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Purple,
                contentColor = Color.White,
                disabledContainerColor = Purple.copy(alpha = 0.5f),
                disabledContentColor = Color.White.copy(alpha = 0.7f)
            )
        ) {
            Text(if (checking) "正在检查…" else "开始真实检查", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(16.dp))

        if (results.isEmpty() && !checking) {
            Text("尚未读取到检查结果", color = SubText, fontSize = 13.sp)
        }

        results.forEach { item ->
            CheckItemCard(item)
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "说明：桌面程序只能读取系统公开信息，无法扫描其他程序的行为，也无法代替杀毒软件。",
            color = Gray,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun StatItem(value: String, label: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = valueColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(label, color = SubText, fontSize = 12.sp)
    }
}

@Composable
private fun CheckItemCard(item: CheckResult) {
    val dot = when (item.passed) {
        true -> Green
        false -> Red
        null -> Gray
    }
    val statusText = when (item.passed) {
        true -> "正常"
        false -> "建议处理"
        null -> "未知"
    }
    val statusColor = when (item.passed) {
        true -> Green
        false -> Red
        null -> SubText
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg, RoundedCornerShape(16.dp))
            .border(1.dp, BorderC, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(dot, RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.width(12.dp))
            Text(
                item.title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(statusText, color = statusColor, fontSize = 13.sp, textAlign = TextAlign.End)
        }
        Spacer(Modifier.height(8.dp))
        Text(item.detail, color = SubText, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
