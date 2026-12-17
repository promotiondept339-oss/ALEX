package com.alex.assistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var output: TextView
    private var tts: TextToSpeech? = null
    private val requestSpeech = 4101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            setBackgroundColor(0xFFF5F7FB.toInt())
        }
        val title = TextView(this).apply {
            text = "ALEX"
            textSize = 32f
            setTextColor(0xFF172554.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Your assistant is ready"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 22)
        }
        output = TextView(this).apply {
            text = "হ্যালো! আমি Alex. কথা বলতে নিচের বাটনে চাপ দিন।\nHello! I'm Alex. Tap the microphone button to speak."
            textSize = 18f
            setTextColor(0xFF172033.toInt())
            setPadding(18, 22, 18, 22)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        val speak = Button(this).apply {
            text = "🎙  Speak to Alex"
            textSize = 18f
            setOnClickListener { startSpeech() }
        }
        val about = TextView(this).apply {
            text = "Milestone 1 • Tap-to-talk • Bangla + English\nBackground wake-word and online AI will be added only after separate testing and secure setup."
            textSize = 13f
            setPadding(4, 22, 4, 0)
            setTextColor(0xFF596579.toInt())
        }
        root.addView(title)
        root.addView(status)
        root.addView(output, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(speak)
        root.addView(about)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun startSpeech() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "বলুন / Speak")
        }
        try {
            startActivityForResult(intent, requestSpeech)
            status.text = "Listening…"
        } catch (_: Exception) {
            status.text = "Speech recognition is unavailable on this phone."
        }
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestSpeech && resultCode == RESULT_OK) {
            val phrase = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (phrase.isNotBlank()) handlePhrase(phrase)
        }
    }

    private fun handlePhrase(phrase: String) {
        val lower = phrase.lowercase(Locale.ROOT)
        val reply = when {
            "hello" in lower || "হ্যালো" in phrase -> "Hello! আমি Alex. কীভাবে সাহায্য করতে পারি?"
            "time" in lower || "সময়" in phrase || "সময়" in phrase -> "আপনার ফোনের ঘড়িতে বর্তমান সময় দেখতে পারেন।"
            "who are you" in lower || "তুমি কে" in phrase -> "আমি Alex, আপনার personal assistant-এর প্রথম সংস্করণ।"
            else -> "আপনি বলেছেন: $phrase\nআমি এখনো basic mode-এ আছি। Online AI যুক্ত হলে আরও ভালোভাবে উত্তর দিতে পারব।"
        }
        output.text = "You: $phrase\n\nAlex: $reply"
        status.text = "Ready"
        tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "alex-reply")
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            tts?.language = Locale("bn", "BD")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
