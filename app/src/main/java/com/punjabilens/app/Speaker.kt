package com.punjabilens.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Translates text to Punjabi (if needed) and speaks it with the phone's Punjabi voice. */
class Speaker(ctx: Context) : TextToSpeech.OnInitListener {
    private val app = ctx.applicationContext
    private var lastError = ""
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
            ui.post {
                if (t == null) Toast.makeText(app, lastError, Toast.LENGTH_LONG).show()
                speak(t ?: NET)
            }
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

    // Tries three free services in turn; the first one that answers wins. Needs internet.
    private fun translate(text: String): String? {
        val t = text.take(800)
        val errs = StringBuilder()
        for (i in 0..2) {
            try {
                val r = when (i) {
                    0 -> google(t, "gtx")
                    1 -> google(t, "dict-chrome-ex")
                    else -> myMemory(t)
                }
                if (r.isNotBlank()) return r
            } catch (e: Exception) {
                errs.append(i + 1).append(": ").append(e.toString()).append("  ")
            }
        }
        lastError = errs.toString()
        return null
    }

    private fun get(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
        c.connectTimeout = 8000
        c.readTimeout = 8000
        if (c.responseCode != 200) throw Exception("HTTP " + c.responseCode)
        return c.inputStream.bufferedReader().readText()
    }

    private fun google(t: String, client: String): String {
        val q = URLEncoder.encode(t, "UTF-8")
        val body = get("https://translate.googleapis.com/translate_a/single?client=$client&sl=auto&tl=pa&dt=t&q=$q")
        val arr = JSONArray(body).getJSONArray(0)
        return buildString { for (i in 0 until arr.length()) append(arr.getJSONArray(i).getString(0)) }
    }

    private fun myMemory(t: String): String {
        val q = URLEncoder.encode(t.take(480), "UTF-8")
        val body = get("https://api.mymemory.translated.net/get?langpair=en%7Cpa&q=$q")
        return JSONObject(body).getJSONObject("responseData").getString("translatedText")
    }
}
