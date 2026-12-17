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

/**
 * First safe Stem Studio milestone: import and inspect a user-selected audio file.
 * Actual AI separation and synchronized stem playback are deliberately not exposed
 * until a licensed Android inference engine and mixer pass device tests.
 */
class StemStudioActivity : Activity() {
    private lateinit var selectedFile: TextView
    private val pickerRequest = 7201
    private var selectedUri: Uri? = null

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
            setPadding(0, 0, 0, 12)
        })
        root.addView(TextView(this).apply {
            text = "আপনার নিজের বা ব্যবহারের অনুমতি থাকা অডিও ফাইল বেছে নিন। এই ধাপে ফাইলটি নিরাপদে নির্বাচন ও শনাক্ত করা যাবে।"
            textSize = 16f
            setTextColor(0xFF263449.toInt())
        })
        root.addView(Button(this).apply {
            text = "📂 অডিও ফাইল নির্বাচন করুন"
            setOnClickListener { openAudioPicker() }
        })
        selectedFile = TextView(this).apply {
            text = "এখনো কোনো ফাইল নির্বাচন করা হয়নি।"
            textSize = 15f
            setTextColor(0xFF172033.toInt())
            setPadding(14, 18, 14, 18)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        root.addView(selectedFile)
        root.addView(TextView(this).apply {
            text = "পরবর্তী ধাপ: ২/৪-stem AI separation, তারপর vocals/drums/bass/other আলাদা volume, mute, solo ও synchronized playback। এই AI engine এখনো সংযুক্ত নয়—তাই এখানে কোনো ভুয়া Split button নেই।"
            textSize = 14f
            setTextColor(0xFF596579.toInt())
            setPadding(0, 20, 0, 0)
        })
        root.addView(Button(this).apply {
            text = "ফাইল নির্বাচন পরিষ্কার করুন"
            setOnClickListener {
                selectedUri = null
                selectedFile.text = "এখনো কোনো ফাইল নির্বাচন করা হয়নি।"
            }
        })
        setContentView(root)
    }

    private fun openAudioPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, pickerRequest)
        } catch (_: Exception) {
            Toast.makeText(this, "এই ফোনে file picker চালু করা যায়নি।", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickerRequest || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val takeFlags = data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        try {
            contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (_: SecurityException) {
            // Some document providers grant a temporary read permission only.
        }
        selectedUri = uri
        val details = readDetails(uri)
        selectedFile.text = "নির্বাচিত ফাইল\nনাম: ${details.first}\nআকার: ${details.second}\n\nফাইলটি নির্বাচন হয়েছে। AI separation এখনো চালু নয়।"
    }

    private fun readDetails(uri: Uri): Pair<String, String> {
        var name = "Audio file"
        var size = "অজানা"
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    val bytes = cursor.getLong(sizeIndex)
                    size = if (bytes >= 1024L * 1024L) "${bytes / (1024L * 1024L)} MB"
                        else if (bytes >= 1024L) "${bytes / 1024L} KB" else "${bytes} bytes"
                }
            }
        }
        return name to size
    }
}
