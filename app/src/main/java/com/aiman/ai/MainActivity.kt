package com.aiman.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.*
import android.view.Gravity
import android.graphics.Color
import android.graphics.Typeface
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var callStatusView: TextView
    private lateinit var speech: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    private val micRequest = 501
    private val aiEndpoint = "https://aiman-ai-brain.safdarkbr1.workers.dev/"
    private var currentStatus = "Available hun"

    private val callStatuses = listOf(
        "Available", "Busy Hain", "Bike Chala Rahe Hain", "So Rahe Hain",
        "Namaz Parh Rahe Hain", "Meeting Me Hain", "Driving Kar Rahe Hain",
        "Market Me Hain", "Kaam Me Busy Hain", "Custom"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speech = TextToSpeech(this, this)

        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24,24,24,24)
            setBackgroundColor(Color.rgb(255, 230, 240))
        }

        val avatar = TextView(this).apply { text = "👧"; textSize = 100f; gravity = Gravity.CENTER }
        val title = TextView(this).apply {
            text = "AIMAN"; textSize = 34f; setTextColor(Color.rgb(219, 39, 119))
            setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "Main AIMAN hun, AI Assistant\nSafdar Hussain"
            textSize = 16f; setTextColor(Color.BLACK); gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Assalam-o-Alaikum! Bolo kya karna hai?"
            textSize = 17f; setTextColor(Color.BLACK); gravity = Gravity.CENTER
            setPadding(0,20,0,10)
        }
        callStatusView = TextView(this).apply {
            text = "📞 Call Status: $currentStatus"
            textSize = 15f; setTextColor(Color.rgb(190, 0, 100)); gravity = Gravity.CENTER
            setPadding(0,0,0,16)
        }

        fun makeBtn(txt: String, action: () -> Unit): Button {
            return Button(this).apply { text = txt; textSize = 15f; setOnClickListener { action() } }
        }

        val mic = makeBtn("🎙️ Baat Karein") { startListening() }
        val btnCall = makeBtn("📞 Call Karo") { makeCall() }
        val btnAuto = makeBtn("📞 Auto Attend: 10 Sec ON") { speakAndShow("Auto Attend ON hai! 10 sec baad call me khud utha lungi") }
        val btnWhats = makeBtn("💬 WhatsApp Kholo") { openApp("com.whatsapp") }
        val btnApps = makeBtn("📱 Apps Kholo") { openApp("com.google.android.youtube") }
        val btnPoster = makeBtn("🎨 Poster Banao") { speakAndShow("Konsa poster banana hai? Bolo!") }
        val btnEdit = makeBtn("🖼️ Pic Edit Karo") { openApp("com.google.android.apps.photos") }
        val btnStatus = makeBtn("🔄 Call Status Badlo") { showStatusDialog() }

        layout.addView(avatar); layout.addView(title); layout.addView(sub)
        layout.addView(status); layout.addView(callStatusView)
        layout.addView(mic); layout.addView(btnCall); layout.addView(btnAuto)
        layout.addView(btnWhats); layout.addView(btnApps); layout.addView(btnPoster)
        layout.addView(btnEdit); layout.addView(btnStatus)
        scroll.addView(layout); setContentView(scroll)

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS), micRequest)
        }
    }

    private fun showStatusDialog() {
        val b = android.app.AlertDialog.Builder(this)
        b.setTitle("Call Status Badlo")
        b.setItems(callStatuses.toTypedArray()) { _, which ->
            currentStatus = callStatuses[which]
            callStatusView.text = "📞 Call Status: $currentStatus"
            speakAndShow("Ho gaya! Status laga diya: $currentStatus")
        }
        b.show()
    }
    private fun openApp(pkg: String) {
        try {
            val i = packageManager.getLaunchIntentForPackage(pkg)
            if (i != null) startActivity(i) else speakAndShow("Ye app install nahi hai")
        } catch (e: Exception) { speakAndShow("Khul nahi raha") }
    }
    private fun makeCall() {
        speakAndShow("Call laga rahi hun...")
        try { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:"))) } catch (e: Exception) {}
    }
    private fun speakAndShow(txt: String) {
        status.text = txt
        if (::speech.isInitialized) speech.speak(txt, TextToSpeech.QUEUE_FLUSH, null, "aiman")
    }
    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), micRequest); return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { status.text = "Sun rahi hun..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) { status.text = "Samajh nahi aayi, dobara bolo" }
            override fun onResults(r: Bundle?) {
                val words = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                status.text = "Tum: $words"; handleVoice(words)
            }
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(a: Int, b: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
        }
        recognizer?.startListening(intent)
    }
    private fun handleVoice(cmd: String) {
        val l = cmd.lowercase(Locale.ROOT)
        when {
            l.contains("whatsapp") -> { speakAndShow("WhatsApp khol rahi hun"); openApp("com.whatsapp") }
            l.contains("call") -> { speakAndShow("Call laga rahi hun"); makeCall() }
            l.contains("poster") -> speakAndShow("Poster bana deti hun, konsa chahiye?")
            l.contains("pic") || l.contains("edit") -> { speakAndShow("Pic Edit khol rahi hun"); openApp("com.google.android.apps.photos") }
            l.contains("status") || l.contains("bike") || l.contains("so raha") -> showStatusDialog()
            else -> respondAI(cmd)
        }
    }
    private fun respondAI(command: String) {
        Thread {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(aiEndpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 20000; readTimeout = 30000; doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                val body = JSONObject().put("message", command).put("history", JSONArray()).toString()
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val txt = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val ans = JSONObject(txt.ifBlank { "{}" }).optString("reply", "Maaf jawab nahi mila")
                runOnUiThread { speakAndShow(ans) }
            } catch (e: Exception) { runOnUiThread { speakAndShow("Connection error") } }
            finally { conn?.disconnect() }
        }.start()
    }
    override fun onInit(s: Int) {
        if (s == TextToSpeech.SUCCESS) { speech.language = Locale("ur", "PK"); speech.setPitch(1.2f) }
    }
    override fun onDestroy() { super.onDestroy(); recognizer?.destroy(); if (::speech.isInitialized) speech.shutdown() }
}
