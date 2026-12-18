package com.punjabilens.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** One-time setup screen (for whoever installs the app, not the end user). */
class MainActivity : Activity() {
    private var speaker: Speaker? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = (resources.displayMetrics.density * 20).toInt()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(p, p, p, p) }
        fun add(t: String, f: () -> Unit) {
            col.addView(Button(this).apply { text = t; setOnClickListener { f() } })
        }
        col.addView(TextView(this).apply {
            textSize = 16f
            text = "Punjabi Lens - one-time setup\n\n" +
                "1. Open Accessibility settings, find Punjabi Lens, turn it ON.\n" +
                "2. Test the Punjabi voice. If it is silent or sounds wrong, do step 3.\n" +
                "3. Install Punjabi voice data, then test again.\n\n" +
                "After this, an orange button appears in the corner of every screen."
        })
        add("1. Turn on in Accessibility") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        add("2. Test Punjabi voice") {
            if (speaker == null) speaker = Speaker(this)
            speaker?.say("ਸਤਿ ਸ੍ਰੀ ਅਕਾਲ") {}
        }
        add("3. Install Punjabi voice data") {
            try { startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) } catch (_: Exception) {}
        }
        setContentView(col)
    }

    override fun onDestroy() { speaker?.shutdown(); super.onDestroy() }
}
