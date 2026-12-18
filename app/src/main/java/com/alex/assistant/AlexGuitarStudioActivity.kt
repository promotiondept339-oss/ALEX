package com.alex.assistant

import alphaTab.AlphaTabView
import alphaTab.Settings
import alphaTab.core.ecmaScript.Uint8Array
import alphaTab.importer.ScoreLoader
import alphaTab.model.Score
import alphaTab.synth.PlayerState
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import java.io.ByteArrayOutputStream
import kotlin.contracts.ExperimentalContracts

@OptIn(ExperimentalContracts::class, ExperimentalUnsignedTypes::class)
class AlexGuitarStudioActivity : Activity() {
    private lateinit var scoreView: AlphaTabView
    private lateinit var status: TextView
    private lateinit var playButton: Button
    private lateinit var openButton: Button
    private var loadedScore: Score? = null

    private val openScore = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) loadScore(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(4, 10, 24))
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        val heading = TextView(this).apply {
            text = "ALEX GUITAR PRO STUDIO"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(110, 220, 255))
            setPadding(0, dp(8), 0, dp(4))
        }
        val subheading = TextView(this).apply {
            text = "TAB • NOTATION • GP5 • PLAYBACK"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, dp(10))
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        openButton = Button(this).apply {
            text = "OPEN GP FILE"
            isAllCaps = false
            setOnClickListener {
                openScore.launch(arrayOf(
                    "application/octet-stream",
                    "application/x-guitar-pro",
                    "application/guitar-pro",
                    "*/*"
                ))
            }
        }
        playButton = Button(this).apply {
            text = "▶ PLAY"
            isAllCaps = false
            isEnabled = false
            setOnClickListener { scoreView.api.playPause() }
        }
        controls.addView(openButton, LinearLayout.LayoutParams(0, dp(52), 1f))
        controls.addView(playButton, LinearLayout.LayoutParams(0, dp(52), 1f))
        status = TextView(this).apply {
            text = "Open a Guitar Pro file (.gp3, .gp4, .gp5, .gpx, .gp)."
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        scoreView = AlphaTabView(this).apply {
            settings = Settings().apply {
                player.enableCursor = true
                player.enablePlayer = true
                player.enableUserInteraction = true
                display.barCountPerPartial = 4.0
                core.engine = "skia"
            }
        }
        scoreView.api.playerReady.on { runOnUiThread { playButton.isEnabled = true } }
        scoreView.api.playerStateChanged.on { event ->
            runOnUiThread {
                playButton.text = if (event.state == PlayerState.Playing) "Ⅱ PAUSE" else "▶ PLAY"
            }
        }
        root.addView(heading)
        root.addView(subheading)
        root.addView(controls)
        root.addView(status)
        root.addView(scoreView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun loadScore(uri: Uri) {
        status.text = "Reading score…"
        playButton.isEnabled = false
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                ByteArrayOutputStream().use { output ->
                    input.copyTo(output)
                    output.toByteArray()
                }
            } ?: throw IllegalStateException("Could not read the selected file.")
            val score = ScoreLoader.loadScoreFromBytes(
                Uint8Array(bytes.asUByteArray()),
                scoreView.settings
            )
            if (score.tracks.isEmpty()) throw IllegalArgumentException("No playable tracks were found.")
            loadedScore = score
            scoreView.tracks = score.tracks
            status.text = "Loaded: ${score.title.ifBlank { "Untitled score" }} • ${score.tracks.size} tracks"
            Toast.makeText(this, "Guitar Pro file loaded", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            loadedScore = null
            status.text = "Could not open this score. Please try another GP file."
            Toast.makeText(this, "File import failed: ${error.message ?: "unsupported file"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        try { scoreView.api.stop() } catch (_: Exception) {}
        super.onDestroy()
    }
}
