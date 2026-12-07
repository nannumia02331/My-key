package com.bornomala.keyboard

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var step1StatusTv: TextView
    private lateinit var step2StatusTv: TextView
    private val layoutButtons = mutableListOf<Pair<Int, Button>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("bornomala_prefs", MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B1120"))
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(32))
        }
        val title = TextView(this).apply {
            text = "বর্ণমালা IME Setup & Keyboard Select"
            textSize = 21f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(16))
        }
        step1StatusTv = TextView(this).apply {
            textSize = 12.5f
            setPadding(0, 0, 0, dp(6))
        }
        val enableBtn = Button(this).apply {
            text = "1. Enable Bornomala in Android Settings"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0D9488"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }
        step2StatusTv = TextView(this).apply {
            textSize = 12.5f
            setPadding(0, dp(12), 0, dp(6))
        }
        val selectBtn = Button(this).apply {
            text = "2. Select Bornomala Keyboard"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1D4ED8"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }

        layout.addView(title)
        layout.addView(step1StatusTv)
        layout.addView(enableBtn)
        layout.addView(step2StatusTv)
        layout.addView(selectBtn)

        val profilesHeader = TextView(this).apply {
            text = "3. Choose Default Keyboard Layout:"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, dp(18), 0, dp(8))
        }
        layout.addView(profilesHeader)

        val profiles = try {
            val jsonText = assets.open("keyboard_config.json").bufferedReader().use { it.readText() }
            JSONObject(jsonText).getJSONArray("profiles")
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        val savedIdx = prefs.getInt("selected_profile_index", 0)
        for (i in 0 until profiles.length()) {
            val p = profiles.getJSONObject(i)
            val btn = Button(this).apply {
                text = p.optString("name", "Layout ${i + 1}")
                isAllCaps = false
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setPadding(dp(14), 0, dp(14), 0)
                setOnClickListener {
                    prefs.edit().putInt("selected_profile_index", i).apply()
                    refreshLayoutButtons(i)
                }
            }
            layoutButtons.add(i to btn)
            layout.addView(btn)
        }
        refreshLayoutButtons(savedIdx)

        val testInput = EditText(this).apply {
            hint = "এখানে টাইপ করে পরীক্ষা করুন..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            minLines = 3
        }
        layout.addView(testInput)

        scroll.addView(layout)
        setContentView(scroll)
        refreshImeStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshImeStatus()
    }

    private fun refreshImeStatus() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val defaultIme = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        val isSelected = defaultIme.contains(packageName)

        step1StatusTv.text = if (isEnabled) "✓ Enabled in System Settings" else "○ Step 1: Enable Bornomala Keyboard"
        step1StatusTv.setTextColor(Color.parseColor(if (isEnabled) "#34D399" else "#FBBF24"))

        step2StatusTv.text = if (isSelected) "✓ Selected as Active Keyboard" else "○ Step 2: Select Bornomala Keyboard"
        step2StatusTv.setTextColor(Color.parseColor(if (isSelected) "#34D399" else "#FBBF24"))
    }

    private fun refreshLayoutButtons(selectedIdx: Int) {
        for ((idx, btn) in layoutButtons) {
            val active = idx == selectedIdx
            btn.setTextColor(if (active) Color.WHITE else Color.parseColor("#CBD5E1"))
            btn.background = GradientDrawable().apply {
                setColor(Color.parseColor(if (active) "#0F766E" else "#1E293B"))
                cornerRadius = dp(8).toFloat()
            }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
