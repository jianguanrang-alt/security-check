package com.example.securitycheck

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.securitycheck.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val checker by lazy { SecurityChecker(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.appList.layoutManager = LinearLayoutManager(this)
        binding.appList.adapter = AppAdapter(emptyList())

        binding.btnCheck.setOnClickListener { runCheck() }
        runCheck() // 进入页面先跑一次真实检查
    }

    private fun runCheck() {
        val results = checker.runAll()
        val apps = checker.getInstalledApps()

        // 概览统计
        val pass = results.count { it.passed == true }
        val warn = results.count { it.passed != true }
        binding.overviewTotal.text = results.size.toString()
        binding.overviewPass.text = pass.toString()
        binding.overviewWarn.text = warn.toString()

        // 填充检查项卡片
        val container = binding.checkContainer
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        results.forEach { result ->
            val card = inflater.inflate(R.layout.item_check, container, false)
            card.findViewById<TextView>(R.id.checkTitle).text = result.title
            card.findViewById<TextView>(R.id.checkDetail).text = result.detail

            val dot = card.findViewById<View>(R.id.statusDot)
            val status = card.findViewById<TextView>(R.id.checkStatus)
            when (result.passed) {
                true -> {
                    dot.setBackgroundColor(0xFF34D399.toInt())
                    status.text = "正常"
                    status.setTextColor(0xFF34D399.toInt())
                }
                false -> {
                    dot.setBackgroundColor(0xFFF87171.toInt())
                    status.text = "建议处理"
                    status.setTextColor(0xFFF87171.toInt())
                }
                null -> {
                    dot.setBackgroundColor(0xFF6B8299.toInt())
                    status.text = "未知"
                    status.setTextColor(0xFF6B8299.toInt())
                }
            }
            container.addView(card)
        }

        binding.appList.adapter = AppAdapter(apps)
    }
}
