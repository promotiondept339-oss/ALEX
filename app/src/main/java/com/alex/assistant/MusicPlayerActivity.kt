package com.alex.assistant

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MusicPlayerActivity : Activity() {
    private val tracks = mutableListOf<Uri>()
    private val names = mutableListOf<String>()
    private var index = -1
    private var player: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bass: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var repeat = false
    private var shuffle = false
    private lateinit var title: TextView
    private lateinit var status: TextView
    private lateinit var playButton: Button
    private lateinit var seek: SeekBar
    private lateinit var time: TextView
    private lateinit var playlistBox: LinearLayout
    private lateinit var eqBox: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("alex_music", MODE_PRIVATE) }
    private val tick = object : Runnable {
        override fun run() {
            val p = player
            if (p != null && p.isPlaying) {
                seek.max = p.duration.coerceAtLeast(1)
                seek.progress = p.currentPosition
                time.text = "${clock(p.currentPosition)} / ${clock(p.duration)}"
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF07101E.toInt()
        window.navigationBarColor = 0xFF07101E.toInt()
        restorePlaylist()
        buildUi()
        handler.post(tick)
        if (tracks.isNotEmpty()) renderPlaylist()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(20))
            setBackgroundColor(0xFF07101E.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        val back = button("←  ALEX HOME")
        back.setOnClickListener { finish() }
        content.addView(back)
        content.addView(text("ALEX • MUSIC PLAYER", 22, 0xFFEAF4FF.toInt(), true))
        content.addView(text("LOCAL LIBRARY  •  PLAYLIST  •  TONE CONTROL", 10, 0xFF7EA5CE.toInt()))
        title = text("No track selected", 19, 0xFFFFFFFF.toInt(), true)
        title.setPadding(0, dp(24), 0, dp(8))
        content.addView(title)
        status = text("Add music from your phone to begin.", 12, 0xFF9BB2CD.toInt())
        content.addView(status)
        seek = SeekBar(this)
        content.addView(seek)
        time = text("00:00 / 00:00", 11, 0xFF9BB2CD.toInt())
        content.addView(time)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, value: Int, user: Boolean) { if (user) player?.seekTo(value) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        val prev = button("⏮")
        playButton = button("▶  PLAY")
        val next = button("⏭")
        controls.addView(prev, weight())
        controls.addView(playButton, weight(1.5f))
        controls.addView(next, weight())
        content.addView(controls)
        prev.setOnClickListener { previous() }
        next.setOnClickListener { next() }
        playButton.setOnClickListener { if (player?.isPlaying == true) pause() else if (player == null) playAt(if (index < 0) 0 else index) else resume() }

        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val repeatBtn = button("REPEAT OFF")
        val shuffleBtn = button("SHUFFLE OFF")
        modes.addView(repeatBtn, weight()); modes.addView(shuffleBtn, weight())
        content.addView(modes)
        repeatBtn.setOnClickListener { repeat = !repeat; repeatBtn.text = if (repeat) "REPEAT ON" else "REPEAT OFF" }
        shuffleBtn.setOnClickListener { shuffle = !shuffle; shuffleBtn.text = if (shuffle) "SHUFFLE ON" else "SHUFFLE OFF" }

        content.addView(section("YOUR PLAYLIST"))
        val add = button("+  ADD SONGS FROM PHONE")
        add.setOnClickListener { chooseSongs() }
        content.addView(add)
        playlistBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(playlistBox)

        content.addView(section("EQUALIZER & TUBE-STYLE TONE"))
        content.addView(text("The tone controls use Android's available playback effects. Their availability depends on the phone and audio route; they are not a physical tube amplifier.", 11, 0xFF91A9C5.toInt()))
        eqBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(eqBox)
        val warm = button("WARM TUBE PRESET")
        val clean = button("CLEAN PRESET")
        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        presetRow.addView(warm, weight()); presetRow.addView(clean, weight())
        content.addView(presetRow)
        warm.setOnClickListener { applyTonePreset(true) }
        clean.setOnClickListener { applyTonePreset(false) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        buildEqualizerControls()
    }

    private fun chooseSongs() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        startActivityForResult(i, 710)
    }

    @Deprecated("Deprecated Android callback retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 710 || resultCode != RESULT_OK || data == null) return
        val picked = mutableListOf<Uri>()
        data.clipData?.let { clip -> for (i in 0 until clip.itemCount) picked.add(clip.getItemAt(i).uri) }
        data.data?.let { if (picked.isEmpty()) picked.add(it) }
        picked.forEach { uri ->
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (!tracks.contains(uri)) {
                    tracks.add(uri)
                    names.add(readSongName(uri))
                }
            } catch (_: Exception) {
                if (!tracks.contains(uri)) { tracks.add(uri); names.add("Audio track ${tracks.size}") }
            }
        }
        savePlaylist()
        renderPlaylist()
        if (index < 0 && tracks.isNotEmpty()) { index = 0; title.text = names[0] }
    }

    private fun readSongName(uri: Uri): String {
        // Use the provider's real display filename instead of opaque document IDs.
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0 && cursor.moveToFirst()) {
                    val displayName = cursor.getString(column)?.trim()
                    if (!displayName.isNullOrEmpty()) return displayName
                }
            }
        } catch (_: Exception) {}
        // Metadata title is a useful fallback for audio providers without a display name.
        try {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(this, uri)
            val metadataTitle = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
            retriever.release()
            if (!metadataTitle.isNullOrBlank()) return metadataTitle
        } catch (_: Exception) {}
        return "Audio track ${tracks.size + 1}"
    }

    private fun playAt(which: Int) {
        if (tracks.isEmpty()) { chooseSongs(); return }
        index = which.coerceIn(0, tracks.lastIndex)
        releasePlayer()
        try {
            player = MediaPlayer().apply {
                setAudioStreamType(AudioManager.STREAM_MUSIC)
                setDataSource(this@MusicPlayerActivity, tracks[index])
                setOnPreparedListener {
                    it.start()
                    attachEffects(it.audioSessionId)
                    title.text = names[index]
                    status.text = "Now playing • ${index + 1} of ${tracks.size}"
                    playButton.text = "Ⅱ  PAUSE"
                    renderPlaylist()
                }
                setOnCompletionListener { if (repeat) playAt(index) else next() }
                setOnErrorListener { _, what, extra ->
                    status.text = "Playback error ($what/$extra)"
                    playButton.text = "▶  PLAY"
                    true
                }
                prepareAsync()
            }
            status.text = "Loading audio…"
            title.text = names[index]
        } catch (e: Exception) {
            status.text = "Could not play this file: ${e.message}"
        }
    }

    private fun attachEffects(session: Int) {
        releaseEffects()
        try {
            equalizer = Equalizer(0, session).apply { enabled = true }
            bass = BassBoost(0, session).apply { enabled = true }
            virtualizer = Virtualizer(0, session).apply { enabled = false }
            buildEqualizerControls()
        } catch (_: Exception) {
            status.text = "Playing • Equalizer effects are unavailable on this device."
        }
    }

    private fun buildEqualizerControls() {
        if (!::eqBox.isInitialized) return
        eqBox.removeAllViews()
        val eq = equalizer
        if (eq == null) {
            eqBox.addView(text("Start a song to load the phone's equalizer.", 12, 0xFF91A9C5.toInt()))
            return
        }
        try {
            for (band in 0 until eq.numberOfBands) {
                val range = eq.bandLevelRange
                val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                val label = text("Band ${band + 1}  •  ${eq.getCenterFreq(band.toShort()) / 1000} kHz", 11, 0xFFD7E6F8.toInt())
                val bar = SeekBar(this)
                bar.max = (range[1] - range[0]).toInt()
                bar.progress = (eq.getBandLevel(band.toShort()) - range[0]).toInt()
                bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, value: Int, fromUser: Boolean) {
                        if (fromUser) try { eq.setBandLevel(band.toShort(), (value + range[0]).toShort()) } catch (_: Exception) {}
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
                row.addView(label); row.addView(bar); eqBox.addView(row)
            }
        } catch (_: Exception) {
            eqBox.addView(text("Equalizer controls are not supported by the current audio effect provider.", 12, 0xFF91A9C5.toInt()))
        }
    }

    private fun applyTonePreset(warm: Boolean) {
        try {
            val eq = equalizer ?: run { Toast.makeText(this, "Start a song first.", Toast.LENGTH_SHORT).show(); return }
            for (b in 0 until eq.numberOfBands) {
                val f = eq.getCenterFreq(b.toShort()) / 1000
                val target = if (warm) when { f < 180 -> 180; f < 1000 -> 90; f > 5000 -> -80; else -> 30 } else 0
                val r = eq.bandLevelRange
                eq.setBandLevel(b.toShort(), target.coerceIn(r[0].toInt(), r[1].toInt()).toShort())
            }
            bass?.setStrength(if (warm) 450 else 0)
            status.text = if (warm) "Warm tone preset applied." else "Flat / clean preset applied."
            buildEqualizerControls()
        } catch (_: Exception) {
            status.text = "This phone does not expose the requested tone controls."
        }
    }

    private fun renderPlaylist() {
        if (!::playlistBox.isInitialized) return
        playlistBox.removeAllViews()
        names.forEachIndexed { i, name ->
            val b = button((if (i == index) "♫  " else "") + "${i + 1}. $name")
            b.gravity = Gravity.START or Gravity.CENTER_VERTICAL
            b.setOnClickListener { playAt(i) }
            playlistBox.addView(b)
        }
    }

    private fun next() {
        if (tracks.isEmpty()) return
        val target = if (shuffle && tracks.size > 1) (tracks.indices.filter { it != index }.random()) else (index + 1) % tracks.size
        playAt(target)
    }
    private fun previous() {
        if (tracks.isEmpty()) return
        val target = if ((player?.currentPosition ?: 0) > 3000) index else (index - 1 + tracks.size) % tracks.size
        playAt(target)
    }
    private fun pause() { player?.pause(); playButton.text = "▶  PLAY"; status.text = "Paused" }
    private fun resume() { player?.start(); playButton.text = "Ⅱ  PAUSE"; status.text = "Playing" }

    private fun savePlaylist() {
        prefs.edit().putString("uris", tracks.joinToString("\n") { it.toString() })
            .putString("names", names.joinToString("\n")).apply()
    }
    private fun restorePlaylist() {
        prefs.getString("uris", "").orEmpty().lines().filter { it.isNotBlank() }.forEach {
            try { tracks.add(Uri.parse(it)) } catch (_: Exception) {}
        }
        names.addAll(prefs.getString("names", "").orEmpty().lines().filter { it.isNotBlank() })
        while (names.size < tracks.size) names.add("Audio track ${names.size + 1}")
        // Refresh previously saved entries too, replacing old opaque URI labels with real names.
        for (i in tracks.indices) names[i] = readSongName(tracks[i])
        savePlaylist()
    }

    private fun releasePlayer() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
        releaseEffects()
    }
    private fun releaseEffects() {
        try { equalizer?.release() } catch (_: Exception) {}
        try { bass?.release() } catch (_: Exception) {}
        try { virtualizer?.release() } catch (_: Exception) {}
        equalizer = null; bass = null; virtualizer = null
    }
    override fun onDestroy() {
        handler.removeCallbacks(tick)
        releasePlayer()
        super.onDestroy()
    }
    private fun section(s: String) = text(s, 12, 0xFF67C8FF.toInt(), true).apply { setPadding(0, dp(24), 0, dp(8)) }
    private fun text(s: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size.toFloat(); setTextColor(color)
        if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
        setPadding(0, dp(4), 0, dp(4))
    }
    private fun button(s: String) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 12f; setTextColor(0xFFEAF4FF.toInt())
        setBackgroundColor(0xFF142943.toInt())
    }
    private fun weight(w: Float = 1f) = LinearLayout.LayoutParams(0, dp(48), w).apply { setMargins(dp(3), dp(4), dp(3), dp(4)) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun clock(ms: Int) = String.format(Locale.US, "%02d:%02d", ms / 60000, (ms / 1000) % 60)
}
