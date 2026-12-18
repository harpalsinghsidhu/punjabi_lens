package com.punjabilens.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Translates text to Punjabi (if needed) and speaks it with the phone's Punjabi voice. */
class Speaker(ctx: Context) : TextToSpeech.OnInitListener {
    companion object {
        const val NOTHING = "ਕੁਝ ਨਹੀਂ ਮਿਲਿਆ"      // nothing found
        const val NET = "ਇੰਟਰਨੈੱਟ ਚਾਲੂ ਕਰੋ"       // turn on internet
    }

    private val ui = Handler(Looper.getMainLooper())
    private val tts = TextToSpeech(ctx.applicationContext, this)
    private var ready = false
    private var pending: String? = null
    private var done: () -> Unit = {}

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val r = tts.setLanguage(Locale("pa", "IN"))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale("hi", "IN"))   // fallback if no Punjabi voice installed
        }
        tts.setSpeechRate(0.8f)                    // slower is easier to follow
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { ui.post { done() } }
            override fun onError(id: String?) { ui.post { done() } }
        })
        ready = true
        pending?.let { speak(it); pending = null }
    }

    fun say(text: String, onDone: () -> Unit) {
        done = onDone
        if (isGurmukhi(text)) { speak(text.take(3000)); return }
        Thread {
            val t = translate(text)
            ui.post { speak(t ?: NET) }
        }.start()
    }

    fun stop() { tts.stop() }
    fun shutdown() { tts.shutdown() }

    private fun speak(t: String) {
        if (!ready) { pending = t; return }
        tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "u")
    }

    private fun isGurmukhi(t: String): Boolean {
        val g = t.count { it.code in 0x0A00..0x0A7F }
        return g > t.count { it.isLetter() } / 2
    }

    // Free Google Translate web endpoint (needs internet; unofficial, may change someday).
    private fun translate(text: String): String? = try {
        val q = URLEncoder.encode(text.take(800), "UTF-8")
        val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=pa&dt=t&q=$q")
        val c = url.openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        val arr = JSONArray(c.inputStream.bufferedReader().readText()).getJSONArray(0)
        buildString { for (i in 0 until arr.length()) append(arr.getJSONArray(i).getString(0)) }
    } catch (e: Exception) {
        null
    }
}
