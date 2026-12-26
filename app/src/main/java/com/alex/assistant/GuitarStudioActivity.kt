package com.alex.assistant

import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.FragmentActivity

/** Offline guitar practice reference. No copyrighted tab files are bundled. */
class GuitarStudioActivity : FragmentActivity() {
    private var bpm = 80
    private lateinit var tempoLabel: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            setBackgroundColor(0xFF07111F.toInt())
        }
        root.addView(TextView(this).apply {
            text = "ALEX • GUITAR STUDIO"
            textSize = 20f
            setTextColor(0xFFEAF4FF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Offline practice guide • original learning material"
            textSize = 12f
            setTextColor(0xFF91A9C5.toInt())
            setPadding(0, dp(6), 0, dp(18))
        })
        addLesson(root, "A minor pentatonic", "E|----------------5-8-\nB|------------5-8-----\nG|--------5-7---------\nD|----5-7-------------\nA|-5-7----------------\nE|--------------------", "Practise slowly, use alternate picking, and keep every note even.")
        addLesson(root, "A minor chord", "A  D  G  B  E\n0  2  2  1  0", "Strum one string at a time to check that each note rings clearly.")
        addLesson(root, "Practice routine", "5 min: warm-up\n10 min: scale with a metronome\n10 min: chord changes\n5 min: free playing", "Keep the tempo comfortable. Increase it only when the notes are clean.")
        tempoLabel = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFF72CFFF.toInt())
            gravity = Gravity.CENTER
            text = "Practice tempo: $bpm BPM"
            setPadding(0, dp(16), 0, dp(4))
        }
        root.addView(tempoLabel)
        val seek = SeekBar(this).apply {
            max = 160
            progress = bpm
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    bpm = value.coerceAtLeast(40)
                    tempoLabel.text = "Practice tempo: $bpm BPM"
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        root.addView(seek)
        root.addView(Button(this).apply {
            text = "Close"
            isAllCaps = false
            setOnClickListener { finish() }
        })
        setContentView(root)
    }
    private fun addLesson(root: LinearLayout, title: String, notation: String, tip: String) {
        root.addView(TextView(this).apply {
            text = "$title\n\n$notation\n\n$tip"
            textSize = 14f
            setTextColor(0xFFDCE9F8.toInt())
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF142943.toInt())
                cornerRadius = dp(14).toFloat()
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}