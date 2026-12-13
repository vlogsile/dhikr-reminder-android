package com.example.dhikrreminder

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var lastDhikrText: TextView

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            startReminderSchedule()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 80, 48, 48)
            setBackgroundColor(Color.WHITE)
        }

        val titleView = TextView(this).apply {
            text = "تطبيق تذكير الأذكار"
            textSize = 24f
            setTextColor(Color.BLACK)
            setPadding(0, 0, 0, 24)
        }

        statusText = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        lastDhikrText = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 36)
            setBackgroundColor(Color.parseColor("#F2F4F7"))
        }

        val sendNowButton = Button(this).apply {
            text = "إرسال الذكر التالي الآن (اختبار الترقيم)"
            setOnClickListener {
                val repo = DhikrRepository(this@MainActivity)
                val (dhikr, _) = repo.consumeNextDhikr()
                if (dhikr != null) {
                    DhikrReminderWorker.showNotification(this@MainActivity, dhikr)
                    lastDhikrText.text = "[#${dhikr.id} - ${dhikr.category}]\n${dhikr.text}"
                }
                refreshStatus()
            }
        }

        rootLayout.addView(titleView)
        rootLayout.addView(statusText)
        rootLayout.addView(lastDhikrText)
        rootLayout.addView(sendNowButton)
        setContentView(rootLayout)

        refreshStatus()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        startReminderSchedule()
    }

    private fun refreshStatus() {
        val repo = DhikrRepository(this)
        val state = repo.getState()
        val total = repo.getFilteredDhikr(state.selectedCategory).size
        statusText.text = "القسم: ${state.selectedCategory} | التوقيت: ${state.interval.labelAr}\n" +
            "الرقم التالي: ${state.currentIndex} من $total | الدورة: ${state.cycleCount}"
    }

    private fun startReminderSchedule() {
        val repo = DhikrRepository(this)
        val state = repo.getState()
        DhikrReminderWorker.schedule(this, state.interval)
        refreshStatus()
    }
}
