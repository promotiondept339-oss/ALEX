package com.alex.assistant

import android.app.Activity
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class AlexAmpPlayerActivity : Activity() {
    private var media: MediaPlayer? = null
    private var eq: Equalizer? = null
    private lateinit var status: TextView
    private lateinit var play: Button
    private var ready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.getStringExtra(EXTRA_URI)?.let { Uri.parse(it) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF101722.toInt())
        }
        root.addView(TextView(this).apply {
            text = "ALEX • AMP PLAYER"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(0xFFF4E7C5.toInt())
        })
        status = TextView(this).apply {
            text = "অডিও প্রস্তুত হচ্ছে…"
            setTextColor(0xFFE5EAF1.toInt())
            setPadding(8, 16, 8, 16)
        }
        root.addView(status)
        play = Button(this).apply {
            text = "▶ Play"
            isEnabled = false
            setOnClickListener {
                val p = media ?: return@setOnClickListener
                if (p.isPlaying) { p.pause(); text = "▶ Play" }
                else { p.start(); text = "Ⅱ Pause" }
            }
        }
        root.addView(play)
        profileButton(root, "🔥 Tube Warm", "tube")
        profileButton(root, "🎸 Clean", "clean")
        profileButton(root, "⚡ Crunch", "crunch")
        profileButton(root, "🎤 Lead", "lead")
        root.addView(TextView(this).apply {
            text = "Output level"
            setTextColor(0xFFE5EAF1.toInt())
        })
        root.addView(SeekBar(this).apply {
            max = 100
            progress = 80
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, value: Int, user: Boolean) {
                    media?.setVolume(value / 100f, value / 100f)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
        root.addView(TextView(this).apply {
            text = "Tube Warm হলো tube-inspired EQ preset—আসল valve circuit বা সম্পূর্ণ tube-amp modelling নয়।"
            setTextColor(0xFFB8C5D6.toInt())
            textSize = 12f
            setPadding(0, 18, 0, 0)
        })
        setContentView(root)
        if (uri == null) { status.text = "Stem Studio থেকে অডিও নির্বাচন করুন।"; return }
        try {
            media = MediaPlayer().also { p ->
                p.setDataSource(this, uri)
                p.setOnPreparedListener { readyPlayer ->
                    ready = true
                    play.isEnabled = true
                    status.text = "Ready • " + (readyPlayer.duration / 1000) + " seconds"
                    try {
                        eq = Equalizer(0, readyPlayer.audioSessionId).also { it.enabled = true }
                        setProfile("tube")
                    } catch (_: Exception) {
                        status.append("\nএই ফোনে system EQ নেই; standard playback চলবে।")
                    }
                }
                p.setOnCompletionListener { play.text = "▶ Play" }
                p.setOnErrorListener { _, _, _ ->
                    status.text = "এই ফাইলটি চালানো যায়নি।"
                    play.isEnabled = false
                    true
                }
                p.prepareAsync()
            }
        } catch (_: Exception) {
            status.text = "অডিও ফাইল খোলা যায়নি।"
        }
    }

    private fun profileButton(root: LinearLayout, label: String, profile: String) {
        root.addView(Button(this).apply {
            text = label
            setOnClickListener { setProfile(profile) }
        })
    }

    private fun setProfile(profile: String) {
        val e = eq ?: return
        try {
            val range = e.bandLevelRange
            for (i in 0 until e.numberOfBands) {
                val hz = e.getCenterFreq(i.toShort()) / 1000
                val db = when (profile) {
                    "tube" -> when { hz <= 125 -> 2; hz <= 500 -> 3; hz <= 2000 -> 0; hz <= 5000 -> -2; else -> -3 }
                    "clean" -> when { hz <= 4000 -> 0; else -> 1 }
                    "crunch" -> when { hz <= 500 -> -1; hz <= 5000 -> 2; else -> -1 }
                    else -> when { hz <= 500 -> -1; hz <= 5000 -> 3; else -> 1 }
                }
                val level = (db * 100).coerceIn(range[0].toInt(), range[1].toInt())
                e.setBandLevel(i.toShort(), level.toShort())
            }
            status.text = "Sound profile: " + profile.uppercase()
        } catch (_: Exception) {
            status.text = "EQ profile apply করা যায়নি।"
        }
    }

    override fun onStop() {
        super.onStop()
        ready = false
        try { eq?.release() } catch (_: Exception) {}
        eq = null
        try { media?.release() } catch (_: Exception) {}
        media = null
        play.text = "▶ Play"
    }

    companion object { const val EXTRA_URI = "alex.audio.uri" }
}
