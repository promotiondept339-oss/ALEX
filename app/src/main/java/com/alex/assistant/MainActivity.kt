package com.alex.assistant

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class MainActivity : FragmentActivity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var output: TextView
    private lateinit var root: LinearLayout
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var speechActive = false
    private val prefs by lazy { getSharedPreferences("alex_secure_memory", MODE_PRIVATE) }
    private val keyAlias = "alex_memory_aes_gcm_v1"
    private val requestAudioPermission = 4102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        migrateOldMemory()
        tts = TextToSpeech(this, this)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            setBackgroundColor(0xFF030713.toInt())
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val menu = Button(this).apply {
            text = "☰"
            textSize = 23f
            setTextColor(0xFF8BEAFF.toInt())
            setBackgroundColor(0xFF101A31.toInt())
            setOnClickListener { showSideMenu() }
        }
        val brand = TextView(this).apply {
            text = "A L E X"
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFEAFBFF.toInt())
            gravity = Gravity.CENTER
        }
        val statusPill = TextView(this).apply {
            text = "● READY"
            textSize = 11f
            setTextColor(0xFF70F5D2.toInt())
            gravity = Gravity.CENTER
        }
        top.addView(menu, LinearLayout.LayoutParams(54, 52))
        top.addView(brand, LinearLayout.LayoutParams(0, 52, 1f))
        top.addView(statusPill, LinearLayout.LayoutParams(76, 52))
        root.addView(top)

        status = TextView(this).apply {
            text = "YOUR PERSONAL INTELLIGENCE"
            textSize = 11f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(0xFF6DA9D8.toInt())
            setPadding(0, 18, 0, 4)
        }
        root.addView(status)

        val core = AlexCoreView(this)
        root.addView(core, LinearLayout.LayoutParams(-1, 0, 1f))

        output = TextView(this).apply {
            text = "হ্যালো Raihan. আমি প্রস্তুত। কথা বলতে microphone চাপুন।"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(0xFFEAF6FF.toInt())
            setPadding(14, 12, 14, 12)
            setBackgroundColor(0xFF0B1426.toInt())
        }
        root.addView(output, LinearLayout.LayoutParams(-1, -2))

        val speak = Button(this).apply {
            text = "🎙  TAP TO SPEAK"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF075BCB.toInt()))
            setOnClickListener { requestSpeechConsent() }
        }
        val stop = Button(this).apply {
            text = "■  EMERGENCY STOP"
            textSize = 11f
            setTextColor(0xFFFFB8C0.toInt())
            setBackgroundColor(0xFF24101B.toInt())
            setOnClickListener { emergencyStop() }
        }
        root.addView(speak, LinearLayout.LayoutParams(-1, 58).apply { topMargin = 12 })
        root.addView(stop, LinearLayout.LayoutParams(-1, 42).apply { topMargin = 8 })
        root.addView(TextView(this).apply {
            text = "ALEX CORE  •  VOICE SESSION IS USER-CONTROLLED"
            textSize = 9f
            gravity = Gravity.CENTER
            setTextColor(0xFF55718E.toInt())
            setPadding(0, 12, 0, 0)
        })
        setContentView(root)
    }

    private fun showSideMenu() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 34, 18, 24)
            setBackgroundColor(0xFF091426.toInt())
        }
        panel.addView(TextView(this).apply {
            text = "ALEX  /  COMMAND DECK"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF8BEAFF.toInt())
            setPadding(0, 0, 0, 22)
        })
        fun item(label: String, action: () -> Unit) {
            val b = Button(this).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER_VERTICAL
                setTextColor(0xFFE5F3FF.toInt())
                setBackgroundColor(0xFF13233B.toInt())
                setOnClickListener { action() }
            }
            panel.addView(b, LinearLayout.LayoutParams(-1, 52).apply { bottomMargin = 9 })
        }
        val popup = android.widget.PopupWindow(panel, (resources.displayMetrics.widthPixels * 0.82f).toInt(), -1, true)
        popup.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xFF091426.toInt()))
        popup.isOutsideTouchable = true
        popup.elevation = 24f
        item("⌂   Alex Home") { popup.dismiss() }
        item("🌐   Alex Web Browser") {
            popup.dismiss()
            startActivity(Intent(this, AlexBrowserActivity::class.java))
        }
        item("🛡   Cyber Safety Lab") {
            popup.dismiss()
            AlertDialog.Builder(this).setTitle("Alex • Defensive Cyber Lab")
                .setMessage("Learn to protect your own phone and accounts:\n\n• Permission and privacy checks\n• Phishing and scam awareness\n• Password and passkey safety\n• Wi-Fi and router security basics\n• Safe practice in legal training labs\n\nAlex will not break into accounts, bypass access controls, steal credentials, or attack devices.")
                .setPositiveButton("Got it", null).show()
        }
        item("🎼   Guitar Pro Studio") {
            popup.dismiss()
            startActivity(Intent(this, AlexGuitarStudioActivity::class.java))
        }
        item("🎸   Guitar Coach") {
            popup.dismiss()
            startActivity(Intent(this, GuitarCoachActivity::class.java))
        }
        item("🎧   Stem Studio") {
            popup.dismiss()
            startActivity(Intent(this, StemStudioActivity::class.java))
        }
        item("🔊   Tube Amp Player") {
            popup.dismiss()
            startActivity(Intent(this, AlexAmpPlayerActivity::class.java))
        }
        item("🏢   Hope Studio") {
            popup.dismiss()
            startActivity(Intent(this, DashboardActivity::class.java))
        }
        item("🧠   Alex Memory") { popup.dismiss(); showMemory() }
        item("📱   Phone Apps") { popup.dismiss(); showInstalledApps() }
        item("🔐   Privacy & Security") { popup.dismiss(); showPrivacyDashboard() }
        item("✕   Close") { popup.dismiss() }
        popup.showAtLocation(root, Gravity.START or Gravity.TOP, 0, 0)
    }

    private fun authenticate(reason: String, onSuccess: () -> Unit) {
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        }
        val manager = BiometricManager.from(this)
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            AlertDialog.Builder(this)
                .setTitle("Biometric lock unavailable")
                .setMessage("এই ফোনে supported fingerprint/face biometric বা device credential প্রস্তুত নেই। আগে ফোনের Settings-এ screen lock ও biometric সেট করুন।")
                .setPositiveButton("ঠিক আছে", null)
                .show()
            return
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Alex security check")
            .setSubtitle(reason)
            .setAllowedAuthenticators(authenticators)
            .build()
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    status.text = "যাচাই বাতিল হয়েছে"
                    Toast.makeText(this@MainActivity, "Access দেওয়া হয়নি", Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationFailed() {
                    Toast.makeText(this@MainActivity, "Biometric match হয়নি", Toast.LENGTH_SHORT).show()
                }
            }
        )
        prompt.authenticate(promptInfo)
    }

    private fun requestSpeechConsent() {
        AlertDialog.Builder(this)
            .setTitle("মাইক্রোফোন ও ভয়েস গোপনীয়তা")
            .setMessage("আপনি Speak চাপলে Alex শুধু এই সেশনের জন্য microphone permission চাইবে। Android speech recognition provider আপনার অডিও প্রক্রিয়া করতে পারে। Alex background-এ শুনবে না; অন্য app-এ গেলে বা Emergency Stop চাপলে listening বন্ধ হবে। পাসওয়ার্ড, OTP, PIN বা ব্যাংক তথ্য বলবেন না।")
            .setPositiveButton("সম্মতি দিয়ে চালু করুন") { _, _ ->
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    startListening()
                } else {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudioPermission)
                }
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestAudioPermission) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                startListening()
            } else {
                status.text = "Microphone permission দেওয়া হয়নি"
                Toast.makeText(this, "Voice input-এর জন্য microphone permission প্রয়োজন", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "এই ফোনে speech recognition পাওয়া যাচ্ছে না।"
            return
        }
        releaseSpeechRecognizer()
        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        speechActive = true
                        status.text = "শুনছি… বন্ধ করতে Emergency Stop চাপুন"
                    }
                    override fun onBeginningOfSpeech() { }
                    override fun onRmsChanged(rmsdB: Float) { }
                    override fun onBufferReceived(buffer: ByteArray?) { }
                    override fun onEndOfSpeech() { status.text = "কথা বুঝে নিচ্ছি…" }
                    override fun onError(error: Int) {
                        speechActive = false
                        status.text = "Voice input বন্ধ হয়েছে (code $error)"
                        releaseSpeechRecognizer()
                    }
                    override fun onResults(results: Bundle?) {
                        speechActive = false
                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        releaseSpeechRecognizer()
                        if (phrase.isNotBlank()) handlePhrase(phrase)
                        else status.text = "কথা বোঝা যায়নি, আবার চেষ্টা করুন"
                    }
                    override fun onPartialResults(partialResults: Bundle?) { }
                    override fun onEvent(eventType: Int, params: Bundle?) { }
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "বলুন / Speak")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            speechActive = true
            status.text = "শুনছি…"
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            speechActive = false
            releaseSpeechRecognizer()
            status.text = "Speech service চালু করা যায়নি"
        }
    }

    private fun releaseSpeechRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        speechActive = false
    }

    private fun emergencyStop() {
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
        releaseSpeechRecognizer()
        tts?.stop()
        output.text = "Alex-এর চলমান voice session বন্ধ করা হয়েছে।"
        status.text = "জরুরি বন্ধ সক্রিয় • Alex এখন শুনছে না"
    }

    private fun showPrivacyDashboard() {
        authenticate("Privacy Dashboard খুলতে পরিচয় যাচাই করুন") {
            val mic = if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) "Granted (শুধু Speak চাপলে ব্যবহৃত)" else "Not granted"
            val message = "SECURITY & PRIVACY\n\n" +
                "App lock: Android biometric / device credential\n" +
                "Memory: AES-GCM encryption with Android Keystore key\n" +
                "Microphone: $mic\n" +
                "Listening: শুধু user-started session; background listening নেই\n" +
                "Emergency Stop: speech recognition ও Alex TTS বন্ধ করে\n\n" +
                "এই build internet, contacts, SMS, call log, notifications বা location permission নেয় না।\n\n" +
                "Voice privacy: Android speech recognition provider অডিও প্রক্রিয়া করতে পারে।\n" +
                "Note: biometrics device support/enrolment-এর ওপর নির্ভর করে। এটি independent security audit নয়।"
            AlertDialog.Builder(this)
                .setTitle("Alex • Privacy Dashboard")
                .setMessage(message)
                .setPositiveButton("ঠিক আছে", null)
                .setNeutralButton("Phone app settings") { _, _ -> openAppSettings() }
                .setNegativeButton("মেমোরি মুছুন") { _, _ ->
                    authenticate("সব saved memory স্থায়ীভাবে মুছতে যাচাই করুন") {
                        clearEncryptedMemory()
                        Toast.makeText(this, "Encrypted memory মুছে ফেলা হয়েছে", Toast.LENGTH_LONG).show()
                    }
                }
                .show()
        }
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        startActivity(intent)
    }

    private fun looksSensitive(value: String): Boolean {
        val patterns = listOf(
            Regex("(?i)\\b(password|passcode|otp|one.?time.?password|pin|cvv|cvc|recovery code|secret key)\\b"),
            Regex("(?i)(পাসওয়ার্ড|পাসকোড|ওটিপি|পিন|গোপন কোড|কার্ড নম্বর|ব্যাংক তথ্য)"),
            Regex("\\b\\d{4,8}\\b"),
            Regex("\\b(?:\\d[ -]*?){13,19}\\b")
        )
        return patterns.any { it.containsMatchIn(value) }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null)
        if (existing is SecretKey) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun saveEncryptedMemory(value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString("memory_iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("memory_ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    private fun readEncryptedMemory(): String? {
        val ivText = prefs.getString("memory_iv", null) ?: return null
        val cipherText = prefs.getString("memory_ciphertext", null) ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = Base64.decode(ivText, Base64.NO_WRAP)
        val encrypted = Base64.decode(cipherText, Base64.NO_WRAP)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private fun clearEncryptedMemory() {
        prefs.edit().clear().apply()
    }

    private fun migrateOldMemory() {
        val oldPrefs = getSharedPreferences("alex_memory", MODE_PRIVATE)
        val oldNote = oldPrefs.getString("note", null)
        if (!oldNote.isNullOrBlank()) {
            try {
                saveEncryptedMemory(oldNote)
                oldPrefs.edit().remove("note").apply()
            } catch (_: Exception) {
                Toast.makeText(this, "পুরোনো memory নিরাপদে migrate করা যায়নি", Toast.LENGTH_LONG).show()
            }
        }
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onBackPressed() {
        if (speechActive) emergencyStop() else super.onBackPressed()
    }

    private fun handlePhrase(phrase: String) {
        val lower = phrase.lowercase(Locale.ROOT)
        val reply = when {
            lower.startsWith("remember ") || phrase.startsWith("মনে রাখো ") || phrase.startsWith("মনে রেখো ") -> {
                val value = phrase.substringAfter("remember ", "").takeIf { lower.startsWith("remember ") }
                    ?: phrase.removePrefix("মনে রাখো ").removePrefix("মনে রেখো ")
                if (value.isBlank() || looksSensitive(value)) {
                    "নিরাপত্তার জন্য এই তথ্যটি মেমোরিতে রাখছি না। পাসওয়ার্ড, OTP, PIN, কার্ড/ব্যাংক তথ্য বা গোপন কোড কখনো সেভ করবেন না।"
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("মেমোরিতে সংরক্ষণ করবেন?")
                        .setMessage("তথ্যটি AES-GCM encryption দিয়ে সেভ হবে এবং মেমোরি খুলতে biometric/device lock লাগবে। সংরক্ষণ করবেন?\n\n$value")
                        .setPositiveButton("সংরক্ষণ") { _, _ ->
                            authenticate("Memory save করতে পরিচয় যাচাই করুন") {
                                try {
                                    saveEncryptedMemory(value)
                                    output.text = "Alex: তথ্যটি encrypted local memory-তে সংরক্ষিত হয়েছে।"
                                } catch (_: Exception) {
                                    output.text = "Alex: নিরাপদে memory save করা যায়নি।"
                                }
                            }
                        }
                        .setNegativeButton("বাতিল", null)
                        .show()
                    "সংরক্ষণের আগে নিশ্চিতকরণ দেখানো হয়েছে।"
                }
            }
            "what do you remember" in lower || "মনে আছে" in phrase || "কি মনে রেখেছ" in phrase -> {
                showMemory()
                "মেমোরি দেখতে biometric যাচাই প্রয়োজন।"
            }
            "forget memory" in lower || "সব ভুলে যাও" in phrase || "মেমোরি মুছো" in phrase -> {
                authenticate("Memory delete করতে পরিচয় যাচাই করুন") {
                    clearEncryptedMemory()
                    output.text = "Alex: encrypted memory মুছে দেওয়া হয়েছে।"
                }
                "মেমোরি মুছতে পরিচয় যাচাই প্রয়োজন।"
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
        if (!reply.contains("যাচাই") && !reply.contains("biometric")) {
            tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "alex-reply")
        }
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
        authenticate("Private memory দেখতে পরিচয় যাচাই করুন") {
            val saved = try {
                readEncryptedMemory() ?: "এখনো কোনো তথ্য সেভ করা হয়নি।"
            } catch (_: Exception) {
                "Memory decrypt করা যায়নি। নিরাপত্তার জন্য কোনো plaintext fallback দেখানো হচ্ছে না।"
            }
            AlertDialog.Builder(this)
                .setTitle("Alex-এর encrypted memory")
                .setMessage(saved)
                .setPositiveButton("ঠিক আছে", null)
                .setNeutralButton("মুছে ফেলুন") { _, _ ->
                    authenticate("Memory delete করতে আবার যাচাই করুন") {
                        clearEncryptedMemory()
                        Toast.makeText(this, "Encrypted memory মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                }
                .show()
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("bn", "BD"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.US
            }
        }
    }

    override fun onPause() {
        if (speechActive) emergencyStop()
        super.onPause()
    }

    override fun onDestroy() {
        emergencyStop()
        tts?.shutdown()
        super.onDestroy()
    }
}
