package com.bornomala.keyboard

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import org.json.JSONObject

class BornomalaIME : InputMethodService() {

    private lateinit var config: JSONObject
    private var lastKeyId: String? = null
    private var lastTapTimeMs: Long = 0L
    private var tapCount: Int = 0
    private var lastCommittedLen: Int = 0
    private var isShifted: Boolean = false
    private var speechRecognizer: SpeechRecognizer? = null

    override fun onCreate() {
        super.onCreate()
        val jsonText = assets.open("keyboard_config.json").bufferedReader().use { it.readText() }
        config = JSONObject(jsonText)
    }

    override fun onCreateInputView(): View {
        val prefs = getSharedPreferences("bornomala_prefs", MODE_PRIVATE)
        val profiles = config.getJSONArray("profiles")
        val idx = prefs.getInt("selected_profile_index", 0) % profiles.length()
        val profile = profiles.getJSONObject(idx)
        val theme = profile.getJSONObject("theme")

        val rowHeightDp = theme.optInt("rowHeightDp", 48)
        val hGapDp = theme.optInt("horizontalGapDp", 5)
        val vGapDp = theme.optInt("verticalGapDp", 6)
        val radiusDp = theme.optInt("keyRadiusDp", 10).toFloat()
        val fontSizeSp = theme.optDouble("fontSizeSp", 17.0).toFloat()
        val doubleTapWindow = theme.optLong("doubleTapWindowMs", 340L)

        val defaultBg = Color.parseColor(theme.optString("keyBgColor", "#1E293B"))
        val defaultText = Color.parseColor(theme.optString("keyTextColor", "#F8FAFC"))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B1120"))
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }

        val rows = profile.getJSONArray("rows")
        for (r in 0 until rows.length()) {
            val rowObj = rows.getJSONObject(r)
            val keys = rowObj.getJSONArray("keys")
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(rowHeightDp)
                ).apply { setMargins(0, 0, 0, dp(vGapDp)) }
            }

            for (k in 0 until keys.length()) {
                val keyObj = keys.getJSONObject(k)
                val keyId = keyObj.getString("id")
                val type = keyObj.getString("type")
                val label = keyObj.optString("label", "")
                val output = keyObj.optString("output", "")
                val doubleOut = keyObj.optString("doubleTapOutput", "")
                val tripleOut = keyObj.optString("tripleTapOutput", "")
                val weight = keyObj.optDouble("widthWeight", 1.0).toFloat()

                val bgHex = keyObj.optString("bgColor", "")
                val txtHex = keyObj.optString("textColor", "")
                val bgColor = if (bgHex.isNotEmpty()) Color.parseColor(bgHex) else defaultBg
                val txtColor = if (txtHex.isNotEmpty()) Color.parseColor(txtHex) else defaultText

                val btn = Button(this).apply {
                    text = label
                    isAllCaps = false
                    setTextColor(txtColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                    gravity = Gravity.CENTER
                    setPadding(0, 0, 0, 0)
                    background = GradientDrawable().apply {
                        setColor(bgColor)
                        cornerRadius = dpFloat(radiusDp)
                    }
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                        setMargins(dp(hGapDp / 2), 0, dp(hGapDp / 2), 0)
                    }
                    setOnClickListener {
                        handleKeyPress(keyId, type, output, doubleOut, tripleOut, doubleTapWindow)
                    }
                }
                rowLayout.addView(btn)
            }
            root.addView(rowLayout)
        }
        return root
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        setInputView(onCreateInputView())
    }

    private fun handleKeyPress(
        keyId: String,
        type: String,
        output: String,
        doubleOut: String,
        tripleOut: String,
        windowMs: Long
    ) {
        val ic: InputConnection = currentInputConnection ?: return
        when (type) {
            "backspace" -> {
                ic.deleteSurroundingText(1, 0)
                lastKeyId = null
            }
            "enter" -> {
                ic.commitText("\n", 1)
                lastKeyId = null
            }
            "space" -> {
                ic.commitText(" ", 1)
                lastKeyId = null
            }
            "shift" -> {
                isShifted = !isShifted
            }
            "mode_voice" -> {
                startBanglaVoiceTyping(ic)
            }
            else -> {
                val now = System.currentTimeMillis()
                if (keyId == lastKeyId && (now - lastTapTimeMs) <= windowMs) {
                    tapCount += 1
                    if (tapCount == 2 && doubleOut.isNotEmpty()) {
                        ic.deleteSurroundingText(lastCommittedLen, 0)
                        ic.commitText(doubleOut, 1)
                        lastCommittedLen = doubleOut.length
                        lastTapTimeMs = now
                        return
                    } else if (tapCount == 3 && tripleOut.isNotEmpty()) {
                        ic.deleteSurroundingText(lastCommittedLen, 0)
                        ic.commitText(tripleOut, 1)
                        lastCommittedLen = tripleOut.length
                        lastTapTimeMs = now
                        return
                    }
                }
                tapCount = 1
                lastKeyId = keyId
                lastTapTimeMs = now
                ic.commitText(output, 1)
                lastCommittedLen = output.length
            }
        }
    }

    private fun startBanglaVoiceTyping(ic: InputConnection) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        ic.commitText(matches[0] + " ", 1)
                    }
                }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            }
            startListening(intent)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpFloat(v: Float): Float = v * resources.displayMetrics.density
}
