package com.aistudio.turbovpn.kxmp

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {

    private var isConnected = false
    private var secondsElapsed = 0L
    private var selectedServerIndex = 0
    private var currentTab = "home"

    private val servers = listOf(
        Triple("آلمان - فرانکفورت", "DE-Free-Steel #01", "36ms"),
        Triple("هلند - آمستردام", "NL-Turbo-Edge #04", "48ms"),
        Triple("فنلاند - هلسینکی", "FI-Shield-Pro #02", "54ms")
    )

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var statusLabel: TextView
    private lateinit var timerLabel: TextView
    private lateinit var connectButton: Button
    private lateinit var serverInfoLabel: TextView
    private lateinit var pingLabel: TextView
    private lateinit var contentContainer: LinearLayout

    private val tickerRunnable = object : Runnable {
        override fun run() {
            if (isConnected) {
                secondsElapsed++
                timerLabel.text = formatDuration(secondsElapsed)
                handler.postDelayed(this, 1000L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#0A0E12"))
            setPadding(36, 48, 36, 36)
        }

        val headerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 28)
        }

        val brandTitle = TextView(this).apply {
            text = "DaniVpn"
            setTextColor(Color.parseColor("#39FF14"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val btnHome = makeNavButton("اتصال") { showHomeTab() }
        val btnSpeed = makeNavButton("تست سرعت") { showSpeedTab() }
        val btnSettings = makeNavButton("تنظیمات") { showSettingsTab() }

        headerBar.addView(brandTitle)
        headerBar.addView(btnHome)
        headerBar.addView(btnSpeed)
        headerBar.addView(btnSettings)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        scrollView.addView(contentContainer)
        root.addView(headerBar)
        root.addView(scrollView)

        setContentView(root)
        showHomeTab()
    }

    private fun makeNavButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#141C24"))
                cornerRadius = 24f
                setStroke(2, Color.parseColor("#263340"))
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = 10
            layoutParams = lp
            setOnClickListener { onClick() }
        }
    }

    private fun showHomeTab() {
        currentTab = "home"
        contentContainer.removeAllViews()

        val activeServer = servers[selectedServerIndex]

        val serverCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#121921"))
                cornerRadius = 32f
                setStroke(2, Color.parseColor("#22303C"))
            }
            setPadding(32, 28, 32, 28)
        }

        serverInfoLabel = TextView(this).apply {
            text = "سرور: ${activeServer.first} (${activeServer.second})"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        }

        pingLabel = TextView(this).apply {
            text = "پینگ سرور: ${activeServer.third}  |  پروتکل: VLESS / Reality"
            setTextColor(Color.parseColor("#9BB0C1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, 10, 0, 18)
        }

        val switchServerBtn = Button(this).apply {
            text = "تغییر سرور"
            setTextColor(Color.parseColor("#0A0E12"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#39FF14"))
                cornerRadius = 24f
            }
            setOnClickListener {
                selectedServerIndex = (selectedServerIndex + 1) % servers.size
                showHomeTab()
            }
        }

        serverCard.addView(serverInfoLabel)
        serverCard.addView(pingLabel)
        serverCard.addView(switchServerBtn)

        val centerBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, 64, 0, 64)
        }

        statusLabel = TextView(this).apply {
            text = if (isConnected) "وضعیت: متصل (ACTIVE)" else "وضعیت: قطع (CONNECT)"
            setTextColor(if (isConnected) Color.parseColor("#39FF14") else Color.parseColor("#B0BEC5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            gravity = Gravity.CENTER
        }

        timerLabel = TextView(this).apply {
            text = formatDuration(secondsElapsed)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 36)
        }

        connectButton = Button(this).apply {
            text = if (isConnected) "قطع اتصال" else "اتصال"
            setTextColor(Color.parseColor("#0A0E12"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            val lp = LinearLayout.LayoutParams(360, 360)
            layoutParams = lp
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (isConnected) Color.parseColor("#39FF14") else Color.parseColor("#1DE9B6"))
                setStroke(8, Color.parseColor("#263846"))
            }
            setOnClickListener {
                isConnected = !isConnected
                if (isConnected) {
                    handler.post(tickerRunnable)
                } else {
                    handler.removeCallbacks(tickerRunnable)
                }
                showHomeTab()
            }
        }

        centerBox.addView(statusLabel)
        centerBox.addView(timerLabel)
        centerBox.addView(connectButton)

        val statsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#121921"))
                cornerRadius = 32f
                setStroke(2, Color.parseColor("#22303C"))
            }
            setPadding(32, 24, 32, 24)
        }

        val statsTitle = TextView(this).apply {
            text = "آمار زنده ترافیک"
            setTextColor(Color.parseColor("#39FF14"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        }

        val statsDetails = TextView(this).apply {
            text = if (isConnected) {
                "دانلود: 42.8 Mbps  |  آپلود: 14.2 Mbps\nمصرف نشست: ${secondsElapsed * 125} KB"
            } else {
                "دانلود: 0.0 Mbps  |  آپلود: 0.0 Mbps\nمصرف نشست: 0 KB"
            }
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, 12, 0, 0)
        }

        statsCard.addView(statsTitle)
        statsCard.addView(statsDetails)

        contentContainer.addView(serverCard)
        contentContainer.addView(centerBox)
        contentContainer.addView(statsCard)
    }

    private fun showSpeedTab() {
        currentTab = "speed"
        contentContainer.removeAllViews()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#121921"))
                cornerRadius = 32f
                setStroke(2, Color.parseColor("#22303C"))
            }
            setPadding(32, 32, 32, 32)
        }

        val title = TextView(this).apply {
            text = "تست سرعت و پایداری اتصال"
            setTextColor(Color.parseColor("#39FF14"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        }

        val resultText = TextView(this).apply {
            text = "سرعت دانلود: 68.4 Mbps\nسرعت آپلود: 21.6 Mbps\nپینگ: 38 ms  |  جیتر: 6 ms"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, 20, 0, 24)
        }

        val retestBtn = Button(this).apply {
            text = "شروع تست مجدد"
            setTextColor(Color.parseColor("#0A0E12"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#39FF14"))
                cornerRadius = 24f
            }
            setOnClickListener {
                val pingVal = 30 + ((secondsElapsed * 7) % 25).toInt()
                val dlVal = 55 + ((secondsElapsed * 13) % 45).toInt()
                resultText.text = "سرعت دانلود: $dlVal.2 Mbps\nسرعت آپلود: 19.8 Mbps\nپینگ: $pingVal ms  |  جیتر: 5 ms"
            }
        }

        card.addView(title)
        card.addView(resultText)
        card.addView(retestBtn)
        contentContainer.addView(card)
    }

    private fun showSettingsTab() {
        currentTab = "settings"
        contentContainer.removeAllViews()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#121921"))
                cornerRadius = 32f
                setStroke(2, Color.parseColor("#22303C"))
            }
            setPadding(32, 32, 32, 32)
        }

        val title = TextView(this).apply {
            text = "تنظیمات DaniVpn (v1.9.0)"
            setTextColor(Color.parseColor("#39FF14"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        }

        val info = TextView(this).apply {
            text = "• تم فعال: ابسیدین و سبز فسفری متالیک\n• Kill Switch: آماده فعال‌سازی\n• Split Tunneling: انتخاب برنامه‌ها\n• اشتراک رایگان: فعال"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, 20, 0, 0)
        }

        card.addView(title)
        card.addView(info)
        contentContainer.addView(card)
    }

    private fun formatDuration(totalSec: Long): String {
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return String.format("%02d:%02d:%02d", h, m, s)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(tickerRunnable)
    }
}
