package com.alex.assistant

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
    private var speechLanguage = "bn-BD"
    private var ttsReady = false
    private var pendingReply: String? = null
    private val voiceHandler = Handler(Looper.getMainLooper())
    private var voiceEnabled = false
    private var manuallyStopped = false
    private var consecutiveVoiceErrors = 0
    private var usingOnDeviceRecognizer = false
    private var preferOnDeviceRecognizer = true
    private val prefs by lazy { getSharedPreferences("alex_secure_memory", MODE_PRIVATE) }
    private val keyAlias = "alex_memory_aes_gcm_v1"
    private val requestAudioPermission = 4102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        migrateOldMemory()
        tts = TextToSpeech(this, this)
        val home = AlexHomeView(this) { action ->
            when (action) {
                "music" -> startActivity(Intent(this, MusicPlayerActivity::class.java))
                "amp" -> openAmped()
                "stop" -> emergencyStop()
                "testvoice" -> testVoiceOutput()
                "speak" -> {
                    manuallyStopped = false
                    voiceEnabled = true
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startListening()
                    else ensureMicrophonePermission()
                }
                "phone" -> showInstalledApps()
                "memory" -> showMemory()
                "privacy" -> showPrivacyDashboard()
                "research", "guitar", "stems", "settings" -> {
                    val detail = when (action) {
                        "research" -> "Browser & Research"
                        "guitar" -> "Guitar Studio"
                        "amp" -> "Tube Amp"
                        "stems" -> "Stem Studio"
                        else -> "Alex Settings"
                    }
                    AlertDialog.Builder(this)
                        .setTitle(detail)
                        .setMessage("এই module-এর interface পরবর্তী development stage-এ যুক্ত হবে। বর্তমান build-এ এটি এখনো চালু নয়।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                }
            }
        }
        status = home.statusView
        output = home.outputView
        setContentView(home)
    }

    private fun openAmped() {
        val launch = packageManager.getLaunchIntentForPackage("com.amped.guitar")
        if (launch != null) {
            startActivity(launch)
        } else {
            AlertDialog.Builder(this)
                .setTitle("AMPED • Tube Amp Studio")
                .setMessage("AMPED is a separate guitar tone app. Install it first, then return here to open it from Alex. Its current version uses phone audio effects and Web Audio tone shaping; it does not yet write Cube Baby presets over MIDI/SysEx.")
                .setPositiveButton("Open AMPED download page") { _, _ ->
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/promotiondept339-oss/Amped/releases")))
                }
                .setNegativeButton("Close", null)
                .show()
        }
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

    private fun ensureMicrophonePermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            voiceEnabled = true
            startListening()
        } else {
            status.text = "প্রথমবার Microphone Permission প্রয়োজন"
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudioPermission)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestAudioPermission) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                voiceEnabled = true
                status.text = "Microphone অনুমতি পাওয়া গেছে"
                startListening()
            } else {
                status.text = "Microphone permission বন্ধ — Phone Settings থেকে Allow করুন"
                output.text = "Alex চালু করতে Microphone permission প্রয়োজন।"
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
            val useOnDevice = preferOnDeviceRecognizer && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
            usingOnDeviceRecognizer = useOnDevice
            speechRecognizer = (if (useOnDevice) SpeechRecognizer.createOnDeviceSpeechRecognizer(this) else SpeechRecognizer.createSpeechRecognizer(this)).also { recognizer ->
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
                        val reason = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "মাইক্রোফোন অডিও সমস্যা"
                            SpeechRecognizer.ERROR_CLIENT -> "Voice service বন্ধ হয়েছে"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission নেই"
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ইন্টারনেট বা speech service সংযোগ সমস্যা"
                            SpeechRecognizer.ERROR_NO_MATCH -> "কথা বোঝা যায়নি"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice service ব্যস্ত, আবার চেষ্টা করুন"
                            SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "Speech server সংযোগ বিচ্ছিন্ন — পুনরায় সংযোগ করছি"
                            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "এই speech service-এ নির্বাচিত ভাষা সমর্থিত নয়"
                            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "এই ভাষার speech model ডাউনলোড করা নেই"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো কথা শোনা যায়নি"
                            else -> "Voice input সমস্যা (code $error)"
                        }
                        consecutiveVoiceErrors += 1
                        if (usingOnDeviceRecognizer && (error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED || error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)) {
                            usingOnDeviceRecognizer = false
                            preferOnDeviceRecognizer = false
                            status.text = "$reason — standard speech service-এ fallback করছি"
                        } else {
                            status.text = reason
                        }
                        output.text = reason
                        releaseSpeechRecognizer()
                        if (error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            val baseDelay = when (error) {
                                SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> 3000L
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> 4000L
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 2200L
                                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 900L
                                else -> 1600L
                            }
                            val backoff = (1000L shl consecutiveVoiceErrors.coerceAtMost(4)).coerceAtMost(15000L)
                            scheduleListening(maxOf(baseDelay, backoff))
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        speechActive = false
                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        releaseSpeechRecognizer()
                        if (phrase.isNotBlank()) {
                            consecutiveVoiceErrors = 0
                            handlePhrase(phrase)
                        } else {
                            status.text = "কথা বোঝা যায়নি — আবার শুনছি"
                            scheduleListening(700L)
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) { }
                    override fun onEvent(eventType: Int, params: Bundle?) { }
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLanguage)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLanguage)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "বলুন / Speak")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            speechActive = true
            status.text = "● শুনছি — কথা বলুন"
            speechRecognizer?.startListening(intent)
        } catch (error: Exception) {
            speechActive = false
            releaseSpeechRecognizer()
            status.text = "Speech service চালু করা যায়নি: ${error.javaClass.simpleName}"
            scheduleListening(2500L)
        }
    }

    private fun scheduleListening(delayMs: Long = 700L) {
        voiceHandler.removeCallbacksAndMessages(null)
        if (!voiceEnabled || manuallyStopped ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        ) return
        voiceHandler.postDelayed({
            if (voiceEnabled && !manuallyStopped && !isFinishing) startListening()
        }, delayMs)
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
        manuallyStopped = true
        voiceEnabled = false
        voiceHandler.removeCallbacksAndMessages(null)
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
                "Listening: app foreground-এ automatic hands-free listening; background-এ বন্ধ\n" +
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
            "hello" in lower || "হ্যালো" in phrase ->
                if (lower.contains("hello")) "Hello! I'm Alex. How can I help you?"
                else "হ্যালো! আমি Alex. কীভাবে সাহায্য করতে পারি?"
            "who are you" in lower || "তুমি কে" in phrase ->
                if (lower.contains("who are you")) "I'm Alex, your phone assistant. I can handle the commands available in this version."
                else "আমি Alex, আপনার ফোনের assistant. এই সংস্করণে থাকা command-গুলো চালাতে পারি।"
            "time" in lower || "সময়" in phrase || "কটা বাজে" in phrase -> {
                val now = java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date())
                if (lower.contains("time")) "The current time is $now." else "এখন সময় $now।"
            }
            "open music" in lower || "গান চালাও" in phrase || "মিউজিক খোলো" in phrase -> {
                startActivity(Intent(this, MusicPlayerActivity::class.java))
                if (lower.contains("open music")) "Opening the music player." else "মিউজিক প্লেয়ার খুলছি।"
            }
            "open amped" in lower || "অ্যাম্প খোলো" in phrase || "টিউব অ্যাম্প খোলো" in phrase -> {
                openAmped()
                if (lower.contains("open amped")) "Opening AMPED." else "AMPED খুলছি।"
            }
            else -> if (phrase.any { it in '\u0980'..'\u09FF' }) {
                "আপনি বলেছেন: $phrase। এই সংস্করণে এখনো online AI সংযুক্ত নেই, তাই সাধারণ প্রশ্নের উত্তর দিতে পারছি না।"
            } else {
                "I heard: $phrase. This build does not have an online AI service connected yet, so I cannot answer general questions."
            }
        }
        output.text = "আপনি: $phrase\n\nAlex: $reply"
        status.text = "উত্তর প্রস্তুত"
        if (!reply.contains("যাচাই") && !reply.contains("biometric")) speakReply(reply, phrase)
        else scheduleListening(1800L)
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

    private fun testVoiceOutput() {
        if (!ttsReady || tts == null) {
            status.text = "Voice output service এখনো প্রস্তুত নয়"
            output.text = "Android Text-to-Speech engine চালু হয়নি। ফোনের Text-to-Speech settings পরীক্ষা করুন।"
            return
        }
        val result = tts?.setLanguage(Locale("bn", "BD")) ?: TextToSpeech.LANG_NOT_SUPPORTED
        val banglaReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        val message = if (banglaReady) {
            "হ্যালো, আমি অ্যালেক্স। এখন থেকে আপনার কথা শুনতে এবং উত্তর দিতে প্রস্তুত।"
        } else {
            tts?.setLanguage(Locale.US)
            "Hello, I am Alex. Voice output is working, but Bengali voice data is not installed on this phone."
        }
        output.text = if (banglaReady) "Voice output test: বাংলা voice প্রস্তুত।" else "Voice output test: বাংলা voice পাওয়া যায়নি; English fallback ব্যবহার করছি।"
        status.text = "● Voice output পরীক্ষা করছি"
        val speakResult = tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "alex-voice-test")
        if (speakResult == TextToSpeech.ERROR) {
            status.text = "Text-to-Speech ব্যর্থ হয়েছে"
            output.text = "Android TTS engine কথা বলতে পারেনি। Settings-এ Preferred engine ও voice data পরীক্ষা করুন।"
        }
    }

    private fun speakReply(reply: String, sourcePhrase: String) {
        if (!ttsReady) {
            pendingReply = reply
            return
        }
        val isBangla = sourcePhrase.any { it in '\u0980'..'\u09FF' }
        val preferred = if (isBangla) Locale("bn", "BD") else Locale.US
        var languageResult = tts?.setLanguage(preferred) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (languageResult == TextToSpeech.LANG_MISSING_DATA || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            languageResult = if (isBangla) tts?.setLanguage(Locale("bn")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                else TextToSpeech.LANG_NOT_SUPPORTED
        }
        if (languageResult == TextToSpeech.LANG_MISSING_DATA || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
        }
        val result = tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "alex-reply")
        if (result == TextToSpeech.ERROR) scheduleListening(1200L)
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            ttsReady = true
            val initial = tts?.setLanguage(Locale("bn", "BD")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (initial == TextToSpeech.LANG_MISSING_DATA || initial == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    runOnUiThread { status.text = "● Alex কথা বলছে" }
                }
                override fun onDone(utteranceId: String?) {
                    runOnUiThread {
                        status.text = "● আবার শুনছি"
                        consecutiveVoiceErrors = 0
                        scheduleListening(450L)
                    }
                }
                @Deprecated("Deprecated by Android")
                override fun onError(utteranceId: String?) {
                    runOnUiThread {
                        status.text = "Voice output error — TTS engine পরীক্ষা করুন"
                        scheduleListening(1000L)
                    }
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    runOnUiThread {
                        status.text = "Voice output error ($errorCode)"
                        output.text = "Android Text-to-Speech engine উত্তরটি বলতে পারেনি।"
                        scheduleListening(1000L)
                    }
                }
            })
            pendingReply?.let {
                pendingReply = null
                speakReply(it, it)
            }
        } else {
            ttsReady = false
            status.text = "Voice output service চালু হয়নি — Android TTS engine পরীক্ষা করুন"
        }
    }

    override fun onResume() {
        super.onResume()
        if (!manuallyStopped) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                voiceEnabled = true
                scheduleListening(350L)
            } else {
                ensureMicrophonePermission()
            }
        }
    }

    override fun onPause() {
        voiceEnabled = false
        voiceHandler.removeCallbacksAndMessages(null)
        try { speechRecognizer?.cancel() } catch (_: Exception) { }
        releaseSpeechRecognizer()
        tts?.stop()
        super.onPause()
    }

    override fun onDestroy() {
        emergencyStop()
        tts?.shutdown()
        super.onDestroy()
    }
}
