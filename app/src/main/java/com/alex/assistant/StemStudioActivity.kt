package com.alex.assistant

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class StemStudioActivity : Activity() {
    private lateinit var selected: TextView
    private lateinit var playerButton: Button
    private var uri: Uri? = null
    private val request = 7201

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(28, 32, 28, 28)
            setBackgroundColor(0xFFF5F7FB.toInt())
        }
        root.addView(TextView(this).apply {
            text = "🎧 Alex Stem Studio"
            textSize = 26f
            setTextColor(0xFF172554.toInt())
        })
        root.addView(Button(this).apply {
            text = "📂 অডিও ফাইল নির্বাচন করুন"
            setOnClickListener { chooseAudio() }
        })
        selected = TextView(this).apply {
            text = "এখনো কোনো ফাইল নির্বাচন করা হয়নি।"
            setPadding(14, 18, 14, 18)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        root.addView(selected)
        playerButton = Button(this).apply {
            text = "🔊 Open Tube-style Amp Player"
            isEnabled = false
            setOnClickListener {
                val selectedUri = uri ?: return@setOnClickListener
                startActivity(Intent(this@StemStudioActivity, AlexAmpPlayerActivity::class.java).apply {
                    putExtra(AlexAmpPlayerActivity.EXTRA_URI, selectedUri.toString())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            }
        }
        root.addView(playerButton)
        root.addView(TextView(this).apply {
            text = "Local audio player ও tube-inspired EQ profile আছে। AI vocals/drums/bass/other separation এবং synced mixer এখনো সংযুক্ত নয়।"
            setPadding(0, 20, 0, 0)
        })
        setContentView(root)
    }

    private fun chooseAudio() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try { startActivityForResult(intent, request) }
        catch (_: Exception) { Toast.makeText(this, "File picker চালু করা যায়নি।", Toast.LENGTH_LONG).show() }
    }

    @Deprecated("Deprecated by Android; retained for device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != request || resultCode != RESULT_OK) return
        val picked = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(
                picked, data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {}
        uri = picked
        var fileName = "Audio file"
        contentResolver.query(picked, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) fileName = it.getString(0) ?: fileName
        }
        selected.text = "Selected: " + fileName
        playerButton.isEnabled = true
    }
}
