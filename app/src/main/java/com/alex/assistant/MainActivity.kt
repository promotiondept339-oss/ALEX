package com.alex.assistant

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var output: TextView
    private lateinit var root: LinearLayout
    private var tts: TextToSpeech? = null
    private val requestSpeech = 4101
    private val prefs by lazy { getSharedPreferences("alex_memory", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFFF5F7FB.toInt())
        }
        root.addView(TextView(this).apply {
            text = "ALEX"
            textSize = 32f
            setTextColor(0xFF172554.toInt())
            gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            text = "আপনার সহকারী প্রস্তুত"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 18)
        }
        output = TextView(this).apply {
            text = "হ্যালো! আমি Alex. কথা বলতে মাইক্রোফোনে চাপ দিন।"
            textSize = 17f
            setTextColor(0xFF172033.toInt())
            setPadding(16, 20, 16, 20)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        root.addView(status)
        root.addView(output, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "🎙 কথা বলুন / Speak"
            setOnClickListener { startSpeech() }
        })
        root.addView(Button(this).apply {
            text = "📱 ফোনের অ্যাপ দেখুন"
            setOnClickListener { showInstalledApps() }
        })
        root.addView(Button(this).apply {
            text = "🧠 Alex-এর মেমোরি"
            setOnClickListener { showMemory() }
        })
        root.addView(TextView(this).apply {
            text = "Version 0.2 • Tap-to-talk • Local memory • App launcher\nHey Alex, online AI ও Hope Studio integration এখনো পরবর্তী ধাপ।"
            textSize = 12f
            setPadding(4, 16, 4, 0)
            setTextColor(0xFF596579.toInt())
        })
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
            status.text = "শুনছি…"
        } catch (_: Exception) {
            status.text = "এই ফোনে speech recognition পাওয়া যাচ্ছে না।"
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
            lower.startsWith("remember ") || phrase.startsWith("মনে রাখো ") || phrase.startsWith("মনে রেখো ") -> {
                val value = phrase.substringAfter("remember ", "").takeIf { lower.startsWith("remember ") }
                    ?: phrase.removePrefix("মনে রাখো ").removePrefix("মনে রেখো ")
                prefs.edit().putString("note", value).apply()
                "ঠিক আছে, এই তথ্যটি এই ফোনে Alex-এর লোকাল মেমোরিতে রাখা হয়েছে।"
            }
            "what do you remember" in lower || "মনে আছে" in phrase || "কি মনে রেখেছ" in phrase -> {
                "Alex-এর মেমোরি: " + (prefs.getString("note", null) ?: "এখনো কিছু সেভ করা হয়নি।")
            }
            "forget memory" in lower || "সব ভুলে যাও" in phrase || "মেমোরি মুছো" in phrase -> {
                prefs.edit().clear().apply()
                "এই অ্যাপের লোকাল মেমোরি মুছে দেওয়া হয়েছে।"
            }
            "open apps" in lower || "অ্যাপ দেখাও" in phrase || "অ্যাপ খোলো" in phrase -> {
                showInstalledApps()
                "আপনার ফোনে পাওয়া যায় এমন অ্যাপের তালিকা দেখাচ্ছি।"
            }
            "hello" in lower || "হ্যালো" in phrase -> "হ্যালো! আমি Alex. কীভাবে সাহায্য করতে পারি?"
            "who are you" in lower || "তুমি কে" in phrase -> "আমি Alex, আপনার ফোনের personal assistant-এর প্রাথমিক সংস্করণ।"
            else -> "আপনি বলেছেন: $phrase\nআমি এখন basic mode-এ আছি। আরও কাজের জন্য পরবর্তী সংস্করণে secure AI service যুক্ত করতে হবে।"
        }
        output.text = "আপনি: $phrase\n\nAlex: $reply"
        status.text = "প্রস্তুত"
        tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "alex-reply")
    }

    @Suppress("DEPRECATION")
    private fun showInstalledApps() {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        if (apps.isEmpty()) {
            Toast.makeText(this, "কোনো launchable app পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("ফোনের অ্যাপ")
            .setItems(labels) { _, which ->
                val item = apps[which]
                val launch = packageManager.getLaunchIntentForPackage(item.activityInfo.packageName)
                if (launch != null) startActivity(launch)
            }
            .setNegativeButton("বন্ধ", null)
            .show()
    }

    private fun showMemory() {
        val saved = prefs.getString("note", null) ?: "এখনো কোনো তথ্য সেভ করা হয়নি।"
        AlertDialog.Builder(this)
            .setTitle("Alex-এর লোকাল মেমোরি")
            .setMessage(saved)
            .setPositiveButton("ঠিক আছে", null)
            .setNeutralButton("মুছে ফেলুন") { _, _ ->
                prefs.edit().clear().apply()
                Toast.makeText(this, "লোকাল মেমোরি মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("bn", "BD"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.US
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
